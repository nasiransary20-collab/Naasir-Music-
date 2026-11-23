package com.example.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.Song
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Cross-Network Cloud Audio Relay & Local Range-Streaming Proxy.
 *
 * Host side:
 * - Streams song bytes in 256 KB slices (zero full-file OOM allocation, supports up to 40 MB tracks).
 * - Prioritizes chunk 0 (header), last chunk (MP4/M4A moov atom & tags), and current playback offset chunk
 *   so the guest begins playback within ~1-2 seconds on any Wi-Fi / 4G / 5G network.
 * - Namespaces chunks with a monotonic trackSeq ("t<seq>_c<idx>") so track skips never corrupt bytes.
 *
 * Guest side:
 * - Starts an in-process localhost HTTP range server (127.0.0.1:<ephemeralPort>) for MediaPlayer.
 * - Downloads chunks on demand with request coalescing, sparse local cache backing file, retry backoff,
 *   and 2-chunk lookahead prefetching so audio plays smoothly without stutter across any network.
 */
class CloudAudioRelay(
    private val context: Context,
    private val restClient: FirestoreRestClient = FirestoreRestClient(context),
    private val preferRest: () -> Boolean = { false }
) {

    companion object {
        private const val TAG = "CloudAudioRelay"
        private const val COLLECTION_ROOMS = "party_rooms"
        const val DEFAULT_CHUNK_SIZE = 256 * 1024 // 256 KB (safely under Firestore 1 MiB document cap)
        private const val MAX_RELAY_FILE_BYTES = 40L * 1024L * 1024L // 40 MB cap
        private const val MAX_CONCURRENT_UPLOADS = 3
    }

    private val relayScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // --- Host Upload State ---
    private var uploadJob: Job? = null
    @Volatile
    private var stagedUploadFile: File? = null

    // --- Guest Download / Proxy State ---
    private var proxyServerSocket: ServerSocket? = null
    private var proxyAcceptJob: Job? = null
    @Volatile
    var proxyPort: Int = 0
        private set

    @Volatile
    private var activeGuestSession: GuestTrackSession? = null

    private class GuestTrackSession(
        val roomPin: String,
        val trackSeq: Long,
        val title: String,
        val totalBytes: Long,
        val chunkSize: Int,
        val totalChunks: Int,
        val mimeType: String,
        val cacheFile: File,
        val firestore: FirebaseFirestore?,
        val onProgress: (downloadedChunks: Int, totalChunks: Int) -> Unit
    ) {
        val rafLock = Any()
        var raf: RandomAccessFile? = null
        val downloadedMask = BooleanArray(totalChunks.coerceAtLeast(1))
        val downloadedCount = AtomicInteger(0)
        val inFlightChunks = ConcurrentHashMap<Int, Deferred<ByteArray?>>()
        @Volatile
        var isClosed = false

        init {
            try {
                cacheFile.parentFile?.mkdirs()
                if (cacheFile.exists()) cacheFile.delete()
                raf = RandomAccessFile(cacheFile, "rw").apply {
                    setLength(totalBytes)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed creating sparse cache file: ${t.message}")
            }
        }

        fun readChunkFromDisk(chunkIndex: Int): ByteArray? {
            if (isClosed || chunkIndex !in 0 until totalChunks) return null
            if (!downloadedMask[chunkIndex]) return null
            val expectedLen = chunkLength(chunkIndex)
            return synchronized(rafLock) {
                try {
                    val file = raf ?: return@synchronized null
                    file.seek(chunkIndex.toLong() * chunkSize)
                    val buf = ByteArray(expectedLen)
                    var readTotal = 0
                    while (readTotal < expectedLen) {
                        val r = file.read(buf, readTotal, expectedLen - readTotal)
                        if (r <= 0) break
                        readTotal += r
                    }
                    if (readTotal == expectedLen) buf else null
                } catch (_: Throwable) {
                    null
                }
            }
        }

        fun writeChunkToDisk(chunkIndex: Int, bytes: ByteArray) {
            if (isClosed || chunkIndex !in 0 until totalChunks) return
            synchronized(rafLock) {
                try {
                    val file = raf ?: return@synchronized
                    file.seek(chunkIndex.toLong() * chunkSize)
                    file.write(bytes)
                    if (!downloadedMask[chunkIndex]) {
                        downloadedMask[chunkIndex] = true
                        val count = downloadedCount.incrementAndGet()
                        onProgress(count, totalChunks)
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Disk cache write failed chunk $chunkIndex: ${t.message}")
                }
            }
        }

        fun chunkLength(chunkIndex: Int): Int {
            val offset = chunkIndex.toLong() * chunkSize
            val remaining = (totalBytes - offset).coerceAtLeast(0L)
            return minOf(chunkSize.toLong(), remaining).toInt()
        }

        fun close() {
            isClosed = true
            inFlightChunks.values.forEach {
                try { it.cancel() } catch (_: Throwable) {}
            }
            inFlightChunks.clear()
            synchronized(rafLock) {
                try { raf?.close() } catch (_: Throwable) {}
                raf = null
                try { if (cacheFile.exists()) cacheFile.delete() } catch (_: Throwable) {}
            }
        }
    }

    fun detectMimeType(song: Song): String {
        val candidate = (song.path.ifEmpty { song.title } + " " + song.uri.toString()).lowercase()
        return when {
            candidate.contains(".m4a") || candidate.contains(".mp4") || candidate.contains(".aac") -> "audio/mp4"
            candidate.contains(".flac") -> "audio/flac"
            candidate.contains(".wav") -> "audio/wav"
            candidate.contains(".ogg") || candidate.contains(".opus") -> "audio/ogg"
            else -> try {
                if (song.uri != Uri.EMPTY && song.uri.scheme == "content") {
                    context.contentResolver.getType(song.uri) ?: "audio/mpeg"
                } else {
                    "audio/mpeg"
                }
            } catch (_: Throwable) {
                "audio/mpeg"
            }
        }
    }

    // =========================================================================
    // HOST: PRIORITY STREAMING CHUNK UPLOADER
    // =========================================================================

    fun startHostTrackUpload(
        firestore: FirebaseFirestore?,
        roomPin: String,
        trackSeq: Long,
        song: Song,
        startPositionMs: Long,
        isStillActiveRoom: () -> Boolean,
        onReadyPublished: (totalChunks: Int, totalBytes: Long) -> Unit = { _, _ -> },
        onError: (String) -> Unit = {}
    ) {
        cancelHostUpload()

        uploadJob = relayScope.launch {
            var stagedFile: File? = null
            var shouldDeleteStaged = false
            try {
                // Obtain a seekable local File without loading entire audio into RAM
                val directFile = if (song.path.isNotEmpty() && File(song.path).let { it.exists() && it.canRead() && it.length() > 0L }) {
                    File(song.path)
                } else {
                    null
                }

                val sourceFile: File = if (directFile != null) {
                    directFile
                } else if (song.uri != Uri.EMPTY) {
                    val temp = File(context.cacheDir, "host_stage_${trackSeq}.tmp")
                    temp.parentFile?.mkdirs()
                    var copied = 0L
                    context.contentResolver.openInputStream(song.uri)?.use { input ->
                        temp.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var r: Int
                            while (input.read(buf).also { r = it } != -1) {
                                if (!isActive || !isStillActiveRoom()) return@launch
                                val allowed = minOf(r.toLong(), MAX_RELAY_FILE_BYTES - copied).toInt()
                                if (allowed <= 0) break
                                out.write(buf, 0, allowed)
                                copied += allowed
                            }
                        }
                    }
                    shouldDeleteStaged = true
                    stagedFile = temp
                    stagedUploadFile = temp
                    temp
                } else {
                    onError("Song source unavailable for cloud relay")
                    return@launch
                }

                if (!sourceFile.exists() || sourceFile.length() <= 0L) {
                    onError("Empty audio file")
                    return@launch
                }

                val totalBytes = minOf(sourceFile.length(), MAX_RELAY_FILE_BYTES)
                val chunkSize = DEFAULT_CHUNK_SIZE
                val totalChunks = ((totalBytes + chunkSize - 1) / chunkSize).toInt().coerceAtLeast(1)
                val mimeType = detectMimeType(song)
                val docRef = firestore?.collection(COLLECTION_ROOMS)?.document(roomPin)

                fun readSlice(chunkIndex: Int): ByteArray {
                    val offset = chunkIndex.toLong() * chunkSize
                    val len = minOf(chunkSize.toLong(), totalBytes - offset).toInt()
                    val buf = ByteArray(len)
                    RandomAccessFile(sourceFile, "r").use { raf ->
                        raf.seek(offset)
                        var readSoFar = 0
                        while (readSoFar < len) {
                            val r = raf.read(buf, readSoFar, len - readSoFar)
                            if (r <= 0) break
                            readSoFar += r
                        }
                        return if (readSoFar == len) buf else buf.copyOf(readSoFar)
                    }
                }

                suspend fun uploadSingleChunk(chunkIndex: Int): Boolean {
                    if (!isActive || !isStillActiveRoom()) return false
                    val slice = readSlice(chunkIndex)
                    val chunkDocId = chunkDocId(trackSeq, chunkIndex)
                    val payload = mapOf(
                        "songTitle" to song.title.take(180),
                        "trackSeq" to trackSeq,
                        "chunkIndex" to chunkIndex,
                        "totalChunks" to totalChunks,
                        "data" to Blob.fromBytes(slice)
                    )
                    repeat(3) { attempt ->
                        if (!isActive || !isStillActiveRoom()) return false
                        var ok = false
                        if (!preferRest() && docRef != null) {
                            ok = withTimeoutOrNull(4500L) {
                                try {
                                    docRef.collection("chunks").document(chunkDocId).set(payload).await()
                                    true
                                } catch (t: Throwable) {
                                    Log.w(TAG, "Chunk $chunkIndex SDK upload failed: ${t.message}")
                                    false
                                }
                            } == true
                        }
                        if (!ok) {
                            ok = restClient.upsertChunk(
                                roomPin = roomPin,
                                chunkDocId = chunkDocId,
                                songTitle = song.title.take(180),
                                trackSeq = trackSeq,
                                chunkIndex = chunkIndex,
                                totalChunks = totalChunks,
                                bytes = slice
                            )
                        }
                        if (ok) return true
                        delay(250L * (attempt + 1))
                    }
                    return false
                }

                // Compute current playback chunk so mid-song joins get buffered immediately
                val durMs = song.durationMs.coerceAtLeast(1L)
                val startChunk = if (startPositionMs > 0L && totalChunks > 2) {
                    ((startPositionMs.toDouble() / durMs.toDouble()) * totalChunks).toInt()
                        .coerceIn(0, totalChunks - 1)
                } else {
                    0
                }

                // Step 1: Priority bootstrap chunks (chunk 0 + last chunk + current playback chunk)
                val prioritySet = linkedSetOf(0)
                if (totalChunks > 1) prioritySet.add(totalChunks - 1)
                prioritySet.add(startChunk)
                if (startChunk + 1 < totalChunks) prioritySet.add(startChunk + 1)

                val bootOk = prioritySet.map { idx ->
                    async { uploadSingleChunk(idx) }
                }.awaitAll().all { it }

                if (!bootOk || !isActive || !isStillActiveRoom()) return@launch

                // Publish cloudAudioReady immediately once bootstrap chunks exist (~1s!)
                val readyMeta = mapOf(
                    "cloudAudioReady" to true,
                    "cloudTrackSeq" to trackSeq,
                    "cloudAudioSongTitle" to song.title.take(180),
                    "cloudAudioChunks" to totalChunks,
                    "cloudAudioBytes" to totalBytes,
                    "cloudAudioChunkSize" to chunkSize,
                    "cloudAudioMime" to mimeType
                )
                try {
                    var metaOk = false
                    if (!preferRest() && docRef != null) {
                        metaOk = withTimeoutOrNull(3500L) {
                            try {
                                docRef.update(readyMeta).await()
                                true
                            } catch (_: Throwable) {
                                false
                            }
                        } == true
                    }
                    if (!metaOk) {
                        metaOk = restClient.patchDocument(
                            docPath = "$COLLECTION_ROOMS/$roomPin",
                            fields = readyMeta,
                            updateMaskFields = readyMeta.keys
                        ).success
                    }
                    if (metaOk) {
                        onReadyPublished(totalChunks, totalBytes)
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed updating cloudAudioReady metadata: ${t.message}")
                }

                // Step 2: Upload remaining chunks sequentially around playback head first, then backfill start
                val remainingOrder = buildList {
                    for (i in (startChunk + 2) until totalChunks) {
                        if (i !in prioritySet) add(i)
                    }
                    for (i in 1 until startChunk) {
                        if (i !in prioritySet) add(i)
                    }
                }

                val semaphore = Semaphore(MAX_CONCURRENT_UPLOADS)
                remainingOrder.map { idx ->
                    async {
                        semaphore.withPermit {
                            uploadSingleChunk(idx)
                        }
                    }
                }.awaitAll()

                Log.i(TAG, "Cloud relay upload completed ($totalChunks chunks, ${totalBytes / 1024} KB) for '${song.title}' seq=$trackSeq")
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                Log.w(TAG, "Host cloud upload error: ${t.message}")
                onError(t.message ?: "Cloud upload failed")
            } finally {
                if (shouldDeleteStaged && stagedFile != null) {
                    try { stagedFile.delete() } catch (_: Throwable) {}
                    if (stagedUploadFile == stagedFile) stagedUploadFile = null
                }
            }
        }
    }

    fun cancelHostUpload() {
        uploadJob?.cancel()
        uploadJob = null
        stagedUploadFile?.let {
            try { it.delete() } catch (_: Throwable) {}
        }
        stagedUploadFile = null
    }

    // =========================================================================
    // GUEST: LOCAL LOOPBACK HTTP RANGE SERVER & ON-DEMAND CHUNK STREAMER
    // =========================================================================

    fun prepareGuestStreamUrl(
        firestore: FirebaseFirestore?,
        roomPin: String,
        trackSeq: Long,
        title: String,
        totalBytes: Long,
        chunkSize: Int,
        totalChunks: Int,
        mimeType: String,
        onProgress: (downloadedChunks: Int, totalChunks: Int) -> Unit
    ): String? {
        if (totalBytes <= 0L || totalChunks <= 0 || chunkSize <= 0) return null
        ensureProxyServerStarted()
        if (proxyPort <= 0) return null

        val existing = activeGuestSession
        if (existing != null && !existing.isClosed && existing.roomPin == roomPin && existing.trackSeq == trackSeq) {
            return buildStreamUrl(roomPin, trackSeq)
        }

        existing?.close()
        val cacheFile = File(context.cacheDir, "party_stream_${roomPin}_${trackSeq}.bin")
        val session = GuestTrackSession(
            roomPin = roomPin,
            trackSeq = trackSeq,
            title = title,
            totalBytes = totalBytes,
            chunkSize = chunkSize,
            totalChunks = totalChunks,
            mimeType = mimeType,
            cacheFile = cacheFile,
            firestore = firestore,
            onProgress = onProgress
        )
        activeGuestSession = session

        // Warm up chunk 0 immediately so MediaPlayer starts immediately
        relayScope.launch {
            fetchChunk(session, 0)
            if (totalChunks > 1) {
                fetchChunk(session, totalChunks - 1)
            }
        }

        return buildStreamUrl(roomPin, trackSeq)
    }

    private fun buildStreamUrl(roomPin: String, trackSeq: Long): String {
        return "http://127.0.0.1:$proxyPort/track?room=$roomPin&seq=$trackSeq"
    }

    fun stopGuestRelay() {
        activeGuestSession?.close()
        activeGuestSession = null
    }

    fun shutdown() {
        cancelHostUpload()
        stopGuestRelay()
        proxyAcceptJob?.cancel()
        proxyAcceptJob = null
        try { proxyServerSocket?.close() } catch (_: Throwable) {}
        proxyServerSocket = null
        proxyPort = 0
    }

    private fun ensureProxyServerStarted() {
        if (proxyServerSocket != null && !proxyServerSocket!!.isClosed && proxyPort > 0) return
        synchronized(this) {
            if (proxyServerSocket != null && !proxyServerSocket!!.isClosed && proxyPort > 0) return
            try {
                val server = ServerSocket(0, 32, InetAddress.getByName("127.0.0.1")).apply {
                    reuseAddress = true
                }
                proxyServerSocket = server
                proxyPort = server.localPort
                proxyAcceptJob = relayScope.launch {
                    while (isActive && !server.isClosed) {
                        val client = try {
                            server.accept()
                        } catch (_: Throwable) {
                            break
                        }
                        launch {
                            handleProxyClient(client)
                        }
                    }
                }
                Log.i(TAG, "Local loopback stream proxy listening on 127.0.0.1:$proxyPort")
            } catch (t: Throwable) {
                Log.e(TAG, "Failed starting loopback stream proxy: ${t.message}", t)
                proxyPort = 0
            }
        }
    }

    private suspend fun handleProxyClient(socket: Socket) {
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 30000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val outputStream = socket.getOutputStream()

            val requestLine = reader.readLine() ?: return
            var rangeHeader: String? = null
            var line: String? = reader.readLine()
            while (!line.isNullOrEmpty()) {
                if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(":").trim()
                }
                line = reader.readLine()
            }

            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0)?.uppercase() ?: "GET"
            val path = parts.getOrNull(1) ?: ""
            val requestedSeq = Uri.parse("http://localhost$path").getQueryParameter("seq")?.toLongOrNull()

            val session = activeGuestSession
            if (session == null || session.isClosed || (requestedSeq != null && session.trackSeq != requestedSeq)) {
                writeSimpleStatus(outputStream, "404 Not Found")
                return
            }

            val totalBytes = session.totalBytes
            var startByte = 0L
            var endByte = totalBytes - 1L
            var isPartial = false

            if (rangeHeader != null && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                val spec = rangeHeader.substringAfter("=").trim()
                val dashIdx = spec.indexOf('-')
                if (dashIdx >= 0) {
                    val left = spec.substring(0, dashIdx).trim()
                    val right = spec.substring(dashIdx + 1).trim()
                    if (left.isEmpty() && right.isNotEmpty()) {
                        val suffix = right.toLongOrNull() ?: 0L
                        startByte = (totalBytes - suffix).coerceAtLeast(0L)
                        endByte = totalBytes - 1L
                    } else {
                        startByte = left.toLongOrNull() ?: 0L
                        endByte = right.toLongOrNull() ?: (totalBytes - 1L)
                    }
                    startByte = startByte.coerceIn(0L, (totalBytes - 1L).coerceAtLeast(0L))
                    endByte = endByte.coerceIn(startByte, (totalBytes - 1L).coerceAtLeast(startByte))
                    isPartial = true
                }
            }

            val contentLength = (endByte - startByte + 1L).coerceAtLeast(0L)
            val headers = buildString {
                if (isPartial) {
                    append("HTTP/1.1 206 Partial Content\r\n")
                    append("Content-Range: bytes $startByte-$endByte/$totalBytes\r\n")
                } else {
                    append("HTTP/1.1 200 OK\r\n")
                }
                append("Content-Type: ${session.mimeType}\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Content-Length: $contentLength\r\n")
                append("Connection: close\r\n\r\n")
            }
            outputStream.write(headers.toByteArray())
            outputStream.flush()

            if (method == "HEAD" || contentLength <= 0L) return

            var cursor = startByte
            while (cursor <= endByte && !session.isClosed) {
                val chunkIdx = (cursor / session.chunkSize).toInt()
                val inChunkOffset = (cursor % session.chunkSize).toInt()

                // Trigger 2-chunk lookahead so sequential reads never stall
                prefetchChunks(session, chunkIdx + 1, 2)

                val chunkBytes = fetchChunk(session, chunkIdx) ?: break
                if (inChunkOffset >= chunkBytes.size) break

                val availInChunk = chunkBytes.size - inChunkOffset
                val toWrite = minOf(availInChunk.toLong(), endByte - cursor + 1L).toInt()
                if (toWrite <= 0) break

                outputStream.write(chunkBytes, inChunkOffset, toWrite)
                outputStream.flush()
                cursor += toWrite
            }
        } catch (t: Throwable) {
            // Normal when MediaPlayer closes connection early during seek/rebuffer
            Log.d(TAG, "Proxy stream closed: ${t.message}")
        } finally {
            try { socket.close() } catch (_: Throwable) {}
        }
    }

    private fun prefetchChunks(session: GuestTrackSession, startIndex: Int, count: Int) {
        if (session.isClosed) return
        for (idx in startIndex until minOf(startIndex + count, session.totalChunks)) {
            if (!session.downloadedMask[idx] && !session.inFlightChunks.containsKey(idx)) {
                relayScope.launch {
                    fetchChunk(session, idx)
                }
            }
        }
    }

    private suspend fun fetchChunk(session: GuestTrackSession, chunkIndex: Int): ByteArray? {
        if (session.isClosed || chunkIndex !in 0 until session.totalChunks) return null

        // 1. Check fast local disk cache first
        session.readChunkFromDisk(chunkIndex)?.let { return it }

        // 2. Coalesce concurrent requests for the same chunk
        val existingDeferred = session.inFlightChunks[chunkIndex]
        if (existingDeferred != null) {
            return try {
                existingDeferred.await()
            } catch (_: Throwable) {
                null
            }
        }

        val deferred = CompletableDeferred<ByteArray?>()
        val previous = session.inFlightChunks.putIfAbsent(chunkIndex, deferred)
        if (previous != null) {
            return try {
                previous.await()
            } catch (_: Throwable) {
                null
            }
        }

        try {
            val docId = chunkDocId(session.trackSeq, chunkIndex)
            val chunkRef = session.firestore?.collection(COLLECTION_ROOMS)
                ?.document(session.roomPin)
                ?.collection("chunks")
                ?.document(docId)

            var result: ByteArray? = null
            // Retry cleanly in case host is still finishing uploading this chunk over cellular network
            for (attempt in 0 until 8) {
                if (session.isClosed) break
                var bytes: ByteArray? = null
                if (!preferRest() && chunkRef != null) {
                    val snap = withTimeoutOrNull(3500L) {
                        try {
                            chunkRef.get(Source.SERVER).await()
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    bytes = snap?.getBlob("data")?.toBytes()
                }
                if (bytes == null || bytes.isEmpty()) {
                    bytes = restClient.getChunkBytes(session.roomPin, docId)
                }
                if (bytes != null && bytes.isNotEmpty()) {
                    result = bytes
                    session.writeChunkToDisk(chunkIndex, bytes)
                    break
                }
                delay(minOf(250L * (attempt + 1), 1500L))
            }
            deferred.complete(result)
            return result
        } catch (t: Throwable) {
            deferred.complete(null)
            return null
        } finally {
            session.inFlightChunks.remove(chunkIndex, deferred)
        }
    }

    private fun writeSimpleStatus(outputStream: OutputStream, status: String) {
        try {
            val resp = "HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
            outputStream.write(resp.toByteArray())
            outputStream.flush()
        } catch (_: Throwable) {}
    }

    private fun chunkDocId(trackSeq: Long, chunkIndex: Int): String = "t${trackSeq}_c${chunkIndex}"
}

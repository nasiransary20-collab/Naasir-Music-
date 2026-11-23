package com.example.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.util.Log
import com.example.audio.AudioPlayerManager
import com.example.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs

enum class SyncRole {
    NONE,
    HOST,
    CLIENT
}

data class DiscoveredHost(
    val pin: String,
    val ip: String,
    val port: Int,
    val songTitle: String,
    val artist: String,
    val lastSeenTimestamp: Long
)

data class SyncSessionState(
    val role: SyncRole = SyncRole.NONE,
    val roomPin: String = "",
    val localIp: String = "",
    val port: Int = 8989,
    val isHosting: Boolean = false,
    val isConnectedToHost: Boolean = false,
    val connectedHostIp: String = "",
    val connectedPeerCount: Int = 0,
    val syncedSongTitle: String = "",
    val syncedArtist: String = "",
    val syncedDurationMs: Long = 0L,
    val syncedPositionMs: Long = 0L,
    val isHostPlaying: Boolean = false,
    val latencyMs: Long = 0L,
    val statusMessage: String = "Ready"
)

/**
 * Production-grade P2P Audio Sharing & Real-Time Sync Engine for "Listen Together".
 * Works entirely local/offline over Wi-Fi, Portable Hotspot, or Local LAN:
 * 1. Host runs a zero-lag HTTP/Socket server to stream music and sync playback commands (play, pause, seek, track change).
 * 2. Host broadcasts UDP beacons on port 8990 so nearby phones can auto-discover the party with zero manual setup.
 * 3. Client connects directly via 4-digit PIN, Auto-Scan, or manual IP.
 * 4. Client's player plays audio in lockstep with millisecond synchronization.
 */
class ListenTogetherSyncManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "ListenTogetherSync"
        const val DEFAULT_HTTP_PORT = 8989
        const val UDP_DISCOVERY_PORT = 8990

        @Volatile
        private var INSTANCE: ListenTogetherSyncManager? = null

        fun getInstance(context: Context): ListenTogetherSyncManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ListenTogetherSyncManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val _sessionState = MutableStateFlow(SyncSessionState())
    val sessionState: StateFlow<SyncSessionState> = _sessionState.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    // Host variables
    private var hostServerJob: Job? = null
    private var hostBeaconJob: Job? = null
    private var hostServerSocket: ServerSocket? = null
    private val clientWriterList = CopyOnWriteArrayList<PrintWriter>()

    // Client variables
    private var clientSyncJob: Job? = null
    private var clientDiscoveryJob: Job? = null
    private var clientSocket: Socket? = null

    // Reference to current song being shared
    @Volatile
    private var currentHostedSong: Song? = null

    // Wi-Fi Multicast Lock to allow receiving UDP discovery packets
    private var multicastLock: WifiManager.MulticastLock? = null

    private fun acquireMulticastLock() {
        try {
            if (multicastLock == null) {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifiManager?.createMulticastLock("ListenTogetherMulticast")?.apply {
                    setReferenceCounted(true)
                }
            }
            multicastLock?.let {
                if (!it.isHeld) it.acquire()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "MulticastLock error: ${t.message}")
        }
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Throwable) {}
    }

    init {
        startDiscoveryListener()
    }

    /**
     * Start hosting a Listen Together session.
     * Generates a 4-digit PIN, starts HTTP audio server & sync socket, and emits discovery beacons.
     */
    fun startHosting(song: Song?, forcedPin: String? = null) {
        if (_sessionState.value.isHosting) return

        stopAllSessions()
        val activeSong = song ?: AudioPlayerManager.getInstance(context).state.value.currentSong
        currentHostedSong = activeSong

        val ip = getDeviceLocalIp()
        val pin = forcedPin ?: generatePinFromIp(ip)

        _sessionState.update {
            it.copy(
                role = SyncRole.HOST,
                roomPin = pin,
                localIp = ip,
                port = DEFAULT_HTTP_PORT,
                isHosting = true,
                isConnectedToHost = false,
                connectedPeerCount = 0,
                syncedSongTitle = activeSong?.title ?: "No Song Selected",
                syncedArtist = activeSong?.artist ?: "",
                statusMessage = "Hosting party at $ip:$DEFAULT_HTTP_PORT"
            )
        }

        // Start Host Server (HTTP audio stream + Sync JSON socket)
        hostServerJob = scope.launch {
            runHostServer(DEFAULT_HTTP_PORT)
        }

        // Start UDP Announcer Beacon (every 2 seconds)
        hostBeaconJob = scope.launch {
            runHostBeacon(pin, ip, DEFAULT_HTTP_PORT)
        }

        Log.i(TAG, "Started Hosting Listen Together Party with PIN $pin at $ip:$DEFAULT_HTTP_PORT")
    }

    /**
     * Stop hosting session and close all active listener connections.
     */
    fun stopHosting() {
        if (!_sessionState.value.isHosting) return

        hostBeaconJob?.cancel()
        hostServerJob?.cancel()

        try {
            clientWriterList.forEach {
                try {
                    it.println(JSONObject().apply {
                        put("action", "HOST_DISCONNECTED")
                    }.toString())
                    it.flush()
                } catch (_: Throwable) {}
            }
            clientWriterList.clear()
            hostServerSocket?.close()
        } catch (t: Throwable) {
            Log.w(TAG, "Error closing host server socket: ${t.message}")
        } finally {
            hostServerSocket = null
        }

        _sessionState.update {
            it.copy(
                role = SyncRole.NONE,
                isHosting = false,
                connectedPeerCount = 0,
                statusMessage = "Hosting stopped"
            )
        }
        Log.i(TAG, "Stopped hosting")
    }

    /**
     * Join an existing party using a 4-digit PIN or direct Host IP.
     */
    fun joinParty(pinOrIp: String, onComplete: (Boolean, String) -> Unit) {
        AudioPlayerManager.getInstance(context).stopPlayback()
        scope.launch {
            val target = pinOrIp.trim()
            if (target.isEmpty()) {
                withContext(Dispatchers.Main) { onComplete(false, "Please enter a PIN or IP") }
                return@launch
            }

            // Check if this matches a discovered host PIN
            val discovered = _discoveredHosts.value.find { it.pin.equals(target, ignoreCase = true) }
            val hostIp = when {
                discovered != null -> discovered.ip
                target.contains(".") -> target // Direct IP
                target.length == 4 -> {
                    // Try to resolve 4-digit PIN against local subnet or standard hotspot IP
                    resolveIpFromPin(target)
                }
                else -> "192.168.43.1" // Fallback Android Hotspot default gateway
            }

            connectToHostInternal(hostIp, DEFAULT_HTTP_PORT, target, onComplete)
        }
    }

    /**
     * Leave the currently joined party and restore local playback controls.
     */
    fun leaveParty() {
        if (!_sessionState.value.isConnectedToHost) return

        clientSyncJob?.cancel()
        try {
            clientSocket?.close()
        } catch (_: Throwable) {}
        clientSocket = null

        _sessionState.update {
            it.copy(
                role = SyncRole.NONE,
                isConnectedToHost = false,
                connectedHostIp = "",
                statusMessage = "Disconnected from party"
            )
        }
        Log.i(TAG, "Left party")
    }

    fun stopAllSessions() {
        stopHosting()
        leaveParty()
    }

    /**
     * Update the current playing song from Host side.
     */
    fun notifySongChanged(song: Song?, isPlaying: Boolean = true, positionMs: Long = 0L) {
        currentHostedSong = song
        if (!_sessionState.value.isHosting) return

        _sessionState.update {
            it.copy(
                syncedSongTitle = song?.title ?: "",
                syncedArtist = song?.artist ?: "",
                syncedDurationMs = song?.durationMs ?: 0L,
                syncedPositionMs = positionMs.coerceAtLeast(0L),
                isHostPlaying = isPlaying
            )
        }

        broadcastJson(JSONObject().apply {
            put("action", "TRACK_CHANGED")
            put("title", song?.title ?: "")
            put("artist", song?.artist ?: "")
            put("durationMs", song?.durationMs ?: 0L)
            put("isPlaying", isPlaying)
            put("positionMs", positionMs.coerceAtLeast(0L))
            put("streamUrl", "http://${_sessionState.value.localIp}:${_sessionState.value.port}/audio")
            put("timestamp", System.currentTimeMillis())
        })
    }

    /**
     * Notify peers when playback state changes (Play / Pause / Seek).
     */
    fun notifyPlaybackStateChanged(isPlaying: Boolean, positionMs: Long) {
        if (!_sessionState.value.isHosting) return

        _sessionState.update { it.copy(isHostPlaying = isPlaying) }

        broadcastJson(JSONObject().apply {
            put("action", if (isPlaying) "PLAY" else "PAUSE")
            put("positionMs", positionMs)
            put("timestamp", System.currentTimeMillis())
        })
    }

    fun notifySeek(positionMs: Long) {
        if (!_sessionState.value.isHosting) return

        broadcastJson(JSONObject().apply {
            put("action", "SEEK")
            put("positionMs", positionMs)
            put("timestamp", System.currentTimeMillis())
        })
    }

    fun notifyHostProgress(isPlaying: Boolean, positionMs: Long) {
        if (!_sessionState.value.isHosting) return

        broadcastJson(JSONObject().apply {
            put("action", "PROGRESS")
            put("isPlaying", isPlaying)
            put("positionMs", positionMs)
            put("timestamp", System.currentTimeMillis())
        })
    }

    /**
     * Client actions are disabled to enforce host-only playback control architecture.
     */
    fun sendClientAction(action: String, pos: Long = 0L) {
        // Enforce host-only control: clients cannot alter host playback
        Log.d(TAG, "sendClientAction suppressed for action $action: host-only control enforced")
    }

    // ---------------------------------------------------------------------------------------------
    // HOST IMPLEMENTATION
    // ---------------------------------------------------------------------------------------------

    private suspend fun runHostServer(port: Int) = withContext(Dispatchers.IO) {
        try {
            hostServerSocket = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(port))
            }
            Log.i(TAG, "Host Server listening on port $port")

            while (isActive && hostServerSocket != null && !hostServerSocket!!.isClosed) {
                val socket = try {
                    hostServerSocket!!.accept()
                } catch (t: Throwable) {
                    break
                }

                // Handle incoming connection
                scope.launch(Dispatchers.IO) {
                    handleIncomingClient(socket)
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Host Server error: ${t.message}", t)
        }
    }

    private fun handleIncomingClient(socket: Socket) {
        var isHttpRequest = false
        try {
            socket.tcpNoDelay = true
            val inputStream = socket.getInputStream()
            val outputStream = socket.getOutputStream()
            val reader = BufferedReader(InputStreamReader(inputStream))

            // Read the first line of the request
            val firstLine = reader.readLine() ?: return
            Log.d(TAG, "Host received request: $firstLine from ${socket.remoteSocketAddress}")

            if (firstLine.startsWith("GET /ping") || firstLine.startsWith("HEAD /ping")) {
                isHttpRequest = true
                val okResp = "HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK"
                outputStream.write(okResp.toByteArray())
                outputStream.flush()
                return
            }

            // If it's an HTTP GET request for audio streaming (/audio or /stream)
            if (firstLine.startsWith("GET /audio") || firstLine.startsWith("GET /stream") ||
                firstLine.startsWith("HEAD /audio") || firstLine.startsWith("HEAD /stream")) {
                isHttpRequest = true
                socket.soTimeout = 15000
                handleAudioStreamHttp(firstLine, reader, outputStream)
                return
            }

            // Otherwise, it's a real-time TCP sync socket!
            val writer = PrintWriter(outputStream, true)
            clientWriterList.add(writer)
            updatePeerCount()

            // Send initial state to the newly connected peer
            val playerMgr = AudioPlayerManager.getInstance(context)
            val curSong = currentHostedSong ?: playerMgr.state.value.currentSong
            val isPlaying = playerMgr.state.value.isPlaying
            val pos = playerMgr.state.value.currentPositionMs

            writer.println(JSONObject().apply {
                put("action", "INIT_STATE")
                put("title", curSong?.title ?: "")
                put("artist", curSong?.artist ?: "")
                put("durationMs", curSong?.durationMs ?: 0L)
                put("isPlaying", isPlaying)
                put("positionMs", pos)
                put("timestamp", System.currentTimeMillis())
                put("streamUrl", "http://${_sessionState.value.localIp}:${_sessionState.value.port}/audio")
            }.toString())
            writer.flush()

            // Keep reading ping/pong or client requests
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val currentLine = line ?: continue
                if (currentLine.startsWith("PING")) {
                    val clientTs = currentLine.substringAfter(":", "")
                    val reply = if (clientTs.isNotEmpty()) {
                        JSONObject().apply {
                            put("action", "PONG")
                            put("clientTs", clientTs.toLongOrNull() ?: 0L)
                            put("hostTs", System.currentTimeMillis())
                        }.toString()
                    } else {
                        "PONG"
                    }
                    writer.println(reply)
                    writer.flush()
                } else if (currentLine.startsWith("COMMAND:")) {
                    // Host-only control: clients cannot alter host playback
                    Log.d(TAG, "Host ignored client command '$currentLine': host-only control enforced")
                }
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Client disconnected: ${t.message}")
        } finally {
            try { socket.close() } catch (_: Throwable) {}
            if (!isHttpRequest) {
                clientWriterList.removeAll { it.checkError() }
                updatePeerCount()
            }
        }
    }

    private fun detectAudioMimeType(song: Song): String {
        val candidate = (song.path.ifEmpty { song.title } + " " + song.uri.toString()).lowercase()
        return when {
            candidate.contains(".m4a") || candidate.contains(".mp4") || candidate.contains(".aac") -> "audio/mp4"
            candidate.contains(".flac") -> "audio/flac"
            candidate.contains(".wav") -> "audio/wav"
            candidate.contains(".ogg") || candidate.contains(".opus") -> "audio/ogg"
            else -> "audio/mpeg"
        }
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val b = input.read()
                if (b == -1) break
                remaining--
            }
        }
    }

    private fun handleAudioStreamHttp(firstLine: String, reader: BufferedReader, outputStream: OutputStream) {
        var rangeHeader: String? = null
        var line: String? = reader.readLine()
        while (!line.isNullOrEmpty()) {
            if (line.startsWith("Range:", ignoreCase = true)) {
                rangeHeader = line.substringAfter(":").trim()
            }
            line = reader.readLine()
        }

        val isHead = firstLine.startsWith("HEAD ")
        val playerMgr = AudioPlayerManager.getInstance(context)
        val requestedTitle = if (firstLine.contains("song=")) {
            try {
                val queryPart = firstLine.substringAfter("song=").substringBefore(" ").substringBefore("&")
                java.net.URLDecoder.decode(queryPart, "UTF-8")
            } catch (_: Throwable) { "" }
        } else {
            ""
        }

        val activeHosted = currentHostedSong ?: playerMgr.state.value.currentSong
        val song = if (requestedTitle.isNotEmpty()) {
            if (activeHosted != null && titlesMatch(activeHosted.title, requestedTitle)) {
                activeHosted
            } else {
                playerMgr.findSongByTitle(requestedTitle) ?: activeHosted ?: playerMgr.getPlaylist().firstOrNull()
            }
        } else {
            activeHosted ?: playerMgr.getPlaylist().firstOrNull()
        }

        if (song == null) {
            val notFound = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
            try {
                outputStream.write(notFound.toByteArray())
                outputStream.flush()
            } catch (_: Throwable) {}
            return
        }
        var fileStream: InputStream? = null
        var totalLength = 0L

        try {
            if (song.path.isNotEmpty() && File(song.path).exists()) {
                val f = File(song.path)
                totalLength = f.length()
                fileStream = FileInputStream(f)
            } else if (song.uri != Uri.EMPTY) {
                context.contentResolver.openFileDescriptor(song.uri, "r")?.use { pfd ->
                    totalLength = pfd.statSize
                }
                fileStream = context.contentResolver.openInputStream(song.uri)
            }

            if (fileStream == null || totalLength <= 0L) {
                val notFound = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                outputStream.write(notFound.toByteArray())
                outputStream.flush()
                return
            }

            var startByte = 0L
            var endByte = totalLength - 1L
            var isPartial = false

            if (rangeHeader != null && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                val ranges = rangeHeader.substringAfter("=").trim().split("-")
                val left = ranges.getOrNull(0)?.trim().orEmpty()
                val right = ranges.getOrNull(1)?.trim().orEmpty()
                if (left.isEmpty() && right.isNotEmpty()) {
                    val suffix = right.toLongOrNull() ?: 0L
                    startByte = (totalLength - suffix).coerceAtLeast(0L)
                    endByte = totalLength - 1L
                } else {
                    startByte = left.toLongOrNull() ?: 0L
                    endByte = right.toLongOrNull() ?: (totalLength - 1L)
                }
                startByte = startByte.coerceIn(0L, (totalLength - 1L).coerceAtLeast(0L))
                endByte = endByte.coerceIn(startByte, (totalLength - 1L).coerceAtLeast(startByte))
                isPartial = true
            }

            val contentLength = (endByte - startByte + 1L).coerceAtLeast(0L)
            val mimeType = detectAudioMimeType(song)

            if (isPartial) {
                if (startByte > 0L) {
                    skipFully(fileStream, startByte)
                }
                val responseHeaders = "HTTP/1.1 206 Partial Content\r\n" +
                        "Content-Type: $mimeType\r\n" +
                        "Accept-Ranges: bytes\r\n" +
                        "Content-Range: bytes $startByte-$endByte/$totalLength\r\n" +
                        "Content-Length: $contentLength\r\n" +
                        "Connection: close\r\n\r\n"
                outputStream.write(responseHeaders.toByteArray())
            } else {
                val responseHeaders = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: $mimeType\r\n" +
                        "Accept-Ranges: bytes\r\n" +
                        "Content-Length: $totalLength\r\n" +
                        "Connection: close\r\n\r\n"
                outputStream.write(responseHeaders.toByteArray())
            }
            outputStream.flush()
            if (isHead) return

            val buffer = ByteArray(16384)
            var bytesRemaining = contentLength
            var bytesRead = 0
            while (bytesRemaining > 0 && fileStream.read(buffer, 0, minOf(buffer.size.toLong(), bytesRemaining).toInt()).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                bytesRemaining -= bytesRead
            }
            outputStream.flush()
        } catch (t: Throwable) {
            Log.d(TAG, "Audio streaming interrupted: ${t.message}")
        } finally {
            try { fileStream?.close() } catch (_: Throwable) {}
        }
    }

    private fun broadcastJson(json: JSONObject) {
        val payload = json.toString()
        val deadWriters = mutableListOf<PrintWriter>()
        for (writer in clientWriterList) {
            try {
                writer.println(payload)
                writer.flush()
                if (writer.checkError()) {
                    deadWriters.add(writer)
                }
            } catch (_: Throwable) {
                deadWriters.add(writer)
            }
        }
        if (deadWriters.isNotEmpty()) {
            clientWriterList.removeAll(deadWriters)
            updatePeerCount()
        }
    }

    private fun updatePeerCount() {
        val count = clientWriterList.size
        _sessionState.update { it.copy(connectedPeerCount = count) }
    }

    private suspend fun runHostBeacon(pin: String, ip: String, port: Int) = withContext(Dispatchers.IO) {
        acquireMulticastLock()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply { broadcast = true }
            while (isActive) {
                val song = currentHostedSong
                val message = "LISTEN_PARTY|PIN:$pin|IP:$ip|PORT:$port|TITLE:${song?.title ?: ""}|ARTIST:${song?.artist ?: ""}"
                val data = message.toByteArray()
                
                val targets = getBroadcastAddresses()
                for (bcast in targets) {
                    try {
                        val packet = DatagramPacket(data, data.size, bcast, UDP_DISCOVERY_PORT)
                        socket.send(packet)
                    } catch (_: Throwable) {}
                }
                delay(1800L)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "UDP Beacon ended: ${t.message}")
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    // ---------------------------------------------------------------------------------------------
    // CLIENT IMPLEMENTATION
    // ---------------------------------------------------------------------------------------------

    fun ensureDiscoveryListening() {
        if (clientDiscoveryJob?.isActive != true) {
            startDiscoveryListener()
        }
    }

    private fun startDiscoveryListener() {
        acquireMulticastLock()
        clientDiscoveryJob = scope.launch(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(UDP_DISCOVERY_PORT))
                }
                val buffer = ByteArray(2048)

                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        val text = String(packet.data, 0, packet.length)
                        if (text.startsWith("LISTEN_PARTY|")) {
                            parseDiscoveredBeacon(text, packet.address.hostAddress ?: "")
                        }
                    } catch (t: Throwable) {
                        if (!isActive) break
                    }
                }
            } catch (t: Throwable) {
                Log.d(TAG, "Discovery listener info: ${t.message}")
            } finally {
                try { socket?.close() } catch (_: Throwable) {}
            }
        }
    }

    private fun parseDiscoveredBeacon(beaconText: String, senderIp: String) {
        try {
            val parts = beaconText.split("|")
            var pin = ""
            var ip = senderIp
            var port = DEFAULT_HTTP_PORT
            var title = ""
            var artist = ""

            for (part in parts) {
                when {
                    part.startsWith("PIN:") -> pin = part.removePrefix("PIN:")
                    part.startsWith("IP:") -> {
                        val host = part.removePrefix("IP:")
                        if (host.isNotEmpty() && host != "0.0.0.0") ip = host
                    }
                    part.startsWith("PORT:") -> port = part.removePrefix("PORT:").toIntOrNull() ?: DEFAULT_HTTP_PORT
                    part.startsWith("TITLE:") -> title = part.removePrefix("TITLE:")
                    part.startsWith("ARTIST:") -> artist = part.removePrefix("ARTIST:")
                }
            }

            if (pin.isNotEmpty()) {
                val host = DiscoveredHost(
                    pin = pin,
                    ip = ip,
                    port = port,
                    songTitle = title,
                    artist = artist,
                    lastSeenTimestamp = System.currentTimeMillis()
                )

                _discoveredHosts.update { current ->
                    val filtered = current.filter {
                        it.pin != pin && System.currentTimeMillis() - it.lastSeenTimestamp < 10000L
                    }
                    filtered + host
                }
            }
        } catch (_: Throwable) {}
    }

    private suspend fun connectToHostInternal(
        hostIp: String,
        port: Int,
        pinOrCode: String,
        onComplete: (Boolean, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        stopAllSessions()

        // Build list of candidate IPs to try connecting to
        val candidates = linkedSetOf<String>()
        if (hostIp.isNotEmpty()) candidates.add(hostIp)
        getGatewayIp()?.let { if (it.isNotEmpty()) candidates.add(it) }
        candidates.add("192.168.43.1") // Standard Android Mobile Hotspot IP
        candidates.add("192.168.137.1") // Windows / secondary hotspot IP

        var connectedSocket: Socket? = null
        var connectedIp = hostIp

        // Probe candidates in parallel so connection succeeds in ~200ms instead of sequential 7.5s delays
        val results = coroutineScope {
            candidates.map { candidate ->
                async(Dispatchers.IO) {
                    try {
                        Log.i(TAG, "Probing local host candidate at $candidate:$port...")
                        val socket = Socket()
                        socket.tcpNoDelay = true
                        socket.connect(InetSocketAddress(candidate, port), 2200)
                        candidate to socket
                    } catch (t: Throwable) {
                        Log.d(TAG, "Candidate $candidate:$port failed: ${t.message}")
                        null
                    }
                }
            }.awaitAll()
        }

        for (pair in results) {
            if (pair == null) continue
            if (connectedSocket == null) {
                connectedIp = pair.first
                connectedSocket = pair.second
                Log.i(TAG, "Connected successfully to $connectedIp:$port")
            } else {
                try { pair.second.close() } catch (_: Throwable) {}
            }
        }

        if (connectedSocket != null) {
            clientSocket = connectedSocket

            _sessionState.update {
                it.copy(
                    role = SyncRole.CLIENT,
                    isConnectedToHost = true,
                    connectedHostIp = connectedIp,
                    roomPin = pinOrCode,
                    statusMessage = "Connected to Host ($connectedIp)"
                )
            }

            withContext(Dispatchers.Main) {
                onComplete(true, "Connected to Party!")
            }

            clientSyncJob = scope.launch(Dispatchers.IO) {
                runClientSyncLoop(connectedSocket, connectedIp, port)
            }
        } else {
            Log.e(TAG, "All host connection attempts failed for candidates: $candidates")
            withContext(Dispatchers.Main) {
                onComplete(
                    false,
                    "Connection failed. Please ensure both phones are on the same Wi-Fi, or turn on Mobile Hotspot on the host phone."
                )
            }
        }
    }

    private suspend fun runClientSyncLoop(socket: Socket, hostIp: String, port: Int): Unit {
        withContext(Dispatchers.IO) {
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        val writer = PrintWriter(socket.getOutputStream(), true)
        val playerMgr = AudioPlayerManager.getInstance(context)
        var wasHostClosedCleanly = false
        var measuredHalfRttMs = 20L

        val pingJob = scope.launch(Dispatchers.IO) {
            while (isActive && !socket.isClosed) {
                try {
                    writer.println("PING:${System.currentTimeMillis()}")
                    writer.flush()
                } catch (_: Throwable) {
                    break
                }
                delay(3000L)
            }
        }

        try {
            var line: String? = null
            while (isActive && reader.readLine().also { line = it } != null) {
                val data = line ?: continue
                if (data == "PONG") continue
                try {
                    val json = JSONObject(data)
                    val action = json.optString("action")

                    if (action == "PONG") {
                        val clientTs = json.optLong("clientTs", 0L)
                        if (clientTs > 0L) {
                            val rtt = (System.currentTimeMillis() - clientTs).coerceIn(2L, 1000L)
                            measuredHalfRttMs = rtt / 2L
                            _sessionState.update { it.copy(latencyMs = measuredHalfRttMs) }
                        }
                        continue
                    }

                    when (action) {
                        "INIT_STATE", "TRACK_CHANGED" -> {
                            val title = json.optString("title")
                            val artist = json.optString("artist")
                            val isPlaying = json.optBoolean("isPlaying", false)
                            val durationMs = json.optLong("durationMs", 0L)
                            val positionMs = json.optLong("positionMs", 0L)
                            val effectivePos = if (isPlaying) {
                                (positionMs + measuredHalfRttMs).coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                            } else {
                                positionMs.coerceAtLeast(0L)
                            }
                            val streamUrl = json.optString("streamUrl", "http://$hostIp:$port/audio")

                            _sessionState.update {
                                it.copy(
                                    syncedSongTitle = title,
                                    syncedArtist = artist,
                                    syncedDurationMs = durationMs,
                                    syncedPositionMs = effectivePos,
                                    isHostPlaying = isPlaying,
                                    statusMessage = "Connected ($hostIp) • ${measuredHalfRttMs}ms"
                                )
                            }

                            if (title.isNotBlank()) {
                                val matchedLocal = playerMgr.findSongByTitleStrict(title, durationMs)
                                val encodedTitle = try { java.net.URLEncoder.encode(title, "UTF-8") } catch (_: Throwable) { "stream" }
                                val effectiveStreamUrl = if (streamUrl.contains("?")) streamUrl else "$streamUrl?song=$encodedTitle"
                                val targetSong = matchedLocal ?: Song(
                                    id = 999999L,
                                    title = title,
                                    artist = artist.ifEmpty { "Listen Together" },
                                    album = "Live Sync",
                                    durationMs = durationMs,
                                    uri = Uri.parse(effectiveStreamUrl),
                                    path = "",
                                    isDemoTrack = false
                                )

                                if (!playerMgr.isPlayingOrPreparingTrack(targetSong.title, targetSong.uri)) {
                                    withContext(Dispatchers.Main) {
                                        playerMgr.playSong(
                                            targetSong,
                                            autoPlay = isPlaying,
                                            initialPositionMs = effectivePos,
                                            isSyncCommand = true
                                        )
                                    }
                                }
                            }
                        }

                        "PROGRESS" -> {
                            val pos = json.optLong("positionMs", 0L)
                            val isPlaying = json.optBoolean("isPlaying", true)
                            val effectivePos = if (isPlaying) pos + measuredHalfRttMs else pos.coerceAtLeast(0L)

                            _sessionState.update {
                                it.copy(
                                    isHostPlaying = isPlaying,
                                    syncedPositionMs = effectivePos
                                )
                            }
                            if (!playerMgr.isPreparingAnyTrack()) {
                                withContext(Dispatchers.Main) {
                                    if (isPlaying && !playerMgr.state.value.isPlaying) {
                                        playerMgr.syncPlay()
                                    } else if (!isPlaying && playerMgr.state.value.isPlaying) {
                                        playerMgr.syncPause()
                                    }
                                    if (isPlaying) {
                                        playerMgr.adjustSyncTempo(effectivePos)
                                    } else if (pos > 0L) {
                                        val curPos = playerMgr.state.value.currentPositionMs
                                        if (abs(curPos - pos) > 500L) {
                                            playerMgr.syncSeekTo(pos)
                                        }
                                    }
                                }
                            }
                        }

                        "PLAY" -> {
                            val pos = json.optLong("positionMs", 0L) + measuredHalfRttMs
                            _sessionState.update { it.copy(isHostPlaying = true, syncedPositionMs = pos) }
                            withContext(Dispatchers.Main) {
                                playerMgr.syncSeekTo(pos)
                                playerMgr.syncPlay()
                            }
                        }

                        "PAUSE" -> {
                            val pos = json.optLong("positionMs", 0L)
                            _sessionState.update { it.copy(isHostPlaying = false, syncedPositionMs = pos) }
                            withContext(Dispatchers.Main) {
                                playerMgr.syncPause()
                                if (pos > 0L) {
                                    playerMgr.syncSeekTo(pos)
                                }
                            }
                        }

                        "SEEK" -> {
                            val pos = json.optLong("positionMs", 0L)
                            _sessionState.update { it.copy(syncedPositionMs = pos) }
                            withContext(Dispatchers.Main) {
                                playerMgr.syncSeekTo(pos)
                            }
                        }

                        "HOST_DISCONNECTED" -> {
                            wasHostClosedCleanly = true
                            withContext(Dispatchers.Main) {
                                leaveParty()
                            }
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Error handling sync message: ${t.message}")
                }
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Client loop ended: ${t.message}")
        } finally {
            pingJob.cancel()
            try { socket.close() } catch (_: Throwable) {}
            if (!wasHostClosedCleanly && _sessionState.value.isConnectedToHost) {
                // Attempt quick auto-reconnect on transient Wi-Fi drop
                var reconnected = false
                for (attempt in 1..3) {
                    delay(1200L * attempt)
                    if (!_sessionState.value.isConnectedToHost) break
                    try {
                        val retrySock = Socket()
                        retrySock.tcpNoDelay = true
                        retrySock.connect(InetSocketAddress(hostIp, port), 2000)
                        clientSocket = retrySock
                        reconnected = true
                        _sessionState.update { it.copy(statusMessage = "Reconnected to Host ($hostIp)") }
                        runClientSyncLoop(retrySock, hostIp, port)
                        break
                    } catch (_: Throwable) {}
                }
                if (!reconnected) {
                    _sessionState.update {
                        it.copy(
                            isConnectedToHost = false,
                            statusMessage = "Connection lost"
                        )
                    }
                }
            }
        }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // HELPERS & NETWORK UTILS
    // ---------------------------------------------------------------------------------------------

    fun getDeviceLocalIp(): String {
        try {
            // First check Wi-Fi manager ip
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val wifiIp = wifiManager?.connectionInfo?.ipAddress ?: 0
            if (wifiIp != 0) {
                return String.format(
                    "%d.%d.%d.%d",
                    wifiIp and 0xff,
                    wifiIp shr 8 and 0xff,
                    wifiIp shr 16 and 0xff,
                    wifiIp shr 24 and 0xff
                )
            }

            // Check interfaces: prioritize hotspot (ap0, wlan1, softap, p2p) and wlan0
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val name = intf.name.lowercase()
                if (name.contains("wlan") || name.contains("ap") || name.contains("swlan") || name.contains("p2p")) {
                    val addrs = Collections.list(intf.inetAddresses)
                    for (addr in addrs) {
                        if (!addr.isLoopbackAddress && addr.hostAddress != null && !addr.hostAddress.contains(':')) {
                            return addr.hostAddress
                        }
                    }
                }
            }

            // Fallback: any IPv4
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val addrs = Collections.list(intf.inetAddresses)
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr.hostAddress != null && !addr.hostAddress.contains(':')) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (_: Throwable) {}
        return "192.168.43.1" // Standard Android mobile hotspot default gateway
    }

    private fun getGatewayIp(): String? {
        try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = cm?.activeNetwork
            val linkProps = if (activeNet != null) cm.getLinkProperties(activeNet) else null
            linkProps?.dhcpServerAddress?.hostAddress?.takeIf { it.isNotBlank() && it != "0.0.0.0" }?.let {
                return it
            }
            linkProps?.routes?.forEach { route ->
                val gw = route.gateway
                if (gw is Inet4Address && !gw.isAnyLocalAddress && !gw.isLoopbackAddress) {
                    val host = gw.hostAddress
                    if (!host.isNullOrBlank() && host != "0.0.0.0") return host
                }
            }
        } catch (_: Throwable) {}
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val dhcp = wifiManager?.dhcpInfo
            val gateway = dhcp?.gateway ?: 0
            if (gateway != 0) {
                return String.format(
                    "%d.%d.%d.%d",
                    gateway and 0xff,
                    gateway shr 8 and 0xff,
                    gateway shr 16 and 0xff,
                    gateway shr 24 and 0xff
                )
            }
        } catch (_: Throwable) {}
        return null
    }

    private fun getBroadcastAddresses(): List<InetAddress> {
        val list = mutableListOf<InetAddress>()
        try {
            list.add(InetAddress.getByName("255.255.255.255"))
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                for (ifaceAddr in intf.interfaceAddresses) {
                    val bcast = ifaceAddr.broadcast
                    if (bcast != null && !list.contains(bcast)) {
                        list.add(bcast)
                    }
                }
            }
        } catch (_: Throwable) {}
        return list
    }

    private fun generatePinFromIp(ip: String): String {
        val parts = ip.split(".")
        return if (parts.size == 4) {
            val octet3 = parts[2].toIntOrNull() ?: 43
            val octet4 = parts[3].toIntOrNull() ?: 1
            String.format("%02d%02d", octet3 % 100, octet4 % 100)
        } else {
            (1000..9999).random().toString()
        }
    }

    private fun resolveIpFromPin(pin: String): String {
        // If pin format is e.g. "4301", maps to 192.168.43.1
        if (pin == "4301") return "192.168.43.1"
        
        // If connected to friend's hotspot, gateway is the exact host
        val gateway = getGatewayIp()
        if (gateway != null && gateway != "0.0.0.0") return gateway

        val localIp = getDeviceLocalIp()
        val parts = localIp.split(".")
        if (parts.size == 4 && pin.length == 4) {
            val octet3 = pin.substring(0, 2).toIntOrNull()
            val octet4 = pin.substring(2, 4).toIntOrNull()
            if (octet3 != null && octet4 != null) {
                return "${parts[0]}.${parts[1]}.$octet3.$octet4"
            }
        }
        return "192.168.43.1"
    }

    private fun titlesMatch(title1: String, title2: String): Boolean {
        val t1 = title1.trim().lowercase().removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac").removeSuffix(".wav").trim()
        val t2 = title2.trim().lowercase().removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac").removeSuffix(".wav").trim()
        if (t1.isEmpty() || t2.isEmpty()) return false
        if (t1 == t2) return true
        if (t1.length >= 3 && t2.length >= 3) {
            if (t1.contains(t2) || t2.contains(t1)) return true
        }
        return false
    }
}

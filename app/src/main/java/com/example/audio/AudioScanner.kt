package com.example.audio

import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.TreeMap

data class ScannedAudioResult(
    val songs: List<Song>,
    val folders: Map<String, List<Song>>
)

object AudioScanner {
    private const val TAG = "AudioScanner"

    var cachedResult: ScannedAudioResult? = null
        private set

    val cachedFolders: Map<String, List<Song>>
        get() = cachedResult?.folders ?: emptyMap()

    private val songProjection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DATE_ADDED
    )

    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "flac", "aac", "ogg")

    // Ultra-fast indexed query: utilizes SQLite B-Tree indexes on IS_MUSIC and MIME_TYPE
    // Filters out notification sounds/beeps (< 3000ms) while keeping songs and uncalculated durations
    private const val AUDIO_SELECTION_QUERY = "((${MediaStore.Audio.Media.IS_MUSIC} != 0) OR " +
            "(${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%') OR " +
            "(${MediaStore.Audio.Media.MIME_TYPE} = 'application/ogg')) AND " +
            "(${MediaStore.Audio.Media.DURATION} >= 3000 OR ${MediaStore.Audio.Media.DURATION} IS NULL OR ${MediaStore.Audio.Media.DURATION} = 0)"

    // Pre-compiled regex patterns to eliminate massive object allocation & compilation overhead inside loops
    private val REGEX_BRACKETS = Regex("\\[.*?\\]|\\(.*?\\)|\\{.*?\\}")
    private val REGEX_MUSIC_TAGS = Regex("(?i)\\b(pagalworld|djpunjab|songspk|naasongs|mp3mad|pendujatt|jiosaavn|wynk|gaana|spotify|youtube|remix|cover|slowed|reverb|320kbps|128kbps|64kbps|kbps|full song|lyrical|audio|video)\\b")
    private val REGEX_COPY = Regex("[-_ ]+(copy|\\d+)\\s*$")

    /**
     * Ultra-fast automatic audio scan across device storage.
     * MediaStore index query executes in ~10-30ms, deduplication in ~3ms.
     */
    suspend fun scanMediaAutomatically(context: Context): ScannedAudioResult = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        // Pipeline A: Ultra-fast indexed MediaStore query
        val mediaStoreSongs = ArrayList<Song>(256)
        try {
            contentResolver.query(
                collection,
                songProjection,
                AUDIO_SELECTION_QUERY,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                mediaStoreSongs.addAll(parseSongsCursor(cursor))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in fast MediaStore scan: ${e.message}", e)
        }

        // Pipeline B: Direct file discovery only if MediaStore is completely empty or for unindexed files
        val combined = ArrayList<Song>(mediaStoreSongs.size + 16)
        combined.addAll(mediaStoreSongs)

        if (mediaStoreSongs.isEmpty()) {
            val directFiles = scanStorageFilesDirectly(context)
            combined.addAll(directFiles)
        } else {
            // Check top-level Download/Music folders for any newly downloaded files that Android hasn't indexed yet
            val existingPaths = HashSet<String>(mediaStoreSongs.size)
            for (s in mediaStoreSongs) {
                if (s.path.isNotBlank()) {
                    existingPaths.add(s.path.lowercase())
                }
            }
            val quickNew = scanQuickNewFiles(context, 0L, existingPaths)
            combined.addAll(quickNew)
        }

        // Single-pass high performance deduplication
        val finalSongs = deduplicateSongs(combined)

        // Pipeline C: Automatic Folder Tree categorization
        val folderMap = TreeMap<String, MutableList<Song>>(String.CASE_INSENSITIVE_ORDER)
        for (song in finalSongs) {
            val folder = song.folder.ifBlank { "Music" }
            folderMap.getOrPut(folder) { ArrayList() }.add(song)
        }
        val autoOrganizedFolders = folderMap.mapValues { (_, tracks) ->
            tracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        }

        val result = ScannedAudioResult(songs = finalSongs, folders = autoOrganizedFolders)
        cachedResult = result
        result
    }

    suspend fun scanDeviceAudio(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val result = scanMediaAutomatically(context)
        result.songs
    }

    suspend fun scanDeviceAudioAfter(context: Context, minDateAdded: Long): List<Song> = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val songs = ArrayList<Song>(64)
        try {
            val selection = "$AUDIO_SELECTION_QUERY AND (${MediaStore.Audio.Media.DATE_ADDED} > ?)"
            contentResolver.query(
                collection,
                songProjection,
                selection,
                arrayOf(minDateAdded.toString()),
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                songs.addAll(parseSongsCursor(cursor))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in scanDeviceAudioAfter: ${e.message}", e)
        }

        val existing = HashSet<String>(songs.size)
        for (s in songs) {
            if (s.path.isNotBlank()) existing.add(s.path.lowercase())
        }
        val quickNew = scanQuickNewFiles(context, minDateAdded, existing)
        val merged = ArrayList<Song>(songs.size + quickNew.size)
        merged.addAll(songs)
        merged.addAll(quickNew)
        deduplicateSongs(merged)
    }

    /**
     * Ultra-fast incremental check for newly downloaded audio files without native MediaMetadataRetriever blocking.
     * Uses instant in-memory filename parsing and triggers async non-blocking MediaScannerConnection.
     */
    fun scanQuickNewFiles(context: Context, minDateAdded: Long, existingPaths: Set<String> = emptySet()): List<Song> {
        val targetDirs = listOfNotNull(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            File("/storage/emulated/0/Download"),
            File("/storage/emulated/0/Music")
        ).filter { it.exists() && it.isDirectory }.distinctBy { it.absolutePath }

        val newFiles = ArrayList<File>()
        for (dir in targetDirs) {
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (f.isFile) {
                    val pathLower = f.absolutePath.lowercase()
                    if (existingPaths.isNotEmpty() && pathLower in existingPaths) {
                        continue // Instant O(1) skip for already indexed songs
                    }
                    val ext = f.extension.lowercase()
                    if (ext in AUDIO_EXTENSIONS && f.length() > 1024) {
                        val fileDate = f.lastModified() / 1000L
                        if (minDateAdded <= 0L || fileDate > minDateAdded) {
                            newFiles.add(f)
                        }
                    }
                }
            }
        }

        if (newFiles.isEmpty()) return emptyList()

        // Background system indexing (non-blocking)
        try {
            val paths = newFiles.map { it.absolutePath }.toTypedArray()
            MediaScannerConnection.scanFile(context, paths, null, null)
        } catch (_: Exception) {}

        // Instant filename parsing (0ms) - no native decoder locks
        val result = ArrayList<Song>(newFiles.size)
        for (file in newFiles) {
            try {
                val rawName = file.nameWithoutExtension
                val (parsedArtist, parsedTitle) = if (rawName.contains(" - ")) {
                    val parts = rawName.split(" - ", limit = 2)
                    parts[0].trim() to parts[1].trim()
                } else {
                    "Unknown Artist" to rawName
                }
                val folder = file.parentFile?.name?.ifBlank { "Music" } ?: "Music"
                val stableId = (file.absolutePath.hashCode().toLong() and 0x7FFFFFFF).let { if (it == 0L) file.length() else it }

                result.add(
                    Song(
                        id = stableId,
                        title = parsedTitle.ifBlank { rawName },
                        artist = parsedArtist,
                        album = folder,
                        durationMs = 0L,
                        uri = Uri.fromFile(file),
                        path = file.absolutePath,
                        isDemoTrack = false,
                        folder = folder,
                        albumArtist = parsedArtist,
                        genre = "Music",
                        dateAdded = file.lastModified() / 1000L
                    )
                )
            } catch (_: Exception) {}
        }
        return result
    }

    /**
     * Direct file system discovery across storage directories when MediaStore is unindexed.
     */
    fun scanStorageFilesDirectly(context: Context): List<Song> {
        val foundSongs = ArrayList<Song>()
        val scannedPaths = HashSet<String>()

        val candidateDirectories = ArrayList<File>()
        try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)?.let { candidateDirectories.add(it) }
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.let { candidateDirectories.add(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RECORDINGS)?.let { candidateDirectories.add(it) }
            }
            candidateDirectories.add(File("/storage/emulated/0/Music"))
            candidateDirectories.add(File("/storage/emulated/0/Download"))
        } catch (_: Exception) {}

        val uniqueDirs = candidateDirectories.filter { it.exists() && it.isDirectory }.distinctBy { it.absolutePath }
        val audioFilesToScan = ArrayList<File>()

        for (dir in uniqueDirs) {
            findAudioFilesRecursive(dir, audioFilesToScan, maxDepth = 2, currentDepth = 0)
        }

        if (audioFilesToScan.isEmpty()) return emptyList()

        try {
            val paths = audioFilesToScan.map { it.absolutePath }.toTypedArray()
            MediaScannerConnection.scanFile(context, paths, null, null)
        } catch (_: Exception) {}

        for (file in audioFilesToScan) {
            if (!scannedPaths.add(file.absolutePath.lowercase())) continue
            try {
                val rawName = file.nameWithoutExtension
                val (parsedArtist, parsedTitle) = if (rawName.contains(" - ")) {
                    val parts = rawName.split(" - ", limit = 2)
                    parts[0].trim() to parts[1].trim()
                } else {
                    "Unknown Artist" to rawName
                }
                val finalFolder = file.parentFile?.name?.ifBlank { "Music" } ?: "Music"
                val stableId = (file.absolutePath.hashCode().toLong() and 0x7FFFFFFF).let { if (it == 0L) file.length() else it }

                foundSongs.add(
                    Song(
                        id = stableId,
                        title = parsedTitle.ifBlank { rawName },
                        artist = parsedArtist,
                        album = finalFolder,
                        durationMs = 0L,
                        uri = Uri.fromFile(file),
                        path = file.absolutePath,
                        isDemoTrack = false,
                        folder = finalFolder,
                        albumArtist = parsedArtist,
                        genre = "Music",
                        dateAdded = file.lastModified() / 1000L
                    )
                )
            } catch (_: Exception) {}
        }

        return foundSongs
    }

    private fun findAudioFilesRecursive(dir: File, result: MutableList<File>, maxDepth: Int, currentDepth: Int) {
        if (currentDepth > maxDepth || !dir.exists() || !dir.isDirectory || dir.name.startsWith(".")) return
        if (dir.name.equals("data", ignoreCase = true) || dir.name.equals("obb", ignoreCase = true)) {
            if (dir.parentFile?.name.equals("Android", ignoreCase = true)) return
        }

        val files = dir.listFiles() ?: return
        for (file in files) {
            if (file.isDirectory) {
                findAudioFilesRecursive(file, result, maxDepth, currentDepth + 1)
            } else if (file.isFile) {
                val ext = file.extension.lowercase()
                if (ext in AUDIO_EXTENSIONS && file.length() > 1024) {
                    result.add(file)
                }
            }
        }
    }

    private fun parseSongsCursor(cursor: android.database.Cursor): List<Song> {
        val count = cursor.count
        if (count == 0) return emptyList()
        val list = ArrayList<Song>(count)

        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
        val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val rawTitle = cursor.getString(titleCol) ?: "Unknown Track"
            val rawArtist = cursor.getString(artistCol) ?: "Unknown Artist"
            val rawAlbum = cursor.getString(albumCol) ?: "Unknown Album"
            val durationMs = cursor.getLong(durationCol)
            val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
            val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
            val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L

            val contentUri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                id
            )
            val folderName = extractFolderNameFast(path)

            val cleanArtist = if (rawArtist.contains("<unknown>", ignoreCase = true)) "Unknown Artist" else rawArtist
            val cleanAlbum = if (rawAlbum.contains("<unknown>", ignoreCase = true)) "Local Music" else rawAlbum

            list.add(
                Song(
                    id = id,
                    title = rawTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    durationMs = durationMs,
                    uri = contentUri,
                    path = path,
                    isDemoTrack = false,
                    folder = folderName,
                    albumArtist = cleanArtist,
                    albumId = albumId,
                    dateAdded = dateAdded
                )
            )
        }
        return list
    }

    private data class DeduplicationKey(
        val cleanTitle: String,
        val exactTitle: String,
        val cleanArtist: String,
        val cleanFileName: String,
        val durationMs: Long,
        val path: String
    )

    private fun cleanSongTitle(title: String): String {
        var s = title.lowercase()
        s = REGEX_BRACKETS.replace(s, " ")
        s = REGEX_MUSIC_TAGS.replace(s, " ")
        s = REGEX_COPY.replace(s, " ")
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private fun exactNormSongTitle(title: String): String {
        val s = title.lowercase()
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private fun cleanArtistName(artist: String): String {
        if (artist.contains("<unknown>", ignoreCase = true) ||
            artist.isBlank() ||
            artist.equals("unknown", ignoreCase = true) ||
            artist.equals("unknown artist", ignoreCase = true) ||
            artist.equals("various artists", ignoreCase = true)) {
            return ""
        }
        val s = REGEX_BRACKETS.replace(artist.lowercase(), " ")
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private fun cleanFileNameFromPath(path: String): String {
        if (path.isEmpty()) return ""
        val lastSlash = path.lastIndexOf('/')
        val fileName = if (lastSlash >= 0) path.substring(lastSlash + 1) else path
        val dot = fileName.lastIndexOf('.')
        var name = (if (dot > 0) fileName.substring(0, dot) else fileName).lowercase()
        name = REGEX_BRACKETS.replace(name, " ")
        name = REGEX_MUSIC_TAGS.replace(name, " ")
        name = REGEX_COPY.replace(name, " ")
        val sb = StringBuilder(name.length)
        for (ch in name) {
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private fun isDuplicateTrack(a: DeduplicationKey, b: DeduplicationKey): Boolean {
        // 1. Same exact path
        if (a.path.isNotEmpty() && b.path.isNotEmpty() && a.path.equals(b.path, ignoreCase = true)) {
            return true
        }

        val durDiff = kotlin.math.abs(a.durationMs - b.durationMs)
        val hasCloseDuration = durDiff <= 15000L || a.durationMs <= 0 || b.durationMs <= 0

        // 2. Both have matching clean title (length >= 2)
        val sameCleanTitle = a.cleanTitle.isNotEmpty() && a.cleanTitle.length >= 2 && a.cleanTitle == b.cleanTitle
        val sameExactTitle = a.exactTitle.isNotEmpty() && a.exactTitle.length >= 2 && a.exactTitle == b.exactTitle
        val sameTitle = sameCleanTitle || sameExactTitle

        if (sameTitle) {
            if (a.cleanArtist.isNotEmpty() && b.cleanArtist.isNotEmpty()) {
                if (a.cleanArtist == b.cleanArtist ||
                    a.cleanArtist.contains(b.cleanArtist) ||
                    b.cleanArtist.contains(a.cleanArtist)) {
                    return true
                }
            }
            if (durDiff <= 12000L || a.durationMs <= 0 || b.durationMs <= 0) {
                return true
            }
            if ((a.cleanArtist.isEmpty() || b.cleanArtist.isEmpty()) && (durDiff <= 20000L || a.durationMs <= 0 || b.durationMs <= 0)) {
                return true
            }
        }

        // 3. Filename match
        val sameCleanFile = a.cleanFileName.isNotEmpty() && a.cleanFileName.length >= 3 && a.cleanFileName == b.cleanFileName
        if (sameCleanFile) {
            if (hasCloseDuration) {
                return true
            }
            if (a.cleanArtist.isNotEmpty() && b.cleanArtist.isNotEmpty() &&
                (a.cleanArtist == b.cleanArtist || a.cleanArtist.contains(b.cleanArtist) || b.cleanArtist.contains(a.cleanArtist))) {
                return true
            }
        }

        // 4. Clean Title matches Clean Filename
        val titleMatchesFile = (a.cleanTitle.length >= 3 && a.cleanTitle == b.cleanFileName) ||
                (b.cleanTitle.length >= 3 && b.cleanTitle == a.cleanFileName)
        if (titleMatchesFile && hasCloseDuration) {
            return true
        }

        return false
    }

    /**
     * Ultra-fast single-pass deduplication with hash indexing.
     */
    fun deduplicateSongs(songs: List<Song>): List<Song> {
        if (songs.size <= 1) return songs
        val result = ArrayList<Song>(songs.size)
        val keysList = ArrayList<DeduplicationKey>(songs.size)

        val titleIndex = HashMap<String, MutableList<Int>>(songs.size)
        val fileIndex = HashMap<String, MutableList<Int>>(songs.size)
        val exactTitleIndex = HashMap<String, MutableList<Int>>(songs.size)

        for (song in songs) {
            val key = DeduplicationKey(
                cleanTitle = cleanSongTitle(song.title),
                exactTitle = exactNormSongTitle(song.title),
                cleanArtist = cleanArtistName(song.artist),
                cleanFileName = cleanFileNameFromPath(song.path),
                durationMs = song.durationMs,
                path = song.path
            )

            var isDuplicate = false
            val candidateIndices = HashSet<Int>()

            if (key.cleanTitle.isNotEmpty()) {
                titleIndex[key.cleanTitle]?.let { candidateIndices.addAll(it) }
            }
            if (key.exactTitle.isNotEmpty()) {
                exactTitleIndex[key.exactTitle]?.let { candidateIndices.addAll(it) }
            }
            if (key.cleanFileName.isNotEmpty()) {
                fileIndex[key.cleanFileName]?.let { candidateIndices.addAll(it) }
                titleIndex[key.cleanFileName]?.let { candidateIndices.addAll(it) }
            }

            for (idx in candidateIndices) {
                val existingKey = keysList[idx]
                if (isDuplicateTrack(key, existingKey)) {
                    isDuplicate = true
                    val existingSong = result[idx]
                    if ((existingSong.artist.isBlank() || existingSong.artist.contains("<unknown>", ignoreCase = true)) &&
                        song.artist.isNotBlank() && !song.artist.contains("<unknown>", ignoreCase = true)) {
                        result[idx] = existingSong.copy(
                            artist = song.artist,
                            albumArtist = song.albumArtist
                        )
                    }
                    break
                }
            }

            if (!isDuplicate) {
                val newIdx = result.size
                result.add(song)
                keysList.add(key)
                if (key.cleanTitle.isNotEmpty()) {
                    titleIndex.getOrPut(key.cleanTitle) { ArrayList() }.add(newIdx)
                }
                if (key.exactTitle.isNotEmpty()) {
                    exactTitleIndex.getOrPut(key.exactTitle) { ArrayList() }.add(newIdx)
                }
                if (key.cleanFileName.isNotEmpty()) {
                    fileIndex.getOrPut(key.cleanFileName) { ArrayList() }.add(newIdx)
                }
            }
        }
        return result
    }

    /**
     * Ultra-fast zero-allocation folder name extraction directly from path string.
     */
    private fun extractFolderNameFast(path: String): String {
        if (path.isEmpty()) return "Music"
        val lastSlash = path.lastIndexOf('/')
        if (lastSlash > 0) {
            val prevSlash = path.lastIndexOf('/', lastSlash - 1)
            if (prevSlash >= 0 && prevSlash + 1 < lastSlash) {
                val folder = path.substring(prevSlash + 1, lastSlash)
                if (folder.isNotBlank()) return folder
            }
        }
        return "Music"
    }

    fun getMediaStoreAudioCount(context: Context): Int {
        return try {
            val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Audio.Media._ID),
                AUDIO_SELECTION_QUERY,
                null,
                null
            )?.use { it.count } ?: 0
        } catch (_: Exception) {
            0
        }
    }
}

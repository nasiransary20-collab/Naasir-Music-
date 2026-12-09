package com.example.audio

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScannedAudioResult(
    val songs: List<Song>,
    val folders: Map<String, List<Song>>,
    val scanSucceeded: Boolean = true
)

object AudioScanner {

    private const val TAG = "AudioScanner"

    private val REGEX_BRACKETS = Regex("""\[.*?]|\(.*?\)""")
    private val REGEX_COPY = Regex("""(?i)(?:\s*[-_]?\s*copy(?:\s*\(\d+\))?|\s+\(\d+\))$""")
    private val REGEX_MUSIC_TAGS = Regex("""(?i)\b(official|audio|video|lyric|lyrics|hd|hq|320kbps|128kbps|mp3|wav|flac|m4a|remix|full\s*song)\b""")
    private val REGEX_NON_ALNUM = Regex("[^a-z0-9]")
    private val REGEX_WHITESPACE = Regex("\\s+")

    private val baseSongProjection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.COMPOSER,
        MediaStore.Audio.Media.SIZE
    )

    private val songProjection: Array<String> by lazy {
        val cols = baseSongProjection.toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cols.add(MediaStore.Audio.Media.IS_PENDING)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cols.add(MediaStore.Audio.Media.GENRE)
            cols.add(MediaStore.Audio.Media.ALBUM_ARTIST)
            cols.add(MediaStore.Audio.Media.IS_TRASHED)
        }
        cols.toTypedArray()
    }

    @Volatile
    var cachedResult: ScannedAudioResult? = null
        private set

    val cachedFolders: Map<String, List<Song>>
        get() = cachedResult?.folders ?: emptyMap()

    private data class DeduplicationKey(
        val cleanTitle: String,
        val exactTitle: String,
        val cleanArtist: String,
        val cleanFileName: String,
        val durationMs: Long,
        val path: String
    )

    fun hasAudioReadPermission(context: Context): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isMediaFileAccessibleOrUnknown(path: String): Boolean {
        if (path.isBlank()) return true
        return try {
            val file = File(path)
            if (file.exists()) {
                file.length() > 0L
            } else {
                // Under Scoped Storage (Android 10+ / HyperOS), File.exists() returns false
                // when POSIX directory stat is restricted even though MediaStore content:// URIs play normally.
                // Only treat as deleted if the app actually has readable POSIX access to the parent directory.
                val parent = file.parentFile
                val hasPosixDirAccess = parent != null && parent.exists() && parent.canRead()
                !hasPosixDirAccess
            }
        } catch (_: Throwable) {
            true
        }
    }

    fun isContentUriAccessible(context: Context, uri: Uri): Boolean {
        if (uri == Uri.EMPTY) return false
        return try {
            val cols = buildList {
                add(MediaStore.MediaColumns._ID)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.MediaColumns.IS_PENDING)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.MediaColumns.IS_TRASHED)
                }
            }.toTypedArray()

            val isActiveMediaStoreRow = context.contentResolver.query(uri, cols, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) {
                    false
                } else {
                    val pendingCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.IS_PENDING)
                    } else -1
                    val trashedCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.IS_TRASHED)
                    } else -1
                    val isPending = pendingCol >= 0 && cursor.getInt(pendingCol) == 1
                    val isTrashed = trashedCol >= 0 && cursor.getInt(trashedCol) == 1
                    !isPending && !isTrashed
                }
            } ?: false

            if (!isActiveMediaStoreRow) return false

            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length != 0L
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    fun removeSongFromCache(songId: Long) {
        synchronized(this) {
            val current = cachedResult ?: return
            val updatedSongs = current.songs.filter { it.id != songId }
            val updatedFolders = updatedSongs.groupBy { it.folder }
            cachedResult = ScannedAudioResult(songs = updatedSongs, folders = updatedFolders)
        }
    }

    fun getMediaStoreAudioCount(context: Context): Int {
        if (!hasAudioReadPermission(context)) return -1
        return try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.count
            } ?: -1
        } catch (t: Throwable) {
            Log.w(TAG, "getMediaStoreAudioCount failed: ${t.message}")
            -1
        }
    }

    fun confirmMediaStoreTrulyEmpty(context: Context): Boolean {
        val validIds = queryValidMediaStoreAudioIds(context) ?: return false
        return validIds.isEmpty()
    }

    fun getMediaStoreAudioIds(context: Context): Set<Long> {
        return queryValidMediaStoreAudioIds(context) ?: emptySet()
    }

    /**
     * Queries MediaStore for currently valid audio row IDs.
     * Returns null when permission is missing, MediaStore is unavailable, or an error occurs,
     * so callers NEVER mistake a failed query for "all songs deleted".
     */
    fun queryValidMediaStoreAudioIds(context: Context): Set<Long>? {
        if (!hasAudioReadPermission(context)) return null
        return try {
            val cols = buildList {
                add(MediaStore.Audio.Media._ID)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Audio.Media.IS_PENDING)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.IS_TRASHED)
                }
            }.toTypedArray()

            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                cols,
                null,
                null,
                null
            ) ?: return null

            val validIds = HashSet<Long>()
            cursor.use { c ->
                val idCol = c.getColumnIndex(MediaStore.Audio.Media._ID)
                val pendingCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    c.getColumnIndex(MediaStore.Audio.Media.IS_PENDING)
                } else -1
                val trashedCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    c.getColumnIndex(MediaStore.Audio.Media.IS_TRASHED)
                } else -1

                while (c.moveToNext()) {
                    if (idCol < 0) continue
                    if (pendingCol >= 0 && c.getInt(pendingCol) == 1) continue
                    if (trashedCol >= 0 && c.getInt(trashedCol) == 1) continue
                    validIds.add(c.getLong(idCol))
                }
            }
            validIds
        } catch (t: Throwable) {
            Log.w(TAG, "queryValidMediaStoreAudioIds failed: ${t.message}")
            null
        }
    }

    suspend fun scanDeviceAudio(context: Context): ScannedAudioResult = withContext(Dispatchers.IO) {
        if (!hasAudioReadPermission(context)) {
            return@withContext ScannedAudioResult(songs = emptyList(), folders = emptyMap(), scanSucceeded = false)
        }
        val scanned = mutableListOf<Song>()
        var querySucceeded = false
        try {
            val primarySelection =
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND (${MediaStore.Audio.Media.DURATION} >= 3000 OR ${MediaStore.Audio.Media.DURATION} IS NULL OR ${MediaStore.Audio.Media.DURATION} = 0)"
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            val primaryCursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                songProjection,
                primarySelection,
                null,
                sortOrder
            )
            if (primaryCursor != null) {
                querySucceeded = true
                primaryCursor.use { cursor ->
                    scanned.addAll(parseSongsCursor(cursor))
                }
            }

            // Fallback: if device audio files don't have IS_MUSIC = 1 (e.g. downloaded MP3/M4A on some OEMs),
            // scan non-ringtone/non-alarm/non-notification audio files with duration >= 5s.
            if (querySucceeded && scanned.isEmpty()) {
                val fallbackSelection =
                    "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_ALARM} = 0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND (${MediaStore.Audio.Media.DURATION} >= 5000 OR ${MediaStore.Audio.Media.DURATION} IS NULL OR ${MediaStore.Audio.Media.DURATION} = 0)"
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    songProjection,
                    fallbackSelection,
                    null,
                    sortOrder
                )?.use { fallbackCursor ->
                    scanned.addAll(parseSongsCursor(fallbackCursor))
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "scanDeviceAudio failed safely: ${t.message}")
            querySucceeded = false
        }

        val deduped = deduplicateSongs(scanned)
        val folders = deduped.groupBy { it.folder }
        val result = ScannedAudioResult(songs = deduped, folders = folders, scanSucceeded = querySucceeded)
        if (querySucceeded) {
            synchronized(this@AudioScanner) {
                cachedResult = result
            }
        }
        result
    }

    suspend fun scanDeviceAudioAfter(context: Context, minDateAddedSec: Long): List<Song> = withContext(Dispatchers.IO) {
        if (!hasAudioReadPermission(context)) return@withContext emptyList()
        val normalizedSec = if (minDateAddedSec > 10_000_000_000L) minDateAddedSec / 1000L else minDateAddedSec
        val safeMinSec = (normalizedSec - 2L).coerceAtLeast(0L)
        val newer = mutableListOf<Song>()
        try {
            // Require duration >= 3s OR non-empty size during incremental scans so half-copied/downloading
            // files whose duration is still 0 are not added prematurely.
            val selection =
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND (${MediaStore.Audio.Media.DURATION} >= 3000 OR (${MediaStore.Audio.Media.SIZE} > 16384 AND (${MediaStore.Audio.Media.DURATION} IS NULL OR ${MediaStore.Audio.Media.DURATION} = 0))) AND ${MediaStore.Audio.Media.DATE_ADDED} > ?"
            val selectionArgs = arrayOf(safeMinSec.toString())
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                songProjection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                newer.addAll(parseSongsCursor(cursor, requireNonZeroSize = true))
            }
        } catch (t: Throwable) {
            Log.w(TAG, "scanDeviceAudioAfter failed safely: ${t.message}")
        }
        deduplicateSongs(newer)
    }

    suspend fun scanMediaAutomatically(context: Context): List<Song> = scanDeviceAudio(context).songs

    fun deduplicateSongs(songs: List<Song>): List<Song> {
        if (songs.size <= 1) return songs
        val distinctById = songs.distinctBy { it.id }
        val result = ArrayList<Song>(distinctById.size)
        val seenPaths = HashSet<String>(distinctById.size)
        val seenByFileName = HashMap<String, MutableList<Long>>(distinctById.size)
        val seenByCleanTitle = HashMap<String, MutableList<Pair<String, Long>>>(distinctById.size)

        for (song in distinctById) {
            val lowerPath = if (song.path.isNotBlank()) song.path.lowercase() else ""
            if (lowerPath.isNotEmpty() && seenPaths.contains(lowerPath)) {
                continue
            }

            val cleanFileName = cleanFileNameFromPath(song.path)
            val dur = song.durationMs
            val isDupFileName = cleanFileName.isNotEmpty() &&
                (seenByFileName[cleanFileName]?.any { kotlin.math.abs(it - dur) <= 1500L } == true)
            if (isDupFileName) {
                continue
            }

            val cleanTitle = cleanSongTitle(song.title)
            val cleanArtist = cleanArtistName(song.artist)
            val isDupTitle = cleanTitle.isNotEmpty() &&
                (seenByCleanTitle[cleanTitle]?.any { (existingArtist, existingDur) ->
                    kotlin.math.abs(existingDur - dur) <= 1500L &&
                        (existingArtist == cleanArtist ||
                            existingArtist.contains("unknown") ||
                            cleanArtist.contains("unknown"))
                } == true)
            if (isDupTitle) {
                continue
            }

            if (lowerPath.isNotEmpty()) seenPaths.add(lowerPath)
            if (cleanFileName.isNotEmpty()) {
                seenByFileName.getOrPut(cleanFileName) { ArrayList(2) }.add(dur)
            }
            if (cleanTitle.isNotEmpty()) {
                seenByCleanTitle.getOrPut(cleanTitle) { ArrayList(2) }.add(cleanArtist to dur)
            }
            result.add(song)
        }
        return result
    }

    private fun parseSongsCursor(cursor: Cursor, requireNonZeroSize: Boolean = false): List<Song> {
        val songs = mutableListOf<Song>()
        val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
        val composerCol = cursor.getColumnIndex(MediaStore.Audio.Media.COMPOSER)
        val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
        val pendingCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Audio.Media.IS_PENDING) else -1
        val trashedCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.IS_TRASHED) else -1
        val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
        val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST) else -1

        while (cursor.moveToNext()) {
            try {
                if (idCol < 0) continue
                if (pendingCol >= 0 && cursor.getInt(pendingCol) == 1) continue
                if (trashedCol >= 0 && cursor.getInt(trashedCol) == 1) continue

                val fileSize = if (sizeCol >= 0) cursor.getLong(sizeCol) else -1L
                if (sizeCol >= 0 && fileSize == 0L) continue

                val id = cursor.getLong(idCol)
                val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                if (!isMediaFileAccessibleOrUnknown(path)) continue

                val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                if (requireNonZeroSize && durationMs <= 0L && fileSize in 0L..16_384L) continue

                val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                val fallbackName = if (path.isNotBlank()) File(path).nameWithoutExtension else "Unknown Track"
                val title = rawTitle?.takeIf { it.isNotBlank() } ?: fallbackName
                val artist = (if (artistCol >= 0) cursor.getString(artistCol) else null)
                    ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                val album = (if (albumCol >= 0) cursor.getString(albumCol) else null)
                    ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Music"
                val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                val composer = (if (composerCol >= 0) cursor.getString(composerCol) else null)
                    ?.takeIf { it.isNotBlank() } ?: "Unknown Composer"
                val genre = (if (genreCol >= 0) cursor.getString(genreCol) else null)
                    ?.takeIf { it.isNotBlank() } ?: "Unknown Genre"
                val albumArtist = (if (albumArtistCol >= 0) cursor.getString(albumArtistCol) else null)
                    ?.takeIf { it.isNotBlank() } ?: artist

                val uri: Uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val folder = extractFolderNameFast(path)

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durationMs,
                        uri = uri,
                        path = path,
                        isDemoTrack = false,
                        genre = genre,
                        composer = composer,
                        albumArtist = albumArtist,
                        folder = folder,
                        albumId = albumId,
                        dateAdded = dateAdded
                    )
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Skipping malformed audio row: ${t.message}")
            }
        }
        return songs
    }

    private fun extractFolderNameFast(path: String): String {
        if (path.isBlank()) return "Music"
        return try {
            File(path).parentFile?.name?.takeIf { it.isNotBlank() } ?: "Music"
        } catch (_: Throwable) {
            "Music"
        }
    }

    private fun cleanSongTitle(raw: String): String {
        val noExt = raw.substringBeforeLast(".")
        return noExt
            .replace(REGEX_BRACKETS, " ")
            .replace(REGEX_COPY, "")
            .replace(REGEX_MUSIC_TAGS, " ")
            .lowercase()
            .replace(REGEX_NON_ALNUM, "")
            .trim()
    }

    private fun exactNormSongTitle(raw: String): String {
        return raw.trim().lowercase().replace(REGEX_WHITESPACE, " ")
    }

    private fun cleanArtistName(raw: String): String {
        return raw.trim().lowercase().replace(REGEX_NON_ALNUM, "")
    }

    private fun cleanFileNameFromPath(path: String): String {
        if (path.isBlank()) return ""
        val name = File(path).nameWithoutExtension
        return name.replace(REGEX_COPY, "").lowercase().replace(REGEX_NON_ALNUM, "")
    }

    private fun isDuplicateTrack(a: DeduplicationKey, b: DeduplicationKey): Boolean {
        if (a.path.isNotBlank() && b.path.isNotBlank() && a.path.equals(b.path, ignoreCase = true)) {
            return true
        }
        val durationClose = kotlin.math.abs(a.durationMs - b.durationMs) <= 1500L
        if (!durationClose) return false

        if (a.cleanFileName.isNotEmpty() && a.cleanFileName == b.cleanFileName) {
            return true
        }
        if (a.cleanTitle.isNotEmpty() && a.cleanTitle == b.cleanTitle &&
            (a.cleanArtist == b.cleanArtist || a.cleanArtist.contains("unknown") || b.cleanArtist.contains("unknown"))
        ) {
            return true
        }
        return false
    }
}

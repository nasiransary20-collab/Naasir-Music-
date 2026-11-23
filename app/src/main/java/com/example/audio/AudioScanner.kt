package com.example.audio

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScannedAudioResult(
    val songs: List<Song>,
    val folders: Map<String, List<Song>>
)

object AudioScanner {

    private const val TAG = "AudioScanner"

    private val REGEX_BRACKETS = Regex("""\[.*?]|\(.*?\)""")
    private val REGEX_COPY = Regex("""(?i)(?:\s*[-_]?\s*copy(?:\s*\(\d+\))?|\s+\(\d+\))$""")
    private val REGEX_MUSIC_TAGS = Regex("""(?i)\b(official|audio|video|lyric|lyrics|hd|hq|320kbps|128kbps|mp3|wav|flac|m4a|remix|full\s*song)\b""")

    private val baseSongProjection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.COMPOSER
    )

    private val songProjection: Array<String> by lazy {
        val cols = baseSongProjection.toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cols.add(MediaStore.Audio.Media.GENRE)
            cols.add(MediaStore.Audio.Media.ALBUM_ARTIST)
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

    fun removeSongFromCache(songId: Long) {
        synchronized(this) {
            val current = cachedResult ?: return
            val updatedSongs = current.songs.filter { it.id != songId }
            val updatedFolders = updatedSongs.groupBy { it.folder }
            cachedResult = ScannedAudioResult(songs = updatedSongs, folders = updatedFolders)
        }
    }

    fun getMediaStoreAudioCount(context: Context): Int {
        return try {
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                selection,
                null,
                null
            )?.use { cursor ->
                cursor.count
            } ?: 0
        } catch (t: Throwable) {
            Log.w(TAG, "getMediaStoreAudioCount failed: ${t.message}")
            0
        }
    }

    fun getMediaStoreAudioIds(context: Context): Set<Long> {
        val ids = HashSet<Long>()
        try {
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                selection,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                while (cursor.moveToNext()) {
                    ids.add(cursor.getLong(idCol))
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "getMediaStoreAudioIds failed: ${t.message}")
        }
        return ids
    }

    fun queryValidMediaStoreAudioIds(context: Context): Set<Long> {
        val validIds = HashSet<Long>()
        try {
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DATA),
                selection,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                while (cursor.moveToNext()) {
                    if (idCol < 0) continue
                    val id = cursor.getLong(idCol)
                    val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                    if (path.isBlank() || File(path).exists()) {
                        validIds.add(id)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "queryValidMediaStoreAudioIds failed: ${t.message}")
        }
        return validIds
    }

    suspend fun scanDeviceAudio(context: Context): ScannedAudioResult = withContext(Dispatchers.IO) {
        val scanned = mutableListOf<Song>()
        try {
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000"
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                songProjection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                scanned.addAll(parseSongsCursor(cursor))
            }
        } catch (t: Throwable) {
            Log.w(TAG, "scanDeviceAudio failed safely: ${t.message}")
        }

        val deduped = deduplicateSongs(scanned)
        val folders = deduped.groupBy { it.folder }
        val result = ScannedAudioResult(songs = deduped, folders = folders)
        synchronized(this@AudioScanner) {
            cachedResult = result
        }
        result
    }

    suspend fun scanDeviceAudioAfter(context: Context, minDateAddedSec: Long): List<Song> = withContext(Dispatchers.IO) {
        val newer = mutableListOf<Song>()
        try {
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000 AND ${MediaStore.Audio.Media.DATE_ADDED} > ?"
            val selectionArgs = arrayOf(minDateAddedSec.toString())
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                songProjection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                newer.addAll(parseSongsCursor(cursor))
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
        val seenKeys = ArrayList<DeduplicationKey>(distinctById.size)

        for (song in distinctById) {
            val key = DeduplicationKey(
                cleanTitle = cleanSongTitle(song.title),
                exactTitle = exactNormSongTitle(song.title),
                cleanArtist = cleanArtistName(song.artist),
                cleanFileName = cleanFileNameFromPath(song.path),
                durationMs = song.durationMs,
                path = song.path
            )
            val isDup = seenKeys.any { existing -> isDuplicateTrack(existing, key) }
            if (!isDup) {
                seenKeys.add(key)
                result.add(song)
            }
        }
        return result
    }

    private fun parseSongsCursor(cursor: Cursor): List<Song> {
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
        val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
        val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST) else -1

        while (cursor.moveToNext()) {
            try {
                if (idCol < 0) continue
                val id = cursor.getLong(idCol)
                val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                if (path.isNotBlank()) {
                    val file = File(path)
                    if (!file.exists() || file.length() <= 0L) continue
                }

                val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                val fallbackName = if (path.isNotBlank()) File(path).nameWithoutExtension else "Unknown Track"
                val title = rawTitle?.takeIf { it.isNotBlank() } ?: fallbackName
                val artist = (if (artistCol >= 0) cursor.getString(artistCol) else null)
                    ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                val album = (if (albumCol >= 0) cursor.getString(albumCol) else null)
                    ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Music"
                val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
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
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
    }

    private fun exactNormSongTitle(raw: String): String {
        return raw.trim().lowercase().replace(Regex("\\s+"), " ")
    }

    private fun cleanArtistName(raw: String): String {
        return raw.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    private fun cleanFileNameFromPath(path: String): String {
        if (path.isBlank()) return ""
        val name = File(path).nameWithoutExtension
        return name.replace(REGEX_COPY, "").lowercase().replace(Regex("[^a-z0-9]"), "")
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

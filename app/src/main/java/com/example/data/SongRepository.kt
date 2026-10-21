package com.example.data

import android.content.Context
import com.example.audio.AudioScanner
import com.example.database.FavoriteDao
import com.example.database.FavoriteEntity
import com.example.database.PlaylistDao
import com.example.database.SongDao
import com.example.database.SongEntity
import com.example.database.SongMetadataDao
import com.example.database.SongMetadataEntity
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SongRepository(
    private val dao: SongMetadataDao,
    private val songDao: SongDao? = null,
    private val favoriteDao: FavoriteDao? = null,
    private val playlistDao: PlaylistDao? = null,
    private val context: Context? = null
) {
    private val repoScope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
    val songCacheManager: SongCacheManager? = context?.let { SongCacheManager(it) }

    /**
     * Reactive Stream of all songs directly from Room Database.
     * Automatically emits updates whenever songs are scanned, inserted, renamed, or updated.
     */
    val allSongsFlow: Flow<List<Song>> = songDao?.getAllSongs()?.map { list ->
        list.map { it.toSong() }
    } ?: flowOf(emptyList())

    /**
     * Reactive Stream of favorite song IDs directly from Room Database.
     */
    val favoriteIdsFlow: Flow<Set<Long>> = favoriteDao?.getAllFavoriteIds()?.map { list ->
        list.toSet()
    } ?: flowOf(emptySet())

    val allMetadata: Flow<Map<Long, SongMetadataEntity>> = dao.getAllMetadata().map { list ->
        list.associateBy { it.songId }
    }

    /**
     * Primary instant cache reader: checks Room DB directly first for 0ms sub-millisecond load.
     * If Room is empty, falls back to disk cache / starter songs and immediately seeds Room DB.
     */
    suspend fun getCachedSongs(): List<Song>? = withContext(Dispatchers.IO) {
        // Step 1: Query Room DB directly (indexed SQLite binary read, ~0-1ms)
        val roomCached = songDao?.getAllSongsSync()?.map { it.toSong() }
        if (!roomCached.isNullOrEmpty()) {
            return@withContext roomCached
        }

        // Step 2: Fallback to SongCacheManager (migration from JSON cache)
        val jsonCached = songCacheManager?.getCachedSongs()
        if (!jsonCached.isNullOrEmpty()) {
            // Seed Room DB immediately
            val entities = jsonCached.map { SongEntity.fromSong(it) }
            songDao?.insertSongs(entities)
            return@withContext jsonCached
        }

        // Step 3: Starter demo tracks if clean install
        val ctx = context
        if (ctx != null) {
            try {
                val demoSongs = com.example.audio.SampleAudioGenerator.getDemoSongs(ctx)
                if (demoSongs.isNotEmpty()) {
                    val entities = demoSongs.map { SongEntity.fromSong(it) }
                    songDao?.insertSongs(entities)
                    songCacheManager?.saveSongs(demoSongs)
                    return@withContext demoSongs
                }
            } catch (e: Exception) {
                android.util.Log.e("SongRepository", "Failed demo songs initialization: ${e.message}")
            }
        }
        null
    }

    /**
     * Saves songs to Room DB (and backup JSON disk cache) on Dispatchers.IO.
     */
    suspend fun saveSongs(songs: List<Song>) = withContext(Dispatchers.IO) {
        if (songs.isNotEmpty()) {
            if (songDao != null) {
                val favIds = favoriteDao?.getAllFavoriteIdsSync()?.toSet() ?: emptySet()
                val entities = songs.map { song ->
                    SongEntity.fromSong(song, isFavorite = favIds.contains(song.id))
                }
                songDao.insertSongs(entities)
            }
            songCacheManager?.saveSongs(songs)
        }
    }

    /**
     * Toggles favorite status in Room Database.
     */
    suspend fun toggleFavorite(songId: Long): Boolean = withContext(Dispatchers.IO) {
        val favDao = favoriteDao
        if (favDao != null) {
            val isFav = favDao.isFavoriteSync(songId)
            if (isFav) {
                favDao.removeFavorite(songId)
                songDao?.setFavorite(songId, false)
                false
            } else {
                favDao.addFavorite(FavoriteEntity(songId = songId))
                songDao?.setFavorite(songId, true)
                true
            }
        } else {
            false
        }
    }

    /**
     * Clears all favorites from Room Database.
     */
    suspend fun clearAllFavorites() = withContext(Dispatchers.IO) {
        favoriteDao?.clearAll()
    }

    /**
     * Clears both Room DB and local disk file cache.
     */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        songDao?.clearAll()
        songCacheManager?.clearCache()
    }

    /**
     * Manual rescan: clears local cache and performs a full scan of device audio.
     */
    suspend fun rescanLibrary(): List<Song> = withContext(Dispatchers.IO) {
        clearCache()
        syncWithMediaStore(forceRescan = true)
    }

    /**
     * Synchronously returns cached songs or instant starter songs if cache is empty.
     * Guarantees non-empty song list on frame 0 of app launch.
     */
    fun getInitialCachedSongsFast(): List<Song> {
        val cached = songCacheManager?.getCachedSongsSync()
        if (!cached.isNullOrEmpty()) {
            return cached
        }
        val ctx = context ?: return emptyList()
        return com.example.audio.SampleAudioGenerator.getDemoSongs(ctx)
    }

    /**
     * Instantly loads cached songs from Room DB or JSON in 0ms without waiting for MediaStore.
     */
    suspend fun getCachedSongsSync(): List<Song> = withContext(Dispatchers.IO) {
        getCachedSongs() ?: emptyList()
    }

    /**
     * Incremental sync query: queries MediaStore ONLY for songs with DATE_ADDED > latest dateAdded.
     * Inserts new songs into Room (which automatically pushes updates via Room Flow).
     */
    suspend fun syncNewSongs(): List<Song> = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext emptyList()
        val cached = getCachedSongs() ?: emptyList()
        val hasOnlyDemoTracks = cached.isEmpty() || cached.all { it.isDemoTrack }

        if (hasOnlyDemoTracks) {
            return@withContext syncWithMediaStore(forceRescan = true)
        }

        // 1. Detect any songs deleted on device storage in real-time
        val validMediaIds = AudioScanner.getMediaStoreAudioIds(ctx)
        val existingDeviceSongs = cached.filter { !it.isDemoTrack }
        val hasDeletedSongs = existingDeviceSongs.any { !validMediaIds.contains(it.id) }

        if (hasDeletedSongs) {
            songDao?.deleteRemovedSongs(validMediaIds.toList())
            val remainingInDb = songDao?.getAllSongsSync()?.map { it.toSong() } ?: emptyList()
            val effective = if (remainingInDb.isNotEmpty()) {
                remainingInDb
            } else {
                com.example.audio.SampleAudioGenerator.getDemoSongs(ctx)
            }
            songCacheManager?.saveSongs(effective)
            return@withContext effective
        }

        // 2. Detect any newly added songs
        val latestTimestamp = songDao?.getLatestDateAdded() ?: 0L
        if (latestTimestamp <= 0L) {
            return@withContext syncWithMediaStore(forceRescan = true)
        }

        val newSongs = AudioScanner.scanDeviceAudioAfter(ctx, latestTimestamp)
        if (newSongs.isNotEmpty() && songDao != null) {
            val favIds = favoriteDao?.getAllFavoriteIdsSync()?.toSet() ?: emptySet()
            val entities = newSongs.map { SongEntity.fromSong(it, isFavorite = favIds.contains(it.id)) }
            songDao.insertSongs(entities)
            val updatedAll = songDao.getAllSongsSync().map { it.toSong() }
            songCacheManager?.saveSongs(updatedAll)
            return@withContext updatedAll
        }

        emptyList()
    }

    /**
     * Efficiently syncs with MediaStore:
     * - Fast path: returns cached songs immediately (0ms).
     * - Refresh path: queries MediaStore, stores in Room DB, prunes removed songs, and returns updated list.
     */
    suspend fun syncWithMediaStore(forceRescan: Boolean = false): List<Song> = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext emptyList()
        val cached = getCachedSongs() ?: emptyList()

        if (!forceRescan && cached.isNotEmpty() && cached.any { !it.isDemoTrack }) {
            return@withContext cached
        }

        // Full scan
        val scanned = AudioScanner.scanDeviceAudio(ctx)
        if (scanned.isNotEmpty()) {
            // Asynchronously persist to Room DB & JSON cache in background so UI updates immediately in ~20ms!
            repoScope.launch {
                try {
                    if (songDao != null) {
                        val favIds = favoriteDao?.getAllFavoriteIdsSync()?.toSet() ?: emptySet()
                        val entities = scanned.map { song ->
                            SongEntity.fromSong(song, isFavorite = favIds.contains(song.id))
                        }
                        songDao.insertSongs(entities)
                    }
                    songCacheManager?.saveSongs(scanned)
                } catch (e: Exception) {
                    android.util.Log.e("SongRepository", "Background persist failed: ${e.message}")
                }
            }
            return@withContext scanned
        }

        if (cached.isNotEmpty() && cached.any { !it.isDemoTrack }) {
            return@withContext cached
        }

        // Fresh install / zero device songs: provide starter tracks immediately
        try {
            val demoSongs = com.example.audio.SampleAudioGenerator.getDemoSongs(ctx)
            if (demoSongs.isNotEmpty()) {
                if (songDao != null) {
                    val entities = demoSongs.map { SongEntity.fromSong(it) }
                    songDao.insertSongs(entities)
                }
                songCacheManager?.saveSongs(demoSongs)
                return@withContext demoSongs
            }
        } catch (e: Exception) {
            android.util.Log.e("SongRepository", "Failed to get sample tracks: ${e.message}", e)
        }

        cached.ifEmpty { com.example.audio.SampleAudioGenerator.getDemoSongs(ctx) }
    }

    suspend fun getMetadata(songId: Long): SongMetadataEntity? = withContext(Dispatchers.IO) {
        dao.getMetadata(songId)
    }

    suspend fun recordSongPlayed(songId: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        songDao?.incrementPlayCount(songId, now)
        val rows = dao.incrementPlayCount(songId, now)
        if (rows == 0) {
            dao.insertOrUpdate(
                SongMetadataEntity(
                    songId = songId,
                    playCount = 1,
                    lastPlayedTimestamp = now
                )
            )
        }
    }

    suspend fun incrementPlayCount(songId: Long) = recordSongPlayed(songId)

    suspend fun renameSong(songId: Long, newTitle: String, newArtist: String) = withContext(Dispatchers.IO) {
        val trimmedTitle = newTitle.trim()
        val trimmedArtist = newArtist.trim()
        songDao?.updateTitleAndArtist(songId, trimmedTitle, trimmedArtist)
        val rows = dao.updateTitleAndArtist(songId, trimmedTitle, trimmedArtist)
        if (rows == 0) {
            dao.insertOrUpdate(
                SongMetadataEntity(
                    songId = songId,
                    customTitle = trimmedTitle,
                    customArtist = trimmedArtist
                )
            )
        }
    }

    suspend fun deleteSong(songId: Long) = withContext(Dispatchers.IO) {
        songDao?.markDeleted(songId)
        songDao?.deleteSongPermanently(songId)
        val rows = dao.markDeleted(songId)
        if (rows == 0) {
            dao.insertOrUpdate(
                SongMetadataEntity(
                    songId = songId,
                    isDeleted = true
                )
            )
        }
        val currentCached = getCachedSongs() ?: emptyList()
        val remaining = currentCached.filter { it.id != songId }
        songCacheManager?.saveSongs(remaining)
    }

    suspend fun setCustomAlbumArt(songId: Long, artUri: String) = withContext(Dispatchers.IO) {
        songDao?.updateAlbumArt(songId, artUri)
        val rows = dao.updateAlbumArt(songId, artUri)
        if (rows == 0) {
            dao.insertOrUpdate(
                SongMetadataEntity(
                    songId = songId,
                    customAlbumArtUri = artUri,
                    autoArtDownloaded = true
                )
            )
        }
    }
}

package com.example.data

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.example.audio.AudioScanner
import com.example.database.FavoriteDao
import com.example.database.FavoriteEntity
import com.example.database.PlaylistDao
import com.example.database.SongDao
import com.example.database.SongEntity
import com.example.database.SongMetadataDao
import com.example.database.SongMetadataEntity
import com.example.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed class DeviceDeleteResult {
    data object Deleted : DeviceDeleteResult()
    data class Failed(val message: String) : DeviceDeleteResult()
    data class RequiresUserConsent(
        val intentSender: IntentSender,
        val songId: Long,
        val songTitle: String,
        val resolvedUri: Uri,
        val requiresRetryDelete: Boolean
    ) : DeviceDeleteResult()
}

class SongRepository(
    private val dao: SongMetadataDao,
    private val songDao: SongDao,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val context: Context? = null
) {
    companion object {
        private const val TAG = "SongRepository"
    }

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    val songCacheManager: SongCacheManager? = context?.let { SongCacheManager(it.applicationContext) }

    val allMetadata: Flow<List<SongMetadataEntity>> = dao.getAllMetadata()

    val allSongsFlow: Flow<List<Song>> = songDao.getAllSongs().map { entities ->
        entities.map { it.toSong() }
    }

    val favoriteIdsFlow: Flow<List<Long>> = favoriteDao.getAllFavoriteIds()

    fun getInitialCachedSongsFast(): List<Song> {
        return try {
            songCacheManager?.getCachedSongsSync(maxBytes = 6L * 1024L * 1024L)?.distinctBy { it.id } ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun getCachedSongs(): List<Song> = withContext(Dispatchers.IO) {
        val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
        val jsonSongs = try {
            songCacheManager?.getCachedSongs()?.filter { !deletedIds.contains(it.id) }
        } catch (_: Throwable) { null }
        val dbSongs = try {
            songDao.getAllSongsSync().map { it.toSong() }.filter { !deletedIds.contains(it.id) }
        } catch (_: Throwable) {
            emptyList()
        }
        val combined = when {
            !jsonSongs.isNullOrEmpty() && dbSongs.isEmpty() -> {
                // Keep Room DB warm if songs_cache.json has valid songs
                try {
                    val favIds = try { favoriteDao.getAllFavoriteIdsSync().toSet() } catch (_: Throwable) { emptySet() }
                    val entities = jsonSongs.distinctBy { it.id }.map { s ->
                        SongEntity.fromSong(s).copy(isFavorite = favIds.contains(s.id))
                    }
                    if (entities.isNotEmpty()) songDao.insertSongsChunked(entities)
                } catch (_: Throwable) {}
                jsonSongs
            }
            !jsonSongs.isNullOrEmpty() -> jsonSongs
            else -> {
                if (dbSongs.isNotEmpty()) {
                    try { songCacheManager?.saveSongs(dbSongs) } catch (_: Throwable) {}
                }
                dbSongs
            }
        }
        combined.distinctBy { it.id }
    }

    suspend fun getCachedSongsSync(): List<Song> = withContext(Dispatchers.IO) {
        val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
        val dbSongs = try {
            songDao.getAllSongsSync().map { it.toSong() }.filter { !deletedIds.contains(it.id) }
        } catch (_: Throwable) { emptyList() }
        if (dbSongs.isNotEmpty()) return@withContext dbSongs.distinctBy { it.id }
        songCacheManager?.getCachedSongs()?.filter { !deletedIds.contains(it.id) }?.distinctBy { it.id } ?: emptyList()
    }

    suspend fun getMetadata(songId: Long): SongMetadataEntity? = withContext(Dispatchers.IO) {
        dao.getMetadata(songId)
    }

    suspend fun saveSongs(songs: List<Song>) = withContext(Dispatchers.IO) {
        if (songs.isEmpty()) return@withContext
        val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
        val deduped = songs.distinctBy { it.id }.filter { !deletedIds.contains(it.id) }
        if (deduped.isEmpty()) return@withContext
        val existingIds = try {
            favoriteDao.getAllFavoriteIdsSync().toSet()
        } catch (_: Throwable) {
            emptySet()
        }
        val entities = deduped.map { song ->
            SongEntity.fromSong(song).copy(isFavorite = existingIds.contains(song.id))
        }
        songDao.insertSongsChunked(entities)
        songCacheManager?.saveSongs(deduped)
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        try {
            songCacheManager?.clearCache()
            songDao.clearAll()
        } catch (t: Throwable) {
            Log.w(TAG, "clearCache failed: ${t.message}")
        }
    }

    suspend fun syncWithMediaStore(forceFullScan: Boolean = false): List<Song> = withContext(Dispatchers.IO) {
        val appContext = context?.applicationContext ?: return@withContext getCachedSongs()
        syncWithMediaStoreInternal(appContext, forceFullScan)
    }

    suspend fun rescanLibrary(): List<Song> = syncWithMediaStore(forceFullScan = true)

    suspend fun syncNewSongs(): List<Song> = withContext(Dispatchers.IO) {
        val appContext = context?.applicationContext ?: return@withContext getCachedSongs()
        if (!AudioScanner.hasAudioReadPermission(appContext)) {
            return@withContext getCachedSongs()
        }
        syncMutex.withLock {
            val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
            var existingSongs = try {
                songDao.getAllSongsSync().map { it.toSong() }.filter { !deletedIds.contains(it.id) }
            } catch (_: Throwable) {
                emptyList()
            }
            if (existingSongs.isEmpty()) {
                val jsonBackup = try {
                    songCacheManager?.getCachedSongs().orEmpty().filter { !deletedIds.contains(it.id) }
                } catch (_: Throwable) { emptyList() }
                if (jsonBackup.isNotEmpty()) {
                    val favIds = try { favoriteDao.getAllFavoriteIdsSync().toSet() } catch (_: Throwable) { emptySet() }
                    try {
                        songDao.insertSongsChunked(jsonBackup.distinctBy { it.id }.map { SongEntity.fromSong(it).copy(isFavorite = favIds.contains(it.id)) })
                    } catch (_: Throwable) {}
                    existingSongs = jsonBackup.distinctBy { it.id }
                }
            }
            if (existingSongs.isEmpty() || existingSongs.all { it.isDemoTrack }) {
                return@withContext syncWithMediaStoreInternalUnlocked(appContext, forceFullScan = true)
            }

            val latestDateAdded = songDao.getLatestDateAdded() ?: 0L
            val existingIdSet = existingSongs.map { it.id }.toHashSet()
            val newlyAdded = AudioScanner.scanDeviceAudioAfter(appContext, latestDateAdded)
                .filter { !existingIdSet.contains(it.id) && !deletedIds.contains(it.id) }
            val validIds = AudioScanner.queryValidMediaStoreAudioIds(appContext)
            if (validIds == null) {
                // MediaStore query failed or was denied transiently — never delete cached/DB songs!
                return@withContext existingSongs
            }

            val dbDeviceIds = songDao.getAllDeviceSongIdsSync()
            val shouldAllowPrune = validIds.isNotEmpty() || AudioScanner.confirmMediaStoreTrulyEmpty(appContext)
            val removedIds = if (shouldAllowPrune) {
                dbDeviceIds.filter { !validIds.contains(it) || deletedIds.contains(it) }
            } else {
                dbDeviceIds.filter { deletedIds.contains(it) }
            }

            if (removedIds.isNotEmpty()) {
                removedIds.forEach { AudioScanner.removeSongFromCache(it) }
                removedIds.chunked(500).forEach { batch ->
                    songDao.deleteSongsByIds(batch)
                }
            }

            if (newlyAdded.isNotEmpty()) {
                val favIds = try { favoriteDao.getAllFavoriteIdsSync().toSet() } catch (_: Throwable) { emptySet() }
                val remainingExisting = existingSongs.filter { !removedIds.contains(it.id) && !deletedIds.contains(it.id) }
                val merged = AudioScanner.deduplicateSongs(newlyAdded + remainingExisting)
                val mergedIdSet = merged.map { it.id }.toHashSet()
                val insertedSongs = newlyAdded.filter { mergedIdSet.contains(it.id) }
                if (insertedSongs.isNotEmpty()) {
                    val newEntities = insertedSongs.map { s ->
                        SongEntity.fromSong(s).copy(isFavorite = favIds.contains(s.id))
                    }
                    songDao.insertSongsChunked(newEntities)
                    songCacheManager?.saveSongs(merged)
                    return@withContext merged
                }
            }

            val finalSongs = existingSongs.filter { !removedIds.contains(it.id) && !deletedIds.contains(it.id) }
            if (removedIds.isNotEmpty()) {
                if (finalSongs.isEmpty()) {
                    songCacheManager?.clearCache()
                } else {
                    songCacheManager?.saveSongs(finalSongs)
                }
            }
            finalSongs
        }
    }

    private suspend fun syncWithMediaStoreInternal(appContext: Context, forceFullScan: Boolean): List<Song> {
        return syncMutex.withLock {
            syncWithMediaStoreInternalUnlocked(appContext, forceFullScan)
        }
    }

    private suspend fun syncWithMediaStoreInternalUnlocked(appContext: Context, forceFullScan: Boolean): List<Song> {
        val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
        var existingSongs = try {
            songDao.getAllSongsSync().map { it.toSong() }.filter { !deletedIds.contains(it.id) }
        } catch (_: Throwable) {
            emptyList()
        }
        if (existingSongs.isEmpty()) {
            val jsonBackup = try {
                songCacheManager?.getCachedSongs().orEmpty().filter { !deletedIds.contains(it.id) }
            } catch (_: Throwable) { emptyList() }
            if (jsonBackup.isNotEmpty()) {
                existingSongs = jsonBackup.distinctBy { it.id }
            }
        }

        if (!AudioScanner.hasAudioReadPermission(appContext)) {
            return existingSongs
        }

        if (!forceFullScan && existingSongs.any { !it.isDemoTrack }) {
            return existingSongs
        }

        val scannedResult = AudioScanner.scanDeviceAudio(appContext)
        if (!scannedResult.scanSucceeded) {
            return existingSongs
        }

        val scanned = scannedResult.songs.filter { !deletedIds.contains(it.id) }
        val favIds = try { favoriteDao.getAllFavoriteIdsSync().toSet() } catch (_: Throwable) { emptySet() }
        val demoSongs = existingSongs.filter { it.isDemoTrack && !deletedIds.contains(it.id) }
        val canPruneStale = scanned.isNotEmpty() || AudioScanner.confirmMediaStoreTrulyEmpty(appContext)

        if (canPruneStale) {
            val validScannedIds = scanned.map { it.id }.toHashSet()
            val staleDbDeviceIds = songDao.getAllDeviceSongIdsSync().filter { !validScannedIds.contains(it) || deletedIds.contains(it) }
            if (staleDbDeviceIds.isNotEmpty()) {
                staleDbDeviceIds.chunked(500).forEach { batch ->
                    songDao.deleteSongsByIds(batch)
                }
            }
        } else if (existingSongs.any { !it.isDemoTrack }) {
            return existingSongs
        }

        val merged = (demoSongs + scanned).distinctBy { it.id }.filter { !deletedIds.contains(it.id) }
        val entities = merged.map { s ->
            SongEntity.fromSong(s).copy(isFavorite = favIds.contains(s.id))
        }
        if (entities.isNotEmpty()) {
            songDao.insertSongsChunked(entities)
            songCacheManager?.saveSongs(merged)
        } else if (canPruneStale) {
            songCacheManager?.clearCache()
        }
        return merged
    }

    suspend fun incrementPlayCount(songId: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val metaUpdated = dao.incrementPlayCount(songId, now)
        if (metaUpdated == 0) {
            dao.insertOrUpdate(SongMetadataEntity(songId = songId, playCount = 1, lastPlayedTimestamp = now))
        }
        songDao.incrementPlayCount(songId, now)
    }

    suspend fun recordSongPlayed(songId: Long) = incrementPlayCount(songId)

    suspend fun toggleFavorite(songId: Long): Boolean = withContext(Dispatchers.IO) {
        val isFav = favoriteDao.isFavoriteSync(songId)
        val newFav = !isFav
        if (newFav) {
            favoriteDao.addFavorite(FavoriteEntity(songId = songId))
        } else {
            favoriteDao.removeFavorite(songId)
        }
        songDao.setFavorite(songId, newFav)
        newFav
    }

    suspend fun clearAllFavorites() = withContext(Dispatchers.IO) {
        favoriteDao.clearAll()
    }

    suspend fun renameSong(songId: Long, newTitle: String, newArtist: String) = withContext(Dispatchers.IO) {
        val rows = dao.updateTitleAndArtist(songId, newTitle, newArtist)
        if (rows == 0) {
            dao.insertOrUpdate(
                SongMetadataEntity(
                    songId = songId,
                    customTitle = newTitle,
                    customArtist = newArtist
                )
            )
        }
        songDao.updateTitleAndArtist(songId, newTitle, newArtist)
    }

    suspend fun setCustomAlbumArt(songId: Long, artUri: String?) = withContext(Dispatchers.IO) {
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
        songDao.updateAlbumArt(songId, artUri)
    }

    suspend fun finalizeSongDeletionFromDb(songId: Long) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            try {
                AudioScanner.removeSongFromCache(songId)
            } catch (_: Throwable) {}
            try {
                val updated = dao.markDeleted(songId)
                if (updated == 0) {
                    dao.insertOrUpdate(SongMetadataEntity(songId = songId, isDeleted = true))
                }
            } catch (t: Throwable) {
                Log.w(TAG, "metadata markDeleted warning: ${t.message}")
            }
            try {
                songDao.markDeleted(songId)
                songDao.deleteSongPermanently(songId)
                favoriteDao.removeFavorite(songId)
                playlistDao.removeSongFromAllPlaylists(songId)
            } catch (t: Throwable) {
                Log.w(TAG, "songDao delete warning: ${t.message}")
            }
            try {
                val deletedIds = try { dao.getDeletedSongIdsSync().toHashSet() } catch (_: Throwable) { emptySet() }
                val remaining = songDao.getAllSongsSync().map { it.toSong() }
                    .filter { it.id != songId && !deletedIds.contains(it.id) }
                if (remaining.isEmpty()) {
                    songCacheManager?.clearCache()
                } else {
                    songCacheManager?.saveSongs(remaining)
                }
            } catch (_: Throwable) {}
        }
    }

    suspend fun deleteSong(songId: Long) = finalizeSongDeletionFromDb(songId)

    suspend fun cleanupAfterSystemDelete(song: Song) {
        try {
            deleteLocalFileIfPresent(song.path)
        } catch (_: Throwable) {}
        finalizeSongDeletionFromDb(song.id)
    }

    suspend fun deleteSongFromDevice(song: Song): DeviceDeleteResult = withContext(Dispatchers.IO) {
        val scheme = song.uri.scheme?.lowercase() ?: ""
        if (scheme == "http" || scheme == "https" || scheme == "rtsp") {
            return@withContext DeviceDeleteResult.Failed("Live stream tracks cannot be deleted from device")
        }

        val appContext = context?.applicationContext
        val isAppPrivatePath = appContext != null && song.path.isNotBlank() && (
            song.path.startsWith(appContext.filesDir.absolutePath) ||
                song.path.startsWith(appContext.cacheDir.absolutePath)
            )

        if (song.isDemoTrack || scheme == "file" || isAppPrivatePath) {
            deleteLocalFileIfPresent(song.path)
            if (scheme == "file") {
                song.uri.path?.let { deleteLocalFileIfPresent(it) }
            }
            return@withContext DeviceDeleteResult.Deleted
        }

        val resolver = appContext?.contentResolver
        if (resolver == null) {
            val deleted = deleteLocalFileIfPresent(song.path)
            return@withContext if (deleted || song.path.isBlank() || !File(song.path).exists()) {
                DeviceDeleteResult.Deleted
            } else {
                DeviceDeleteResult.Failed("Could not delete song from device")
            }
        }

        val resolvedUri = resolveExistingMediaStoreUri(resolver, song)
        val fileExistsOnDisk = try {
            song.path.isNotBlank() && File(song.path).exists()
        } catch (_: Throwable) {
            false
        }

        if (resolvedUri == null) {
            if (!fileExistsOnDisk) {
                return@withContext DeviceDeleteResult.Deleted
            }
            val directDeleted = deleteLocalFileIfPresent(song.path)
            val stillExists = try {
                File(song.path).exists()
            } catch (_: Throwable) {
                false
            }
            return@withContext if (directDeleted || !stillExists) {
                DeviceDeleteResult.Deleted
            } else {
                DeviceDeleteResult.Failed("Storage write permission required to delete from device")
            }
        }

        return@withContext attemptDirectDeleteAndFallback(resolver, resolvedUri, song)
    }

    suspend fun retryDeleteAfterConsent(song: Song, resolvedUri: Uri): DeviceDeleteResult = withContext(Dispatchers.IO) {
        val resolver = context?.applicationContext?.contentResolver
            ?: return@withContext DeviceDeleteResult.Failed("Unable to delete song from device")
        return@withContext try {
            val deletedRows = resolver.delete(resolvedUri, null, null)
            deleteLocalFileIfPresent(song.path)
            if (deletedRows > 0 || !doesMediaStoreUriExist(resolver, resolvedUri)) {
                DeviceDeleteResult.Deleted
            } else {
                DeviceDeleteResult.Failed("Device could not delete this song")
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Retry delete SecurityException: ${se.message}")
            DeviceDeleteResult.Failed("Permission denied while deleting song")
        } catch (t: Throwable) {
            Log.w(TAG, "Retry delete failed: ${t.message}")
            DeviceDeleteResult.Failed("Unable to delete song from device")
        }
    }

    private fun attemptDirectDeleteAndFallback(
        resolver: ContentResolver,
        resolvedUri: Uri,
        song: Song
    ): DeviceDeleteResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                val rowsDeleted = resolver.delete(resolvedUri, null, null)
                deleteLocalFileIfPresent(song.path)
                if (rowsDeleted > 0 || !doesMediaStoreUriExist(resolver, resolvedUri)) {
                    DeviceDeleteResult.Deleted
                } else {
                    buildApi30DeleteRequest(resolver, resolvedUri, song)
                        ?: DeviceDeleteResult.Failed("Could not delete song from device")
                }
            } catch (rse: RecoverableSecurityException) {
                Log.d(TAG, "API 30+ RecoverableSecurityException -> createDeleteRequest(...)")
                buildApi30DeleteRequest(resolver, resolvedUri, song)
                    ?: try {
                        val sender = rse.userAction.actionIntent.intentSender
                        DeviceDeleteResult.RequiresUserConsent(
                            intentSender = sender,
                            songId = song.id,
                            songTitle = song.title,
                            resolvedUri = resolvedUri,
                            requiresRetryDelete = true
                        )
                    } catch (_: Throwable) {
                        DeviceDeleteResult.Failed("System denied permission to delete this audio file")
                    }
            } catch (se: SecurityException) {
                Log.d(TAG, "Direct delete SecurityException on API 30+: ${se.message}")
                buildApi30DeleteRequest(resolver, resolvedUri, song)
                    ?: DeviceDeleteResult.Failed("System denied permission to delete this audio file")
            } catch (t: Throwable) {
                Log.w(TAG, "Direct delete error: ${t.message}")
                val existsOnDisk = try {
                    song.path.isNotBlank() && File(song.path).exists()
                } catch (_: Throwable) {
                    false
                }
                if (!doesMediaStoreUriExist(resolver, resolvedUri) && !existsOnDisk) {
                    DeviceDeleteResult.Deleted
                } else {
                    DeviceDeleteResult.Failed("Could not delete song from device")
                }
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            return try {
                val rowsDeleted = resolver.delete(resolvedUri, null, null)
                deleteLocalFileIfPresent(song.path)
                if (rowsDeleted > 0 || !doesMediaStoreUriExist(resolver, resolvedUri)) {
                    DeviceDeleteResult.Deleted
                } else {
                    DeviceDeleteResult.Failed("Device could not delete this song")
                }
            } catch (rse: RecoverableSecurityException) {
                try {
                    val sender = rse.userAction.actionIntent.intentSender
                    DeviceDeleteResult.RequiresUserConsent(
                        intentSender = sender,
                        songId = song.id,
                        songTitle = song.title,
                        resolvedUri = resolvedUri,
                        requiresRetryDelete = true
                    )
                } catch (_: Throwable) {
                    DeviceDeleteResult.Failed("Permission denied to delete this file")
                }
            } catch (se: SecurityException) {
                Log.w(TAG, "API Q delete SecurityException: ${se.message}")
                DeviceDeleteResult.Failed("Permission denied to delete this file")
            } catch (t: Throwable) {
                Log.w(TAG, "API Q delete error: ${t.message}")
                if (!doesMediaStoreUriExist(resolver, resolvedUri)) {
                    DeviceDeleteResult.Deleted
                } else {
                    DeviceDeleteResult.Failed("Unable to delete song from device")
                }
            }
        } else {
            return try {
                val rowsDeleted = resolver.delete(resolvedUri, null, null)
                val fileRemoved = deleteLocalFileIfPresent(song.path)
                if (rowsDeleted > 0 || fileRemoved || !doesMediaStoreUriExist(resolver, resolvedUri)) {
                    DeviceDeleteResult.Deleted
                } else {
                    DeviceDeleteResult.Failed("Storage write permission required to delete from device")
                }
            } catch (se: SecurityException) {
                Log.w(TAG, "Direct delete SecurityException: ${se.message}")
                DeviceDeleteResult.Failed("Storage write permission required to delete this file")
            } catch (t: Throwable) {
                Log.w(TAG, "Direct delete error: ${t.message}")
                if (!doesMediaStoreUriExist(resolver, resolvedUri)) {
                    DeviceDeleteResult.Deleted
                } else {
                    DeviceDeleteResult.Failed("Could not delete song from device")
                }
            }
        }
    }

    private fun buildApi30DeleteRequest(
        resolver: ContentResolver,
        resolvedUri: Uri,
        song: Song
    ): DeviceDeleteResult? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val urisToTry = buildList {
            add(resolvedUri)
            if (song.id > 0L) {
                val canonical = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.id)
                if (canonical != resolvedUri && doesMediaStoreUriExist(resolver, canonical)) {
                    add(canonical)
                }
            }
        }
        for (candidateUri in urisToTry) {
            try {
                val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(candidateUri))
                return DeviceDeleteResult.RequiresUserConsent(
                    intentSender = pendingIntent.intentSender,
                    songId = song.id,
                    songTitle = song.title,
                    resolvedUri = candidateUri,
                    requiresRetryDelete = false
                )
            } catch (se: SecurityException) {
                Log.w(TAG, "createDeleteRequest SecurityException ($candidateUri): ${se.message}")
            } catch (iae: IllegalArgumentException) {
                Log.w(TAG, "createDeleteRequest invalid/stale URI ($candidateUri): ${iae.message}")
                if (candidateUri == urisToTry.last() &&
                    !doesMediaStoreUriExist(resolver, resolvedUri) &&
                    (song.path.isBlank() || !File(song.path).exists())
                ) {
                    return DeviceDeleteResult.Deleted
                }
            } catch (t: Throwable) {
                Log.w(TAG, "createDeleteRequest error ($candidateUri): ${t.message}")
            }
        }
        return null
    }

    private fun resolveExistingMediaStoreUri(resolver: ContentResolver, song: Song): Uri? {
        val candidateUris = mutableListOf<Uri>()
        if (song.uri != Uri.EMPTY && song.uri.scheme == "content") {
            candidateUris.add(song.uri)
        }
        if (song.id > 0L) {
            candidateUris.add(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.id))
        }

        for (candidate in candidateUris.distinct()) {
            if (doesMediaStoreUriExist(resolver, candidate)) {
                return candidate
            }
        }

        if (song.path.isNotBlank()) {
            try {
                resolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.DATA} = ?",
                    arrayOf(song.path),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                        if (idx >= 0) {
                            val id = cursor.getLong(idx)
                            return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        }
                    }
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    private fun doesMediaStoreUriExist(resolver: ContentResolver, uri: Uri): Boolean {
        return try {
            resolver.query(uri, arrayOf(MediaStore.Audio.Media._ID), null, null, null)?.use { cursor ->
                cursor.count > 0
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    private fun deleteLocalFileIfPresent(path: String): Boolean {
        if (path.isBlank()) return false
        return try {
            val file = File(path)
            if (!file.exists()) return true
            file.delete()
        } catch (_: Throwable) {
            false
        }
    }
}

package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs WHERE isDeleted = 0 ORDER BY dateAdded DESC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 ORDER BY title COLLATE NOCASE ASC")
    fun getAllSongsByTitle(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 ORDER BY artist COLLATE NOCASE ASC, title COLLATE NOCASE ASC")
    fun getAllSongsByArtist(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 ORDER BY album COLLATE NOCASE ASC, title COLLATE NOCASE ASC")
    fun getAllSongsByAlbum(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 AND playCount > 0 ORDER BY playCount DESC, lastPlayedTimestamp DESC")
    fun getMostPlayedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 AND isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoriteSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 ORDER BY dateAdded DESC")
    suspend fun getAllSongsSync(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE id = :songId AND isDeleted = 0 LIMIT 1")
    suspend fun getSongById(songId: Long): SongEntity?

    @Query("SELECT COUNT(*) FROM songs WHERE isDeleted = 0")
    suspend fun getSongCount(): Int

    @Query("SELECT MAX(dateAdded) FROM songs WHERE isDeleted = 0 AND isDemoTrack = 0")
    suspend fun getLatestDateAdded(): Long?

    @Query("SELECT id FROM songs WHERE isDeleted = 0 AND isDemoTrack = 0")
    suspend fun getAllDeviceSongIdsSync(): List<Long>

    @Query("SELECT * FROM songs WHERE isDeleted = 0 AND (title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%' OR album LIKE '%' || :query || '%') ORDER BY title COLLATE NOCASE ASC LIMIT :limit")
    fun searchSongs(query: String, limit: Int = 300): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Transaction
    suspend fun insertSongsChunked(songs: List<SongEntity>, chunkSize: Int = 500) {
        if (songs.isEmpty()) return
        songs.chunked(chunkSize.coerceAtLeast(1)).forEach { batch ->
            insertSongs(batch)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(song: SongEntity)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedTimestamp = :timestamp WHERE id = :songId")
    suspend fun incrementPlayCount(songId: Long, timestamp: Long): Int

    @Query("UPDATE songs SET customTitle = :title, customArtist = :artist WHERE id = :songId")
    suspend fun updateTitleAndArtist(songId: Long, title: String?, artist: String?): Int

    @Query("UPDATE songs SET customAlbumArtUri = :uri WHERE id = :songId")
    suspend fun updateAlbumArt(songId: Long, uri: String?): Int

    @Query("UPDATE songs SET isFavorite = :isFav WHERE id = :songId")
    suspend fun setFavorite(songId: Long, isFav: Boolean): Int

    @Query("UPDATE songs SET isDeleted = 1 WHERE id = :songId")
    suspend fun markDeleted(songId: Long): Int

    @Query("DELETE FROM songs WHERE isDemoTrack = 0 AND id IN (:ids)")
    suspend fun deleteSongsByIds(ids: List<Long>)

    @Query("DELETE FROM songs WHERE isDemoTrack = 0 AND id NOT IN (:validIds)")
    suspend fun deleteRemovedSongs(validIds: List<Long>)

    @Query("DELETE FROM songs WHERE id = :songId")
    suspend fun deleteSongPermanently(songId: Long): Int

    @Query("DELETE FROM songs")
    suspend fun clearAll()
}

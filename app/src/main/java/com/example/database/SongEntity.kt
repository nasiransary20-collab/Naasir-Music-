package com.example.database

import android.net.Uri
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.Song

@Entity(
    tableName = "songs",
    indices = [
        Index(value = ["dateAdded"]),
        Index(value = ["title"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["albumId"]),
        Index(value = ["folder"]),
        Index(value = ["path"]),
        Index(value = ["playCount"]),
        Index(value = ["isFavorite"])
    ]
)
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: String,
    val albumArtUri: String?,
    val dateAdded: Long,
    val path: String = "",
    val isDemoTrack: Boolean = false,
    val genre: String = "Unknown Genre",
    val composer: String = "Unknown Composer",
    val albumArtist: String = "Unknown Artist",
    val folder: String = "Music",
    val albumId: Long = 0L,
    val playCount: Int = 0,
    val lastPlayedTimestamp: Long = 0L,
    val customTitle: String? = null,
    val customArtist: String? = null,
    val customAlbumArtUri: String? = null,
    val isDeleted: Boolean = false,
    val isFavorite: Boolean = false
) {
    val durationMs: Long
        get() = duration

    fun toSong(): Song {
        return Song(
            id = id,
            title = customTitle?.ifBlank { title } ?: title,
            artist = customArtist?.ifBlank { artist } ?: artist,
            album = album,
            durationMs = duration,
            uri = try { Uri.parse(uri) } catch (_: Throwable) { Uri.EMPTY },
            path = path,
            isDemoTrack = isDemoTrack,
            genre = genre,
            composer = composer,
            albumArtist = if (albumArtist.isNotBlank()) albumArtist else artist,
            folder = folder,
            albumId = albumId,
            dateAdded = dateAdded,
            customAlbumArtUri = customAlbumArtUri ?: albumArtUri,
            playCount = playCount
        )
    }

    companion object {
        fun fromSong(song: Song, isFavorite: Boolean = false): SongEntity {
            return SongEntity(
                id = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                duration = song.durationMs,
                uri = song.uri.toString(),
                albumArtUri = song.customAlbumArtUri ?: song.albumArtUri?.toString(),
                dateAdded = song.dateAdded,
                path = song.path,
                isDemoTrack = song.isDemoTrack,
                genre = song.genre,
                composer = song.composer,
                albumArtist = song.albumArtist,
                folder = song.folder,
                albumId = song.albumId,
                playCount = song.playCount,
                customAlbumArtUri = song.customAlbumArtUri,
                isFavorite = isFavorite
            )
        }
    }
}

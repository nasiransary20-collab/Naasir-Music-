package com.example.model

import android.content.ContentUris
import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val path: String = "",
    val isDemoTrack: Boolean = false,
    val genre: String = "Unknown Genre",
    val composer: String = "Unknown Composer",
    val albumArtist: String = "Unknown Artist",
    val folder: String = "Music",
    val albumId: Long = 0L,
    val dateAdded: Long = 0L,
    val customAlbumArtUri: String? = null,
    val playCount: Int = 0
) {
    val contentUri: Uri
        get() = uri

    val albumArtUri: Uri? by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (!customAlbumArtUri.isNullOrBlank()) {
            try {
                return@lazy Uri.parse(customAlbumArtUri)
            } catch (_: Throwable) {
            }
        }
        if (albumId > 0) {
            try {
                ContentUris.withAppendedId(MEDIA_STORE_ALBUM_ART_BASE_URI, albumId)
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    val formattedDuration: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        if (seconds < 10) "$minutes:0$seconds" else "$minutes:$seconds"
    }
}

private val MEDIA_STORE_ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")

enum class RepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class AutoRotateDirection(val displayName: String) {
    LEFT_TO_RIGHT("Left ➔ Right"),
    RIGHT_TO_LEFT("Right ➔ Left")
}

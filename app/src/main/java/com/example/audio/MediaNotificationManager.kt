package com.example.audio

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.model.RepeatMode
import com.example.storage.SettingsPreferencesManager
import java.io.File

/**
 * Clean Standard Android MediaStyle Notification Manager
 * Provides standard Android Media Notification player with standard actions (Shuffle, Previous, Play/Pause, Next, Repeat)
 * and no extra non-standard visual overlays.
 */
object MediaNotificationManager {

    private val artworkCacheLock = Any()
    @Volatile
    private var cachedArtworkKey: String? = null
    @Volatile
    private var cachedArtworkBitmap: Bitmap? = null

    const val NOTIFICATION_ID = 9101
    const val CHANNEL_ID = "naasir_music_playback_channel_v2"

    const val ACTION_PLAY_PAUSE = "com.example.audio.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.example.audio.ACTION_PREVIOUS"
    const val ACTION_STOP = "com.example.audio.ACTION_STOP"
    const val ACTION_UPDATE = "com.example.audio.ACTION_UPDATE"
    const val ACTION_UPDATE_THEME = "com.example.audio.ACTION_UPDATE_THEME"
    const val ACTION_TOGGLE_SHUFFLE = "com.example.audio.ACTION_TOGGLE_SHUFFLE"
    const val ACTION_TOGGLE_REPEAT = "com.example.audio.ACTION_TOGGLE_REPEAT"
    const val ACTION_SEEK_TO = "com.example.audio.ACTION_SEEK_TO"
    const val EXTRA_SEEK_POSITION = "extra_seek_position"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                CHANNEL_ID,
                "Naasir Music Playback",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Naasir Music Pro background playback & media controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            }
            val manager = context.getSystemService(android.app.NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    /**
     * Builds a standard Android MediaStyle Notification Player.
     */
    fun buildNotification(
        context: Context,
        title: String,
        artist: String,
        album: String,
        uriString: String?,
        albumArtUriString: String? = null,
        songPath: String? = null,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: RepeatMode,
        themeAccentColor: Int = 0,
        isEdgeLightingEnabled: Boolean = false,
        isNotificationEdgeLightingEnabled: Boolean = false,
        mediaSession: MediaSessionCompat?,
        useSystemMediaNotification: Boolean = true,
        allowBlockingArtworkLoad: Boolean = true
    ): Notification {
        // 1. PendingIntents
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseIntent = Intent(context, MediaPlaybackService::class.java).apply { action = ACTION_PLAY_PAUSE }
        val playPausePendingIntent = PendingIntent.getService(
            context, 101, playPauseIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val prevIntent = Intent(context, MediaPlaybackService::class.java).apply { action = ACTION_PREVIOUS }
        val prevPendingIntent = PendingIntent.getService(
            context, 102, prevIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val nextIntent = Intent(context, MediaPlaybackService::class.java).apply { action = ACTION_NEXT }
        val nextPendingIntent = PendingIntent.getService(
            context, 103, nextIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val shuffleIntent = Intent(context, MediaPlaybackService::class.java).apply { action = ACTION_TOGGLE_SHUFFLE }
        val shufflePendingIntent = PendingIntent.getService(
            context, 104, shuffleIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val repeatIntent = Intent(context, MediaPlaybackService::class.java).apply { action = ACTION_TOGGLE_REPEAT }
        val repeatPendingIntent = PendingIntent.getService(
            context, 105, repeatIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 2. Load clean standard album artwork, or use non-blocking cache/fallback on Main thread
        val cacheKey = "${albumArtUriString ?: ""}|${songPath ?: ""}|${uriString ?: ""}"
        val realArtworkBitmap = if (allowBlockingArtworkLoad) {
            loadArtworkBitmap(
                context = context,
                albumArtUriString = albumArtUriString,
                audioUriString = uriString,
                filePath = songPath
            )
        } else {
            synchronized(artworkCacheLock) {
                cachedArtworkBitmap?.takeIf { cachedArtworkKey == cacheKey && !it.isRecycled }
            }
        }
        val artworkBitmap = realArtworkBitmap?.takeIf { !it.isRecycled }
            ?: createThemedFallbackArtworkBitmap(context, themeAccentColor)

        // 3. Shuffle & Repeat vector drawables for clear on/off visual state
        val shuffleDrawableRes = if (shuffleEnabled) R.drawable.ic_shuffle_on else R.drawable.ic_shuffle_off
        val repeatDrawableRes = if (repeatMode != RepeatMode.OFF) R.drawable.ic_repeat_on else R.drawable.ic_repeat_off

        // 4. Update MediaSessionCompat state & metadata for system-wide lockscreen/status-bar integration
        if (mediaSession != null) {
            try {
                val stateActions = PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO or
                        PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE or
                        PlaybackStateCompat.ACTION_SET_REPEAT_MODE or
                        PlaybackStateCompat.ACTION_STOP

                val customShuffle = PlaybackStateCompat.CustomAction.Builder(
                    ACTION_TOGGLE_SHUFFLE,
                    if (shuffleEnabled) "Shuffle On" else "Shuffle Off",
                    shuffleDrawableRes
                ).build()
                val customRepeat = PlaybackStateCompat.CustomAction.Builder(
                    ACTION_TOGGLE_REPEAT,
                    when (repeatMode) {
                        RepeatMode.ONE -> "Repeat One"
                        RepeatMode.ALL -> "Repeat All"
                        RepeatMode.OFF -> "Repeat Off"
                    },
                    repeatDrawableRes
                ).build()

                val playbackState = PlaybackStateCompat.Builder()
                    .setActions(stateActions)
                    .addCustomAction(customShuffle)
                    .addCustomAction(customRepeat)
                    .setState(
                        if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                        positionMs,
                        if (isPlaying) 1.0f else 0.0f
                    )
                    .build()
                mediaSession.setPlaybackState(playbackState)

                mediaSession.setShuffleMode(
                    if (shuffleEnabled) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE
                )
                mediaSession.setRepeatMode(
                    when (repeatMode) {
                        RepeatMode.ONE -> PlaybackStateCompat.REPEAT_MODE_ONE
                        RepeatMode.ALL -> PlaybackStateCompat.REPEAT_MODE_ALL
                        RepeatMode.OFF -> PlaybackStateCompat.REPEAT_MODE_NONE
                    }
                )

                val metadataBuilder = MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)

                if (artworkBitmap != null && !artworkBitmap.isRecycled) {
                    metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artworkBitmap)
                    metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, artworkBitmap)
                }
                mediaSession.setMetadata(metadataBuilder.build())
            } catch (_: Throwable) {}
        }

        // 5. Standard Media Notification Actions
        val shuffleAction = NotificationCompat.Action(
            shuffleDrawableRes,
            if (shuffleEnabled) "Shuffle On" else "Shuffle Off",
            shufflePendingIntent
        )

        val prevAction = NotificationCompat.Action(
            R.drawable.ic_skip_previous,
            "Previous",
            prevPendingIntent
        )

        val playPauseAction = NotificationCompat.Action(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow,
            if (isPlaying) "Pause" else "Play",
            playPausePendingIntent
        )

        val nextAction = NotificationCompat.Action(
            R.drawable.ic_skip_next,
            "Next",
            nextPendingIntent
        )

        val repeatAction = NotificationCompat.Action(
            repeatDrawableRes,
            when (repeatMode) {
                RepeatMode.ONE -> "Repeat One"
                RepeatMode.ALL -> "Repeat All"
                RepeatMode.OFF -> "Repeat Off"
            },
            repeatPendingIntent
        )

        // 6. Standard MediaStyle layout: compact view displays indices 1 (prev), 2 (play/pause), 3 (next)
        val mediaStyle: androidx.media.app.NotificationCompat.MediaStyle = androidx.media.app.NotificationCompat.MediaStyle()
        if (mediaSession != null) {
            mediaStyle.setMediaSession(mediaSession.sessionToken)
        }
        mediaStyle.setShowActionsInCompactView(1, 2, 3)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play_arrow)
            .setContentTitle(title)
            .setContentText(if (album.isNotBlank()) "$artist • $album" else artist)
            .setSubText("Naasir Music")
            .setContentIntent(openAppPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setStyle(mediaStyle)
            .setOngoing(isPlaying)
            .addAction(shuffleAction)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(repeatAction)

        if (artworkBitmap != null) {
            builder.setLargeIcon(artworkBitmap)
        }

        return builder.build()
    }

    /**
     * Generates a crisp 256x256 theme-tinted fallback artwork bitmap featuring the reference eighth-note emblem
     * whenever a song does not have embedded or MediaStore album art.
     */
    fun createThemedFallbackArtworkBitmap(context: Context, forcedAccentColor: Int = 0): Bitmap? {
        return try {
            val size = 256
            val theme = SettingsPreferencesManager(context).loadTheme()
            val accentArgb = if (forcedAccentColor != 0) forcedAccentColor else theme.primaryColorInt

            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val rawDrawable = ContextCompat.getDrawable(context, R.drawable.ic_music_note_fallback)
            if (rawDrawable != null) {
                val wrapped = DrawableCompat.wrap(rawDrawable.mutate())
                DrawableCompat.setTint(wrapped, accentArgb)
                val pad = (size * 0.14f).toInt()
                wrapped.setBounds(pad, pad, size - pad, size - pad)
                wrapped.draw(canvas)
            }
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Rejects degenerate 1x1 or solid-black/empty placeholder bitmaps returned by some MediaStore providers.
     */
    private fun isValidArtworkBitmap(bmp: Bitmap?): Boolean {
        if (bmp == null || bmp.width <= 4 || bmp.height <= 4) return false
        return try {
            val samplePoints = listOf(
                bmp.getPixel(bmp.width / 2, bmp.height / 2),
                bmp.getPixel(bmp.width / 4, bmp.height / 4),
                bmp.getPixel((bmp.width * 3) / 4, bmp.height / 4),
                bmp.getPixel(bmp.width / 4, (bmp.height * 3) / 4),
                bmp.getPixel((bmp.width * 3) / 4, (bmp.height * 3) / 4)
            )
            samplePoints.any { px ->
                val a = Color.alpha(px)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                a > 16 && (r > 10 || g > 10 || b > 10)
            }
        } catch (_: Throwable) {
            true
        }
    }

    private fun cacheLoadedArtwork(cacheKey: String, bitmap: Bitmap) {
        synchronized(artworkCacheLock) {
            cachedArtworkKey = cacheKey
            cachedArtworkBitmap = bitmap
        }
    }

    /**
     * Loads real embedded/MediaStore album artwork, or returns null when the track has no artwork
     * so callers can render the active theme-colored eighth-note fallback cleanly.
     */
    fun loadArtworkBitmap(
        context: Context,
        albumArtUriString: String?,
        audioUriString: String?,
        filePath: String?
    ): Bitmap? {
        val cacheKey = "${albumArtUriString ?: ""}|${filePath ?: ""}|${audioUriString ?: ""}"
        synchronized(artworkCacheLock) {
            val cached = cachedArtworkBitmap
            if (cachedArtworkKey == cacheKey && cached != null && !cached.isRecycled) {
                return cached
            }
        }

        val targetSize = 256

        // 1. Try albumArtUriString from MediaStore / local storage
        if (!albumArtUriString.isNullOrBlank()) {
            try {
                val uri = Uri.parse(albumArtUriString)
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
                if (options.outWidth > 4 && options.outHeight > 4) {
                    var sample = 1
                    while (options.outWidth / (sample * 2) >= targetSize && options.outHeight / (sample * 2) >= targetSize) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    }
                    if (raw != null && isValidArtworkBitmap(raw)) {
                        val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
                        if (scaled !== raw) raw.recycle()
                        cacheLoadedArtwork(cacheKey, scaled)
                        return scaled
                    } else {
                        raw?.recycle()
                    }
                }
            } catch (_: Throwable) {}
        }

        // 2. Try MediaMetadataRetriever embedded picture from audio file (skip for WAV or files without embedded image)
        val isWav = filePath?.endsWith(".wav", ignoreCase = true) == true ||
                audioUriString?.endsWith(".wav", ignoreCase = true) == true ||
                audioUriString?.contains(".wav", ignoreCase = true) == true

        if (!isWav) {
            var mmr: MediaMetadataRetriever? = null
            try {
                mmr = MediaMetadataRetriever()
                var dataSourceSet = false
                if (!filePath.isNullOrBlank() && File(filePath).exists()) {
                    mmr.setDataSource(filePath)
                    dataSourceSet = true
                } else if (!audioUriString.isNullOrBlank()) {
                    mmr.setDataSource(context, Uri.parse(audioUriString))
                    dataSourceSet = true
                }
                if (dataSourceSet) {
                    val hasImage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_IMAGE) == "yes"
                    } else {
                        val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                        mime != null && !mime.startsWith("audio/x-wav")
                    }
                    if (hasImage) {
                        val picture = mmr.embeddedPicture
                        if (picture != null) {
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(picture, 0, picture.size, bounds)
                            var sample = 1
                            if (bounds.outWidth > 4 && bounds.outHeight > 4) {
                                while (bounds.outWidth / (sample * 2) >= targetSize && bounds.outHeight / (sample * 2) >= targetSize) {
                                    sample *= 2
                                }
                            }
                            val decodeOpts = BitmapFactory.Options().apply {
                                inSampleSize = sample
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            }
                            val raw = BitmapFactory.decodeByteArray(picture, 0, picture.size, decodeOpts)
                            if (raw != null && isValidArtworkBitmap(raw)) {
                                val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
                                if (scaled !== raw) raw.recycle()
                                cacheLoadedArtwork(cacheKey, scaled)
                                return scaled
                            } else {
                                raw?.recycle()
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    mmr?.release()
                } catch (_: Throwable) {}
            }
        }

        // 3. Try ContentResolver loadThumbnail on API 29+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !audioUriString.isNullOrBlank()) {
            try {
                val bmp = context.contentResolver.loadThumbnail(
                    Uri.parse(audioUriString),
                    android.util.Size(targetSize, targetSize),
                    null
                )
                if (isValidArtworkBitmap(bmp)) {
                    val scaled = Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
                    if (scaled !== bmp) bmp.recycle()
                    cacheLoadedArtwork(cacheKey, scaled)
                    return scaled
                } else {
                    bmp.recycle()
                }
            } catch (_: Throwable) {}
        }

        // No real artwork found -> return null so UI & notification render the theme-colored eighth-note fallback
        return null
    }
}

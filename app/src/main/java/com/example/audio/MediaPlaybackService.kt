package com.example.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.support.v4.media.session.MediaSessionCompat
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.media.session.MediaButtonReceiver
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.storage.SettingsPreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaPlaybackService : Service() {

    companion object {
        private const val TAG = "MediaPlaybackService"
        const val NOTIFICATION_ID = MediaNotificationManager.NOTIFICATION_ID
        const val CHANNEL_ID = MediaNotificationManager.CHANNEL_ID

        const val ACTION_PLAY_PAUSE = MediaNotificationManager.ACTION_PLAY_PAUSE
        const val ACTION_NEXT = MediaNotificationManager.ACTION_NEXT
        const val ACTION_PREVIOUS = MediaNotificationManager.ACTION_PREVIOUS
        const val ACTION_STOP = MediaNotificationManager.ACTION_STOP
        const val ACTION_UPDATE = MediaNotificationManager.ACTION_UPDATE
        const val ACTION_UPDATE_THEME = MediaNotificationManager.ACTION_UPDATE_THEME
        const val ACTION_TOGGLE_SHUFFLE = MediaNotificationManager.ACTION_TOGGLE_SHUFFLE
        const val ACTION_TOGGLE_REPEAT = MediaNotificationManager.ACTION_TOGGLE_REPEAT
        const val ACTION_SEEK_TO = MediaNotificationManager.ACTION_SEEK_TO
        const val EXTRA_SEEK_POSITION = MediaNotificationManager.EXTRA_SEEK_POSITION

        const val EXTRA_SONG_TITLE = "extra_song_title"
        const val EXTRA_SONG_ARTIST = "extra_song_artist"
        const val EXTRA_SONG_ALBUM = "extra_song_album"
        const val EXTRA_SONG_URI = "extra_song_uri"
        const val EXTRA_SONG_ALBUM_ART_URI = "extra_song_album_art_uri"
        const val EXTRA_SONG_PATH = "extra_song_path"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_SHUFFLE_ENABLED = "extra_shuffle_enabled"
        const val EXTRA_REPEAT_MODE = "extra_repeat_mode"
        const val EXTRA_THEME_ACCENT_COLOR = "extra_theme_accent_color"

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        @Volatile
        var isForegroundActive: Boolean = false
            private set

        @Volatile
        private var hasPendingStart: Boolean = false

        @Volatile
        private var stopRequested: Boolean = false

        fun startOrUpdate(
            context: Context,
            song: Song,
            isPlaying: Boolean,
            positionMs: Long = 0L,
            durationMs: Long = song.durationMs
        ) {
            try {
                val playerState = AudioPlayerManager.instance?.state?.value
                val prefs = SettingsPreferencesManager(context)
                val themeAccent = prefs.loadTheme().primaryColorInt
                val intent = Intent(context, MediaPlaybackService::class.java).apply {
                    action = ACTION_UPDATE
                    putExtra(EXTRA_SONG_TITLE, song.title)
                    putExtra(EXTRA_SONG_ARTIST, song.artist)
                    putExtra(EXTRA_SONG_ALBUM, song.album)
                    putExtra(EXTRA_SONG_URI, song.uri.toString())
                    putExtra(EXTRA_SONG_ALBUM_ART_URI, song.albumArtUri?.toString())
                    putExtra(EXTRA_SONG_PATH, song.path)
                    putExtra(EXTRA_IS_PLAYING, isPlaying)
                    putExtra(EXTRA_POSITION_MS, positionMs)
                    putExtra(EXTRA_DURATION_MS, durationMs)
                    putExtra(EXTRA_SHUFFLE_ENABLED, playerState?.shuffleEnabled ?: false)
                    putExtra(EXTRA_REPEAT_MODE, (playerState?.repeatMode ?: RepeatMode.OFF).name)
                    putExtra(EXTRA_THEME_ACCENT_COLOR, themeAccent)
                }

                if (isServiceRunning && isForegroundActive) {
                    try {
                        stopRequested = false
                        context.startService(intent)
                        return
                    } catch (_: Throwable) {
                        isServiceRunning = false
                        isForegroundActive = false
                    }
                }

                if (!isPlaying) {
                    return
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (!FloatingPlayerService.isAppInForeground) {
                        Log.w(TAG, "startOrUpdate skipped: app is in background and FGS not active")
                        return
                    }
                    stopRequested = false
                    hasPendingStart = true
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    stopRequested = false
                    hasPendingStart = true
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                hasPendingStart = false
                Log.w(TAG, "startOrUpdate skipped safely: ${t.message}")
            }
        }

        fun stop(context: Context) {
            if (!isServiceRunning && !isForegroundActive && !hasPendingStart) return
            try {
                stopRequested = true
                hasPendingStart = false
                isServiceRunning = false
                isForegroundActive = false
                context.stopService(Intent(context, MediaPlaybackService::class.java))
            } catch (t: Throwable) {
                Log.w(TAG, "stop service failed safely: ${t.message}")
            }
        }

        fun updateNotificationTheme(context: Context, accentColor: Int? = null) {
            if (!isServiceRunning || !isForegroundActive) return
            try {
                val intent = Intent(context, MediaPlaybackService::class.java).apply {
                    action = ACTION_UPDATE_THEME
                    if (accentColor != null) {
                        putExtra(EXTRA_THEME_ACCENT_COLOR, accentColor)
                    }
                }
                context.startService(intent)
            } catch (_: Throwable) {}
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaSession: MediaSessionCompat? = null
    private val twsQuadTapDetector = TwsQuadTapDetector()
    private var artworkLoadJob: Job? = null
    private var noisyReceiverRegistered = false
    @Volatile
    private var hasEnteredForeground = false

    private var currentTitle: String = "Naasir Music"
    private var currentArtist: String = "Naasir Audio"
    private var currentAlbum: String = ""
    private var currentUriString: String? = null
    private var currentAlbumArtUriString: String? = null
    private var currentSongPath: String? = null
    private var currentIsPlaying: Boolean = false
    private var currentPositionMs: Long = 0L
    private var currentDurationMs: Long = 0L
    private var currentShuffleEnabled: Boolean = false
    private var currentRepeatMode: RepeatMode = RepeatMode.OFF
    private var currentThemeAccentColor: Int = 0

    private val notificationRelevantKeys = setOf(
        "key_selected_theme",
        "key_theme_palette_id",
        "key_custom_theme_enabled",
        "key_custom_color_map",
        "key_edge_enabled",
        "key_edge_notification_border",
        "key_use_system_media_notification",
        "key_notification_controls"
    )

    private val prefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (isServiceRunning && hasEnteredForeground && (key == null || key in notificationRelevantKeys)) {
            mainHandler.post {
                if (isServiceRunning && hasEnteredForeground) {
                    updateNotification(allowAsyncArtworkRefresh = false)
                }
            }
        }
    }

    private val noisyAudioReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                val autoPauseHeadset = try {
                    SettingsPreferencesManager(applicationContext).loadAutoPauseHeadset()
                } catch (_: Throwable) {
                    true
                }
                Log.d(TAG, "MediaPlaybackService: ACTION_AUDIO_BECOMING_NOISY received. autoPauseHeadset=$autoPauseHeadset")
                if (autoPauseHeadset) {
                    AudioPlayerManager.instance?.pause()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        hasPendingStart = false
        hasEnteredForeground = false
        isForegroundActive = false
        MediaNotificationManager.createNotificationChannel(applicationContext)
        initMediaSession()
        registerNoisyReceiver()

        try {
            getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(prefChangeListener)
        } catch (_: Throwable) {}

        val player = AudioPlayerManager.instance
        if (player != null) {
            serviceScope.launch {
                player.state
                    .let { stateFlow ->
                        kotlinx.coroutines.flow.FlowCollector<PlayerState> { s ->
                            val song = s.currentSong
                            if (song != null) {
                                currentTitle = song.title
                                currentArtist = song.artist
                                currentAlbum = song.album
                                currentUriString = song.uri.toString()
                                currentAlbumArtUriString = song.albumArtUri?.toString()
                                currentSongPath = song.path
                                currentIsPlaying = s.isPlaying
                                currentPositionMs = s.currentPositionMs
                                currentDurationMs = s.durationMs
                                currentShuffleEnabled = s.shuffleEnabled
                                currentRepeatMode = s.repeatMode
                                if (isServiceRunning && hasEnteredForeground) {
                                    updateNotification(allowAsyncArtworkRefresh = true)
                                }
                            }
                        }.let { collector ->
                            stateFlow
                                .let {
                                    var prevKey = ""
                                    it.collect { s ->
                                        val key = "${s.currentSong?.id}|${s.isPlaying}|${s.shuffleEnabled}|${s.repeatMode}"
                                        if (key != prevKey) {
                                            prevKey = key
                                            collector.emit(s)
                                        }
                                    }
                                }
                        }
                    }
            }
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(noisyAudioReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(noisyAudioReceiver, filter)
            }
            noisyReceiverRegistered = true
            Log.d(TAG, "MediaPlaybackService: Registered ACTION_AUDIO_BECOMING_NOISY receiver")
        } catch (_: Throwable) {}
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        try {
            unregisterReceiver(noisyAudioReceiver)
            noisyReceiverRegistered = false
            Log.d(TAG, "MediaPlaybackService: Unregistered ACTION_AUDIO_BECOMING_NOISY receiver")
        } catch (_: Throwable) {}
    }

    private fun initMediaSession() {
        val mbrComponent = ComponentName(this, MediaButtonReceiver::class.java)
        val mbrIntent = Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(mbrComponent)
        val mbrPendingIntent = PendingIntent.getBroadcast(
            this,
            0,
            mbrIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSessionCompat(this, "NaasirMusicMediaSession", mbrComponent, mbrPendingIntent).apply {
            setCallback(object : MediaSessionCompat.Callback() {
                private fun activateRepeatOneFromTws(restorePlaying: Boolean) {
                    val player = AudioPlayerManager.instance ?: return
                    player.enableRepeatOne()
                    if (restorePlaying) {
                        player.play()
                    } else {
                        player.pause()
                    }
                    Log.d(TAG, "TWS 4x tap detected -> Repeat 1 enabled (restorePlaying=$restorePlaying)")
                    serviceScope.launch {
                        delay(80L)
                        if (restorePlaying) {
                            player.play()
                        }
                        withContext(Dispatchers.Main) {
                            try {
                                Toast.makeText(applicationContext, "Repeat 1 Enabled", Toast.LENGTH_SHORT).show()
                            } catch (_: Throwable) {}
                        }
                    }
                }

                override fun onMediaButtonEvent(mediaButtonEvent: Intent?): Boolean {
                    val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaButtonEvent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonEvent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                        when (keyEvent.keyCode) {
                            KeyEvent.KEYCODE_HEADSETHOOK,
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                val connected = TwsAudioDeviceHelper.isExternalHeadsetOrTwsConnected(applicationContext)
                                val currentlyPlaying = AudioPlayerManager.instance?.state?.value?.isPlaying == true
                                val result = twsQuadTapDetector.registerTap(
                                    isExternalAudioConnected = connected,
                                    currentlyPlaying = currentlyPlaying
                                )
                                if (result.triggered) {
                                    activateRepeatOneFromTws(result.restorePlayingState)
                                    return true
                                }
                            }
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonEvent)
                }

                override fun onPlay() {
                    AudioPlayerManager.instance?.play()
                }

                override fun onPause() {
                    AudioPlayerManager.instance?.pause()
                }

                override fun onSkipToNext() {
                    AudioPlayerManager.instance?.playNext()
                }

                override fun onSkipToPrevious() {
                    AudioPlayerManager.instance?.playPrevious()
                }

                override fun onSeekTo(pos: Long) {
                    AudioPlayerManager.instance?.seekTo(pos)
                }

                override fun onSetRepeatMode(repeatMode: Int) {
                    val mapped = when (repeatMode) {
                        android.support.v4.media.session.PlaybackStateCompat.REPEAT_MODE_ONE -> RepeatMode.ONE
                        android.support.v4.media.session.PlaybackStateCompat.REPEAT_MODE_ALL,
                        android.support.v4.media.session.PlaybackStateCompat.REPEAT_MODE_GROUP -> RepeatMode.ALL
                        else -> RepeatMode.OFF
                    }
                    AudioPlayerManager.instance?.setRepeatMode(mapped)
                }

                override fun onSetShuffleMode(shuffleMode: Int) {
                    val target = shuffleMode != android.support.v4.media.session.PlaybackStateCompat.SHUFFLE_MODE_NONE
                    val player = AudioPlayerManager.instance ?: return
                    if (player.state.value.shuffleEnabled != target) {
                        player.toggleShuffle()
                    }
                }

                override fun onStop() {
                    stopSelfSafely()
                }

                override fun onCustomAction(action: String?, extras: Bundle?) {
                    when (action) {
                        ACTION_TOGGLE_SHUFFLE -> AudioPlayerManager.instance?.toggleShuffle()
                        ACTION_TOGGLE_REPEAT -> AudioPlayerManager.instance?.cycleRepeatMode()
                    }
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        hasPendingStart = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !hasEnteredForeground) {
            if (!postForegroundSafe(buildNonBlockingNotification())) {
                return START_NOT_STICKY
            }
        }

        if (stopRequested) {
            stopRequested = false
            stopSelfSafely()
            return START_NOT_STICKY
        }

        if (intent == null) {
            if (!isServiceRunning || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !hasEnteredForeground)) {
                stopSelfSafely()
            }
            return START_NOT_STICKY
        }

        if (intent.action == Intent.ACTION_MEDIA_BUTTON) {
            if (!hasEnteredForeground && !postForegroundSafe(buildNonBlockingNotification())) {
                return START_NOT_STICKY
            }
            try {
                MediaButtonReceiver.handleIntent(mediaSession, intent)
            } catch (t: Throwable) {
                Log.w(TAG, "Error forwarding ACTION_MEDIA_BUTTON: ${t.message}")
            }
            return START_NOT_STICKY
        }

        when (intent.action) {
            ACTION_STOP -> {
                stopSelfSafely()
                return START_NOT_STICKY
            }
            ACTION_PLAY_PAUSE -> {
                AudioPlayerManager.instance?.togglePlayPause()
                updateNotification(allowAsyncArtworkRefresh = false)
            }
            ACTION_NEXT -> {
                AudioPlayerManager.instance?.playNext()
                updateNotification(allowAsyncArtworkRefresh = true)
            }
            ACTION_PREVIOUS -> {
                AudioPlayerManager.instance?.playPrevious()
                updateNotification(allowAsyncArtworkRefresh = true)
            }
            ACTION_TOGGLE_SHUFFLE -> {
                AudioPlayerManager.instance?.toggleShuffle()
                updateNotification(allowAsyncArtworkRefresh = false)
            }
            ACTION_TOGGLE_REPEAT -> {
                AudioPlayerManager.instance?.cycleRepeatMode()
                updateNotification(allowAsyncArtworkRefresh = false)
            }
            ACTION_SEEK_TO -> {
                val seekPos = intent.getLongExtra(EXTRA_SEEK_POSITION, 0L)
                AudioPlayerManager.instance?.seekTo(seekPos)
                currentPositionMs = seekPos
                updateNotification(allowAsyncArtworkRefresh = false)
            }
            ACTION_UPDATE_THEME -> {
                if (intent.hasExtra(EXTRA_THEME_ACCENT_COLOR)) {
                    currentThemeAccentColor = intent.getIntExtra(EXTRA_THEME_ACCENT_COLOR, 0)
                }
                updateNotification(allowAsyncArtworkRefresh = false)
            }
            ACTION_UPDATE, null -> {
                intent.getStringExtra(EXTRA_SONG_TITLE)?.let { currentTitle = it }
                intent.getStringExtra(EXTRA_SONG_ARTIST)?.let { currentArtist = it }
                intent.getStringExtra(EXTRA_SONG_ALBUM)?.let { currentAlbum = it }
                if (intent.hasExtra(EXTRA_SONG_URI)) {
                    currentUriString = intent.getStringExtra(EXTRA_SONG_URI)
                }
                if (intent.hasExtra(EXTRA_SONG_ALBUM_ART_URI)) {
                    currentAlbumArtUriString = intent.getStringExtra(EXTRA_SONG_ALBUM_ART_URI)
                }
                if (intent.hasExtra(EXTRA_SONG_PATH)) {
                    currentSongPath = intent.getStringExtra(EXTRA_SONG_PATH)
                }
                if (intent.hasExtra(EXTRA_IS_PLAYING)) {
                    currentIsPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                }
                if (intent.hasExtra(EXTRA_POSITION_MS)) {
                    currentPositionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L)
                }
                if (intent.hasExtra(EXTRA_DURATION_MS)) {
                    currentDurationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                }
                if (intent.hasExtra(EXTRA_SHUFFLE_ENABLED)) {
                    currentShuffleEnabled = intent.getBooleanExtra(EXTRA_SHUFFLE_ENABLED, false)
                }
                intent.getStringExtra(EXTRA_REPEAT_MODE)?.let { rep ->
                    currentRepeatMode = try {
                        RepeatMode.valueOf(rep)
                    } catch (_: Throwable) {
                        RepeatMode.OFF
                    }
                }
                if (intent.hasExtra(EXTRA_THEME_ACCENT_COLOR)) {
                    currentThemeAccentColor = intent.getIntExtra(EXTRA_THEME_ACCENT_COLOR, 0)
                }
                if (stopRequested || (!isServiceRunning && !currentIsPlaying)) {
                    stopRequested = false
                    stopSelfSafely()
                    return START_NOT_STICKY
                }
                isServiceRunning = true
                updateNotification(allowAsyncArtworkRefresh = true)
            }
        }
        if (stopRequested || (!isServiceRunning && !currentIsPlaying) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !hasEnteredForeground)
        ) {
            stopRequested = false
            stopSelfSafely()
        }
        return START_NOT_STICKY
    }

    private fun buildNonBlockingNotification(): Notification {
        val prefs = try {
            SettingsPreferencesManager(applicationContext)
        } catch (_: Throwable) {
            null
        }
        val edge = try {
            prefs?.loadEdgeLighting()
        } catch (_: Throwable) {
            null
        }
        val useSystem = try {
            prefs?.loadUseSystemMediaNotification() ?: true
        } catch (_: Throwable) {
            true
        }
        return MediaNotificationManager.buildNotification(
            context = applicationContext,
            title = currentTitle,
            artist = currentArtist,
            album = currentAlbum,
            uriString = currentUriString,
            albumArtUriString = currentAlbumArtUriString,
            songPath = currentSongPath,
            isPlaying = currentIsPlaying,
            positionMs = currentPositionMs,
            durationMs = currentDurationMs,
            shuffleEnabled = currentShuffleEnabled,
            repeatMode = currentRepeatMode,
            themeAccentColor = currentThemeAccentColor,
            isEdgeLightingEnabled = edge?.isEnabled ?: false,
            isNotificationEdgeLightingEnabled = edge?.isNotificationBorderEnabled ?: false,
            mediaSession = mediaSession,
            useSystemMediaNotification = useSystem,
            allowBlockingArtworkLoad = false
        )
    }

    private fun updateNotification(allowAsyncArtworkRefresh: Boolean) {
        if (!isServiceRunning) {
            return
        }
        val notification = buildNonBlockingNotification()
        if (!postForegroundSafe(notification)) {
            return
        }

        if (allowAsyncArtworkRefresh) {
            val expectedKey = "${currentAlbumArtUriString ?: ""}|${currentSongPath ?: ""}|${currentUriString ?: ""}"
            artworkLoadJob?.cancel()
            artworkLoadJob = serviceScope.launch(Dispatchers.IO) {
                val loaded = try {
                    MediaNotificationManager.loadArtworkBitmap(
                        context = applicationContext,
                        albumArtUriString = currentAlbumArtUriString,
                        audioUriString = currentUriString,
                        filePath = currentSongPath
                    )
                } catch (_: Throwable) {
                    null
                }
                if (loaded != null && isServiceRunning && hasEnteredForeground) {
                    val curKey = "${currentAlbumArtUriString ?: ""}|${currentSongPath ?: ""}|${currentUriString ?: ""}"
                    if (curKey == expectedKey) {
                        withContext(Dispatchers.Main.immediate) {
                            if (isServiceRunning && hasEnteredForeground) {
                                postForegroundSafe(buildNonBlockingNotification())
                            }
                        }
                    }
                }
            }
        }
    }

    private fun postForegroundSafe(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            hasEnteredForeground = true
            isForegroundActive = true
            true
        } catch (t: Throwable) {
            Log.w(TAG, "startForeground failed safely: ${t.message}")
            hasEnteredForeground = false
            isForegroundActive = false
            stopSelfSafely()
            false
        }
    }

    private fun stopSelfSafely() {
        isServiceRunning = false
        hasPendingStart = false
        stopRequested = false
        hasEnteredForeground = false
        isForegroundActive = false
        artworkLoadJob?.cancel()
        try {
            VolumeOverlayManager.getInstance(applicationContext).dismissImmediate()
        } catch (_: Throwable) {}
        try {
            if (!FloatingPlayerService.isPreviewMode) {
                FloatingPlayerService.stop(applicationContext)
            }
        } catch (_: Throwable) {}
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {}
        try {
            val nm = getSystemService(android.app.NotificationManager::class.java)
            nm?.cancel(NOTIFICATION_ID)
        } catch (_: Throwable) {}
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        try {
            AudioPlayerManager.instance?.saveCurrentPlaybackState(syncCommit = true)
        } catch (_: Throwable) {}
        if (AudioPlayerManager.instance?.state?.value?.isPlaying != true) {
            stopSelfSafely()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            AudioPlayerManager.instance?.saveCurrentPlaybackState(syncCommit = true)
        } catch (_: Throwable) {}
        isServiceRunning = false
        hasPendingStart = false
        stopRequested = false
        hasEnteredForeground = false
        isForegroundActive = false
        artworkLoadJob?.cancel()
        unregisterNoisyReceiver()
        try {
            getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(prefChangeListener)
        } catch (_: Throwable) {}
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (_: Throwable) {}
        mediaSession = null
        try {
            serviceScope.cancel()
        } catch (_: Throwable) {}
    }
}

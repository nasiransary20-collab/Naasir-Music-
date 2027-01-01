package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import com.example.model.AcousticSpace
import com.example.model.AudioFxState
import com.example.model.AutoRotateDirection
import com.example.model.EqPreset
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.storage.SettingsPreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

data class OrbitTelemetry(
    val angleDegrees: Float = 0.0f,
    val panValue: Float = 0.0f
)

data class PlayerState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val smartShuffleEnabled: Boolean = true,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val appVolume: Float = 1.0f,
    // 360° Rotation Spatial Controls (Defaults to OFF so playback is unaltered until enabled)
    val autoRotateEnabled: Boolean = false,
    val autoRotateSpeedSec: Float = 6.0f, // seconds per full 360 circle
    val rotationSpeedMultiplier: Float = 1.0f, // 0.1x to 5.0x
    val autoRotateDirection: AutoRotateDirection = AutoRotateDirection.LEFT_TO_RIGHT,
    val randomRotationEnabled: Boolean = false, // -90° to +90° random stochastic rotation
    val stereoWidth: Float = 1.0f, // 0.2 to 1.0 (stereo panning depth)
    val manualPan: Float = 0.0f, // -1.0 (full left) to 1.0 (full right)
    val currentAngleDegrees: Float = 0.0f, // 0 to 360 for UI Radar
    val currentPanValue: Float = 0.0f, // -1.0 to 1.0 for UI meter
    // 3D Audio DSP & 10-Band Equalizer (Defaults to OFF/Flat)
    val audioFx: AudioFxState = AudioFxState(),
    // In-memory Favorite song IDs set (session-only)
    val favoriteIds: Set<Long> = emptySet(),
    // Long-Press Fast-Forward (2x speed) & Continuous Rewind states
    val isFastForwarding: Boolean = false,
    val isRewinding: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val playSessionId: Long = 0L,
    val audioSessionId: Int = 0
)

class AudioPlayerManager(
    private val context: Context,
    externalScope: CoroutineScope? = null
) {
    private val TAG = "AudioPlayerManager"
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    private val mediaPlayerLock = Any()
    private val fxEngine = AudioFxEngine()
    private val releasedPlayers: MutableSet<MediaPlayer> =
        java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(java.util.WeakHashMap()))
    private val nativeTeardownMutex = Mutex()
    @Volatile
    private var activeReleaseJob: Job? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgress())
    val progressState: StateFlow<PlaybackProgress> = _progressState.asStateFlow()

    private val _orbitTelemetry = MutableStateFlow(OrbitTelemetry())
    val orbitTelemetry: StateFlow<OrbitTelemetry> = _orbitTelemetry.asStateFlow()

    @Volatile
    private var latestPanValue: Float = 0.0f

    val currentPositionMsNow: Long get() = _progressState.value.positionMs
    val currentDurationMsNow: Long get() = _progressState.value.durationMs

    private fun syncProgress(pos: Long, dur: Long) {
        val safePos = pos.coerceAtLeast(0L)
        val safeDur = dur.coerceAtLeast(0L)
        val prev = _progressState.value
        if (prev.positionMs != safePos || prev.durationMs != safeDur) {
            _progressState.value = PlaybackProgress(positionMs = safePos, durationMs = safeDur)
        }
    }

    private val playlistLock = Any()
    @Volatile
    private var playlist: List<Song> = emptyList()
    private val _activePlaylistState = MutableStateFlow<List<Song>>(emptyList())
    val activePlaylistState: StateFlow<List<Song>> = _activePlaylistState.asStateFlow()
    private var progressJob: Job? = null
    private var autoRotateJob: Job? = null
    private var rewindJob: Job? = null

    // Audio Parameter Smoothing (De-zippering) & Equal-Power Panning state
    private var smoothedLeftGain: Float = 0.7071f
    private var smoothedRightGain: Float = 0.7071f
    private var targetLeftGain: Float = 0.7071f
    private var targetRightGain: Float = 0.7071f
    private var lastAppliedLeftGain: Float = -1.0f
    private var lastAppliedRightGain: Float = -1.0f
    private var lastVolumeAppliedTimeMs: Long = 0L

    // Continuous Orbit Angular Trajectory in radians: [0, 2π)
    private var orbitAngleRad: Float = 0.0f
    private var randomTargetAngleRad: Float = 0.0f
    private var randomTargetTimer: Int = 0

    // For shuffle queue & smart shuffle cooldown history
    @Volatile
    private var shuffledIndices: List<Int> = emptyList()
    private var currentShufflePointer: Int = 0
    private val recentPlayedSongIds = ArrayDeque<Long>()

    @Volatile
    private var isUserInitiatedPlay: Boolean = false
    @Volatile
    private var isSwitchingTrack: Boolean = false
    @Volatile
    private var consecutiveErrorSkipCount: Int = 0
    private val activeMissingSongIds: MutableSet<Long> = java.util.Collections.synchronizedSet(HashSet())
    private val playbackGeneration = java.util.concurrent.atomic.AtomicLong(0L)

    private inline fun <T> withActivePlayer(block: (MediaPlayer) -> T): T? {
        val p = synchronized(mediaPlayerLock) { mediaPlayer } ?: return null
        return synchronized(p) {
            if (mediaPlayer !== p || releasedPlayers.contains(p)) return@synchronized null
            try {
                block(p)
            } catch (_: Throwable) {
                null
            }
        }
    }

    private inline fun <T> withSpecificPlayerIfActive(expected: MediaPlayer, block: (MediaPlayer) -> T): T? {
        return synchronized(expected) {
            if (mediaPlayer !== expected || releasedPlayers.contains(expected)) return@synchronized null
            try {
                block(expected)
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun releaseMediaPlayerInstance(oldPlayer: MediaPlayer?) {
        if (oldPlayer == null) return
        fxEngine.detachPlayer(oldPlayer)
        synchronized(oldPlayer) {
            if (!releasedPlayers.add(oldPlayer)) return
            try { oldPlayer.setOnErrorListener(null) } catch (_: Throwable) {}
            try { oldPlayer.setOnCompletionListener(null) } catch (_: Throwable) {}
            try { if (oldPlayer.isPlaying) oldPlayer.stop() } catch (_: Throwable) {}
            try { oldPlayer.reset() } catch (_: Throwable) {}
            try { oldPlayer.release() } catch (_: Throwable) {}
        }
    }

    private suspend fun performNativeTeardown(oldPlayer: MediaPlayer?) {
        if (oldPlayer == null) return
        nativeTeardownMutex.withLock {
            releaseMediaPlayerInstance(oldPlayer)
        }
    }

    private var audioFocusRequest: AudioFocusRequest? = null
    private var pausedByAudioFocusLoss: Boolean = false
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByAudioFocusLoss = false
                if (_state.value.isPlaying) {
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.isPlaying) {
                    pausedByAudioFocusLoss = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (pausedByAudioFocusLoss && !_state.value.isPlaying) {
                    pausedByAudioFocusLoss = false
                    play()
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build().also { audioFocusRequest = it }
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Throwable) {
            true
        }
    }

    private fun abandonAudioFocus() {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        } catch (_: Throwable) {}
    }

    private val prefsManager by lazy { SettingsPreferencesManager(context) }
    @Volatile
    private var lastPositionSavedAtMs: Long = 0L

    fun saveCurrentPlaybackState(
        customPrefs: SettingsPreferencesManager? = null,
        syncCommit: Boolean = false
    ) {
        val prefs = customPrefs ?: prefsManager
        val song = _state.value.currentSong ?: return
        if (song.id == -999L || song.id == 999999L || song.id == 888888L) return
        val pos = withActivePlayer { it.currentPosition.toLong() } ?: _progressState.value.positionMs
        prefs.saveLastPlayback(
            songId = song.id,
            positionMs = pos.coerceAtLeast(0L),
            isDemo = song.isDemoTrack,
            shuffle = _state.value.shuffleEnabled,
            repeatModeName = _state.value.repeatMode.name,
            commitSync = syncCommit
        )
    }

    fun getPlaylist(): List<Song> = synchronized(playlistLock) { playlist }

    @Volatile
    private var allLibrarySongs: List<Song> = emptyList()

    fun setAllLibrarySongs(songs: List<Song>) {
        synchronized(playlistLock) {
            allLibrarySongs = songs.distinctBy { it.id }
        }
    }

    fun getAllLibrarySongs(): List<Song> = synchronized(playlistLock) {
        if (allLibrarySongs.isNotEmpty()) allLibrarySongs else playlist
    }

    fun findSongByTitle(title: String): Song? {
        if (title.isBlank()) return null
        val playlistSnapshot = synchronized(playlistLock) { playlist }
        val inPlaylist = playlistSnapshot.find { titlesMatch(it.title, title) }
        if (inPlaylist != null) return inPlaylist

        val inLibrary = allLibrarySongs.find { titlesMatch(it.title, title) }
        if (inLibrary != null) return inLibrary

        return null
    }

    private fun normalizeTitle(raw: String): String {
        return raw.trim().lowercase()
            .removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac")
            .removeSuffix(".wav").removeSuffix(".aac").removeSuffix(".ogg")
            .trim()
    }

    private fun titlesMatch(title1: String, title2: String): Boolean {
        val t1 = normalizeTitle(title1)
        val t2 = normalizeTitle(title2)
        if (t1.isEmpty() || t2.isEmpty()) return false
        if (t1 == t2) return true
        if (t1.length >= 3 && t2.length >= 3) {
            if (t1.contains(t2) || t2.contains(t1)) return true
        }
        return false
    }

    companion object {
        @Volatile
        var instance: AudioPlayerManager? = null
            private set

        fun getInstance(context: Context): AudioPlayerManager {
            return instance ?: synchronized(this) {
                instance ?: AudioPlayerManager(context.applicationContext).also { instance = it }
            }
        }

        private const val TWO_PI = (2.0 * Math.PI).toFloat()
        private const val HALF_PI = (Math.PI * 0.5).toFloat()

        // Audio Parameter Smoothing (De-zippering) constants:
        // Exponential interpolation factor (one-pole low-pass filter)
        // With an update tick of 20ms, alpha = 0.28f yields ~35ms smoothing window
        // for click-free de-zippering and buffer slew-rate limiting.
        private const val DE_ZIPPER_SMOOTHING_ALPHA = 0.28f
        private const val MAX_GAIN_SLEW_PER_STEP = 0.06f
        private const val ORBIT_UPDATE_INTERVAL_MS = 20L
    }

    init {
        instance = this
        startAutoRotateLoop()
        registerAudioBecomingNoisyReceiver()
    }

    /**
     * Engine warm-up placeholder (kept for API compatibility).
     * Creating unattached MediaPlayers on startup is intentionally avoided to prevent native race conditions.
     */
    fun warmUpEngine() {
        // No-op: MediaPlayers are instantiated cleanly on-demand per song
    }

    private var isNoisyReceiverRegistered: Boolean = false
    private val audioBecomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                val shouldAutoPause = prefsManager.loadAutoPauseHeadset()
                Log.d(TAG, "ACTION_AUDIO_BECOMING_NOISY received. autoPauseHeadset=$shouldAutoPause, isPlaying=${_state.value.isPlaying}")
                if (shouldAutoPause && _state.value.isPlaying) {
                    pause()
                }
            }
        }
    }

    private fun registerAudioBecomingNoisyReceiver() {
        if (!isNoisyReceiverRegistered) {
            try {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                androidx.core.content.ContextCompat.registerReceiver(
                    context,
                    audioBecomingNoisyReceiver,
                    filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                )
                isNoisyReceiverRegistered = true
                Log.d(TAG, "Registered ACTION_AUDIO_BECOMING_NOISY receiver")
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to register ACTION_AUDIO_BECOMING_NOISY receiver: ${t.message}")
            }
        }
    }

    private fun unregisterAudioBecomingNoisyReceiver() {
        if (isNoisyReceiverRegistered) {
            try {
                context.unregisterReceiver(audioBecomingNoisyReceiver)
                isNoisyReceiverRegistered = false
                Log.d(TAG, "Unregistered ACTION_AUDIO_BECOMING_NOISY receiver")
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to unregister ACTION_AUDIO_BECOMING_NOISY receiver: ${t.message}")
            }
        }
    }

    private fun removeFromPlaylistSafe(songId: Long): List<Song> {
        return synchronized(playlistLock) {
            val filtered = playlist.filter { it.id != songId }
            if (filtered.size != playlist.size) {
                playlist = filtered
                _activePlaylistState.value = playlist
                updateShuffleList()
            }
            playlist
        }
    }

    fun setPlaylist(songs: List<Song>) {
        val dedupedSongs = songs.distinctBy { it.id }
        synchronized(playlistLock) {
            allLibrarySongs = dedupedSongs
        }
        val curSnapshot = _state.value.currentSong
        val isProtectedSnapshot = curSnapshot != null && (
            curSnapshot.isDemoTrack || curSnapshot.id < 0L || curSnapshot.id == 999999L || curSnapshot.id == 888888L
        )
        val isOnMain = Looper.myLooper() == Looper.getMainLooper()
        val precomputedMissingCurId = if (!isOnMain && curSnapshot != null && !isProtectedSnapshot && dedupedSongs.none { it.id == curSnapshot.id } && isTrackSourceMissing(curSnapshot)) {
            curSnapshot.id
        } else {
            null
        }
        val precomputedFirstPlayable = if (!isOnMain && dedupedSongs.isNotEmpty()) {
            dedupedSongs.firstOrNull { !isTrackSourceMissing(it) }
        } else {
            null
        }

        scope.launch(Dispatchers.Main.immediate) {
            val cur = _state.value.currentSong
            val activePlayer = synchronized(mediaPlayerLock) { mediaPlayer }
            val isActivelyPlaying = _state.value.isPlaying ||
                (!isSwitchingTrack && activePlayer != null && (withSpecificPlayerIfActive(activePlayer) { it.isPlaying } == true))

            val updated = cur?.let { c -> dedupedSongs.find { it.id == c.id } }
            val isProtectedCurrentTrack = cur != null && (
                cur.isDemoTrack || cur.id < 0L || cur.id == 999999L || cur.id == 888888L
            )
            val isCurrentSourceMissing = if (cur != null && !isProtectedCurrentTrack && updated == null) {
                if (cur.id == precomputedMissingCurId) {
                    true
                } else if (!isOnMain && cur.id == curSnapshot?.id) {
                    false
                } else {
                    withContext(Dispatchers.IO) { isTrackSourceMissing(cur) }
                }
            } else {
                false
            }
            val shouldPreserveCurrentInPlaylist = cur != null &&
                updated == null &&
                !isCurrentSourceMissing &&
                (isActivelyPlaying || isUserInitiatedPlay || isProtectedCurrentTrack || isPreparingAnyTrack() || isSwitchingTrack || activePlayer != null)

            val effectivePlaylist = if (shouldPreserveCurrentInPlaylist && cur != null) {
                listOf(cur) + dedupedSongs
            } else {
                dedupedSongs
            }

            synchronized(playlistLock) {
                allLibrarySongs = dedupedSongs
                val idsChanged = playlist.map { it.id } != effectivePlaylist.map { it.id }
                playlist = effectivePlaylist
                _activePlaylistState.value = effectivePlaylist
                if (idsChanged) {
                    updateShuffleList()
                }
            }

            if (cur != null) {
                if (updated != null) {
                    val metadataChanged = updated.title != cur.title ||
                        updated.artist != cur.artist ||
                        updated.album != cur.album ||
                        updated.customAlbumArtUri != cur.customAlbumArtUri ||
                        updated.albumArtUri != cur.albumArtUri ||
                        updated.uri != cur.uri ||
                        updated.path != cur.path ||
                        updated.playCount != cur.playCount

                    if (metadataChanged) {
                        _state.update { it.copy(currentSong = updated) }
                        val displayChanged = updated.title != cur.title ||
                            updated.artist != cur.artist ||
                            updated.album != cur.album ||
                            updated.customAlbumArtUri != cur.customAlbumArtUri ||
                            updated.albumArtUri != cur.albumArtUri
                        if (displayChanged && MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                            notifyServiceState(
                                song = updated,
                                isPlaying = _state.value.isPlaying,
                                pos = _state.value.currentPositionMs,
                                dur = _state.value.durationMs
                            )
                        }
                    }
                } else if (!shouldPreserveCurrentInPlaylist) {
                    if (isCurrentSourceMissing) {
                        val activeJob = prepareJob
                        if (preparingSongId == cur.id || activeJob != null) {
                            try { activeJob?.cancel() } catch (_: Throwable) {}
                            prepareJob = null
                            preparingSongId = null
                            preparingTrackKey = ""
                            if (activeJob != null) {
                                withTimeoutOrNull(800L) {
                                    try { activeJob.join() } catch (_: Throwable) {}
                                }
                            }
                        }
                        rewindJob?.cancel()
                        rewindJob = null
                        releaseCurrentMediaPlayerSafe()
                        stopProgressTracker()
                    }
                    if (dedupedSongs.isNotEmpty()) {
                        val nextSong = precomputedFirstPlayable?.takeIf { cand -> dedupedSongs.any { it.id == cand.id } }
                            ?: withContext(Dispatchers.IO) {
                                dedupedSongs.firstOrNull { !isTrackSourceMissing(it) }
                            }
                            ?: dedupedSongs.first()
                        val canAutoPlayNext = isCurrentSourceMissing &&
                            isActivelyPlaying &&
                            isUserInitiatedPlay &&
                            (FloatingPlayerService.isAppInForeground || (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive))
                        if (canAutoPlayNext) {
                            playSong(nextSong, autoPlay = true, resetErrorCounter = true)
                        } else {
                            syncProgress(0L, nextSong.durationMs)
                            _state.update {
                                it.copy(
                                    currentSong = nextSong,
                                    isPlaying = false,
                                    isFastForwarding = false,
                                    isRewinding = false,
                                    durationMs = nextSong.durationMs,
                                    currentPositionMs = 0L,
                                    audioSessionId = if (isCurrentSourceMissing || synchronized(mediaPlayerLock) { mediaPlayer } == null) 0 else it.audioSessionId
                                )
                            }
                            if (isCurrentSourceMissing) {
                                VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                            }
                            if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                                notifyServiceState(song = nextSong, isPlaying = false, pos = 0L, dur = nextSong.durationMs)
                            }
                        }
                    } else {
                        syncProgress(0L, 0L)
                        _state.update {
                            it.copy(
                                currentSong = null,
                                isPlaying = false,
                                isFastForwarding = false,
                                isRewinding = false,
                                durationMs = 0L,
                                currentPositionMs = 0L,
                                audioSessionId = 0
                            )
                        }
                        VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                        MediaPlaybackService.stop(context)
                    }
                }
            }
        }
    }

    private fun detachCurrentPlayer(): MediaPlayer? {
        playbackGeneration.incrementAndGet()
        isSwitchingTrack = true
        return synchronized(mediaPlayerLock) {
            val prev = mediaPlayer
            mediaPlayer = null
            prev
        }
    }

    private fun releaseCurrentMediaPlayerSafe() {
        val oldPlayer = detachCurrentPlayer()
        if (oldPlayer != null) {
            lateinit var launchedJob: Job
            launchedJob = scope.launch(Dispatchers.IO) {
                try {
                    performNativeTeardown(oldPlayer)
                } finally {
                    if (activeReleaseJob === launchedJob) {
                        activeReleaseJob = null
                    }
                    if (!isPreparingAnyTrack() && prepareJob?.isActive != true) {
                        isSwitchingTrack = false
                    }
                }
            }
            activeReleaseJob = launchedJob
        } else if (!isPreparingAnyTrack() && prepareJob?.isActive != true) {
            isSwitchingTrack = false
        }
    }

    suspend fun releaseMediaPlayerIfHolding(songId: Long): Boolean {
        var oldPlayerToRelease: MediaPlayer? = null
        var activeJobToJoin: Job? = null
        val wasPlayingTarget = withContext(Dispatchers.Main.immediate) {
            val current = _state.value.currentSong
            val playingTarget = _state.value.isPlaying && current?.id == songId
            val activeJob = prepareJob
            if (preparingSongId == songId || current?.id == songId) {
                playbackGeneration.incrementAndGet()
                try { activeJob?.cancel() } catch (_: Throwable) {}
                prepareJob = null
                preparingSongId = null
                preparingTrackKey = ""
                activeJobToJoin = activeJob
            }
            if (current?.id == songId) {
                rewindJob?.cancel()
                rewindJob = null
                oldPlayerToRelease = detachCurrentPlayer()
                stopProgressTracker()
                _state.update { it.copy(isPlaying = false, isFastForwarding = false, isRewinding = false, audioSessionId = 0) }
                try { VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false) } catch (_: Throwable) {}
                if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                    try { notifyServiceState(song = current, isPlaying = false) } catch (_: Throwable) {}
                }
            }
            playingTarget
        }
        if (activeJobToJoin != null || oldPlayerToRelease != null) {
            lateinit var teardownJob: Job
            teardownJob = scope.launch(Dispatchers.IO) {
                try {
                    activeJobToJoin?.let { job ->
                        withTimeoutOrNull(800L) {
                            try { job.join() } catch (_: Throwable) {}
                        }
                    }
                    performNativeTeardown(oldPlayerToRelease)
                    // Guard against a prepareAndSetup race that attached mediaPlayer right before cancellation took effect
                    if (_state.value.currentSong?.id == songId && synchronized(mediaPlayerLock) { mediaPlayer } != null) {
                        val racePlayer = detachCurrentPlayer()
                        performNativeTeardown(racePlayer)
                    }
                } finally {
                    if (activeReleaseJob === teardownJob) {
                        activeReleaseJob = null
                    }
                    if (!isPreparingAnyTrack() && prepareJob?.isActive != true) {
                        isSwitchingTrack = false
                    }
                }
            }
            activeReleaseJob = teardownJob
            try {
                withTimeoutOrNull(1500L) {
                    try { teardownJob.join() } catch (_: Throwable) {}
                }
            } finally {
                if (!teardownJob.isActive) {
                    if (activeReleaseJob === teardownJob) {
                        activeReleaseJob = null
                    }
                    if (!isPreparingAnyTrack() && prepareJob?.isActive != true) {
                        isSwitchingTrack = false
                    }
                }
            }
        }
        return wasPlayingTarget
    }

    fun removeSong(songId: Long, autoAdvanceIfWasPlaying: Boolean? = null) {
        scope.launch(Dispatchers.Main.immediate) {
            val wasPlaying = autoAdvanceIfWasPlaying ?: _state.value.isPlaying
            val current = _state.value.currentSong
            val isCurrentBeingDeleted = current?.id == songId

            val activeJob = prepareJob
            var activeJobToJoin: Job? = null
            if (preparingSongId == songId || isCurrentBeingDeleted) {
                playbackGeneration.incrementAndGet()
                try { activeJob?.cancel() } catch (_: Throwable) {}
                prepareJob = null
                preparingSongId = null
                preparingTrackKey = ""
                activeJobToJoin = activeJob
            }

            if (activeJobToJoin != null) {
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(800L) {
                        try { activeJobToJoin.join() } catch (_: Throwable) {}
                    }
                }
            }

            val remainingSnapshot = synchronized(playlistLock) {
                playlist = playlist.filter { it.id != songId }
                allLibrarySongs = allLibrarySongs.filter { it.id != songId }
                _activePlaylistState.value = playlist
                updateShuffleList()
                playlist
            }

            if (_state.value.favoriteIds.contains(songId)) {
                _state.update { it.copy(favoriteIds = it.favoriteIds - songId) }
                prefsManager.saveFavorites(_state.value.favoriteIds)
            }

            if (isCurrentBeingDeleted) {
                rewindJob?.cancel()
                rewindJob = null
                releaseCurrentMediaPlayerSafe()
                stopProgressTracker()

                if (remainingSnapshot.isNotEmpty()) {
                    val immediateNext = remainingSnapshot.first()
                    syncProgress(0L, immediateNext.durationMs)
                    _state.update {
                        it.copy(
                            currentSong = immediateNext,
                            isPlaying = false,
                            isFastForwarding = false,
                            isRewinding = false,
                            durationMs = immediateNext.durationMs,
                            currentPositionMs = 0L,
                            audioSessionId = 0
                        )
                    }
                    val needsIoCheck = remainingSnapshot.size > 1 &&
                        !immediateNext.isDemoTrack &&
                        immediateNext.id > 0L &&
                        immediateNext.id != 999999L &&
                        immediateNext.id != 888888L
                    val candidateNext = if (needsIoCheck) {
                        withContext(Dispatchers.IO) {
                            remainingSnapshot.firstOrNull { candidate ->
                                candidate.isDemoTrack || candidate.id < 0L || candidate.id == 999999L || candidate.id == 888888L || !isTrackSourceMissing(candidate)
                            } ?: immediateNext
                        }
                    } else {
                        immediateNext
                    }
                    val nextSong = synchronized(playlistLock) {
                        playlist.find { it.id == candidateNext.id } ?: playlist.firstOrNull()
                    }
                    if (nextSong != null) {
                        if (nextSong.id != immediateNext.id) {
                            syncProgress(0L, nextSong.durationMs)
                            _state.update {
                                it.copy(
                                    currentSong = nextSong,
                                    isPlaying = false,
                                    isFastForwarding = false,
                                    isRewinding = false,
                                    durationMs = nextSong.durationMs,
                                    currentPositionMs = 0L,
                                    audioSessionId = 0
                                )
                            }
                        }
                        val isForegroundOrServiceActive = FloatingPlayerService.isAppInForeground ||
                            (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive)
                        if (wasPlaying && isUserInitiatedPlay && isForegroundOrServiceActive) {
                            playSong(nextSong, autoPlay = true)
                        } else {
                            try { VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false) } catch (_: Throwable) {}
                            if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                                try { notifyServiceState(song = nextSong, isPlaying = false, pos = 0L, dur = nextSong.durationMs) } catch (_: Throwable) {}
                            }
                        }
                    } else {
                        syncProgress(0L, 0L)
                        _state.update {
                            it.copy(
                                currentSong = null,
                                isPlaying = false,
                                isFastForwarding = false,
                                isRewinding = false,
                                durationMs = 0L,
                                currentPositionMs = 0L,
                                audioSessionId = 0
                            )
                        }
                        try { VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false) } catch (_: Throwable) {}
                        try { MediaPlaybackService.stop(context) } catch (_: Throwable) {}
                    }
                } else {
                    syncProgress(0L, 0L)
                    _state.update {
                        it.copy(
                            currentSong = null,
                            isPlaying = false,
                            isFastForwarding = false,
                            isRewinding = false,
                            durationMs = 0L,
                            currentPositionMs = 0L,
                            audioSessionId = 0
                        )
                    }
                    try { VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false) } catch (_: Throwable) {}
                    try { MediaPlaybackService.stop(context) } catch (_: Throwable) {}
                }
            }
        }
    }

    fun stopPlayback() {
        playbackGeneration.incrementAndGet()
        scope.launch(Dispatchers.Main.immediate) {
            val activeJob = prepareJob
            try { activeJob?.cancel() } catch (_: Throwable) {}
            prepareJob = null
            preparingSongId = null
            preparingTrackKey = ""
            if (activeJob != null) {
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(800L) {
                        try { activeJob.join() } catch (_: Throwable) {}
                    }
                }
            }
            rewindJob?.cancel()
            rewindJob = null
            releaseCurrentMediaPlayerSafe()
            stopProgressTracker()
            _state.update { it.copy(isPlaying = false, isFastForwarding = false, isRewinding = false, audioSessionId = 0) }
            VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
            MediaPlaybackService.stop(context)
        }
    }

    fun updateCurrentSongAlbumArt(artUriString: String) {
        val cur = _state.value.currentSong ?: return
        val updated = cur.copy(customAlbumArtUri = artUriString)
        _state.update { it.copy(currentSong = updated) }
        synchronized(playlistLock) {
            playlist = playlist.map { if (it.id == cur.id) updated else it }
            _activePlaylistState.value = playlist
        }
        if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
            MediaPlaybackService.startOrUpdate(
                context = context,
                song = updated,
                isPlaying = _state.value.isPlaying,
                positionMs = _state.value.currentPositionMs,
                durationMs = _state.value.durationMs
            )
        }
    }

    fun refreshActivePlaylistMetadata(latestLibrary: List<Song>) {
        val dedupedLib = latestLibrary.distinctBy { it.id }
        val libById = dedupedLib.associateBy { it.id }
        val playlistSnapshot = synchronized(playlistLock) {
            allLibrarySongs = dedupedLib
            playlist
        }
        if (playlistSnapshot.isEmpty()) return

        val runRefresh: suspend () -> Unit = {
            val missingIdsSnapshot = HashSet<Long>()
            for (existing in playlistSnapshot) {
                if (!libById.containsKey(existing.id)) {
                    val isProtected = existing.isDemoTrack || existing.id < 0L || existing.id == 999999L || existing.id == 888888L
                    if (!isProtected && isTrackSourceMissing(existing)) {
                        missingIdsSnapshot.add(existing.id)
                    }
                }
            }
            val curSnapshot = _state.value.currentSong
            if (curSnapshot != null && !libById.containsKey(curSnapshot.id)) {
                val isProtected = curSnapshot.isDemoTrack || curSnapshot.id < 0L || curSnapshot.id == 999999L || curSnapshot.id == 888888L
                if (!isProtected && isTrackSourceMissing(curSnapshot)) {
                    missingIdsSnapshot.add(curSnapshot.id)
                }
            }
            val firstPlayableLibCandidate = dedupedLib.firstOrNull { !isTrackSourceMissing(it) }

            withContext(Dispatchers.Main.immediate) {
                var updatedCurrent: Song? = null
                var missingCurrent: Song? = null
                var nextCandidateAfterRemoval: Song? = null
                synchronized(playlistLock) {
                    allLibrarySongs = dedupedLib
                    if (playlist.isEmpty()) return@withContext
                    val refreshed = playlist.mapNotNull { existing ->
                        val match = libById[existing.id]
                        if (match != null) {
                            match
                        } else {
                            val isProtected = existing.isDemoTrack || existing.id < 0L || existing.id == 999999L || existing.id == 888888L
                            if (isProtected || !missingIdsSnapshot.contains(existing.id)) {
                                existing
                            } else {
                                null
                            }
                        }
                    }
                    val idsChanged = refreshed.map { it.id } != playlist.map { it.id }
                    playlist = refreshed
                    _activePlaylistState.value = refreshed
                    if (idsChanged) {
                        updateShuffleList()
                    }
                    val cur = _state.value.currentSong
                    if (cur != null) {
                        val match = libById[cur.id]
                        if (match != null && match != cur) {
                            updatedCurrent = match
                        } else if (match == null &&
                            !(cur.isDemoTrack || cur.id < 0L || cur.id == 999999L || cur.id == 888888L) &&
                            missingIdsSnapshot.contains(cur.id)
                        ) {
                            missingCurrent = cur
                            nextCandidateAfterRemoval = refreshed.firstOrNull()
                                ?: firstPlayableLibCandidate?.takeIf { cand -> dedupedLib.any { it.id == cand.id } }
                                ?: dedupedLib.firstOrNull()
                        }
                    }
                }
                val removedCur = missingCurrent
            if (removedCur != null) {
                val wasPlaying = _state.value.isPlaying
                val activeJob = prepareJob
                if (preparingSongId == removedCur.id || activeJob != null) {
                    try { activeJob?.cancel() } catch (_: Throwable) {}
                    prepareJob = null
                    preparingSongId = null
                    preparingTrackKey = ""
                    if (activeJob != null) {
                        withTimeoutOrNull(800L) {
                            try { activeJob.join() } catch (_: Throwable) {}
                        }
                    }
                }
                rewindJob?.cancel()
                rewindJob = null
                releaseCurrentMediaPlayerSafe()
                stopProgressTracker()
                val nextSong = nextCandidateAfterRemoval
                if (nextSong != null) {
                    val canAutoPlayNext = wasPlaying &&
                        isUserInitiatedPlay &&
                        (FloatingPlayerService.isAppInForeground || (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive))
                    if (canAutoPlayNext) {
                        playSong(nextSong, autoPlay = true, resetErrorCounter = true)
                    } else {
                        syncProgress(0L, nextSong.durationMs)
                        _state.update {
                            it.copy(
                                currentSong = nextSong,
                                isPlaying = false,
                                isFastForwarding = false,
                                isRewinding = false,
                                durationMs = nextSong.durationMs,
                                currentPositionMs = 0L,
                                audioSessionId = 0
                            )
                        }
                        VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                        if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                            notifyServiceState(song = nextSong, isPlaying = false, pos = 0L, dur = nextSong.durationMs)
                        }
                    }
                } else {
                    syncProgress(0L, 0L)
                    _state.update {
                        it.copy(
                            currentSong = null,
                            isPlaying = false,
                            isFastForwarding = false,
                            isRewinding = false,
                            durationMs = 0L,
                            currentPositionMs = 0L,
                            audioSessionId = 0
                        )
                    }
                    VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                    MediaPlaybackService.stop(context)
                }
                return@withContext
            }
            updatedCurrent?.let { updated ->
                _state.update { it.copy(currentSong = updated) }
                if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                    MediaPlaybackService.startOrUpdate(
                        context = context,
                        song = updated,
                        isPlaying = _state.value.isPlaying,
                        positionMs = _state.value.currentPositionMs,
                        durationMs = _state.value.durationMs
                    )
                }
            }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            scope.launch(Dispatchers.IO) { runRefresh() }
        } else {
            scope.launch(Dispatchers.Main.immediate) { runRefresh() }
        }
    }

    fun playSongFromQueue(song: Song, queue: List<Song>, autoPlay: Boolean = true) {
        val effectiveQueue = if (queue.isEmpty()) {
            listOf(song)
        } else {
            val deduped = queue.distinctBy { it.id }
            if (deduped.any { it.id == song.id }) deduped else listOf(song) + deduped
        }
        synchronized(playlistLock) {
            playlist = effectiveQueue
            _activePlaylistState.value = effectiveQueue
            updateShuffleList(excludeSongId = song.id)
        }
        playSong(song, autoPlay = autoPlay)
    }

    fun playQueueShuffled(queue: List<Song>) {
        val effectiveQueue = queue.distinctBy { it.id }
        if (effectiveQueue.isEmpty()) return
        synchronized(playlistLock) {
            playlist = effectiveQueue
            _activePlaylistState.value = effectiveQueue
        }
        if (!_state.value.shuffleEnabled) {
            toggleShuffle()
        } else {
            updateShuffleList(excludeSongId = _state.value.currentSong?.id)
        }
        val picked = pickSmartShuffledSong(effectiveQueue) ?: effectiveQueue.random()
        playSong(picked, autoPlay = true)
    }

    private fun recordSongPlayed(songId: Long) {
        if (songId == -999L) return
        synchronized(playlistLock) {
            recentPlayedSongIds.remove(songId)
            recentPlayedSongIds.addLast(songId)
            while (recentPlayedSongIds.size > 50) {
                recentPlayedSongIds.removeFirst()
            }
        }
    }

    private fun updateShuffleList(excludeSongId: Long? = _state.value.currentSong?.id) {
        synchronized(playlistLock) {
            if (playlist.isEmpty()) {
                shuffledIndices = emptyList()
                currentShufflePointer = 0
                return
            }
            if (playlist.size == 1) {
                shuffledIndices = listOf(0)
                currentShufflePointer = 0
                return
            }
            if (!_state.value.smartShuffleEnabled) {
                shuffledIndices = playlist.indices.shuffled()
                currentShufflePointer = 0
                return
            }

            val currentIdx = excludeSongId?.let { id -> playlist.indexOfFirst { it.id == id } } ?: -1
            val cooldownSize = (playlist.size - 1)
                .coerceAtMost(maxOf(1, (playlist.size * 0.55f).toInt()))
                .coerceAtMost(20)
            val recentWindow = recentPlayedSongIds.takeLast(cooldownSize)
            val recentSet = recentWindow.toSet()

            val remaining = playlist.indices.filter { it != currentIdx }
            val freshIndices = remaining.filter { idx -> playlist[idx].id !in recentSet }.shuffled()
            val cooldownIndices = remaining
                .filter { idx -> playlist[idx].id in recentSet }
                .sortedBy { idx ->
                    val pos = recentWindow.indexOf(playlist[idx].id)
                    if (pos >= 0) pos else Int.MAX_VALUE
                }

            val combined = freshIndices + cooldownIndices
            if (currentIdx in playlist.indices) {
                shuffledIndices = listOf(currentIdx) + combined
                currentShufflePointer = 0
            } else {
                shuffledIndices = combined
                currentShufflePointer = -1
            }
        }
    }

    fun setSmartShuffleEnabled(enabled: Boolean) {
        _state.update { it.copy(smartShuffleEnabled = enabled) }
        prefsManager.saveSmartShuffleEnabled(enabled)
        if (_state.value.shuffleEnabled) {
            updateShuffleList(_state.value.currentSong?.id)
        }
    }

    fun pickSmartShuffledSong(candidates: List<Song>): Song? {
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()
        val currentId = _state.value.currentSong?.id
        if (!_state.value.smartShuffleEnabled) {
            return candidates.filter { it.id != currentId }.randomOrNull() ?: candidates.random()
        }
        val cooldownWindow = synchronized(playlistLock) {
            val maxCd = (candidates.size - 1).coerceAtMost(maxOf(1, (candidates.size * 0.55f).toInt())).coerceAtMost(20)
            recentPlayedSongIds.takeLast(maxCd)
        }
        val recentSet = buildSet {
            addAll(cooldownWindow)
            if (currentId != null) add(currentId)
        }
        val fresh = candidates.filter { it.id !in recentSet }
        if (fresh.isNotEmpty()) {
            return fresh.random()
        }
        val oldestRecent = cooldownWindow.firstOrNull { id -> id != currentId && candidates.any { it.id == id } }
        return if (oldestRecent != null) {
            candidates.first { it.id == oldestRecent }
        } else {
            candidates.filter { it.id != currentId }.randomOrNull() ?: candidates.random()
        }
    }

    private val prepareMutex = Mutex()
    private var prepareJob: Job? = null
    @Volatile
    private var preparingSongId: Long? = null
    @Volatile
    private var preparingTrackKey: String = ""

    private fun buildTrackKey(title: String, uri: Uri?): String {
        return "${normalizeTitle(title)}|${uri?.toString() ?: ""}"
    }

    fun isPlayingOrPreparingTrack(title: String, uri: Uri? = null): Boolean {
        val normTitle = normalizeTitle(title)
        if (normTitle.isEmpty()) return false
        val prepKey = preparingTrackKey
        if (prepKey.isNotEmpty()) {
            val prepTitle = prepKey.substringBefore("|")
            val prepUri = prepKey.substringAfter("|", "")
            if (prepTitle == normTitle && (uri == null || uri == Uri.EMPTY || prepUri == uri.toString())) {
                return true
            }
        }
        val cur = _state.value.currentSong ?: return false
        if (cur.id == -999L) return false
        if (normalizeTitle(cur.title) != normTitle) return false
        return uri == null || uri == Uri.EMPTY || cur.uri == uri
    }

    fun isPreparingAnyTrack(): Boolean = preparingTrackKey.isNotEmpty()

    fun loadSongSilently(song: Song, initialPositionMs: Long = 0L) {
        if (!song.isDemoTrack && song.id > 0L && song.id != 999999L && song.id != 888888L && isTrackSourceMissing(song)) {
            return
        }
        if ((_state.value.currentSong?.id == song.id && mediaPlayer != null) || preparingSongId == song.id) {
            return
        }
        val safePos = if (song.durationMs > 0L) {
            initialPositionMs.coerceIn(0L, (song.durationMs - 1000L).coerceAtLeast(0L))
        } else {
            initialPositionMs.coerceAtLeast(0L)
        }
        if (_state.value.currentSong == null) {
            syncProgress(safePos, song.durationMs)
            _state.update {
                it.copy(
                    currentSong = song,
                    isPlaying = false,
                    durationMs = song.durationMs,
                    currentPositionMs = safePos
                )
            }
        }
        val trackKey = buildTrackKey(song.title, song.uri)
        preparingSongId = song.id
        preparingTrackKey = trackKey
        isUserInitiatedPlay = false
        val expectedGen = playbackGeneration.incrementAndGet()
        prepareJob?.cancel()
        prepareJob = scope.launch(Dispatchers.IO) {
            try {
                prepareAndSetup(song, autoPlay = false, initialSeekPos = safePos, expectedGeneration = expectedGen)
            } catch (t: Throwable) {
                Log.w(TAG, "Silent pre-load failed: ${t.message}")
            } finally {
                if (preparingSongId == song.id) {
                    preparingSongId = null
                }
                if (preparingTrackKey == trackKey) {
                    preparingTrackKey = ""
                }
            }
        }
    }

    fun playSong(
        song: Song,
        autoPlay: Boolean = true,
        initialPositionMs: Long = 0L,
        isSyncCommand: Boolean = false,
        resetErrorCounter: Boolean = true
    ) {
        if (resetErrorCounter) {
            consecutiveErrorSkipCount = 0
        }
        val trackKey = buildTrackKey(song.title, song.uri)
        if (isSyncCommand && preparingTrackKey == trackKey && prepareJob?.isActive == true) {
            return
        }
        isUserInitiatedPlay = true
        preparingSongId = song.id
        preparingTrackKey = trackKey
        val expectedGen = playbackGeneration.incrementAndGet()
        prepareJob?.cancel()
        prepareJob = scope.launch(Dispatchers.IO) {
            try {
                prepareAndSetup(song, autoPlay = autoPlay, initialSeekPos = initialPositionMs, expectedGeneration = expectedGen)
            } catch (t: Throwable) {
                Log.e(TAG, "Error playing song: ${song.title} - ${t.message}", t)
                _state.update { it.copy(isPlaying = false) }
            } finally {
                if (preparingSongId == song.id) {
                    preparingSongId = null
                }
                if (preparingTrackKey == trackKey) {
                    preparingTrackKey = ""
                }
            }
        }
    }

    private suspend fun prepareAndSetup(
        song: Song,
        autoPlay: Boolean,
        initialSeekPos: Long = 0L,
        expectedGeneration: Long
    ) = withContext(Dispatchers.IO) {
        var unplayableSongFailure = false
        prepareMutex.withLock {
            if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) return@withLock

            val pendingRelease = activeReleaseJob
            if (pendingRelease != null && pendingRelease.isActive) {
                withTimeoutOrNull(1500L) {
                    try { pendingRelease.join() } catch (_: Throwable) {}
                }
            }

            if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) return@withLock

            val currentLoadedSong = _state.value.currentSong
            val activePlayer = synchronized(mediaPlayerLock) { mediaPlayer }
            // Strictly check if it's the exact same track by ID, title, and URI.
            // When streaming (id=999999L) or virtual (id=-999L), a song change will have a different title or uri!
            val isExactSameTrack = currentLoadedSong != null &&
                    currentLoadedSong.id == song.id &&
                    currentLoadedSong.title.equals(song.title, ignoreCase = true) &&
                    currentLoadedSong.uri == song.uri
            if (isExactSameTrack && activePlayer != null && !releasedPlayers.contains(activePlayer)) {
                val shouldAutoStart = autoPlay && isUserInitiatedPlay
                if (shouldAutoStart) {
                    withContext(Dispatchers.Main.immediate) {
                        play()
                    }
                }
                return@withLock
            }

            isSwitchingTrack = true
            try {
                withActivePlayer { it.setVolume(1.0f, 1.0f) }

                // Always completely release the previous MediaPlayer to prevent native state machine conflicts.
                // Android MediaPlayerNative logs "attachNewPlayer called in state 4" when setDataSource or reset
                // is called on a player that is in preparing or transitional state. Creating a fresh instance
                // guarantees the native state is MEDIA_PLAYER_IDLE (state 1).
                val oldPlayer = synchronized(mediaPlayerLock) {
                    val prev = mediaPlayer
                    mediaPlayer = null
                    prev
                }
                if (oldPlayer != null) {
                    performNativeTeardown(oldPlayer)
                }

                if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) {
                    return@withLock
                }

            // Fresh instance in clean IDLE state
            val player = MediaPlayer().apply {
                setOnErrorListener { mp, what, extra ->
                    if (isSwitchingTrack || mp !== mediaPlayer || releasedPlayers.contains(mp)) {
                        return@setOnErrorListener true
                    }
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    val curSong = _state.value.currentSong
                    val fileMissing = curSong != null && isTrackSourceMissing(curSong)
                    if (what == MediaPlayer.MEDIA_ERROR_SERVER_DIED || fileMissing) {
                        scope.launch(Dispatchers.Main.immediate) {
                            if (mp !== mediaPlayer || releasedPlayers.contains(mp)) return@launch
                            _state.update { it.copy(isPlaying = false) }
                            if (fileMissing && curSong != null) {
                                handleMissingOrUnplayableSong(curSong, shouldAutoAdvance = true)
                            } else {
                                releaseCurrentMediaPlayerSafe()
                                stopProgressTracker()
                                VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                                MediaPlaybackService.stop(context)
                            }
                        }
                    } else {
                        val stillAlive = try { mp.isPlaying } catch (_: Throwable) { false }
                        if (!stillAlive) {
                            scope.launch(Dispatchers.Main.immediate) {
                                if (mp === mediaPlayer) {
                                    _state.update { it.copy(isPlaying = false) }
                                }
                            }
                        }
                    }
                    true
                }
            }

            try {
                player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            } catch (_: Throwable) {}

            val attrBuilder = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)

            player.setAudioAttributes(attrBuilder.build())

            // Safe data source loading without premature closing of descriptors
            try {
                if (song.isDemoTrack && song.path.isNotEmpty() && !java.io.File(song.path).exists()) {
                    SampleAudioGenerator.ensureSampleTracksExist(context)
                }
                if (!song.isDemoTrack && song.id > 0L && song.id != 999999L && song.id != 888888L && isTrackSourceMissing(song)) {
                    Log.w(TAG, "Device file does not exist or is trashed: ${song.path}")
                    isSwitchingTrack = false
                    try { player.release() } catch (_: Throwable) {}
                    unplayableSongFailure = true
                    return@withLock
                }

                val localFile = if (song.path.isNotEmpty()) java.io.File(song.path) else null
                if (localFile != null && localFile.exists() && localFile.canRead() && localFile.length() > 0L) {
                    player.setDataSource(song.path)
                } else if (song.uri != Uri.EMPTY) {
                    if (song.uri.scheme == "file") {
                        val filePath = song.uri.path
                        if (filePath.isNullOrBlank() || !java.io.File(filePath).exists()) {
                            Log.w(TAG, "File does not exist: $filePath, skipping MediaPlayer data source")
                            isSwitchingTrack = false
                            try { player.release() } catch (_: Throwable) {}
                            unplayableSongFailure = true
                            return@withLock
                        }
                    }
                    player.setDataSource(context, song.uri)
                } else {
                    isSwitchingTrack = false
                    try { player.release() } catch (_: Throwable) {}
                    unplayableSongFailure = true
                    return@withLock
                }

                if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) {
                    isSwitchingTrack = false
                    try { player.release() } catch (_: Throwable) {}
                    return@withLock
                }

                player.prepare()
            } catch (t: Throwable) {
                Log.w(TAG, "MediaPlayer setDataSource/prepare error: ${t.message}")
                isSwitchingTrack = false
                try { player.release() } catch (_: Throwable) {}
                unplayableSongFailure = true
                return@withLock
            }

            if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) {
                isSwitchingTrack = false
                try { player.release() } catch (_: Throwable) {}
                return@withLock
            }

            consecutiveErrorSkipCount = 0
            synchronized(mediaPlayerLock) {
                mediaPlayer = player
            }

            val sessionId = try { player.audioSessionId } catch (t: Throwable) { 0 }
            fxEngine.attachSession(player, sessionId, _state.value.audioFx)
            val shouldAutoStart = autoPlay && isUserInitiatedPlay
            if (shouldAutoStart) {
                applyPlaybackParams()
            }

            val dur = try {
                player.duration.toLong().coerceAtLeast(song.durationMs)
            } catch (t: Throwable) {
                song.durationMs
            }

            player.setOnCompletionListener { mp ->
                handleTrackCompletion(mp)
            }

            if (song.id == -999L) {
                try { player.isLooping = true } catch (_: Throwable) {}
            }

            if (shouldAutoStart) {
                requestAudioFocus()
                if (initialSeekPos > 0L) {
                    try { player.seekTo(initialSeekPos.toInt()) } catch (_: Throwable) {}
                }
                try {
                    if (!player.isPlaying) {
                        player.start()
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed to start player in prepareAndSetup", t)
                }
                // Immediately apply current spatial pan
                val curPan = if (_state.value.autoRotateEnabled) {
                    latestPanValue * _state.value.stereoWidth
                } else {
                    0.0f
                }
                applyVolumePan(curPan)

                val initPos = initialSeekPos.coerceAtLeast(0L)
                syncProgress(initPos, dur)
                _state.update {
                    it.copy(
                        currentSong = song,
                        isPlaying = true,
                        durationMs = dur,
                        currentPositionMs = initPos,
                        playSessionId = it.playSessionId + 1,
                        audioSessionId = sessionId
                    )
                }
                recordSongPlayed(song.id)
                saveCurrentPlaybackState()
                startProgressTracker()
                notifyServiceState(song = song, isPlaying = true, pos = initPos, dur = dur)
            } else {
                // HARD LOCK IDLE STATE
                val targetPos = initialSeekPos.coerceAtLeast(0L).toInt()
                try {
                    if (player.isPlaying) {
                        player.pause()
                    }
                    if (targetPos > 0) {
                        player.seekTo(targetPos)
                    } else {
                        player.seekTo(0)
                    }
                } catch (_: Exception) {}

                syncProgress(targetPos.toLong(), dur)
                _state.update {
                    it.copy(
                        currentSong = song,
                        isPlaying = false,
                        durationMs = dur,
                        currentPositionMs = targetPos.toLong(),
                        audioSessionId = sessionId
                    )
                }
                notifyServiceState(song = song, isPlaying = false, pos = targetPos.toLong(), dur = dur)
            }
            } finally {
                isSwitchingTrack = false
            }
        }
        if (unplayableSongFailure && coroutineContext.isActive && playbackGeneration.get() == expectedGeneration) {
            withContext(Dispatchers.Main.immediate) {
                handleMissingOrUnplayableSong(song, shouldAutoAdvance = autoPlay)
            }
        }
    }

    fun togglePlayPause() {
        val realIsPlaying = withActivePlayer { it.isPlaying } ?: false
        if (_state.value.isPlaying || realIsPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long, isSyncCommand: Boolean = false) {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                val target = positionMs.coerceAtLeast(0L)
                withActivePlayer { it.seekTo(target.toInt()) }
                syncProgress(target, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                _state.update { it.copy(currentPositionMs = target) }
                notifyServiceState(pos = target)
                saveCurrentPlaybackState()
            } catch (t: Throwable) {
                Log.e(TAG, "Seek error: ${t.message}")
            }
        }
    }

    fun playNext(forceAutoPlay: Boolean? = null, isErrorSkip: Boolean = false) {
        isUserInitiatedPlay = true
        val current = _state.value.currentSong
        val isCurrentlyPlaying = _state.value.isPlaying || (withActivePlayer { it.isPlaying } == true)
        val shouldAutoPlay = forceAutoPlay ?: isCurrentlyPlaying
        val nextSong: Song = synchronized(playlistLock) {
            if (playlist.isEmpty()) return
            if (_state.value.shuffleEnabled) {
                current?.id?.let { recordSongPlayed(it) }
                if (shuffledIndices.isEmpty() || shuffledIndices.size != playlist.size) {
                    updateShuffleList(current?.id)
                }
                if (shuffledIndices.isEmpty()) {
                    playlist.first()
                } else {
                    val nextPtr = currentShufflePointer + 1
                    if (_state.value.smartShuffleEnabled && nextPtr >= shuffledIndices.size && playlist.size > 1) {
                        updateShuffleList(current?.id)
                        currentShufflePointer = if (current != null && shuffledIndices.size > 1 && playlist.getOrNull(shuffledIndices.first())?.id == current.id) {
                            1
                        } else {
                            0
                        }
                    } else {
                        currentShufflePointer = if (nextPtr < 0) 0 else nextPtr % shuffledIndices.size
                    }
                    val targetIdx = shuffledIndices.getOrElse(currentShufflePointer) { 0 }
                    val candidate = playlist.getOrElse(targetIdx) { playlist.first() }
                    if (_state.value.smartShuffleEnabled && playlist.size > 1 && candidate.id == current?.id) {
                        val altIdx = (shuffledIndices.indexOfFirst { idx -> playlist.getOrNull(idx)?.id != current.id })
                        if (altIdx >= 0) {
                            currentShufflePointer = altIdx
                            playlist[shuffledIndices[altIdx]]
                        } else {
                            candidate
                        }
                    } else {
                        candidate
                    }
                }
            } else {
                val currentIdx = playlist.indexOfFirst { it.id == current?.id }
                val nextIdx = if (currentIdx in playlist.indices) {
                    (currentIdx + 1) % playlist.size
                } else {
                    0
                }
                playlist.getOrElse(nextIdx) { playlist.first() }
            }
        }
        playSong(nextSong, autoPlay = shouldAutoPlay, resetErrorCounter = !isErrorSkip)
    }

    fun playPrevious(forceAutoPlay: Boolean? = null) {
        isUserInitiatedPlay = true
        val isCurrentlyPlaying = _state.value.isPlaying || (withActivePlayer { it.isPlaying } == true)
        val shouldAutoPlay = forceAutoPlay ?: isCurrentlyPlaying
        val currentPosition = withActivePlayer { it.currentPosition } ?: 0
        if (currentPosition > 3000) {
            seekTo(0L)
            return
        }

        val current = _state.value.currentSong
        val prevSong: Song = synchronized(playlistLock) {
            if (playlist.isEmpty()) return
            if (_state.value.shuffleEnabled) {
                if (shuffledIndices.isEmpty() || shuffledIndices.size != playlist.size) updateShuffleList(current?.id)
                if (shuffledIndices.isEmpty()) {
                    playlist.first()
                } else {
                    currentShufflePointer = if (currentShufflePointer - 1 < 0) {
                        shuffledIndices.size - 1
                    } else {
                        currentShufflePointer - 1
                    }
                    val targetIdx = shuffledIndices.getOrElse(currentShufflePointer) { 0 }
                    playlist.getOrElse(targetIdx) { playlist.first() }
                }
            } else {
                val currentIdx = playlist.indexOfFirst { it.id == current?.id }
                val prevIdx = if (currentIdx in playlist.indices) {
                    if (currentIdx - 1 < 0) playlist.size - 1 else currentIdx - 1
                } else {
                    0
                }
                playlist.getOrElse(prevIdx) { playlist.first() }
            }
        }
        playSong(prevSong, autoPlay = shouldAutoPlay)
    }

    fun skipToNext() {
        playNext()
    }

    fun skipToPrevious() {
        playPrevious()
    }

    fun toggleShuffle() {
        _state.update {
            val newShuffle = !it.shuffleEnabled
            if (newShuffle) updateShuffleList()
            it.copy(shuffleEnabled = newShuffle)
        }
        prefsManager.saveShuffle(_state.value.shuffleEnabled)
        notifyServiceState()
    }

    fun cycleRepeatMode() {
        setRepeatMode(_state.value.repeatMode.next())
    }

    fun setRepeatMode(mode: RepeatMode) {
        _state.update {
            it.copy(repeatMode = mode)
        }
        prefsManager.saveRepeat(_state.value.repeatMode.name)
        notifyServiceState()
    }

    fun enableRepeatOne() {
        setRepeatMode(RepeatMode.ONE)
    }

    fun toggleFavorite(songId: Long): Boolean {
        var isFav = false
        _state.update {
            val favs = it.favoriteIds.toMutableSet()
            if (favs.contains(songId)) {
                favs.remove(songId)
                isFav = false
            } else {
                favs.add(songId)
                isFav = true
            }
            it.copy(favoriteIds = favs)
        }
        prefsManager.saveFavorites(_state.value.favoriteIds)
        return isFav
    }

    fun clearAllFavorites() {
        _state.update { it.copy(favoriteIds = emptySet()) }
    }

    fun setFavoriteIds(favs: Set<Long>) {
        _state.update { it.copy(favoriteIds = favs) }
    }

    fun play() {
        scope.launch(Dispatchers.Main.immediate) {
            val existingCurrent = _state.value.currentSong
            val savedSongId = if (existingCurrent == null) prefsManager.loadLastPlayedSongId() else null
            val restoredFromPrefs = if (savedSongId != null) {
                synchronized(playlistLock) {
                    playlist.find { it.id == savedSongId } ?: allLibrarySongs.find { it.id == savedSongId }
                }
            } else {
                null
            }
            val current = existingCurrent ?: restoredFromPrefs ?: synchronized(playlistLock) { playlist.firstOrNull() } ?: return@launch
            if (!current.isDemoTrack && current.id > 0L && current.id != 999999L && current.id != 888888L && isTrackSourceMissing(current)) {
                isUserInitiatedPlay = true
                handleMissingOrUnplayableSong(current, shouldAutoAdvance = true)
                return@launch
            }
            val resumePosMs = if (existingCurrent == null && restoredFromPrefs != null) {
                prefsManager.loadLastPositionMs()
            } else {
                currentPositionMsNow
            }
            val player = synchronized(mediaPlayerLock) { mediaPlayer }
            if (player == null || releasedPlayers.contains(player)) {
                isUserInitiatedPlay = true
                playSong(current, autoPlay = true, initialPositionMs = resumePosMs)
                return@launch
            }
            try {
                isUserInitiatedPlay = true
                requestAudioFocus()
                val sessionId = withSpecificPlayerIfActive(player) { p ->
                    if (!p.isPlaying) {
                        p.start()
                    }
                    try { p.audioSessionId } catch (_: Throwable) { 0 }
                } ?: run {
                    playSong(current, autoPlay = true, initialPositionMs = resumePosMs)
                    return@launch
                }
                applyPlaybackParams()
                fxEngine.attachSession(player, sessionId, _state.value.audioFx)
                val curPan = if (_state.value.autoRotateEnabled) {
                    latestPanValue * _state.value.stereoWidth
                } else {
                    0.0f
                }
                applyVolumePan(curPan)
                _state.update { it.copy(isPlaying = true, audioSessionId = sessionId) }
                saveCurrentPlaybackState()
                startProgressTracker()
                VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(true)
                notifyServiceState(song = _state.value.currentSong ?: current, isPlaying = true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start player", e)
            }
        }
    }

    fun pause() {
        scope.launch(Dispatchers.Main.immediate) {
            withActivePlayer { p ->
                if (p.isPlaying) {
                    p.pause()
                }
            }
            _state.update { it.copy(isPlaying = false) }
            stopProgressTracker()
            saveCurrentPlaybackState()
            VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
            notifyServiceState(song = _state.value.currentSong, isPlaying = false)
        }
    }

    fun setAppVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        _state.update { it.copy(appVolume = clamped) }
        applyVolumePan(pan = latestPanValue, immediate = true)
    }

    private fun notifyServiceState(
        song: Song? = _state.value.currentSong,
        isPlaying: Boolean = _state.value.isPlaying,
        pos: Long = currentPositionMsNow,
        dur: Long = currentDurationMsNow
    ) {
        if (song == null) return
        val serviceActive = MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive
        if (!isPlaying && !serviceActive) return
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            MediaPlaybackService.startOrUpdate(
                context = context,
                song = song,
                isPlaying = isPlaying,
                positionMs = pos,
                durationMs = dur
            )
        } else {
            scope.launch(Dispatchers.Main.immediate) {
                if (!isPlaying && !(MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive)) return@launch
                MediaPlaybackService.startOrUpdate(
                    context = context,
                    song = song,
                    isPlaying = isPlaying,
                    positionMs = pos,
                    durationMs = dur
                )
            }
        }
    }

    // --- Fast-Forward (2x Speed) & Continuous Rewind (Gesture Support) ---

    /**
     * Sustained 2x Fast-Forward:
     * Increases playback speed to 2.0x while the Next button is held down.
     */
    fun startFastForward() {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                rewindJob?.cancel()
                rewindJob = null
                _state.update { it.copy(isFastForwarding = true, isRewinding = false) }
                val startedHere = withActivePlayer { player ->
                    var didStart = false
                    if (!player.isPlaying) {
                        player.start()
                        didStart = true
                    }
                    val params = try {
                        player.playbackParams
                    } catch (_: Throwable) {
                        PlaybackParams()
                    }
                    params.speed = 2.0f
                    player.playbackParams = params
                    didStart
                }
                if (startedHere == true) {
                    _state.update { it.copy(isPlaying = true) }
                    startProgressTracker()
                    notifyServiceState(isPlaying = true)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "startFastForward error: ${t.message}")
            }
        }
    }

    /**
     * Release Fast-Forward:
     * Instantly returns playback speed to user's set playback speed and continues playback.
     */
    fun stopFastForward() {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                _state.update { it.copy(isFastForwarding = false) }
                val startedHere = withActivePlayer { player ->
                    val params = try {
                        player.playbackParams
                    } catch (_: Throwable) {
                        PlaybackParams()
                    }
                    params.speed = _state.value.playbackSpeed
                    params.pitch = _state.value.playbackPitch
                    player.playbackParams = params
                    if (!player.isPlaying && _state.value.currentSong != null) {
                        player.start()
                        true
                    } else {
                        false
                    }
                }
                if (startedHere == true) {
                    _state.update { it.copy(isPlaying = true) }
                    startProgressTracker()
                    notifyServiceState(isPlaying = true)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "stopFastForward error: ${t.message}")
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        applyPlaybackParams()
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackPitch = clamped) }
        applyPlaybackParams()
    }

    fun applyPlaybackParams() {
        try {
            withActivePlayer { player ->
                if (!player.isPlaying && !_state.value.isPlaying) {
                    return@withActivePlayer
                }
                val current = _state.value
                val params = try {
                    player.playbackParams
                } catch (_: Throwable) {
                    PlaybackParams()
                }
                val targetSpeed = if (current.isFastForwarding) {
                    2.0f
                } else {
                    current.playbackSpeed
                }
                val targetPitch = current.playbackPitch
                params.speed = targetSpeed
                params.pitch = targetPitch
                player.playbackParams = params
                Log.d(TAG, "Applied playbackParams: speed=$targetSpeed, pitch=$targetPitch")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "applyPlaybackParams error: ${t.message}")
        }
    }

    /**
     * Sustained 2x Continuous Rewind:
     * Smoothly seeks backward at 2.0x speed while the Previous button is held down.
     */
    fun startRewind() {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                rewindJob?.cancel()
                _state.update { it.copy(isRewinding = true, isFastForwarding = false) }
                withActivePlayer { player ->
                    try {
                        val params = player.playbackParams
                        if (params.speed != 1.0f) {
                            params.speed = 1.0f
                            player.playbackParams = params
                        }
                    } catch (_: Throwable) {}
                } ?: return@launch

                val tickMs = 150L
                rewindJob = scope.launch(Dispatchers.Main.immediate) {
                    while (isActive) {
                        val target = withActivePlayer { p ->
                            val cur = try { p.currentPosition.toLong() } catch (_: Throwable) { _progressState.value.positionMs }
                            // While playing forward at 1x during tickMs, MediaPlayer advances ~tickMs;
                            // subtract 3*tickMs so net rewind rate is 2.0x backward (or 2*tickMs if paused).
                            val stepMs = if (p.isPlaying) tickMs * 3L else tickMs * 2L
                            val t = (cur - stepMs).coerceAtLeast(0L)
                            try { p.seekTo(t.toInt()) } catch (_: Throwable) {}
                            t
                        }
                        if (target != null) {
                            syncProgress(target, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                            if (target <= 0L) {
                                break
                            }
                        }
                        delay(tickMs)
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "startRewind error: ${t.message}")
            }
        }
    }

    /**
     * Release Rewind:
     * Stops continuous 2x rewind and resumes normal playback speed.
     */
    fun stopRewind() {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                rewindJob?.cancel()
                rewindJob = null
                _state.update { it.copy(isRewinding = false) }
                val startedHere = withActivePlayer { player ->
                    try {
                        val params = try {
                            player.playbackParams
                        } catch (_: Throwable) {
                            PlaybackParams()
                        }
                        params.speed = _state.value.playbackSpeed
                        params.pitch = _state.value.playbackPitch
                        player.playbackParams = params
                    } catch (_: Throwable) {}
                    if (!player.isPlaying && _state.value.currentSong != null) {
                        player.start()
                        true
                    } else {
                        false
                    }
                }
                if (startedHere == true) {
                    _state.update { it.copy(isPlaying = true) }
                    startProgressTracker()
                    notifyServiceState(isPlaying = true)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "stopRewind error: ${t.message}")
            }
        }
    }

    private fun handleMissingOrUnplayableSong(failedSong: Song, shouldAutoAdvance: Boolean) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            scope.launch(Dispatchers.Main.immediate) {
                handleMissingOrUnplayableSong(failedSong, shouldAutoAdvance)
            }
            return
        }
        if (!activeMissingSongIds.add(failedSong.id)) return
        try {
            val isStillRelevant = _state.value.currentSong?.id == failedSong.id ||
                synchronized(playlistLock) { playlist.any { it.id == failedSong.id } }
            if (!isStillRelevant) {
                return
            }
            if (preparingSongId == failedSong.id) {
                try { prepareJob?.cancel() } catch (_: Throwable) {}
                prepareJob = null
                preparingSongId = null
                preparingTrackKey = ""
            }
            val remaining = removeFromPlaylistSafe(failedSong.id)
            synchronized(playlistLock) {
                allLibrarySongs = allLibrarySongs.filter { it.id != failedSong.id }
            }
            val playableRemaining = remaining.filter {
                it.isDemoTrack || it.id < 0L || it.id == 999999L || it.id == 888888L || !isTrackSourceMissing(it)
            }
            val isForegroundOrServiceActive = FloatingPlayerService.isAppInForeground ||
                (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive)
            if (playableRemaining.isNotEmpty() && shouldAutoAdvance && isUserInitiatedPlay && consecutiveErrorSkipCount < 6 && isForegroundOrServiceActive) {
                consecutiveErrorSkipCount++
                synchronized(playlistLock) {
                    playlist = playableRemaining
                    _activePlaylistState.value = playableRemaining
                    updateShuffleList()
                }
                playNext(forceAutoPlay = true, isErrorSkip = true)
            } else {
                consecutiveErrorSkipCount = 0
                releaseCurrentMediaPlayerSafe()
                stopProgressTracker()
                val fallbackSong = playableRemaining.firstOrNull()
                val fallbackDur = fallbackSong?.durationMs ?: 0L
                syncProgress(0L, fallbackDur)
                _state.update {
                    it.copy(
                        currentSong = fallbackSong,
                        isPlaying = false,
                        isFastForwarding = false,
                        isRewinding = false,
                        durationMs = fallbackDur,
                        currentPositionMs = 0L,
                        audioSessionId = 0
                    )
                }
                VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
                if (fallbackSong == null) {
                    MediaPlaybackService.stop(context)
                } else if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                    notifyServiceState(song = fallbackSong, isPlaying = false, pos = 0L, dur = fallbackDur)
                }
            }
        } finally {
            activeMissingSongIds.remove(failedSong.id)
        }
    }

    private fun isTrackSourceMissing(song: Song): Boolean {
        if (song.isDemoTrack) {
            return song.path.isNotEmpty() && !java.io.File(song.path).exists()
        }
        val uri = song.uri
        if (uri != Uri.EMPTY && uri.scheme == "content") {
            return !AudioScanner.isContentUriAccessible(context, uri)
        }
        if (uri != Uri.EMPTY && uri.scheme == "file") {
            val filePath = uri.path
            return filePath.isNullOrBlank() || !java.io.File(filePath).exists()
        }
        if (song.path.isNotEmpty()) {
            return !AudioScanner.isMediaFileAccessibleOrUnknown(song.path)
        }
        return uri == Uri.EMPTY
    }

    private fun handleTrackCompletion(completedPlayer: MediaPlayer? = null) {
        val currentActive = synchronized(mediaPlayerLock) { mediaPlayer }
        if (isSwitchingTrack || (completedPlayer != null && (completedPlayer !== currentActive || releasedPlayers.contains(completedPlayer)))) {
            return
        }
        scope.launch(Dispatchers.Main.immediate) {
            val activePlayerNow = synchronized(mediaPlayerLock) { mediaPlayer }
            if (isSwitchingTrack || (completedPlayer != null && (completedPlayer !== activePlayerNow || releasedPlayers.contains(completedPlayer)))) {
                return@launch
            }
            rewindJob?.cancel()
            rewindJob = null
            _state.update { it.copy(isFastForwarding = false, isRewinding = false) }
            when (_state.value.repeatMode) {
                RepeatMode.ONE -> {
                    seekTo(0L)
                    val restarted = withActivePlayer {
                        it.start()
                        true
                    } == true
                    if (restarted) {
                        _state.update { it.copy(isPlaying = true, playSessionId = it.playSessionId + 1) }
                        notifyServiceState(isPlaying = true)
                    }
                }
                RepeatMode.ALL -> {
                    playNext(forceAutoPlay = true)
                }
                RepeatMode.OFF -> {
                    val current = _state.value.currentSong
                    val isAtEnd = synchronized(playlistLock) {
                        val currentIndex = playlist.indexOfFirst { it.id == current?.id }
                        !_state.value.shuffleEnabled && currentIndex == playlist.size - 1
                    }
                    if (isAtEnd) {
                        syncProgress(0L, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                        _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
                    } else {
                        playNext(forceAutoPlay = true)
                    }
                }
            }
        }
    }

    // --- 360° ROTATION CONTROLS ---

    /**
     * When auto rotate is toggled off, reset orbit angle and smoothly de-zipper to dead center.
     */
    fun setAutoRotateEnabled(enabled: Boolean) {
        if (!enabled) {
            orbitAngleRad = 0.0f
            latestPanValue = 0.0f
            _orbitTelemetry.value = OrbitTelemetry()
            _state.update {
                it.copy(
                    autoRotateEnabled = false,
                    currentAngleDegrees = 0.0f,
                    currentPanValue = 0.0f,
                    manualPan = 0.0f
                )
            }
            applyVolumePan(pan = 0.0f, immediate = true)
        } else {
            _state.update { it.copy(autoRotateEnabled = true) }
            if (autoRotateJob?.isActive != true) {
                startAutoRotateLoop()
            }
        }
    }

    fun setAutoRotateSpeed(speedSec: Float) {
        _state.update { it.copy(autoRotateSpeedSec = speedSec.coerceIn(0.5f, 20.0f)) }
    }

    fun setRotationSpeedMultiplier(multiplier: Float) {
        _state.update { it.copy(rotationSpeedMultiplier = multiplier.coerceIn(0.1f, 5.0f)) }
    }

    fun setRandomRotationEnabled(enabled: Boolean) {
        _state.update { it.copy(randomRotationEnabled = enabled) }
        if (enabled && !_state.value.autoRotateEnabled) {
            _state.update { it.copy(autoRotateEnabled = true) }
        }
    }

    fun setAutoRotateDirection(dir: AutoRotateDirection) {
        _state.update { it.copy(autoRotateDirection = dir) }
    }

    fun setStereoWidth(width: Float) {
        _state.update { it.copy(stereoWidth = width.coerceIn(0.2f, 1.0f)) }
    }

    fun setManualPan(pan: Float) {
        val clamped = pan.coerceIn(-1.0f, 1.0f)
        _state.update { it.copy(manualPan = clamped) }
        if (!_state.value.autoRotateEnabled) {
            val effectivePan = (clamped * _state.value.stereoWidth).coerceIn(-1.0f, 1.0f)
            applyVolumePan(pan = effectivePan, immediate = false)
        }
    }

    // --- 3D Audio DSP & 10-Band Equalizer Controls ---

    fun restoreAudioFx(fxState: AudioFxState) {
        val clean = fxState.normalized()
        _state.update { it.copy(audioFx = clean) }
        fxEngine.apply(clean)
        if (clean.enabled && clean.orbitIntensity > 0f) {
            syncOrbitFromFxIntensity(clean.orbitIntensity)
        }
    }

    private fun updateAudioFx(transform: (AudioFxState) -> AudioFxState) {
        var nextFx: AudioFxState = AudioFxState()
        _state.update { cur ->
            nextFx = transform(cur.audioFx).normalized()
            cur.copy(audioFx = nextFx)
        }
        fxEngine.apply(nextFx)
    }

    private fun syncOrbitFromFxIntensity(intensityPercent: Float) {
        val clamped = intensityPercent.coerceIn(0f, 100f)
        if (clamped <= 0.5f) {
            if (_state.value.autoRotateEnabled && _state.value.audioFx.orbitIntensity <= 0.5f) {
                setAutoRotateEnabled(false)
            }
        } else {
            // Map 0..100% orbit intensity smoothly to 0.35x..2.6x rotation speed multiplier
            val mult = (0.35f + (clamped / 100f) * 2.25f).coerceIn(0.2f, 4.0f)
            _state.update { it.copy(rotationSpeedMultiplier = mult) }
            if (!_state.value.autoRotateEnabled) {
                setAutoRotateEnabled(true)
            }
        }
    }

    fun setFxEnabled(enabled: Boolean) {
        val curSpace = _state.value.audioFx.space
        if (enabled && curSpace == AcousticSpace.OFF) {
            selectAcousticSpace(AcousticSpace.HALL)
            return
        }
        updateAudioFx { it.copy(enabled = enabled) }
        if (!enabled) {
            if (_state.value.audioFx.orbitIntensity > 0f && _state.value.autoRotateEnabled) {
                setAutoRotateEnabled(false)
            }
        } else if (_state.value.audioFx.orbitIntensity > 0f) {
            syncOrbitFromFxIntensity(_state.value.audioFx.orbitIntensity)
        }
    }

    fun selectAcousticSpace(space: AcousticSpace) {
        updateAudioFx { it.withSpace(space) }
        if (space == AcousticSpace.OFF) {
            setAutoRotateEnabled(false)
            setStereoWidth(1.0f)
        } else {
            syncOrbitFromFxIntensity(space.orbitIntensity)
            val widthNorm = (space.stereoExpand / 100f).coerceIn(0.2f, 1.0f)
            setStereoWidth(if (space.stereoExpand >= 100f) 1.0f else widthNorm)
        }
    }

    fun setFxStereoExpand(percent: Float) {
        val clamped = percent.coerceIn(0f, 200f)
        updateAudioFx {
            it.copy(
                enabled = true,
                space = if (it.space == AcousticSpace.OFF) AcousticSpace.STUDIO else it.space,
                stereoExpand = clamped
            )
        }
        if (clamped < 100f) {
            setStereoWidth((clamped / 100f).coerceIn(0.2f, 1.0f))
        } else {
            setStereoWidth(1.0f)
        }
    }

    fun setFxReverbMix(percent: Float) {
        val clamped = percent.coerceIn(0f, 100f)
        updateAudioFx {
            it.copy(
                enabled = true,
                space = if (it.space == AcousticSpace.OFF) AcousticSpace.HALL else it.space,
                reverbMix = clamped
            )
        }
    }

    fun setFxOrbitIntensity(percent: Float) {
        val clamped = percent.coerceIn(0f, 100f)
        updateAudioFx {
            it.copy(
                enabled = true,
                space = if (it.space == AcousticSpace.OFF) AcousticSpace.SURROUND else it.space,
                orbitIntensity = clamped
            )
        }
        syncOrbitFromFxIntensity(clamped)
    }

    fun setFxEchoMix(percent: Float) {
        val clamped = percent.coerceIn(0f, 80f)
        updateAudioFx {
            it.copy(
                enabled = true,
                space = if (it.space == AcousticSpace.OFF) AcousticSpace.STUDIO else it.space,
                echoMix = clamped
            )
        }
    }

    fun setFxAquaDepth(percent: Float) {
        val clamped = percent.coerceIn(0f, 100f)
        updateAudioFx {
            it.copy(
                enabled = true,
                space = if (it.space == AcousticSpace.OFF) AcousticSpace.AQUATICS else it.space,
                aquaDepth = clamped
            )
        }
    }

    fun setFxPreampDb(db: Float) {
        updateAudioFx { it.copy(enabled = true, preampDb = db.coerceIn(-12f, 12f)) }
    }

    fun setFxBassDb(db: Float) {
        updateAudioFx { it.copy(enabled = true, bassDb = db.coerceIn(-12f, 12f)) }
    }

    fun setFxTrebleDb(db: Float) {
        updateAudioFx { it.copy(enabled = true, trebleDb = db.coerceIn(-12f, 12f)) }
    }

    fun setFxLimiterEnabled(enabled: Boolean) {
        updateAudioFx { it.copy(limiterEnabled = enabled) }
    }

    fun selectEqPreset(preset: EqPreset) {
        updateAudioFx { it.withEqPreset(preset) }
    }

    fun setEqBandGain(index: Int, db: Float) {
        updateAudioFx { it.withEqBand(index, db) }
    }

    fun resetAudioFx() {
        updateAudioFx { AudioFxState.FLAT_RESET }
        setAutoRotateEnabled(false)
        setStereoWidth(1.0f)
    }

    fun resetSpatialEffects() {
        orbitAngleRad = 0.0f
        latestPanValue = 0.0f
        _orbitTelemetry.value = OrbitTelemetry()
        _state.update {
            it.copy(
                autoRotateEnabled = false,
                randomRotationEnabled = false,
                manualPan = 0.0f,
                currentAngleDegrees = 0.0f,
                currentPanValue = 0.0f,
                stereoWidth = 1.0f,
                audioFx = it.audioFx.copy(orbitIntensity = 0f)
            )
        }
        fxEngine.apply(_state.value.audioFx)
        applyVolumePan(pan = 0.0f, immediate = true)
    }

    fun resetAudioSettings() {
        orbitAngleRad = 0.0f
        latestPanValue = 0.0f
        _orbitTelemetry.value = OrbitTelemetry()
        _state.update {
            it.copy(
                autoRotateEnabled = false,
                autoRotateSpeedSec = 6.0f,
                rotationSpeedMultiplier = 1.0f,
                autoRotateDirection = AutoRotateDirection.LEFT_TO_RIGHT,
                randomRotationEnabled = false,
                stereoWidth = 1.0f,
                manualPan = 0.0f,
                currentAngleDegrees = 0.0f,
                currentPanValue = 0.0f,
                audioFx = AudioFxState.FLAT_RESET
            )
        }
        fxEngine.apply(AudioFxState.FLAT_RESET)
        applyVolumePan(pan = 0.0f, immediate = true)
        withActivePlayer { it.setVolume(1.0f, 1.0f) }
    }

    fun restoreSavedSettings(
        favorites: Set<Long>,
        shuffle: Boolean = false,
        smartShuffle: Boolean = prefsManager.loadSmartShuffleEnabled(),
        repeat: RepeatMode = RepeatMode.OFF,
        appVolume: Float = 1.0f
    ) {
        _state.update {
            it.copy(
                favoriteIds = favorites,
                shuffleEnabled = shuffle,
                smartShuffleEnabled = smartShuffle,
                repeatMode = repeat,
                appVolume = appVolume.coerceIn(0f, 1f)
            )
        }
        if (shuffle) updateShuffleList()
        applyVolumePan(pan = if (_state.value.autoRotateEnabled) latestPanValue else 0.0f, immediate = true)
    }

    /**
     * Continuous Orbit Calculations & Audio Parameter Smoothing Loop:
     * Calculates the panning position smoothly along a continuous angular trajectory
     * (0 to 2π radians) linked to the orbit speed cycle, and executes real-time
     * parameter smoothing (de-zippering) to eliminate clicks and jumps.
     */
    private fun startAutoRotateLoop() {
        autoRotateJob?.cancel()
        autoRotateJob = scope.launch(Dispatchers.Default) {
            var lastUiUpdateAngle = -1f
            while (isActive) {
                try {
                    val currentState = _state.value

                    if (currentState.autoRotateEnabled) {
                        val speedMult = currentState.rotationSpeedMultiplier.coerceIn(0.1f, 5.0f)
                        val baseSpeed = currentState.autoRotateSpeedSec.coerceAtLeast(0.5f)
                        val speed = (baseSpeed / speedMult).coerceAtLeast(0.2f)
                        val angularVelocityRadPerSec = TWO_PI / speed
                        val deltaRad = angularVelocityRadPerSec * (ORBIT_UPDATE_INTERVAL_MS / 1000.0f)

                        val rawPan: Float
                        val angleDegrees: Float

                        if (currentState.randomRotationEnabled) {
                            if (abs(orbitAngleRad - randomTargetAngleRad) < 0.06f || randomTargetTimer <= 0) {
                                val randNorm = kotlin.random.Random.nextFloat()
                                randomTargetAngleRad = (randNorm * Math.PI.toFloat()) - HALF_PI
                                randomTargetTimer = (speed * 18).toInt().coerceAtLeast(10)
                            } else {
                                randomTargetTimer--
                            }

                            val step = (deltaRad * 0.85f).coerceAtLeast(0.012f)
                            if (orbitAngleRad < randomTargetAngleRad) {
                                orbitAngleRad = (orbitAngleRad + step).coerceAtMost(randomTargetAngleRad)
                            } else {
                                orbitAngleRad = (orbitAngleRad - step).coerceAtLeast(randomTargetAngleRad)
                            }

                            rawPan = sin(orbitAngleRad).coerceIn(-1.0f, 1.0f)
                            angleDegrees = Math.toDegrees(orbitAngleRad.toDouble()).toFloat()
                        } else {
                            orbitAngleRad = if (currentState.autoRotateDirection == AutoRotateDirection.LEFT_TO_RIGHT) {
                                (orbitAngleRad + deltaRad) % TWO_PI
                            } else {
                                val prev = orbitAngleRad - deltaRad
                                if (prev < 0f) prev + TWO_PI else prev
                            }

                            rawPan = sin(orbitAngleRad)
                            angleDegrees = (Math.toDegrees(orbitAngleRad.toDouble()).toFloat() % 360.0f + 360.0f) % 360.0f
                        }

                        val effectivePan = (rawPan * currentState.stereoWidth).coerceIn(-1.0f, 1.0f)

                        // Update UI Radar telemetry smoothly via isolated OrbitTelemetry flow
                        latestPanValue = rawPan
                        if (abs(angleDegrees - lastUiUpdateAngle) >= 1.5f) {
                            lastUiUpdateAngle = angleDegrees
                            _orbitTelemetry.value = OrbitTelemetry(
                                angleDegrees = angleDegrees,
                                panValue = rawPan
                            )
                        }

                        val isPlaying = if (!isSwitchingTrack) (withActivePlayer { it.isPlaying } == true) else false
                        if (!isSwitchingTrack && (isPlaying || currentState.isPlaying) && synchronized(mediaPlayerLock) { mediaPlayer } != null) {
                            applyVolumePan(
                                pan = effectivePan,
                                immediate = false
                            )
                        }
                    }

                    // Audio Parameter Smoothing (De-zippering) execution
                    performDezipperingStep()

                    // Aquatics submerged low-pass LFO modulation (internally throttled)
                    fxEngine.tickAquaLfo(
                        dtSec = ORBIT_UPDATE_INTERVAL_MS / 1000.0f,
                        isPlaying = currentState.isPlaying
                    )

                } catch (t: Throwable) {
                    Log.w(TAG, "Error in 360 rotation tick: ${t.message}")
                }
                delay(ORBIT_UPDATE_INTERVAL_MS)
            }
        }
    }

    /**
     * Constant Power Panning (Equal-Power Sine/Cosine Pan Law):
     *   gain_L = cos(theta), gain_R = sin(theta)
     * where theta = ((pan + 1) / 2) * (pi / 2).
     * Guarantees gain_L^2 + gain_R^2 = 1.0 for uniform perceived volume across the stereo field.
     */
    private fun applyVolumePan(pan: Float, immediate: Boolean = false) {
        if (isSwitchingTrack) return
        val clampedPan = pan.coerceIn(-1.0f, 1.0f)
        val appVol = _state.value.appVolume.coerceIn(0.0f, 1.0f)

        val theta = ((clampedPan + 1.0f) * 0.5f) * HALF_PI
        val gainL = cos(theta) * appVol
        val gainR = sin(theta) * appVol

        val finalTargetLeft = if (appVol <= 0.001f) 0.0f else gainL.coerceIn(0.0f, 1.0f)
        val finalTargetRight = if (appVol <= 0.001f) 0.0f else gainR.coerceIn(0.0f, 1.0f)

        targetLeftGain = finalTargetLeft
        targetRightGain = finalTargetRight

        if (immediate) {
            smoothedLeftGain = finalTargetLeft
            smoothedRightGain = finalTargetRight
            lastAppliedLeftGain = finalTargetLeft
            lastAppliedRightGain = finalTargetRight
            if (!isSwitchingTrack) {
                withActivePlayer { player ->
                    player.setVolume(finalTargetLeft, finalTargetRight)
                    lastVolumeAppliedTimeMs = System.currentTimeMillis()
                }
            }
        }
    }

    /**
     * Audio Parameter Smoothing (De-zippering):
     * Smooths transitions of gain values using exponential interpolation
     * (one-pole lowpass filter) and slew-rate limiting to eliminate buffer-level
     * clicks, pops, and zipper noise during rapid panning or sudden parameter jumps.
     */
    private fun performDezipperingStep(): Boolean {
        val deltaL = (targetLeftGain - smoothedLeftGain).coerceIn(-MAX_GAIN_SLEW_PER_STEP, MAX_GAIN_SLEW_PER_STEP)
        smoothedLeftGain = if (abs(targetLeftGain - smoothedLeftGain) < 0.0008f) {
            targetLeftGain
        } else {
            (smoothedLeftGain + deltaL * DE_ZIPPER_SMOOTHING_ALPHA).coerceIn(0f, 1f)
        }

        val deltaR = (targetRightGain - smoothedRightGain).coerceIn(-MAX_GAIN_SLEW_PER_STEP, MAX_GAIN_SLEW_PER_STEP)
        smoothedRightGain = if (abs(targetRightGain - smoothedRightGain) < 0.0008f) {
            targetRightGain
        } else {
            (smoothedRightGain + deltaR * DE_ZIPPER_SMOOTHING_ALPHA).coerceIn(0f, 1f)
        }

        val now = System.currentTimeMillis()
        val timeSinceLastVolume = now - lastVolumeAppliedTimeMs
        val diffL = abs(smoothedLeftGain - lastAppliedLeftGain)
        val diffR = abs(smoothedRightGain - lastAppliedRightGain)

        // Only issue MediaPlayer volume IPC when gain difference is noticeable (> 0.015f)
        // or periodically (every 50ms) if difference > 0.003f
        val shouldApply = (diffL > 0.015f || diffR > 0.015f) ||
                (timeSinceLastVolume >= 50L && (diffL > 0.003f || diffR > 0.003f))

        if (shouldApply) {
            if (!isSwitchingTrack) {
                withActivePlayer { player ->
                    player.setVolume(smoothedLeftGain, smoothedRightGain)
                    lastAppliedLeftGain = smoothedLeftGain
                    lastAppliedRightGain = smoothedRightGain
                    lastVolumeAppliedTimeMs = now
                }
            }
            return true
        }
        return false
    }

    private fun startProgressTracker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                if (isSwitchingTrack) {
                    delay(120L)
                    continue
                }
                try {
                    val isVirtualSong = _state.value.currentSong?.id == -999L
                    val poll = withActivePlayer { player ->
                        val playing = player.isPlaying
                        if (playing) {
                            val pos = player.currentPosition.toLong()
                            val dur = if (isVirtualSong) {
                                _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs)
                            } else {
                                player.duration.toLong().coerceAtLeast(pos)
                            }
                            Triple(true, pos, dur)
                        } else {
                            Triple(false, 0L, 0L)
                        }
                    }
                    val realIsPlaying = poll?.first == true
                    if (_state.value.isPlaying != realIsPlaying) {
                        _state.update { it.copy(isPlaying = realIsPlaying) }
                        notifyServiceState(isPlaying = realIsPlaying)
                    }
                    if (poll != null && realIsPlaying) {
                        val pos = poll.second
                        val dur = poll.third
                        syncProgress(pos, dur)

                        // Periodically persist playback position (~2s) so swipe-kill / process death retains exact timestamp
                        val now = System.currentTimeMillis()
                        if (now - lastPositionSavedAtMs >= 2000L) {
                            lastPositionSavedAtMs = now
                            val activeSong = _state.value.currentSong
                            if (activeSong != null && activeSong.id != -999L && activeSong.id != 999999L && activeSong.id != 888888L) {
                                prefsManager.saveLastPlayback(
                                    songId = activeSong.id,
                                    positionMs = pos.coerceAtLeast(0L),
                                    isDemo = activeSong.isDemoTrack,
                                    shuffle = _state.value.shuffleEnabled,
                                    repeatModeName = _state.value.repeatMode.name,
                                    commitSync = false
                                )
                            }
                        }
                    }
                } catch (t: Throwable) {
                    // Ignore transition states
                }
                val isUiOrFloatingVisible = FloatingPlayerService.isAppInForeground ||
                    FloatingPlayerService.isRunning ||
                    FloatingPlayerService.isPreviewMode
                val pollDelayMs = if (isUiOrFloatingVisible) 250L else 950L
                delay(pollDelayMs)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun applyAllEffects() {
        applyPlaybackParams()
        fxEngine.apply(_state.value.audioFx)
    }

    fun release() {
        if (instance == this) {
            instance = null
        }
        unregisterAudioBecomingNoisyReceiver()
        abandonAudioFocus()
        try {
            MediaPlaybackService.stop(context)
        } catch (t: Throwable) {}
        progressJob?.cancel()
        autoRotateJob?.cancel()
        rewindJob?.cancel()
        try {
            activeReleaseJob?.cancel()
            activeReleaseJob = null
        } catch (_: Throwable) {}
        fxEngine.release()
        val oldPlayer = detachCurrentPlayer()
        releaseMediaPlayerInstance(oldPlayer)
        try {
            scope.cancel()
        } catch (_: Throwable) {}
    }
}

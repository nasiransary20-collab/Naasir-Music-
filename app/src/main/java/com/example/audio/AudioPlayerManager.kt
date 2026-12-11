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
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.example.model.AutoRotateDirection
import com.example.model.DpsProfile
import com.example.model.EqualizerFrequencies
import com.example.model.EqualizerPresets
import com.example.model.EqualizerState
import com.example.model.Naasir3dAudioState
import com.example.model.Naasir3dPreset
import com.example.model.ReverbPreset
import com.example.model.reverbPresets
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.SpatialEnvironment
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
    // 3D Audio Effects (Defaults to OFF so no effects alter playback per User Request 1)
    val autoRotateEnabled: Boolean = false,
    val autoRotateSpeedSec: Float = 6.0f, // seconds per full 360 circle
    val rotationSpeedMultiplier: Float = 1.0f, // 0.1x to 5.0x
    val autoRotateDirection: AutoRotateDirection = AutoRotateDirection.LEFT_TO_RIGHT,
    val randomRotationEnabled: Boolean = false, // -90° to +90° random stochastic rotation
    val stereoWidth: Float = 1.0f, // 0.2 to 1.0 (stereo panning depth)
    val manualPan: Float = 0.0f, // -1.0 (full left) to 1.0 (full right)
    val currentAngleDegrees: Float = 0.0f, // 0 to 360 for UI Radar
    val currentPanValue: Float = 0.0f, // -1.0 to 1.0 for UI meter
    val virtualizerEnabled: Boolean = false,
    val virtualizerStrength: Int = 0, // 0 to 1000 (0% to 100%)
    val virtualizerMode: String = "Headphones", // "Headphones" or "External Speakers"
    val bassBoostEnabled: Boolean = false,
    val bassBoostStrength: Int = 0, // 0 to 1000
    // Acoustic Environment Master & Controls
    val reverbMasterEnabled: Boolean = false,
    val reverbWetDryMix: Float = 0.70f, // 0.0f to 1.0f
    val reverbDecayTime: Float = 2.0f, // 0.1f to 5.0f seconds
    val spatialEnvironment: SpatialEnvironment = SpatialEnvironment.STUDIO_DRY,
    // Naasir 3D Audio Effect State (Dedicated 3D Reverb & Echo DSP Engine)
    val naasir3dState: Naasir3dAudioState = Naasir3dAudioState(),
    // DPS Audio Engine
    val dpsEnabled: Boolean = false,
    val dpsProfile: DpsProfile = DpsProfile.MUSIC,
    val dpsBassBoost: Int = 50, // 0 to 100%
    val dpsClarity: Int = 50, // 0 to 100%
    val soundstageDistance: String = "MEDIUM", // NEAR, MEDIUM, FAR, STADIUM
    val elevation: String = "EYE_LEVEL", // ABOVE, EYE_LEVEL, BELOW
    val headShadowEnabled: Boolean = false,
    val binauralWidener: Float = 1.0f, // 0.5 to 2.0
    val isEffectSupported: Boolean = true,
    // 13-Band Equalizer State
    val equalizerState: EqualizerState = EqualizerState(),
    // Stereo Delay / Echo Audio Effect (Rack Style)
    val delayEnabled: Boolean = false,
    val delayTimeMs: Int = 350, // 50ms to 1000ms (default 350ms)
    val delayFeedbackPercent: Int = 40, // 0% to 85% (default 40%)
    val delayMixPercent: Int = 30, // 0% to 100% (default 30%)
    // 64-Bit Custom Audio Engine & Direct Volume Control (DVC)
    val is64BitAudioEngine: Boolean = true,
    val isDvcEnabled: Boolean = true,
    val dvcHeadroomDb: Float = -2.0f,
    // AAudio / Oboe Native Low-Latency Engine & Mixer Bypass
    val isAaudioEngineEnabled: Boolean = true,
    val isMixerBypassed: Boolean = true,
    val isOboeExclusiveMode: Boolean = true,
    val isBitPerfectOutput: Boolean = true,
    val aaudioBufferMultiplier: Int = 2, // 2x burst = double buffer (Oboe standard)
    val aaudioTelemetry: AudioEngineTelemetry = AudioEngineTelemetry(),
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
    private val releasedPlayers: MutableSet<MediaPlayer> =
        java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(java.util.WeakHashMap()))
    private val nativeTeardownMutex = Mutex()
    @Volatile
    private var activeReleaseJob: Job? = null
    private var virtualizer: Virtualizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null
    private var environmentalReverb: EnvironmentalReverb? = null
    private var hardwareEqualizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private val effectsLock = Any()
    private var currentAttachedAudioSessionId: Int = -1
    private var lastAcousticPreset: Short = -1
    private var lastAcousticActive: Boolean = false
    private var isReverbAuxAttached: Boolean = false
    private var isVirtualizerSupported: Boolean = true
    private var isBassBoostSupported: Boolean = true
    private var isEqualizerSupported: Boolean = true
    private var isLoudnessEnhancerSupported: Boolean = true
    private var isDpsSupported: Boolean = true

    // Dedicated Real-time Stereo Delay / Echo DSP Processor
    val stereoDelayProcessor = StereoDelayAudioProcessor()

    // 64-Bit Custom Audio Engine & Direct Volume Control (DVC)
    val customAudioEngine64Bit = CustomAudioEngine64Bit.getInstance(context)

    // AAudio / Oboe Low-Latency Native Audio Engine (Mixer Bypass)
    val aaudioNativeEngine = AaudioNativeAudioEngine.getInstance(context)

    private val _state = MutableStateFlow(PlayerState(aaudioTelemetry = aaudioNativeEngine.getTelemetry()))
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
    private var virtualProgressJob: Job? = null
    private var lastPartyBroadcastTime: Long = 0L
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
        synchronized(oldPlayer) {
            if (!releasedPlayers.add(oldPlayer)) return
            try { oldPlayer.setOnErrorListener(null) } catch (_: Throwable) {}
            try { oldPlayer.setOnCompletionListener(null) } catch (_: Throwable) {}
            try { oldPlayer.setAuxEffectSendLevel(0.0f) } catch (_: Throwable) {}
            try { oldPlayer.attachAuxEffect(0) } catch (_: Throwable) {}
            try { if (oldPlayer.isPlaying) oldPlayer.stop() } catch (_: Throwable) {}
            try { oldPlayer.reset() } catch (_: Throwable) {}
            try { oldPlayer.release() } catch (_: Throwable) {}
        }
    }

    private suspend fun performNativeTeardown(
        oldPlayer: MediaPlayer?,
        detachedEffects: List<AudioEffect>
    ) {
        if (oldPlayer == null && detachedEffects.isEmpty()) return
        nativeTeardownMutex.withLock {
            if (oldPlayer != null) {
                synchronized(oldPlayer) {
                    if (!releasedPlayers.contains(oldPlayer)) {
                        try { oldPlayer.setAuxEffectSendLevel(0.0f) } catch (_: Throwable) {}
                        try { oldPlayer.attachAuxEffect(0) } catch (_: Throwable) {}
                    }
                }
            }
            if (detachedEffects.isNotEmpty()) {
                synchronized(effectsLock) {
                    releaseDetachedEffects(detachedEffects)
                }
            }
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
        // Do not overwrite user's local last-played song with ephemeral party/virtual stream placeholders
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

    /**
     * Strict party track matching: requires exact normalized title match AND duration within ±2000ms
     * (when both durations are known) so two different files with similar names never desync.
     */
    fun findSongByTitleStrict(title: String, expectedDurationMs: Long = 0L): Song? {
        if (title.isBlank()) return null
        val target = normalizeTitle(title)
        if (target.isEmpty()) return null

        fun matchesStrictly(song: Song): Boolean {
            if (normalizeTitle(song.title) != target) return false
            if (expectedDurationMs > 0L && song.durationMs > 0L) {
                if (abs(song.durationMs - expectedDurationMs) > 2000L) return false
            }
            return true
        }

        val playlistSnapshot = synchronized(playlistLock) { playlist }
        return playlistSnapshot.find(::matchesStrictly) ?: allLibrarySongs.find(::matchesStrictly)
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

    fun isPartyGuest(): Boolean {
        return try {
            val cloud = com.example.sync.CloudPartySyncManager.getInstance(context).cloudState.value
            val local = com.example.sync.ListenTogetherSyncManager.getInstance(context).sessionState.value
            cloud.isJoinedCloud || local.isConnectedToHost
        } catch (_: Throwable) {
            false
        }
    }

    fun isPartyHost(): Boolean {
        return try {
            val cloud = com.example.sync.CloudPartySyncManager.getInstance(context).cloudState.value
            val local = com.example.sync.ListenTogetherSyncManager.getInstance(context).sessionState.value
            cloud.isHostingCloud || local.isHosting
        } catch (_: Throwable) {
            false
        }
    }

    fun isInActiveParty(): Boolean = isPartyGuest() || isPartyHost()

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
        val missingCurId = if (curSnapshot != null && !isProtectedSnapshot && dedupedSongs.none { it.id == curSnapshot.id } && isTrackSourceMissing(curSnapshot)) {
            curSnapshot.id
        } else {
            null
        }
        val firstPlayableCandidate = if (dedupedSongs.isNotEmpty()) {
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
            val isCurrentSourceMissing = cur != null && !isProtectedCurrentTrack && updated == null && (
                cur.id == missingCurId || isTrackSourceMissing(cur)
            )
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
                        if (isPartyGuest()) {
                            Log.d(TAG, "setPlaylist: suppressed autoloading local track while connected as party guest")
                            return@launch
                        }
                        val nextSong = firstPlayableCandidate?.takeIf { cand -> dedupedSongs.any { it.id == cand.id } }
                            ?: dedupedSongs.firstOrNull { !isTrackSourceMissing(it) }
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

    private fun detachCurrentPlayerAndEffects(): Pair<MediaPlayer?, List<AudioEffect>> {
        playbackGeneration.incrementAndGet()
        isSwitchingTrack = true
        val oldPlayer = synchronized(mediaPlayerLock) {
            val prev = mediaPlayer
            mediaPlayer = null
            prev
        }
        val detachedEffects = synchronized(effectsLock) {
            detachEffectsLocked()
        }
        return oldPlayer to detachedEffects
    }

    private fun releaseCurrentMediaPlayerSafe() {
        val (oldPlayer, detachedEffects) = detachCurrentPlayerAndEffects()
        if (oldPlayer != null || detachedEffects.isNotEmpty()) {
            lateinit var launchedJob: Job
            launchedJob = scope.launch(Dispatchers.IO) {
                try {
                    performNativeTeardown(oldPlayer, detachedEffects)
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
        var effectsToRelease: List<AudioEffect> = emptyList()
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
                val detached = detachCurrentPlayerAndEffects()
                oldPlayerToRelease = detached.first
                effectsToRelease = detached.second
                stopProgressTracker()
                stopVirtualProgressTracker()
                _state.update { it.copy(isPlaying = false, isFastForwarding = false, isRewinding = false, audioSessionId = 0) }
                try { VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false) } catch (_: Throwable) {}
                if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.isForegroundActive) {
                    try { notifyServiceState(song = current, isPlaying = false) } catch (_: Throwable) {}
                }
            }
            playingTarget
        }
        if (activeJobToJoin != null || oldPlayerToRelease != null || effectsToRelease.isNotEmpty()) {
            val teardownJob = scope.launch(Dispatchers.IO) {
                activeJobToJoin?.let { job ->
                    withTimeoutOrNull(800L) {
                        try { job.join() } catch (_: Throwable) {}
                    }
                }
                performNativeTeardown(oldPlayerToRelease, effectsToRelease)
                // Guard against a prepareAndSetup race that attached mediaPlayer right before cancellation took effect
                if (_state.value.currentSong?.id == songId && synchronized(mediaPlayerLock) { mediaPlayer } != null) {
                    val (racePlayer, raceEffects) = detachCurrentPlayerAndEffects()
                    performNativeTeardown(racePlayer, raceEffects)
                }
            }
            activeReleaseJob = teardownJob
            try {
                withTimeoutOrNull(1500L) {
                    try { teardownJob.join() } catch (_: Throwable) {}
                }
            } finally {
                if (activeReleaseJob === teardownJob && !teardownJob.isActive) {
                    activeReleaseJob = null
                }
                if (!isPreparingAnyTrack() && prepareJob?.isActive != true) {
                    isSwitchingTrack = false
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
                stopVirtualProgressTracker()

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
        lastSyncSpeedApplied = 1.0f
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

    fun clearLoadedSongForParty() {
        stopPlayback()
        _state.update {
            it.copy(
                currentSong = null,
                isPlaying = false,
                durationMs = 0L,
                currentPositionMs = 0L
            )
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

        scope.launch(Dispatchers.Main.immediate) {
            var updatedCurrent: Song? = null
            var missingCurrent: Song? = null
            var nextCandidateAfterRemoval: Song? = null
            synchronized(playlistLock) {
                allLibrarySongs = dedupedLib
                if (playlist.isEmpty()) return@launch
                val refreshed = playlist.mapNotNull { existing ->
                    val match = libById[existing.id]
                    if (match != null) {
                        match
                    } else {
                        val isProtected = existing.isDemoTrack || existing.id < 0L || existing.id == 999999L || existing.id == 888888L
                        if (isProtected || (!missingIdsSnapshot.contains(existing.id) && !isTrackSourceMissing(existing))) {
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
                        (missingIdsSnapshot.contains(cur.id) || isTrackSourceMissing(cur))
                    ) {
                        missingCurrent = cur
                        nextCandidateAfterRemoval = refreshed.firstOrNull()
                            ?: firstPlayableLibCandidate?.takeIf { cand -> dedupedLib.any { it.id == cand.id } }
                            ?: dedupedLib.firstOrNull { !isTrackSourceMissing(it) }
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
                if (nextSong != null && !isPartyGuest()) {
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
                } else if (!isPartyGuest()) {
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
                return@launch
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

    fun playSongFromQueue(song: Song, queue: List<Song>, autoPlay: Boolean = true) {
        val effectiveQueue = if (queue.isEmpty()) {
            listOf(song)
        } else {
            val deduped = queue.distinctBy { it.id }
            if (deduped.any { it.id == song.id }) deduped else listOf(song) + deduped
        }
        if (!isPartyGuest()) {
            synchronized(playlistLock) {
                playlist = effectiveQueue
                _activePlaylistState.value = effectiveQueue
                updateShuffleList(excludeSongId = song.id)
            }
        }
        playSong(song, autoPlay = autoPlay)
    }

    fun playQueueShuffled(queue: List<Song>) {
        val effectiveQueue = queue.distinctBy { it.id }
        if (effectiveQueue.isEmpty() || isPartyGuest()) return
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
    @Volatile
    var onPartyStreamError: ((Song) -> Unit)? = null
    @Volatile
    private var lastSyncSpeedApplied: Float = 1.0f
    @Volatile
    private var lastSeekSnapTimeMs: Long = 0L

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
        if (isPartyGuest()) return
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
        if (isPartyGuest() && !isSyncCommand) {
            val cloudTitle = try { com.example.sync.CloudPartySyncManager.getInstance(context).cloudState.value.syncedTitle } catch (_: Throwable) { "" }
            val localTitle = try { com.example.sync.ListenTogetherSyncManager.getInstance(context).sessionState.value.syncedSongTitle } catch (_: Throwable) { "" }
            val partyTitle = cloudTitle.ifEmpty { localTitle }
            val isPartyTrack = song.id == 999999L || song.id == 888888L || song.id == -999L ||
                    (partyTitle.isNotEmpty() && titlesMatch(song.title, partyTitle))
            if (!isPartyTrack) {
                Log.w(TAG, "Blocked playback of local song '${song.title}' while connected as party guest!")
                return
            }
        }
        if (resetErrorCounter) {
            consecutiveErrorSkipCount = 0
        }
        val trackKey = buildTrackKey(song.title, song.uri)
        if (isSyncCommand && preparingTrackKey == trackKey && prepareJob?.isActive == true) {
            // Already actively preparing this exact synced track; do not cancel/restart mid-buffer!
            return
        }
        if (isPartyHost() && !isSyncCommand) {
            try {
                com.example.sync.ListenTogetherSyncManager.getInstance(context).notifySongChanged(song, autoPlay, initialPositionMs)
                com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostSongChanged(song, isPlaying = autoPlay, positionMs = initialPositionMs)
            } catch (_: Throwable) {}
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
                val shouldAutoStart = autoPlay && (isUserInitiatedPlay || isPartyGuest())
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
                val detachedEffects = synchronized(effectsLock) {
                    detachEffectsLocked()
                }
                if (oldPlayer != null || detachedEffects.isNotEmpty()) {
                    performNativeTeardown(oldPlayer, detachedEffects)
                }

                if (!coroutineContext.isActive || playbackGeneration.get() != expectedGeneration) {
                    return@withLock
                }

            // Fresh instance in clean IDLE state
            val player = MediaPlayer().apply {
                setOnErrorListener { mp, what, extra ->
                    if (isSwitchingTrack || mp !== mediaPlayer) {
                        return@setOnErrorListener true
                    }
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    val curSong = _state.value.currentSong
                    val fileMissing = curSong != null && isTrackSourceMissing(curSong)
                    if (what == MediaPlayer.MEDIA_ERROR_SERVER_DIED || fileMissing) {
                        scope.launch(Dispatchers.Main.immediate) {
                            if (mp !== mediaPlayer) return@launch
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
                        if (isPartyGuest() && curSong != null) {
                            onPartyStreamError?.invoke(curSong)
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

            if (_state.value.isAaudioEngineEnabled && _state.value.isMixerBypassed) {
                // Low-Latency native hardware routing: Bypasses standard Android AudioFlinger mixer
                attrBuilder.setFlags(AudioAttributes.FLAG_LOW_LATENCY)
            }
            if (_state.value.isBitPerfectOutput && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    attrBuilder.setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_NONE)
                } catch (_: Throwable) {}
            }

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
            val shouldAutoStart = autoPlay && (isUserInitiatedPlay || isPartyGuest())
            if (shouldAutoStart) {
                if (sessionId > 0) {
                    initAudioEffects(sessionId)
                }
                applySpatialSettings()
                applyEqualizerBands()
                applyPlaybackParams()
                applyNaasir3dAudioEffect()
            }

            val dur = try {
                player.duration.toLong().coerceAtLeast(song.durationMs)
            } catch (t: Throwable) {
                song.durationMs
            }

            player.setOnCompletionListener {
                handleTrackCompletion()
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
                if (isPartyHost()) {
                    try {
                        com.example.sync.ListenTogetherSyncManager.getInstance(context).notifyPlaybackStateChanged(true, initPos)
                        com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostPlaybackChanged(true, initPos, dur, action = "PLAY")
                    } catch (_: Throwable) {}
                }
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
                if (isPartyHost()) {
                    try {
                        com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostPlaybackChanged(false, targetPos.toLong(), dur, action = "PAUSE")
                    } catch (_: Throwable) {}
                }
            }
            lastSyncSpeedApplied = 1.0f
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
        if (isPartyGuest()) {
            Log.d(TAG, "togglePlayPause suppressed on party guest: host-only control enforced")
            return
        }
        val realIsPlaying = withActivePlayer { it.isPlaying } ?: false
        if (_state.value.isPlaying || realIsPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long, isSyncCommand: Boolean = false) {
        if (isPartyGuest() && !isSyncCommand) {
            Log.d(TAG, "seekTo suppressed on party guest: host-only control enforced")
            return
        }
        scope.launch(Dispatchers.Main.immediate) {
            try {
                val target = positionMs.coerceAtLeast(0L)
                withActivePlayer { it.seekTo(target.toInt()) }
                syncProgress(target, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                _state.update { it.copy(currentPositionMs = target) }
                notifyServiceState(pos = target)
                saveCurrentPlaybackState()
                if (isPartyHost()) {
                    try {
                        com.example.sync.ListenTogetherSyncManager.getInstance(context).notifySeek(target)
                        com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostPlaybackChanged(
                            _state.value.isPlaying, target, currentDurationMsNow, action = "SEEK"
                        )
                    } catch (_: Throwable) {}
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Seek error: ${t.message}")
            }
        }
    }

    fun syncSeekTo(positionMs: Long) {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                val target = positionMs.coerceAtLeast(0L)
                withActivePlayer { it.seekTo(target.toInt()) }
                syncProgress(target, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                _state.update { it.copy(currentPositionMs = target) }
                notifyServiceState(pos = target)
            } catch (t: Throwable) {
                Log.e(TAG, "syncSeekTo error: ${t.message}")
            }
        }
    }

    /**
     * Steer playback tempo to achieve lockstep synchronization with the party host.
     * Uses a deadband (±110ms) + cached playback speed so Android MediaPlayer never clicks/stutters,
     * and smoothly pulls drift back to 1.0x as phase locks in.
     */
    fun adjustSyncTempo(targetPositionMs: Long, isExplicitSeek: Boolean = false) {
        val player = synchronized(mediaPlayerLock) { mediaPlayer }
        if (player == null || releasedPlayers.contains(player)) {
            if (_state.value.currentSong?.id == -999L) {
                val curPos = _progressState.value.positionMs
                if (abs(curPos - targetPositionMs) > 150L) {
                    val dur = _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs)
                    val clamped = targetPositionMs.coerceIn(0L, dur)
                    syncProgress(clamped, dur)
                    _state.update { it.copy(currentPositionMs = clamped) }
                }
            }
            return
        }

        try {
            withSpecificPlayerIfActive(player) { p ->
                val realPlaying = try { p.isPlaying } catch (_: Throwable) { false }
                if (!realPlaying && !_state.value.isPlaying) return@withSpecificPlayerIfActive

                val curPos = try { p.currentPosition.toLong() } catch (_: Throwable) { _progressState.value.positionMs }
                val drift = curPos - targetPositionMs // positive = guest ahead, negative = guest behind
                val absDrift = abs(drift)
                val nowMs = android.os.SystemClock.elapsedRealtime()

                if (absDrift > 1300L && (isExplicitSeek || nowMs - lastSeekSnapTimeMs > 1500L)) {
                    // Large desync (> 1.3s): snap seek immediately
                    lastSeekSnapTimeMs = nowMs
                    val snapTarget = targetPositionMs.coerceAtLeast(0L).toInt()
                    try { p.seekTo(snapTarget) } catch (_: Throwable) {}
                    val dur = _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs)
                    syncProgress(snapTarget.toLong(), dur)
                    _state.update { it.copy(currentPositionMs = snapTarget.toLong()) }
                    if (lastSyncSpeedApplied != 1.0f) {
                        val params = try { p.playbackParams } catch (_: Throwable) { PlaybackParams() }
                        params.speed = 1.0f
                        params.pitch = 1.0f
                        p.playbackParams = params
                        lastSyncSpeedApplied = 1.0f
                    }
                    return@withSpecificPlayerIfActive
                }

                val desiredSpeed = when {
                    drift < -450L -> 1.05f
                    drift < -110L -> 1.02f
                    drift > 450L -> 0.95f
                    drift > 110L -> 0.98f
                    absDrift <= 65L -> 1.0f
                    else -> lastSyncSpeedApplied // hysteresis zone 65ms..110ms avoids boundary oscillation
                }

                if (abs(desiredSpeed - lastSyncSpeedApplied) > 0.002f) {
                    val params = try { p.playbackParams } catch (_: Throwable) { PlaybackParams() }
                    params.speed = desiredSpeed
                    params.pitch = 1.0f
                    p.playbackParams = params
                    lastSyncSpeedApplied = desiredSpeed
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "adjustSyncTempo error: ${t.message}")
        }
    }

    fun syncPlay() {
        scope.launch(Dispatchers.Main.immediate) {
            val player = synchronized(mediaPlayerLock) { mediaPlayer }
            val curSong = _state.value.currentSong
            if (player != null && !releasedPlayers.contains(player)) {
                val started = withSpecificPlayerIfActive(player) { p ->
                    if (!p.isPlaying) p.start()
                    true
                } == true
                if (started) {
                    _state.update { it.copy(isPlaying = true) }
                    startProgressTracker()
                    notifyServiceState(isPlaying = true)
                }
            } else if (preparingTrackKey.isEmpty() && curSong != null && curSong.id != -999L) {
                playSong(curSong, autoPlay = true, isSyncCommand = true)
            } else if (curSong?.id == -999L) {
                _state.update { it.copy(isPlaying = true) }
                startVirtualProgressTracker()
            }
        }
    }

    fun syncPause() {
        scope.launch(Dispatchers.Main.immediate) {
            withActivePlayer { player ->
                if (lastSyncSpeedApplied != 1.0f) {
                    try {
                        val params = player.playbackParams
                        params.speed = 1.0f
                        params.pitch = 1.0f
                        player.playbackParams = params
                    } catch (_: Throwable) {}
                    lastSyncSpeedApplied = 1.0f
                }
                if (player.isPlaying) {
                    player.pause()
                }
            }
            _state.update { it.copy(isPlaying = false) }
            stopProgressTracker()
            stopVirtualProgressTracker()
            notifyServiceState(isPlaying = false)
        }
    }

    fun playNext(forceAutoPlay: Boolean? = null, isErrorSkip: Boolean = false) {
        if (isPartyGuest()) {
            Log.d(TAG, "playNext suppressed on party guest: host-only control enforced")
            return
        }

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
        if (isPartyGuest()) {
            Log.d(TAG, "playPrevious suppressed on party guest: host-only control enforced")
            return
        }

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
        if (isPartyGuest()) return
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
        if (isPartyGuest()) {
            scope.launch(Dispatchers.Main.immediate) {
                val cur = _state.value.currentSong
                val cloudTitle = try { com.example.sync.CloudPartySyncManager.getInstance(context).cloudState.value.syncedTitle } catch (_: Throwable) { "" }
                val localTitle = try { com.example.sync.ListenTogetherSyncManager.getInstance(context).sessionState.value.syncedSongTitle } catch (_: Throwable) { "" }
                val partyTitle = cloudTitle.ifEmpty { localTitle }
                val isPartyTrack = cur != null && (cur.id == 999999L || cur.id == -999L ||
                        (partyTitle.isNotEmpty() && cur.title.equals(partyTitle, ignoreCase = true)))
                if (!isPartyTrack) {
                    Log.w(TAG, "Suppressed play() on party guest: current song is not the active party track!")
                    return@launch
                }
                val player = synchronized(mediaPlayerLock) { mediaPlayer }
                if (player != null && !releasedPlayers.contains(player)) {
                    try {
                        val started = withSpecificPlayerIfActive(player) { p ->
                            if (!p.isPlaying) p.start()
                            true
                        } == true
                        if (started) {
                            _state.update { it.copy(isPlaying = true) }
                            startProgressTracker()
                            notifyServiceState(isPlaying = true)
                        }
                    } catch (t: Throwable) {
                        Log.w(TAG, "Party guest play error: ${t.message}")
                    }
                } else if (_state.value.currentSong?.id == -999L) {
                    _state.update { it.copy(isPlaying = true) }
                    startVirtualProgressTracker()
                }
            }
            return
        }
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
                if (sessionId > 0 && currentAttachedAudioSessionId != sessionId) {
                    initAudioEffects(sessionId)
                }
                applyPlaybackParams()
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
                try {
                    com.example.sync.ListenTogetherSyncManager.getInstance(context).notifyPlaybackStateChanged(true, currentPositionMsNow)
                    com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostPlaybackChanged(true, currentPositionMsNow, currentDurationMsNow, action = "PLAY")
                } catch (_: Throwable) {}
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
            stopVirtualProgressTracker()
            saveCurrentPlaybackState()
            VolumeOverlayManager.getInstance(context).onPlaybackStateChanged(false)
            notifyServiceState(song = _state.value.currentSong, isPlaying = false)
            if (isPartyHost()) {
                try {
                    com.example.sync.ListenTogetherSyncManager.getInstance(context).notifyPlaybackStateChanged(false, currentPositionMsNow)
                    com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostPlaybackChanged(false, currentPositionMsNow, currentDurationMsNow, action = "PAUSE")
                } catch (_: Throwable) {}
            }
        }
    }

    fun setAppVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        _state.update { it.copy(appVolume = clamped) }
        if (_state.value.isDvcEnabled) {
            customAudioEngine64Bit.calibrateHardwareStreamVolume()
        }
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
        if (isPartyGuest()) return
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
                val targetSpeed = if (isPartyGuest()) {
                    1.0f
                } else if (current.isFastForwarding) {
                    2.0f
                } else {
                    current.playbackSpeed
                }
                val targetPitch = if (isPartyGuest()) 1.0f else current.playbackPitch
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
     * Sustained Continuous Rewind:
     * Rapidly seeks backward in intervals while Previous button is held down.
     */
    fun startRewind() {
        if (isPartyGuest()) return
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

                rewindJob = scope.launch(Dispatchers.Main.immediate) {
                    while (isActive) {
                        val target = withActivePlayer { p ->
                            val cur = try { p.currentPosition.toLong() } catch (_: Throwable) { _progressState.value.positionMs }
                            val t = (cur - 1500L).coerceAtLeast(0L)
                            try { p.seekTo(t.toInt()) } catch (_: Throwable) {}
                            t
                        }
                        if (target != null) {
                            syncProgress(target, _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs))
                            if (target <= 0L) {
                                break
                            }
                        }
                        delay(120L)
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "startRewind error: ${t.message}")
            }
        }
    }

    /**
     * Release Rewind:
     * Stops continuous rewind and resumes normal playback at 1.0x speed.
     */
    fun stopRewind() {
        scope.launch(Dispatchers.Main.immediate) {
            try {
                rewindJob?.cancel()
                rewindJob = null
                _state.update { it.copy(isRewinding = false) }
                val startedHere = withActivePlayer { player ->
                    try {
                        val params = player.playbackParams
                        if (params.speed != 1.0f) {
                            params.speed = 1.0f
                            player.playbackParams = params
                        }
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
        if (isPartyGuest()) {
            _state.update { it.copy(isPlaying = false) }
            onPartyStreamError?.invoke(failedSong)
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

    private fun handleTrackCompletion() {
        scope.launch(Dispatchers.Main.immediate) {
            if (isSwitchingTrack) return@launch
            rewindJob?.cancel()
            rewindJob = null
            _state.update { it.copy(isFastForwarding = false, isRewinding = false) }
            if (isPartyGuest()) {
                Log.d(TAG, "Track completed on party guest - pausing and waiting for host sync")
                _state.update { it.copy(isPlaying = false) }
                return@launch
            }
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

    // --- 3D SURROUND & SPATIAL ENGINE ---

    private fun initAudioEffects(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        val shouldApplyAcoustic: Boolean
        val currentEnv = _state.value.spatialEnvironment
        val isAcousticActive = _state.value.reverbMasterEnabled && currentEnv != SpatialEnvironment.STUDIO_DRY

        synchronized(effectsLock) {
            if (currentAttachedAudioSessionId == audioSessionId && (virtualizer != null || bassBoost != null || hardwareEqualizer != null || dynamicsProcessing != null || loudnessEnhancer != null)) {
                // Already safely attached to active audioSessionId. DO NOT recreate session or tear down playback!
                return
            }
            releaseEffectsLocked()
            currentAttachedAudioSessionId = audioSessionId

            // 1. Hardware 3D Virtualizer Surround (Priority 0 is standard Android user-space priority)
            if (isVirtualizerSupported) {
                try {
                    virtualizer = Virtualizer(0, audioSessionId).apply {
                        enabled = _state.value.virtualizerEnabled || _state.value.equalizerState.isEnabled
                        if (strengthSupported) {
                            val str = if (_state.value.virtualizerEnabled) _state.value.virtualizerStrength else 0
                            setStrength(str.toShort())
                        }
                        try {
                            val mode = if (_state.value.virtualizerMode == "External Speakers") {
                                Virtualizer.VIRTUALIZATION_MODE_TRANSAURAL
                            } else {
                                Virtualizer.VIRTUALIZATION_MODE_BINAURAL
                            }
                            forceVirtualizationMode(mode)
                        } catch (t: Throwable) {}
                    }
                    Log.d(TAG, "Hardware Virtualizer attached to session $audioSessionId")
                } catch (t: Throwable) {
                    Log.d(TAG, "Virtualizer effect not supported: ${t.message}")
                    virtualizer = null
                    isVirtualizerSupported = false
                }
            }

            // 2. Hardware BassBoost (Priority 0)
            if (isBassBoostSupported) {
                try {
                    bassBoost = BassBoost(0, audioSessionId).apply {
                        val effectiveBass = if (_state.value.dpsEnabled) {
                            val mult = when (_state.value.dpsProfile) {
                                DpsProfile.MOVIE -> 1.25f
                                DpsProfile.GAMING -> 1.10f
                                DpsProfile.MUSIC -> 1.0f
                                DpsProfile.VOICE -> 0.35f
                            }
                            (_state.value.dpsBassBoost * 10f * mult).toInt().coerceIn(0, 1000)
                        } else if (_state.value.bassBoostEnabled) {
                            _state.value.bassBoostStrength
                        } else 0
                        val shouldEnable = _state.value.dpsEnabled || _state.value.bassBoostEnabled || _state.value.equalizerState.isEnabled
                        enabled = shouldEnable
                        if (strengthSupported && shouldEnable) {
                            setStrength(effectiveBass.toShort())
                        }
                    }
                    Log.d(TAG, "Hardware BassBoost attached to session $audioSessionId")
                } catch (t: Throwable) {
                    Log.d(TAG, "BassBoost effect not supported: ${t.message}")
                    bassBoost = null
                    isBassBoostSupported = false
                }
            }

            shouldApplyAcoustic = true

            // 4. Hardware Equalizer (Priority 0)
            if (isEqualizerSupported) {
                try {
                    val hasHwEqualizer = try {
                        AudioEffect.queryEffects()?.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER } ?: true
                    } catch (_: Throwable) { true }
                    if (hasHwEqualizer) {
                        hardwareEqualizer = Equalizer(0, audioSessionId).apply {
                            enabled = _state.value.equalizerState.isEnabled || _state.value.dpsEnabled
                        }
                        Log.d(TAG, "Hardware Equalizer attached to session $audioSessionId with ${hardwareEqualizer?.numberOfBands} bands")
                    } else {
                        hardwareEqualizer = null
                        isEqualizerSupported = false
                    }
                } catch (t: Throwable) {
                    Log.d(TAG, "Hardware Equalizer not supported: ${t.message}")
                    hardwareEqualizer = null
                    isEqualizerSupported = false
                }
            }

            // 5. Hardware LoudnessEnhancer (DPS Engine)
            if (isLoudnessEnhancerSupported) {
                try {
                    loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                        setTargetGain(_state.value.dpsProfile.loudnessTarget)
                        enabled = _state.value.dpsEnabled
                    }
                    Log.d(TAG, "Hardware LoudnessEnhancer attached to session $audioSessionId")
                } catch (t: Throwable) {
                    Log.d(TAG, "Hardware LoudnessEnhancer not supported: ${t.message}")
                    loudnessEnhancer = null
                    isLoudnessEnhancerSupported = false
                }
            }

            // 6. Hardware DynamicsProcessing (DPS Multi-band Compression & Headroom Limiter)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isDpsSupported) {
                try {
                    val channelCount = 2
                    val configBuilder = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        channelCount,
                        true, // pre-eq
                        4,
                        true, // multi-band compression
                        4,
                        true, // post-eq
                        4,
                        true  // soft limiter
                    )
                    // Soft limiter (-0.5 dB ceiling) inside DPS audio chain to prevent clipping/overflow
                    val limiter = DynamicsProcessing.Limiter(
                        true, // inUse
                        true, // enabled
                        0,    // linkGroup
                        1.0f, // attackTimeMs
                        50.0f,// releaseTimeMs
                        10.0f,// ratio
                        -0.5f,// thresholdDb (-0.5 dB ceiling)
                        0.0f  // postGainDb
                    )
                    for (ch in 0 until channelCount) {
                        configBuilder.setLimiterByChannelIndex(ch, limiter)
                    }
                    val config = configBuilder.build()
                    dynamicsProcessing = DynamicsProcessing(0, audioSessionId, config).apply {
                        enabled = _state.value.dpsEnabled
                    }
                    Log.d(TAG, "Hardware DynamicsProcessing attached to session $audioSessionId with -0.5dB limiter ceiling")
                } catch (e: Throwable) {
                    Log.d("DPS", "DynamicsProcessing not supported on this device: ${e.message}")
                    dynamicsProcessing = null
                    isDpsSupported = false
                }
            }
        }

        // 3. Hardware Dual-Engine Reverb (Acoustic Environment)
        if (shouldApplyAcoustic) {
            applyAcousticEnvironment(mapEnvironmentToPresetIndex(currentEnv), isAcousticActive)
        }

        if (_state.value.naasir3dState.isEnabled) {
            applyNaasir3dAudioEffect()
        }
    }

    fun mapEnvironmentToPresetIndex(env: SpatialEnvironment): Short {
        return when (env) {
            SpatialEnvironment.STUDIO_DRY -> 0.toShort()
            SpatialEnvironment.ACOUSTIC_ROOM -> 0.toShort()
            SpatialEnvironment.LIVE_STAGE -> 0.toShort()
            SpatialEnvironment.CONCERT_HALL -> 1.toShort()
            SpatialEnvironment.ECHO_CHAMBER -> 1.toShort()
            SpatialEnvironment.GREAT_HALL -> 2.toShort()
            SpatialEnvironment.MEGA_STADIUM -> 2.toShort()
        }
    }

    /**
     * Dual-Engine Reverb architecture:
     * Priority Strategy 1: EnvironmentalReverb directly on active audioSessionId.
     * Strategy 2: Fallback to PresetReverb auxiliary routing on Session 0.
     */
    fun applyAcousticEnvironment(presetIndex: Short, isEnabled: Boolean) {
        if (lastAcousticPreset == presetIndex && lastAcousticActive == isEnabled) return
        lastAcousticPreset = presetIndex
        lastAcousticActive = isEnabled

        if (isSwitchingTrack) return
        val player = synchronized(mediaPlayerLock) { mediaPlayer } ?: return
        val session = withSpecificPlayerIfActive(player) { it.audioSessionId } ?: 0
        if (session <= 0) return

        scope.launch(Dispatchers.Default) {
            if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@launch
            val isAutoRotating = _state.value.autoRotateEnabled
            // Only duck when not in active 360 rotation to keep panning ticker smooth
            if (!isAutoRotating) {
                withContext(Dispatchers.Main.immediate) {
                    if (!isSwitchingTrack) {
                        withSpecificPlayerIfActive(player) { it.setVolume(0.7f, 0.7f) }
                    }
                }
                delay(10)
            }

            if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@launch

            try {
                synchronized(effectsLock) {
                    if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@synchronized
                    if (presetReverb == null) {
                        try {
                            presetReverb = PresetReverb(0, session)
                        } catch (e: Exception) {
                            presetReverb = PresetReverb(0, 0)
                        }
                    }
                    val reverbPreset: Short = when (presetIndex) {
                        0.toShort() -> PresetReverb.PRESET_SMALLROOM
                        1.toShort() -> PresetReverb.PRESET_LARGEHALL
                        2.toShort() -> PresetReverb.PRESET_PLATE
                        3.toShort() -> PresetReverb.PRESET_MEDIUMHALL
                        else -> PresetReverb.PRESET_MEDIUMHALL
                    }
                    presetReverb?.preset = reverbPreset
                    presetReverb?.enabled = isEnabled
                }

                val sendLevel = if (isEnabled) {
                    _state.value.reverbWetDryMix.coerceIn(0.1f, 1.0f)
                } else {
                    0.0f
                }
                withContext(Dispatchers.Main.immediate) {
                    if (!isSwitchingTrack) {
                        withSpecificPlayerIfActive(player) { it.setAuxEffectSendLevel(sendLevel) }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Reverb update failed safely: ${e.message}")
            }

            if (!isAutoRotating && mediaPlayer === player && !isSwitchingTrack && !releasedPlayers.contains(player)) {
                delay(10)
                withContext(Dispatchers.Main.immediate) {
                    if (mediaPlayer === player && !isSwitchingTrack && !releasedPlayers.contains(player)) {
                        try {
                            val currentPan = if (_state.value.manualPan != 0f) {
                                _state.value.manualPan
                            } else {
                                0.0f
                            }
                            applyVolumePan(currentPan)
                        } catch (_: Exception) {}
                    }
                }
            }
        }
    }

    private fun mapEnvironmentToPreset(env: SpatialEnvironment): Short {
        return when (env) {
            SpatialEnvironment.STUDIO_DRY -> PresetReverb.PRESET_NONE
            SpatialEnvironment.ACOUSTIC_ROOM -> PresetReverb.PRESET_SMALLROOM
            SpatialEnvironment.LIVE_STAGE -> PresetReverb.PRESET_PLATE
            SpatialEnvironment.CONCERT_HALL -> PresetReverb.PRESET_MEDIUMHALL
            SpatialEnvironment.GREAT_HALL -> PresetReverb.PRESET_LARGEHALL
            SpatialEnvironment.MEGA_STADIUM -> PresetReverb.PRESET_LARGEROOM
            SpatialEnvironment.ECHO_CHAMBER -> PresetReverb.PRESET_MEDIUMROOM
        }
    }

    private fun mapEnvironmentToAuxSendLevel(env: SpatialEnvironment): Float {
        return when (env) {
            SpatialEnvironment.STUDIO_DRY -> 0.0f
            SpatialEnvironment.ACOUSTIC_ROOM -> 0.65f
            SpatialEnvironment.LIVE_STAGE -> 0.80f
            SpatialEnvironment.CONCERT_HALL -> 0.92f
            SpatialEnvironment.GREAT_HALL -> 1.0f
            SpatialEnvironment.MEGA_STADIUM -> 1.0f
            SpatialEnvironment.ECHO_CHAMBER -> 0.85f
        }
    }

    private fun applySpatialSettings() {
        if (isSwitchingTrack) return
        val player = synchronized(mediaPlayerLock) { mediaPlayer }
        if (currentAttachedAudioSessionId <= 0 && player != null && _state.value.isPlaying) {
            val sessionId = withSpecificPlayerIfActive(player) { it.audioSessionId } ?: 0
            if (sessionId > 0) {
                initAudioEffects(sessionId)
            }
        }

        val s = _state.value
        val isReverbActive = s.reverbMasterEnabled && s.spatialEnvironment != SpatialEnvironment.STUDIO_DRY
        var shouldSendReverbAux = false

        try {
            synchronized(effectsLock) {
                if (isSwitchingTrack || mediaPlayer == null || (player != null && releasedPlayers.contains(player))) return@synchronized
                virtualizer?.let {
                    it.enabled = s.virtualizerEnabled
                    if (it.strengthSupported && s.virtualizerEnabled) {
                        it.setStrength(s.virtualizerStrength.toShort())
                    }
                    try {
                        val mode = if (s.virtualizerMode == "External Speakers") {
                            Virtualizer.VIRTUALIZATION_MODE_TRANSAURAL
                        } else {
                            Virtualizer.VIRTUALIZATION_MODE_BINAURAL
                        }
                        it.forceVirtualizationMode(mode)
                    } catch (t: Throwable) {}
                }

                bassBoost?.let {
                    val effectiveBass = if (s.dpsEnabled) {
                        s.dpsProfile.bassGain.toInt()
                    } else if (s.bassBoostEnabled) {
                        s.bassBoostStrength
                    } else 0
                    val shouldEnable = s.dpsEnabled || s.bassBoostEnabled
                    it.enabled = shouldEnable
                    if (it.strengthSupported && shouldEnable) {
                        it.setStrength(effectiveBass.toShort())
                    }
                }

                if (isReverbActive) {
                    environmentalReverb?.let {
                        try {
                            it.decayTime = (s.spatialEnvironment.decaySeconds * 1000f).toInt().coerceIn(100, 20000)
                        } catch (t: Throwable) {}
                    }
                    shouldSendReverbAux = presetReverb != null
                }

                loudnessEnhancer?.let {
                    it.enabled = s.dpsEnabled
                    if (s.dpsEnabled) {
                        it.setTargetGain(s.dpsProfile.loudnessTarget)
                    }
                }

                if (isDpsSupported) {
                    try {
                        dynamicsProcessing?.enabled = s.dpsEnabled
                    } catch (e: Throwable) {
                        dynamicsProcessing = null
                        isDpsSupported = false
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Could not apply hardware effects: ${t.message}")
        }

        if (isReverbActive || lastAcousticActive) {
            applyAcousticEnvironment(mapEnvironmentToPresetIndex(s.spatialEnvironment), isReverbActive)
            if (isReverbActive && shouldSendReverbAux && !isSwitchingTrack) {
                withActivePlayer { it.setAuxEffectSendLevel(s.spatialEnvironment.wetMix.coerceIn(0.0f, 1.0f)) }
            }
        }

        // Apply volume pan and preAmpFactor consistently
        val eqState = s.equalizerState
        val preAmpFactor = if (eqState.isEnabled && eqState.preAmpGainDb != 0f) {
            10.0.pow(eqState.preAmpGainDb.toDouble() / 20.0).toFloat()
        } else 1.0f

        if (s.autoRotateEnabled) {
            val curPan = s.currentPanValue
            val virtualizerWidening = if (s.virtualizerEnabled) {
                1.0f + (s.virtualizerStrength / 1000.0f) * 0.40f
            } else {
                1.0f
            }
            val effectivePan = (curPan * s.stereoWidth * virtualizerWidening).coerceIn(-1.0f, 1.0f)
            applyVolumePan(pan = effectivePan, depth = 1.0f, immediate = false, factor = preAmpFactor)
        } else if (s.manualPan != 0.0f) {
            applyVolumePan(pan = s.manualPan.coerceIn(-1.0f, 1.0f), depth = 1.0f, immediate = false, factor = preAmpFactor)
        } else {
            applyVolumePan(pan = 0.0f, depth = 1.0f, immediate = true, factor = preAmpFactor)
        }
    }

    // --- 13-BAND EQUALIZER ENGINE (HARDWARE + HYBRID DSP) ---

    private fun applyEqualizerBands() {
        scope.launch(Dispatchers.Default) {
            applyEqualizerBandsInternal()
        }
    }

    private fun applyEqualizerBandsInternal() {
        if (isSwitchingTrack) return
        val player = synchronized(mediaPlayerLock) { mediaPlayer } ?: return
        if (currentAttachedAudioSessionId <= 0 && _state.value.isPlaying) {
            val sessionId = withSpecificPlayerIfActive(player) { it.audioSessionId } ?: 0
            if (sessionId > 0) {
                initAudioEffects(sessionId)
            }
        }

        val currentState = _state.value
        val eqState = currentState.equalizerState

        synchronized(effectsLock) {
            if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@synchronized

            // 1. Hardware Equalizer multi-band mapping
            val eq = hardwareEqualizer
            if (eq != null) {
                try {
                    val isEqActive = eqState.isEnabled || currentState.dpsEnabled
                    eq.enabled = isEqActive
                    if (isEqActive) {
                        val numBands = eq.numberOfBands.toInt()
                        val minLevel = eq.bandLevelRange[0]
                        val maxLevel = eq.bandLevelRange[1]

                        for (b in 0 until numBands) {
                            val centerFreqMhz = eq.getCenterFreq(b.toShort())
                            val centerFreqHz = (centerFreqMhz / 1000).coerceAtLeast(20)
                            val freqRange = try { eq.getBandFreqRange(b.toShort()) } catch (t: Throwable) { null }
                            val minHz = if (freqRange != null) freqRange[0] / 1000 else (centerFreqHz / 2)
                            val maxHz = if (freqRange != null) freqRange[1] / 1000 else (centerFreqHz * 2)

                            val matchingIndices = EqualizerFrequencies.FREQ_HZ.mapIndexedNotNull { idx, freqHz ->
                                if (freqHz in minHz..maxHz) idx else null
                            }

                            var bandGainDb = if (matchingIndices.isNotEmpty()) {
                                matchingIndices.map { eqState.bandGains.getOrElse(it) { 0f } }.average().toFloat()
                            } else {
                                val closestIdx = EqualizerFrequencies.FREQ_HZ.indices.minByOrNull {
                                    kotlin.math.abs(EqualizerFrequencies.FREQ_HZ[it] - centerFreqHz)
                                } ?: 0
                                eqState.bandGains.getOrElse(closestIdx) { 0f }
                            }

                            if (currentState.dpsEnabled) {
                                val profile = currentState.dpsProfile
                                val clarityBoost = profile.clarityBoostDb.toFloat()
                                when (profile) {
                                    DpsProfile.MUSIC -> {
                                        if (centerFreqHz >= 4000) bandGainDb += clarityBoost
                                        if (centerFreqHz <= 150) bandGainDb += 2.0f
                                    }
                                    DpsProfile.MOVIE -> {
                                        if (centerFreqHz in 1000..4000) bandGainDb += clarityBoost
                                        if (centerFreqHz <= 150) bandGainDb += 3.5f
                                    }
                                    DpsProfile.VOICE -> {
                                        if (centerFreqHz in 500..5000) bandGainDb += clarityBoost
                                        if (centerFreqHz <= 150) bandGainDb -= 2.0f
                                    }
                                    DpsProfile.GAMING -> {
                                        if (centerFreqHz in 1500..8000) bandGainDb += clarityBoost
                                        if (centerFreqHz <= 150) bandGainDb += 2.5f
                                    }
                                }
                            }

                            // Naasir 3D Acoustic Equalizer Coloration (distinct spectral curves for each preset + knob modulation)
                            val n3d = currentState.naasir3dState
                            if (n3d.isEnabled) {
                                val filterMod = (n3d.filter - 0.5f) * 6.0f // -3dB to +3dB brightness modulation
                                val dampMod = (1.0f - n3d.damp) * 4.0f // Low damp = brighter high air
                                when (n3d.selectedPreset) {
                                    Naasir3dPreset.AUDITORIUM -> {
                                        if (centerFreqHz <= 125) bandGainDb += 4.5f
                                        else if (centerFreqHz in 400..1200) bandGainDb -= 2.0f
                                        else if (centerFreqHz >= 3000) bandGainDb += (5.5f + filterMod + dampMod).coerceIn(0f, 10f)
                                    }
                                    Naasir3dPreset.ECHO -> {
                                        if (centerFreqHz <= 150) bandGainDb -= 2.5f
                                        else if (centerFreqHz in 2000..8000) bandGainDb += (6.5f + filterMod).coerceIn(1f, 10f)
                                    }
                                    Naasir3dPreset.GREAT_HALL -> {
                                        if (centerFreqHz <= 150) bandGainDb += 6.0f
                                        else if (centerFreqHz in 250..800) bandGainDb += 2.5f
                                        else if (centerFreqHz >= 8000) bandGainDb -= 1.5f
                                    }
                                    Naasir3dPreset.STADIUM -> {
                                        if (centerFreqHz <= 125) bandGainDb += 8.0f
                                        else if (centerFreqHz in 500..2000) bandGainDb -= 3.0f
                                        else if (centerFreqHz >= 4000) bandGainDb += (5.0f + filterMod).coerceIn(0f, 9f)
                                    }
                                    Naasir3dPreset.SCENE -> {
                                        if (centerFreqHz in 60..250) bandGainDb += 4.0f
                                        else if (centerFreqHz in 1000..3500) bandGainDb += 3.5f
                                    }
                                    Naasir3dPreset.SMALL_ROOM -> {
                                        if (centerFreqHz <= 100) bandGainDb -= 1.5f
                                        else if (centerFreqHz in 500..1500) bandGainDb += 3.5f
                                        else if (centerFreqHz >= 6000) bandGainDb -= 2.0f
                                    }
                                    Naasir3dPreset.STUDIO -> {
                                        if (centerFreqHz >= 8000) bandGainDb += (1.5f + filterMod * 0.5f).coerceIn(-2f, 4f)
                                    }
                                    Naasir3dPreset.LIGHT_REVERB -> {
                                        if (centerFreqHz >= 4000) bandGainDb += 2.0f
                                    }
                                }
                            }

                            // 1 dB = 100 millibels in Android OpenSL/Equalizer API
                            val targetMb = (bandGainDb * 100f).toInt().coerceIn(minLevel.toInt(), maxLevel.toInt())
                            eq.setBandLevel(b.toShort(), targetMb.toShort())
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "applyEqualizerBands hardware error: ${t.message}")
                }
            }

            // 2. Hybrid DSP Audio Enhancer (Dynamic Bass and Treble enhancement)
            try {
                val bassBoostFromEq = if (eqState.isEnabled) {
                    val bassAvg = (0..3).map { eqState.bandGains.getOrElse(it) { 0f } }.average().toFloat()
                    if (bassAvg > 0f) (bassAvg / 12f * 800f).toInt() else 0
                } else 0
                val dpsBassVal = if (currentState.dpsEnabled) {
                    val mult = when (currentState.dpsProfile) {
                        DpsProfile.MOVIE -> 1.25f
                        DpsProfile.GAMING -> 1.10f
                        DpsProfile.MUSIC -> 1.0f
                        DpsProfile.VOICE -> 0.35f
                    }
                    (currentState.dpsBassBoost * 10f * mult).toInt().coerceIn(0, 1000)
                } else 0
                val effectiveBass = if (currentState.bassBoostEnabled) {
                    maxOf(currentState.bassBoostStrength, maxOf(bassBoostFromEq, dpsBassVal))
                } else maxOf(bassBoostFromEq, dpsBassVal)

                bassBoost?.let {
                    val shouldEnable = effectiveBass > 0 || currentState.bassBoostEnabled || currentState.dpsEnabled
                    it.enabled = shouldEnable
                    if (it.strengthSupported && shouldEnable) {
                        it.setStrength(effectiveBass.coerceIn(0, 1000).toShort())
                    }
                }

                val trebleBoostFromEq = if (eqState.isEnabled) {
                    val trebleAvg = (8..12).map { eqState.bandGains.getOrElse(it) { 0f } }.average().toFloat()
                    if (trebleAvg > 0f) (trebleAvg / 12f * 800f).toInt() else 0
                } else 0
                val dpsClarityBoost = if (currentState.dpsEnabled) {
                    (currentState.dpsClarity / 100f * 400f).toInt()
                } else 0
                val effectiveVirt = if (currentState.virtualizerEnabled) {
                    maxOf(currentState.virtualizerStrength, trebleBoostFromEq + dpsClarityBoost)
                } else (trebleBoostFromEq + dpsClarityBoost)

                virtualizer?.let {
                    val shouldEnable = effectiveVirt > 0 || currentState.virtualizerEnabled
                    it.enabled = shouldEnable
                    if (it.strengthSupported && shouldEnable) {
                        it.setStrength(effectiveVirt.coerceIn(0, 1000).toShort())
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "applyEqualizerBands hybrid DSP error: ${t.message}")
            }
        }

        // Apply updated volume pan with pre-amp factor (only when auto rotate is not active)
        if (!currentState.autoRotateEnabled && mediaPlayer === player && !isSwitchingTrack) {
            val preAmpFactor = if (eqState.isEnabled && eqState.preAmpGainDb != 0f) {
                10.0.pow(eqState.preAmpGainDb.toDouble() / 20.0).toFloat()
            } else 1.0f

            val curPan = if (currentState.manualPan != 0f) {
                currentState.manualPan
            } else {
                0.0f
            }
            applyVolumePan(curPan, factor = preAmpFactor)
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        _state.update {
            val updated = it.equalizerState.copy(isEnabled = enabled)
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

    fun setEqualizerPreset(presetName: String) {
        val preset = EqualizerPresets.PRESETS.find { it.name.equals(presetName, ignoreCase = true) }
            ?: EqualizerPresets.PRESETS.first()
        _state.update {
            val updated = it.equalizerState.copy(
                selectedPresetName = preset.name,
                bandGains = preset.gains
            )
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

    fun setEqualizerBandGain(bandIndex: Int, gainDb: Float) {
        _state.update {
            val newGains = it.equalizerState.bandGains.toMutableList()
            if (bandIndex in newGains.indices) {
                newGains[bandIndex] = gainDb.coerceIn(-12f, 12f)
            }
            val updated = it.equalizerState.copy(
                selectedPresetName = "Custom",
                bandGains = newGains
            )
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

    fun setEqualizerPreAmp(preAmpDb: Float) {
        _state.update {
            val updated = it.equalizerState.copy(preAmpGainDb = preAmpDb.coerceIn(-6f, 6f))
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

    fun setEqualizerBassPunch(punch: Float) {
        _state.update {
            val updated = it.equalizerState.copy(bassPunch = punch.coerceIn(0f, 1f))
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

    fun setEqualizerTrebleSparkle(sparkle: Float) {
        _state.update {
            val updated = it.equalizerState.copy(trebleSparkle = sparkle.coerceIn(0f, 1f))
            it.copy(equalizerState = updated)
        }
        applyEqualizerBands()
    }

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
            applyVolumePan(pan = 0.0f, depth = 1.0f, immediate = true)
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
            val s = _state.value
            val virtualizerWidening = if (s.virtualizerEnabled) {
                1.0f + (s.virtualizerStrength / 1000.0f) * 0.40f
            } else {
                0.88f
            }
            val envDepthFactor = when (s.spatialEnvironment) {
                SpatialEnvironment.STUDIO_DRY -> 1.0f
                SpatialEnvironment.ACOUSTIC_ROOM -> 1.03f
                SpatialEnvironment.LIVE_STAGE -> 1.06f
                SpatialEnvironment.CONCERT_HALL -> 1.10f
                SpatialEnvironment.GREAT_HALL -> 1.15f
                SpatialEnvironment.MEGA_STADIUM -> 1.22f
                SpatialEnvironment.ECHO_CHAMBER -> 1.18f
            }
            val effectivePan = (clamped * s.stereoWidth * (s.binauralWidener / 1.25f) * virtualizerWidening)
                .coerceIn(-1.0f, 1.0f)
            applyVolumePan(pan = effectivePan, depth = envDepthFactor, immediate = false)
        }
    }

    fun setVirtualizer(enabled: Boolean, strength: Int) {
        _state.update { it.copy(virtualizerEnabled = enabled, virtualizerStrength = strength.coerceIn(0, 1000)) }
        applySpatialSettings()
    }

    fun setVirtualizerMaster(enabled: Boolean, strength: Int = _state.value.virtualizerStrength) {
        _state.update { it.copy(virtualizerEnabled = enabled, virtualizerStrength = strength.coerceIn(0, 1000)) }
        applySpatialSettings()
    }

    fun setVirtualizerMode(mode: String) {
        _state.update { it.copy(virtualizerMode = mode) }
        applySpatialSettings()
    }

    fun toggleVirtualizer(): Boolean {
        val newState = !_state.value.virtualizerEnabled
        setVirtualizer(newState, _state.value.virtualizerStrength)
        return newState
    }

    fun setBassBoost(enabled: Boolean, strength: Int) {
        _state.update { it.copy(bassBoostEnabled = enabled, bassBoostStrength = strength) }
        applySpatialSettings()
    }

    fun setSpatialEnvironment(env: SpatialEnvironment) {
        _state.update { it.copy(spatialEnvironment = env) }
        applySpatialSettings()
    }

    // --- ACOUSTIC ENVIRONMENT (REVERB) CONTROLS ---
    fun setAcousticEnvironment(env: SpatialEnvironment) {
        val masterEnabled = (env != SpatialEnvironment.STUDIO_DRY)
        _state.update {
            it.copy(
                spatialEnvironment = env,
                reverbMasterEnabled = masterEnabled,
                reverbWetDryMix = if (masterEnabled) env.wetMix else 0.0f,
                reverbDecayTime = env.decaySeconds
            )
        }
        applySpatialSettings()
    }

    fun setReverbStrength(strength: Float) {
        val clamped = strength.coerceIn(0.0f, 1.0f)
        val masterEnabled = clamped > 0.01f && _state.value.spatialEnvironment != SpatialEnvironment.STUDIO_DRY
        _state.update {
            it.copy(
                reverbWetDryMix = clamped,
                reverbMasterEnabled = masterEnabled
            )
        }
        applySpatialSettings()
    }

    fun setReverbMaster(enabled: Boolean) {
        _state.update { it.copy(reverbMasterEnabled = enabled) }
        applySpatialSettings()
    }

    fun setReverbWetDryMix(mix: Float) {
        val clamped = mix.coerceIn(0.0f, 1.0f)
        _state.update { it.copy(reverbWetDryMix = clamped) }
        applySpatialSettings()
    }

    fun setReverbDecayTime(decay: Float) {
        val clamped = decay.coerceIn(0.1f, 5.0f)
        _state.update { it.copy(reverbDecayTime = clamped) }
        applySpatialSettings()
    }

    fun setReverbPreset(env: SpatialEnvironment) {
        _state.update {
            it.copy(
                spatialEnvironment = env,
                reverbWetDryMix = env.wetMix,
                reverbDecayTime = env.decaySeconds
            )
        }
        applySpatialSettings()
    }

    // --- 64-BIT AUDIO ENGINE & DIRECT VOLUME CONTROL (DVC) ---

    fun setDvcEnabled(enabled: Boolean) {
        _state.update { it.copy(isDvcEnabled = enabled) }
        customAudioEngine64Bit.isDvcEnabled = enabled
        if (enabled) {
            customAudioEngine64Bit.calibrateHardwareStreamVolume()
        }
        applyVolumePan(pan = _state.value.currentPanValue, immediate = true)
    }

    fun setDvcHeadroomDb(headroomDb: Float) {
        val clamped = headroomDb.coerceIn(-12.0f, 0.0f)
        _state.update { it.copy(dvcHeadroomDb = clamped) }
        customAudioEngine64Bit.dvcHeadroomDb = clamped.toDouble()
        applyVolumePan(pan = _state.value.currentPanValue, immediate = true)
    }

    fun set64BitAudioEngineEnabled(enabled: Boolean) {
        _state.update { it.copy(is64BitAudioEngine = enabled) }
        customAudioEngine64Bit.isEngineEnabled = enabled
        applyVolumePan(pan = _state.value.currentPanValue, immediate = true)
    }

    // --- AAUDIO / OBOE LOW-LATENCY NATIVE ENGINE CONTROLS ---

    fun setAaudioEngineEnabled(enabled: Boolean) {
        aaudioNativeEngine.isAaudioEnabled = enabled
        val telemetry = aaudioNativeEngine.getTelemetry()
        _state.update {
            it.copy(
                isAaudioEngineEnabled = enabled,
                aaudioTelemetry = telemetry
            )
        }
        applyVolumePan(pan = _state.value.currentPanValue, immediate = true)
    }

    fun setBypassMixer(bypass: Boolean) {
        aaudioNativeEngine.isMixerBypassed = bypass
        val telemetry = aaudioNativeEngine.getTelemetry()
        _state.update {
            it.copy(
                isMixerBypassed = bypass,
                aaudioTelemetry = telemetry
            )
        }
        applyVolumePan(pan = _state.value.currentPanValue, immediate = true)
    }

    fun setAaudioBufferMultiplier(multiplier: Int) {
        val clamped = multiplier.coerceIn(2, 6)
        aaudioNativeEngine.bufferMultiplier = clamped
        val telemetry = aaudioNativeEngine.getTelemetry()
        _state.update {
            it.copy(
                aaudioBufferMultiplier = clamped,
                aaudioTelemetry = telemetry
            )
        }
    }

    fun setOboeExclusiveMode(enabled: Boolean) {
        aaudioNativeEngine.isExclusiveMode = enabled
        val telemetry = aaudioNativeEngine.getTelemetry()
        _state.update {
            it.copy(
                isOboeExclusiveMode = enabled,
                aaudioTelemetry = telemetry
            )
        }
    }

    fun setBitPerfectOutput(enabled: Boolean) {
        aaudioNativeEngine.isBitPerfectEnabled = enabled
        customAudioEngine64Bit.isBitPerfectOutputEnabled = enabled
        val telemetry = aaudioNativeEngine.getTelemetry()
        _state.update {
            it.copy(
                isBitPerfectOutput = enabled,
                aaudioTelemetry = telemetry
            )
        }
    }

    fun getAaudioTelemetry(): AudioEngineTelemetry {
        return aaudioNativeEngine.getTelemetry()
    }

    // --- NAASIR 3D AUDIO EFFECT CONTROLS & DSP ENGINE ---

    fun setNaasir3dEnabled(enabled: Boolean) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(isEnabled = enabled)) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dPreset(preset: Naasir3dPreset) {
        _state.update {
            it.copy(
                naasir3dState = it.naasir3dState.copy(
                    selectedPreset = preset,
                    damp = preset.defaultDamp,
                    filter = preset.defaultFilter,
                    fade = preset.defaultFade,
                    preDelay = preset.defaultPreDelay,
                    preDelayMix = preset.defaultPreDelayMix,
                    size = preset.defaultSize,
                    mix = preset.defaultMix
                )
            )
        }
        applyNaasir3dAudioEffect()
    }

    fun setReverbPreset(preset: ReverbPreset) {
        val matchingPreset = Naasir3dPreset.entries.find { it.displayName.equals(preset.name, ignoreCase = true) }
            ?: Naasir3dPreset.ECHO
        _state.update {
            it.copy(
                naasir3dState = it.naasir3dState.copy(
                    selectedPreset = matchingPreset,
                    damp = preset.damp,
                    filter = preset.filter,
                    fade = preset.fade,
                    preDelay = preset.preDelay,
                    preDelayMix = preset.preDelayMix,
                    size = preset.size,
                    mix = preset.mix
                )
            )
        }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dDamp(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(damp = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dFilter(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(filter = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dFade(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(fade = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dPreDelay(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(preDelay = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dPreDelayMix(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(preDelayMix = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dSize(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(size = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun setNaasir3dMix(value: Float) {
        _state.update { it.copy(naasir3dState = it.naasir3dState.copy(mix = value.coerceIn(0f, 1f))) }
        applyNaasir3dAudioEffect()
    }

    fun resetNaasir3dDefaults() {
        val currentPreset = _state.value.naasir3dState.selectedPreset
        _state.update {
            it.copy(
                naasir3dState = it.naasir3dState.copy(
                    damp = currentPreset.defaultDamp,
                    filter = currentPreset.defaultFilter,
                    fade = currentPreset.defaultFade,
                    preDelay = currentPreset.defaultPreDelay,
                    preDelayMix = currentPreset.defaultPreDelayMix,
                    size = currentPreset.defaultSize,
                    mix = currentPreset.defaultMix
                )
            )
        }
        applyNaasir3dAudioEffect()
    }

    fun applyNaasir3dAudioEffect() {
        val s = _state.value.naasir3dState
        if (isSwitchingTrack) return
        val player = synchronized(mediaPlayerLock) { mediaPlayer } ?: return
        val session = withSpecificPlayerIfActive(player) { it.audioSessionId } ?: 0
        if (session <= 0) return

        scope.launch(Dispatchers.Default) {
            try {
                if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@launch
                if (s.isEnabled) {
                    // 1. Hardware Reverb (PresetReverb priority for 100% device compatibility and massive acoustic impact)
                    val reverbId: Int? = synchronized(effectsLock) {
                        if (mediaPlayer !== player || isSwitchingTrack || releasedPlayers.contains(player)) return@synchronized null
                        if (presetReverb == null) {
                            try {
                                presetReverb = PresetReverb(0, 0)
                            } catch (_: Throwable) {
                                try {
                                    presetReverb = PresetReverb(0, session)
                                } catch (_: Throwable) {}
                            }
                        }

                        val prPreset: Short = when (s.selectedPreset) {
                            Naasir3dPreset.AUDITORIUM -> PresetReverb.PRESET_LARGEHALL
                            Naasir3dPreset.ECHO -> PresetReverb.PRESET_PLATE
                            Naasir3dPreset.GREAT_HALL -> PresetReverb.PRESET_LARGEHALL
                            Naasir3dPreset.LIGHT_REVERB -> PresetReverb.PRESET_SMALLROOM
                            Naasir3dPreset.SCENE -> PresetReverb.PRESET_MEDIUMHALL
                            Naasir3dPreset.SMALL_ROOM -> PresetReverb.PRESET_SMALLROOM
                            Naasir3dPreset.STADIUM -> PresetReverb.PRESET_LARGEROOM
                            Naasir3dPreset.STUDIO -> PresetReverb.PRESET_MEDIUMROOM
                        }

                        var idOut: Int? = null
                        presetReverb?.let { prRev ->
                            try {
                                prRev.preset = prPreset
                                prRev.enabled = true
                                idOut = prRev.id
                            } catch (_: Throwable) {}
                        }
                        idOut
                    }

                    if (reverbId != null && mediaPlayer === player && !isSwitchingTrack && !releasedPlayers.contains(player)) {
                        withContext(Dispatchers.Main.immediate) {
                            if (!isSwitchingTrack) {
                                withSpecificPlayerIfActive(player) {
                                    it.attachAuxEffect(reverbId)
                                    isReverbAuxAttached = true
                                }
                            }
                        }
                    }

                    val basePresetSend = when (s.selectedPreset) {
                        Naasir3dPreset.AUDITORIUM -> 0.95f
                        Naasir3dPreset.GREAT_HALL -> 0.90f
                        Naasir3dPreset.STADIUM -> 0.85f
                        Naasir3dPreset.ECHO -> 0.75f
                        Naasir3dPreset.SCENE -> 0.65f
                        Naasir3dPreset.LIGHT_REVERB -> 0.45f
                        Naasir3dPreset.SMALL_ROOM -> 0.40f
                        Naasir3dPreset.STUDIO -> 0.25f
                    }
                    val knobSendMod = (s.mix * 0.40f) + (s.fade * 0.20f) + (s.size * 0.20f)
                    val effectiveSendLevel = if (s.mix <= 0.005f) 0.0f else {
                        (basePresetSend * (0.6f + knobSendMod)).coerceIn(0.15f, 1.0f)
                    }
                    if (mediaPlayer === player && !isSwitchingTrack && !releasedPlayers.contains(player)) {
                        withContext(Dispatchers.Main.immediate) {
                            if (!isSwitchingTrack) {
                                withSpecificPlayerIfActive(player) { it.setAuxEffectSendLevel(effectiveSendLevel) }
                            }
                        }
                    }

                    synchronized(effectsLock) {
                        if (mediaPlayer !== player || isSwitchingTrack) return@synchronized

                        // 2. Hardware 3D Binaural Virtualizer: Radically differentiated soundstage width
                        if (virtualizer == null) {
                            try {
                                virtualizer = Virtualizer(0, session)
                            } catch (_: Throwable) {}
                        }
                        virtualizer?.let { virt ->
                            try {
                                virt.enabled = true
                                if (virt.strengthSupported) {
                                    val baseVirtStrength = when (s.selectedPreset) {
                                        Naasir3dPreset.AUDITORIUM -> 1000
                                        Naasir3dPreset.STADIUM -> 1000
                                        Naasir3dPreset.GREAT_HALL -> 950
                                        Naasir3dPreset.ECHO -> 800
                                        Naasir3dPreset.SCENE -> 650
                                        Naasir3dPreset.LIGHT_REVERB -> 450
                                        Naasir3dPreset.SMALL_ROOM -> 300
                                        Naasir3dPreset.STUDIO -> 150
                                    }
                                    val virtWithKnobs = (baseVirtStrength + (s.size * 200f) - (s.damp * 100f)).toInt().coerceIn(100, 1000)
                                    virt.setStrength(virtWithKnobs.toShort())
                                }
                                try {
                                    virt.forceVirtualizationMode(Virtualizer.VIRTUALIZATION_MODE_BINAURAL)
                                } catch (_: Throwable) {}
                            } catch (_: Throwable) {}
                        }

                        // 3. Resonant Sub-Bass & Physical Room Presence: Radically differentiated per preset
                        if (bassBoost == null) {
                            try {
                                bassBoost = BassBoost(0, session)
                            } catch (_: Throwable) {}
                        }
                        bassBoost?.let { bb ->
                            try {
                                bb.enabled = true
                                if (bb.strengthSupported) {
                                    val spatialBass = when (s.selectedPreset) {
                                        Naasir3dPreset.STADIUM -> 1000
                                        Naasir3dPreset.AUDITORIUM -> 950
                                        Naasir3dPreset.GREAT_HALL -> 880
                                        Naasir3dPreset.SCENE -> 750
                                        Naasir3dPreset.SMALL_ROOM -> 400
                                        Naasir3dPreset.ECHO -> 300
                                        Naasir3dPreset.LIGHT_REVERB -> 350
                                        Naasir3dPreset.STUDIO -> 150
                                    }
                                    val bassWithFilter = (spatialBass + ((1.0f - s.filter) * 150f)).toInt().coerceIn(100, 1000)
                                    val effectiveBass = maxOf(_state.value.bassBoostStrength, bassWithFilter)
                                    bb.setStrength(effectiveBass.toShort())
                                }
                            } catch (_: Throwable) {}
                        }

                        // 4. Acoustic Dynamic Presence & Clarity (LoudnessEnhancer): Preset-specific gain targets
                        if (loudnessEnhancer == null) {
                            try {
                                loudnessEnhancer = LoudnessEnhancer(session)
                            } catch (_: Throwable) {}
                        }
                        loudnessEnhancer?.let { le ->
                            try {
                                le.enabled = true
                                val baseGainMb = when (s.selectedPreset) {
                                    Naasir3dPreset.AUDITORIUM -> 1000
                                    Naasir3dPreset.STADIUM -> 1050
                                    Naasir3dPreset.GREAT_HALL -> 800
                                    Naasir3dPreset.ECHO -> 600
                                    Naasir3dPreset.SCENE -> 650
                                    Naasir3dPreset.LIGHT_REVERB -> 400
                                    Naasir3dPreset.SMALL_ROOM -> 300
                                    Naasir3dPreset.STUDIO -> 150
                                }
                                val targetGain = (baseGainMb + (s.mix * 300f)).toInt().coerceIn(100, 1150)
                                le.setTargetGain(targetGain)
                            } catch (_: Throwable) {}
                        }
                    }

                    if (mediaPlayer !== player || isSwitchingTrack) return@launch

                    // 5. Stereo Cross-Feed / Spatial Ping-Pong Delay Line (Quad-Wall Dimension):
                    stereoDelayProcessor.isEnabled = true
                    stereoDelayProcessor.isAuditoriumQuadMode = (s.selectedPreset == Naasir3dPreset.AUDITORIUM)
                    stereoDelayProcessor.delayTimeMs = when (s.selectedPreset) {
                        Naasir3dPreset.AUDITORIUM -> (240 + (s.preDelay * 160f)).toInt().coerceIn(200, 480)
                        Naasir3dPreset.ECHO -> (360 + (s.preDelay * 280f)).toInt().coerceIn(300, 750)
                        Naasir3dPreset.GREAT_HALL -> (480 + (s.preDelay * 200f)).toInt().coerceIn(400, 800)
                        Naasir3dPreset.STADIUM -> (520 + (s.preDelay * 300f)).toInt().coerceIn(450, 900)
                        Naasir3dPreset.SCENE -> (180 + (s.preDelay * 120f)).toInt().coerceIn(140, 350)
                        Naasir3dPreset.SMALL_ROOM -> (70 + (s.preDelay * 60f)).toInt().coerceIn(50, 160)
                        Naasir3dPreset.STUDIO -> (50 + (s.preDelay * 40f)).toInt().coerceIn(40, 120)
                        Naasir3dPreset.LIGHT_REVERB -> (120 + (s.preDelay * 80f)).toInt().coerceIn(90, 240)
                    }
                    stereoDelayProcessor.feedbackPercent = when (s.selectedPreset) {
                        Naasir3dPreset.AUDITORIUM -> (50 + (s.fade * 30f)).toInt().coerceIn(35, 80)
                        Naasir3dPreset.ECHO -> (60 + (s.fade * 25f)).toInt().coerceIn(40, 85)
                        Naasir3dPreset.GREAT_HALL -> (45 + (s.fade * 25f)).toInt().coerceIn(30, 75)
                        Naasir3dPreset.STADIUM -> (55 + (s.fade * 25f)).toInt().coerceIn(35, 80)
                        Naasir3dPreset.SCENE -> (35 + (s.fade * 20f)).toInt().coerceIn(20, 60)
                        Naasir3dPreset.SMALL_ROOM -> (20 + (s.fade * 15f)).toInt().coerceIn(10, 45)
                        Naasir3dPreset.STUDIO -> (10 + (s.fade * 10f)).toInt().coerceIn(5, 30)
                        Naasir3dPreset.LIGHT_REVERB -> (25 + (s.fade * 15f)).toInt().coerceIn(15, 50)
                    }
                    stereoDelayProcessor.mixPercent = when (s.selectedPreset) {
                        Naasir3dPreset.AUDITORIUM -> (70 + (s.mix * 25f)).toInt().coerceIn(45, 95)
                        Naasir3dPreset.ECHO -> (75 + (s.mix * 20f)).toInt().coerceIn(50, 95)
                        Naasir3dPreset.GREAT_HALL -> (60 + (s.mix * 25f)).toInt().coerceIn(40, 88)
                        Naasir3dPreset.STADIUM -> (65 + (s.mix * 25f)).toInt().coerceIn(40, 90)
                        Naasir3dPreset.SCENE -> (45 + (s.mix * 25f)).toInt().coerceIn(25, 75)
                        Naasir3dPreset.SMALL_ROOM -> (30 + (s.mix * 20f)).toInt().coerceIn(15, 60)
                        Naasir3dPreset.STUDIO -> (15 + (s.mix * 15f)).toInt().coerceIn(5, 40)
                        Naasir3dPreset.LIGHT_REVERB -> (35 + (s.mix * 20f)).toInt().coerceIn(20, 65)
                    }

                    // 6. Update Hardware Equalizer to immediately apply the acoustic spectral transformation
                    applyEqualizerBandsInternal()

                } else {
                    try {
                        synchronized(effectsLock) {
                            if (mediaPlayer !== player || isSwitchingTrack) return@synchronized
                            presetReverb?.enabled = false
                            environmentalReverb?.enabled = false
                            if (!_state.value.virtualizerEnabled) {
                                virtualizer?.enabled = false
                            }
                            if (!_state.value.bassBoostEnabled && !_state.value.dpsEnabled) {
                                bassBoost?.enabled = false
                            }
                            if (!_state.value.dpsEnabled) {
                                loudnessEnhancer?.enabled = false
                            }
                        }
                        if (!_state.value.delayEnabled) {
                            stereoDelayProcessor.isEnabled = false
                        }
                        if (mediaPlayer === player && !isSwitchingTrack && !releasedPlayers.contains(player)) {
                            withContext(Dispatchers.Main.immediate) {
                                if (!isSwitchingTrack) {
                                    withSpecificPlayerIfActive(player) { it.setAuxEffectSendLevel(0.0f) }
                                    if (mediaPlayer === player) {
                                        applyVolumePan(pan = _state.value.manualPan, depth = 1.0f, immediate = true)
                                    }
                                }
                            }
                        }
                    } catch (_: Throwable) {}
                }
            } catch (t: Throwable) {
                Log.w(TAG, "applyNaasir3dAudioEffect failed safely: ${t.message}")
            }
        }
    }

    // --- 3D 360° ROTATION CONTROLS ---
    fun setRotationSpeedMultiplier(multiplier: Float) {
        _state.update { it.copy(rotationSpeedMultiplier = multiplier.coerceIn(0.1f, 5.0f)) }
    }

    // --- DPS AUDIO ENGINE CONTROLS ---
    fun setDpsMaster(enabled: Boolean) {
        _state.update { it.copy(dpsEnabled = enabled) }
        scope.launch(Dispatchers.Default) {
            if (isSwitchingTrack) return@launch
            synchronized(effectsLock) {
                if (isSwitchingTrack || mediaPlayer == null) return@synchronized
                if (isDpsSupported) {
                    try {
                        dynamicsProcessing?.enabled = enabled
                    } catch (e: Throwable) {
                        dynamicsProcessing = null
                        isDpsSupported = false
                    }
                }
                try {
                    loudnessEnhancer?.let {
                        it.enabled = enabled
                        if (enabled) {
                            it.setTargetGain(_state.value.dpsProfile.loudnessTarget)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("DPS", "LoudnessEnhancer update failed", e)
                }
            }
            applyEqualizerBandsInternal()
        }
    }

    fun setDpsProfile(profile: DpsProfile) {
        _state.update { it.copy(dpsProfile = profile) }
        scope.launch(Dispatchers.Default) {
            if (isSwitchingTrack) return@launch
            synchronized(effectsLock) {
                if (isSwitchingTrack || mediaPlayer == null) return@synchronized
                try {
                    loudnessEnhancer?.setTargetGain(profile.loudnessTarget)
                } catch (t: Throwable) {}
            }
            applyEqualizerBandsInternal()
        }
    }

    fun setDpsBassBoost(boostPercent: Int) {
        val clamped = boostPercent.coerceIn(0, 100)
        _state.update { it.copy(dpsBassBoost = clamped) }
        scope.launch(Dispatchers.Default) {
            applyEqualizerBandsInternal()
        }
    }

    fun setDpsClarity(clarityPercent: Int) {
        val clamped = clarityPercent.coerceIn(0, 100)
        _state.update { it.copy(dpsClarity = clamped) }
        scope.launch(Dispatchers.Default) {
            applyEqualizerBandsInternal()
        }
    }

    fun setSoundstageDistance(distance: String) {
        _state.update { it.copy(soundstageDistance = distance) }
        applySpatialSettings()
    }

    fun setElevation(elevation: String) {
        _state.update { it.copy(elevation = elevation) }
    }

    fun setHeadShadowEnabled(enabled: Boolean) {
        _state.update { it.copy(headShadowEnabled = enabled) }
    }

    fun setBinauralWidener(widener: Float) {
        _state.update { it.copy(binauralWidener = widener.coerceIn(0.5f, 2.0f)) }
    }

    // --- STEREO DELAY / ECHO AUDIO EFFECT MODULE CONTROLS ---

    fun setDelayEnabled(enabled: Boolean) {
        stereoDelayProcessor.isEnabled = enabled
        _state.update { it.copy(delayEnabled = enabled) }
    }

    fun setDelayTimeMs(timeMs: Int) {
        val clamped = timeMs.coerceIn(50, 1000)
        stereoDelayProcessor.delayTimeMs = clamped
        _state.update { it.copy(delayTimeMs = clamped) }
    }

    fun setDelayFeedbackPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 85)
        stereoDelayProcessor.feedbackPercent = clamped
        _state.update { it.copy(delayFeedbackPercent = clamped) }
    }

    fun setDelayMixPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        stereoDelayProcessor.mixPercent = clamped
        _state.update { it.copy(delayMixPercent = clamped) }
    }

    fun resetSpatialEffects() {
        orbitAngleRad = 0.0f
        latestPanValue = 0.0f
        _orbitTelemetry.value = OrbitTelemetry()
        _state.update {
            it.copy(
                autoRotateEnabled = false,
                manualPan = 0.0f,
                currentAngleDegrees = 0.0f,
                currentPanValue = 0.0f,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
                bassBoostEnabled = false,
                bassBoostStrength = 0,
                spatialEnvironment = SpatialEnvironment.STUDIO_DRY,
                stereoWidth = 1.0f,
                binauralWidener = 1.0f,
                headShadowEnabled = false
            )
        }
        applySpatialSettings()
    }

    fun resetAudioSettings() {
        orbitAngleRad = 0.0f
        latestPanValue = 0.0f
        _orbitTelemetry.value = OrbitTelemetry()
        _state.update {
            it.copy(
                autoRotateEnabled = false,
                autoRotateSpeedSec = 6.0f,
                autoRotateDirection = AutoRotateDirection.LEFT_TO_RIGHT,
                stereoWidth = 1.0f,
                manualPan = 0.0f,
                currentAngleDegrees = 0.0f,
                currentPanValue = 0.0f,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
                bassBoostEnabled = false,
                bassBoostStrength = 0,
                spatialEnvironment = SpatialEnvironment.STUDIO_DRY,
                soundstageDistance = "MEDIUM",
                elevation = "EYE_LEVEL",
                headShadowEnabled = false,
                binauralWidener = 1.0f,
                equalizerState = EqualizerState()
            )
        }
        applySpatialSettings()
        applyEqualizerBands()
        withActivePlayer { it.setVolume(1.0f, 1.0f) }
    }

    fun restoreSavedSettings(
        equalizerState: EqualizerState,
        favorites: Set<Long>,
        shuffle: Boolean = false,
        smartShuffle: Boolean = prefsManager.loadSmartShuffleEnabled(),
        repeat: RepeatMode = RepeatMode.OFF,
        appVolume: Float = 1.0f
    ) {
        _state.update {
            it.copy(
                equalizerState = equalizerState,
                favoriteIds = favorites,
                shuffleEnabled = shuffle,
                smartShuffleEnabled = smartShuffle,
                repeatMode = repeat,
                appVolume = appVolume.coerceIn(0f, 1f)
            )
        }
        if (shuffle) updateShuffleList()
        applyEqualizerBands()
        applySpatialSettings()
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
                        // 1. Continuous Orbit Calculations:
                        // Angular frequency omega = 2π / T (radians per second)
                        val speedMult = currentState.rotationSpeedMultiplier.coerceIn(0.1f, 5.0f)
                        val baseSpeed = currentState.autoRotateSpeedSec.coerceAtLeast(0.5f)
                        val speed = (baseSpeed / speedMult).coerceAtLeast(0.2f)
                        val angularVelocityRadPerSec = TWO_PI / speed
                        val deltaRad = angularVelocityRadPerSec * (ORBIT_UPDATE_INTERVAL_MS / 1000.0f)

                        // Progress along continuous angular trajectory [0, 2π) or stochastic random pan [-90°, +90°]
                        val rawPan: Float
                        val frontBack: Float
                        val angleDegrees: Float

                        if (currentState.randomRotationEnabled) {
                            // Stochastic rotation randomly panning between -90° and +90°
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
                            frontBack = cos(orbitAngleRad).coerceIn(0.0f, 1.0f)
                            angleDegrees = Math.toDegrees(orbitAngleRad.toDouble()).toFloat()
                        } else {
                            // Standard continuous circular 360 orbit
                            orbitAngleRad = if (currentState.autoRotateDirection == AutoRotateDirection.LEFT_TO_RIGHT) {
                                (orbitAngleRad + deltaRad) % TWO_PI
                            } else {
                                val prev = orbitAngleRad - deltaRad
                                if (prev < 0f) prev + TWO_PI else prev
                            }

                            rawPan = sin(orbitAngleRad)
                            frontBack = cos(orbitAngleRad)
                            angleDegrees = (Math.toDegrees(orbitAngleRad.toDouble()).toFloat() % 360.0f + 360.0f) % 360.0f
                        }

                        // Acoustic head shadow / front-back occlusion simulation
                        val depthFactor = if (currentState.headShadowEnabled) {
                            0.82f + (frontBack * 0.18f)
                        } else {
                            1.0f
                        }

                        // Elevation modulation factor
                        val elevationFactor = when (currentState.elevation) {
                            "ABOVE" -> 1.05f
                            "BELOW" -> 0.95f
                            else -> 1.0f
                        }

                        // 3D Virtualizer soundstage widening factor
                        val virtualizerWidening = if (currentState.virtualizerEnabled) {
                            1.0f + (currentState.virtualizerStrength / 1000.0f) * 0.40f
                        } else {
                            0.88f
                        }

                        // Acoustic environment spatial depth / room factor
                        val envDepthFactor = when (currentState.spatialEnvironment) {
                            SpatialEnvironment.STUDIO_DRY -> 1.0f
                            SpatialEnvironment.ACOUSTIC_ROOM -> 1.03f
                            SpatialEnvironment.LIVE_STAGE -> 1.06f
                            SpatialEnvironment.CONCERT_HALL -> 1.10f
                            SpatialEnvironment.GREAT_HALL -> 1.15f
                            SpatialEnvironment.MEGA_STADIUM -> 1.22f
                            SpatialEnvironment.ECHO_CHAMBER -> 1.18f
                        }

                        // Stereo Ping-Pong cross-feed modulation (alternating delay taps between earphones)
                        val curPosMs = if (!isSwitchingTrack) {
                            withActivePlayer { it.currentPosition.toLong() } ?: 0L
                        } else 0L
                        val pingPongOffset = if (currentState.delayEnabled) {
                            stereoDelayProcessor.calculatePingPongPanOffset(curPosMs)
                        } else {
                            0f
                        }

                        val effectivePan = ((rawPan * currentState.stereoWidth * (currentState.binauralWidener / 1.25f) * virtualizerWidening) + pingPongOffset)
                            .coerceIn(-1.0f, 1.0f)

                        // Update UI Radar telemetry smoothly via isolated OrbitTelemetry flow (avoids full-app recomposition)
                        latestPanValue = rawPan
                        if (abs(angleDegrees - lastUiUpdateAngle) >= 1.5f) {
                            lastUiUpdateAngle = angleDegrees
                            _orbitTelemetry.value = OrbitTelemetry(
                                angleDegrees = angleDegrees,
                                panValue = rawPan
                            )
                        }

                        // Apply volume pan to MediaPlayer if playing
                        val isPlaying = if (!isSwitchingTrack) (withActivePlayer { it.isPlaying } == true) else false
                        if (!isSwitchingTrack && (isPlaying || currentState.isPlaying) && synchronized(mediaPlayerLock) { mediaPlayer } != null) {
                            applyVolumePan(
                                pan = effectivePan,
                                depth = depthFactor * elevationFactor * envDepthFactor,
                                immediate = false
                            )
                        }
                    } else if (currentState.delayEnabled || currentState.naasir3dState.isEnabled) {
                        val snap = if (!isSwitchingTrack) {
                            withActivePlayer { p ->
                                p.isPlaying to p.currentPosition.toLong()
                            }
                        } else null
                        if (snap != null && (snap.first || currentState.isPlaying) && !isSwitchingTrack) {
                            val curPosMs = snap.second
                            val s = currentState.naasir3dState
                            val isAuditorium = s.isEnabled && s.selectedPreset == Naasir3dPreset.AUDITORIUM
                            val isEcho = s.isEnabled && s.selectedPreset == Naasir3dPreset.ECHO
                            val isHall = s.isEnabled && s.selectedPreset == Naasir3dPreset.GREAT_HALL

                            val (effectivePan, depth) = stereoDelayProcessor.calculateQuadReflection(
                                curPosMs = curPosMs,
                                isAuditorium = isAuditorium,
                                isEcho = isEcho,
                                isHall = isHall,
                                size = s.size,
                                fade = s.fade,
                                preDelay = s.preDelay,
                                manualPan = currentState.manualPan
                            )
                            applyVolumePan(pan = effectivePan, depth = depth, immediate = false)
                        }
                    }

                    // 2. Audio Parameter Smoothing (De-zippering) execution
                    performDezipperingStep()

                } catch (t: Throwable) {
                    Log.w(TAG, "Error in audio spatial tick: ${t.message}")
                }
                delay(ORBIT_UPDATE_INTERVAL_MS)
            }
        }
    }

    /**
     * Constant Power Panning (Equal-Power Sine/Cosine Pan Law):
     * Replaces linear gain scaling with an equal-power law:
     *   gain_L = cos(theta), gain_R = sin(theta)
     * where theta = ((pan + 1) / 2) * (pi / 2) = (pan + 1) * (pi / 4).
     * This guarantees: gain_L^2 + gain_R^2 = cos^2(theta) + sin^2(theta) = 1.0,
     * so total acoustic energy and perceived volume remain strictly uniform
     * across the entire stereo spectrum.
     */
    private fun applyVolumePan(pan: Float, depth: Float = 1.0f, immediate: Boolean = false, factor: Float = 1.0f) {
        if (isSwitchingTrack) return
        val clampedPan = pan.coerceIn(-1.0f, 1.0f)

        val appVol = _state.value.appVolume
        val dvcGain64 = customAudioEngine64Bit.calculateDvcGain(appVol)

        // Balanced Dry Gain when Naasir 3D effect is active:
        // Allows the 3D reverb tail and ping-pong reflections to stand out with 100% full presence
        val naasir3dDryFactor = if (_state.value.naasir3dState.isEnabled) {
            (1.0 - (_state.value.naasir3dState.mix * 0.35)).coerceIn(0.60, 1.0)
        } else {
            1.0
        }

        // 64-bit Constant-Power Stereo Panning & DVC Gain
        val (gainL64, gainR64) = customAudioEngine64Bit.computeStereoGains64(
            pan = clampedPan,
            masterGain = dvcGain64 * naasir3dDryFactor,
            factor = (depth * factor).toDouble()
        )

        val finalTargetLeft = if (appVol <= 0.001f) 0.0f else gainL64.toFloat().coerceIn(0.0f, 1.0f)
        val finalTargetRight = if (appVol <= 0.001f) 0.0f else gainR64.toFloat().coerceIn(0.0f, 1.0f)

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

                        // Broadcast periodic playback progress to Listen Together party (every 800ms for tight sync)
                        if (now - lastPartyBroadcastTime >= 800L) {
                            lastPartyBroadcastTime = now
                            try {
                                com.example.sync.CloudPartySyncManager.getInstance(context).notifyHostProgress(realIsPlaying, pos, dur)
                            } catch (_: Throwable) {}
                            try {
                                com.example.sync.ListenTogetherSyncManager.getInstance(context).notifyHostProgress(realIsPlaying, pos)
                            } catch (_: Throwable) {}
                        }
                    }
                } catch (t: Throwable) {
                    // Ignore transition states
                }
                val isUiOrFloatingVisible = FloatingPlayerService.isAppInForeground ||
                    FloatingPlayerService.isRunning ||
                    FloatingPlayerService.isPreviewMode
                val pollDelayMs = when {
                    isUiOrFloatingVisible -> 250L
                    isInActiveParty() -> 600L
                    else -> 950L
                }
                delay(pollDelayMs)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
        stopVirtualProgressTracker()
    }

    fun setVirtualSyncedSong(
        title: String,
        artist: String,
        durationMs: Long,
        positionMs: Long,
        isPlaying: Boolean
    ) {
        // If a physical MediaPlayer was previously playing or loaded, stop and release it completely
        // so it cannot continue playing an old track or local audio in the background!
        releaseCurrentMediaPlayerSafe()

        val current = _state.value.currentSong
        val isTrackChanged = current?.id != -999L || current.title != title
        val safeDur = if (durationMs > 0L) durationMs else 180000L
        val safePos = positionMs.coerceIn(0L, safeDur)

        val virtualSong = Song(
            id = -999L,
            title = title,
            artist = artist.ifEmpty { "Party Host" },
            album = "Listen Together",
            durationMs = safeDur,
            uri = android.net.Uri.EMPTY
        )

        if (isTrackChanged) {
            syncProgress(safePos, safeDur)
            _state.update {
                it.copy(
                    currentSong = virtualSong,
                    durationMs = safeDur,
                    currentPositionMs = safePos,
                    isPlaying = isPlaying,
                    playSessionId = it.playSessionId + 1,
                    audioSessionId = 0
                )
            }
        } else {
            val curPos = _progressState.value.positionMs
            val shouldAdjustPos = !isPlaying || abs(curPos - safePos) > 200L
            val nextPos = if (shouldAdjustPos) safePos else curPos
            syncProgress(nextPos, safeDur)
            _state.update {
                it.copy(
                    currentSong = virtualSong,
                    durationMs = safeDur,
                    currentPositionMs = nextPos,
                    isPlaying = isPlaying
                )
            }
        }

        if (isPlaying) {
            startVirtualProgressTracker()
        } else {
            stopVirtualProgressTracker()
        }
        notifyServiceState(song = virtualSong, isPlaying = isPlaying, pos = safePos, dur = safeDur)
    }

    private fun startVirtualProgressTracker() {
        if (virtualProgressJob?.isActive == true) return
        virtualProgressJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val isUiOrFloatingVisible = FloatingPlayerService.isAppInForeground ||
                    FloatingPlayerService.isRunning ||
                    FloatingPlayerService.isPreviewMode
                val stepMs = if (isUiOrFloatingVisible) 250L else 600L
                delay(stepMs)
                if (_state.value.currentSong?.id == -999L && _state.value.isPlaying) {
                    val dur = _progressState.value.durationMs.coerceAtLeast(_state.value.durationMs)
                    val nextPos = (_progressState.value.positionMs + stepMs).coerceAtMost(dur)
                    syncProgress(nextPos, dur)
                }
            }
        }
    }

    private fun stopVirtualProgressTracker() {
        virtualProgressJob?.cancel()
        virtualProgressJob = null
    }

    private fun detachEffectsLocked(): List<AudioEffect> {
        val list = mutableListOf<AudioEffect>()
        virtualizer?.let { list.add(it) }
        virtualizer = null
        bassBoost?.let { list.add(it) }
        bassBoost = null
        presetReverb?.let { list.add(it) }
        presetReverb = null
        isReverbAuxAttached = false
        environmentalReverb?.let { list.add(it) }
        environmentalReverb = null
        hardwareEqualizer?.let { list.add(it) }
        hardwareEqualizer = null
        loudnessEnhancer?.let { list.add(it) }
        loudnessEnhancer = null
        dynamicsProcessing?.let { list.add(it) }
        dynamicsProcessing = null
        currentAttachedAudioSessionId = -1
        return list
    }

    private fun releaseDetachedEffects(effects: List<AudioEffect>) {
        effects.forEach { fx ->
            try { fx.enabled = false } catch (_: Throwable) {}
            try { fx.release() } catch (_: Throwable) {}
        }
    }

    private fun releaseEffects() {
        val detached = synchronized(effectsLock) {
            detachEffectsLocked()
        }
        releaseDetachedEffects(detached)
    }

    private fun releaseEffectsLocked() {
        val detached = detachEffectsLocked()
        releaseDetachedEffects(detached)
    }

    fun applyAllEffects() {
        applySpatialSettings()
        applyEqualizerBands()
        applyPlaybackParams()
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
        val (oldPlayer, detachedEffects) = detachCurrentPlayerAndEffects()
        synchronized(effectsLock) {
            releaseDetachedEffects(detachedEffects)
        }
        releaseMediaPlayerInstance(oldPlayer)
        try {
            scope.cancel()
        } catch (_: Throwable) {}
    }
}

package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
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
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.random.Random

/**
 * Immutable snapshot representing Deck B + dual-deck sync & millisecond delay state.
 * Deck A uses the main [AudioPlayerManager] so notifications, library state, and 360°
 * spatial rotation stay connected seamlessly.
 */
data class DualDeckState(
    val syncSameSong: Boolean = true,
    val deckADelayMs: Long = 0L,
    val deckBDelayMs: Long = 0L,
    val deckARemainingDelayMs: Long = 0L,
    val deckBRemainingDelayMs: Long = 0L,
    val deckAScheduledPlay: Boolean = false,
    val deckBScheduledPlay: Boolean = false,
    val deckBSong: Song? = null,
    val deckBIsPlaying: Boolean = false,
    val deckBPositionMs: Long = 0L,
    val deckBDurationMs: Long = 0L,
    val deckBShuffleEnabled: Boolean = false,
    val deckBRepeatMode: RepeatMode = RepeatMode.OFF,
    val deckBIsFastForwarding: Boolean = false,
    val deckBIsRewinding: Boolean = false,
    val deckBPrepared: Boolean = false,
    val deckBErrorMessage: String? = null
)

enum class DualDelayTarget {
    DECK_A,
    DECK_B,
    BOTH
}

/**
 * Real dual-deck audio engine coordinating Deck A ([AudioPlayerManager]) and Deck B
 * (dedicated secondary [MediaPlayer] that does not steal audio focus from Deck A).
 *
 * Supports:
 * - SYNC SAME SONG mode (Deck B mirrors Deck A's track with configurable ms offset)
 * - INDEPENDENT mode (Deck A and Deck B play completely different songs simultaneously)
 * - Exact millisecond delay (0ms .. 10,000ms) for Deck A, Deck B, or both decks
 * - Live offset realignment when adjusting delay during synced playback
 * - Real countdown progress emitted while a deck is waiting for its delay timer
 */
class DualPlayerDeckController(
    private val context: Context,
    private val deckAPlayer: AudioPlayerManager,
    private val prefsManager: SettingsPreferencesManager
) {
    private val tag = "DualPlayerDeck"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        DualDeckState(
            syncSameSong = prefsManager.loadDualSyncSameSong(),
            deckADelayMs = prefsManager.loadDualDeckADelayMs(),
            deckBDelayMs = prefsManager.loadDualDeckBDelayMs()
        )
    )
    val state: StateFlow<DualDeckState> = _state.asStateFlow()

    private val deckBLock = Any()
    @Volatile
    private var deckBPlayer: MediaPlayer? = null
    @Volatile
    private var deckBPrepared = false
    @Volatile
    private var deckBPreparedSongId: Long? = null
    @Volatile
    private var pendingDeckBSeekMs: Long = 0L
    @Volatile
    private var pendingDeckBAutoPlay: Boolean = false
    private val deckBGen = AtomicLong(0L)

    @Volatile
    private var allSongsCache: List<Song> = emptyList()
    @Volatile
    private var activeVolume: Float = prefsManager.loadAppVolume().coerceIn(0f, 1f)
    @Volatile
    private var activeSpeed: Float = prefsManager.loadPlaybackSpeed().coerceIn(0.25f, 3.0f)
    @Volatile
    private var activePitch: Float = prefsManager.loadPlaybackPitch().coerceIn(0.5f, 2.0f)

    private var deckBPrepareJob: Job? = null
    private var deckBProgressJob: Job? = null
    private var deckBRewindJob: Job? = null
    private var deckADelayJob: Job? = null
    private var deckBDelayJob: Job? = null
    private var observeDeckAJob: Job? = null
    private var lastSyncedDeckASongId: Long? = null

    init {
        startObservingDeckA()
    }

    private fun startObservingDeckA() {
        observeDeckAJob?.cancel()
        observeDeckAJob = scope.launch {
            deckAPlayer.state.collect { aState ->
                val aSong = aState.currentSong
                val syncEnabled = _state.value.syncSameSong
                if (syncEnabled && aSong != null && aSong.id != lastSyncedDeckASongId) {
                    lastSyncedDeckASongId = aSong.id
                    val aPos = deckAPlayer.currentPositionMsNow
                    val offsetPos = computeSyncedDeckBTargetPosition(aPos)
                    loadDeckBSongInternal(
                        song = aSong,
                        initialPositionMs = offsetPos,
                        autoPlay = aState.isPlaying && _state.value.deckBDelayMs <= _state.value.deckADelayMs,
                        startWithDelayIfPlaying = aState.isPlaying && _state.value.deckBDelayMs > _state.value.deckADelayMs
                    )
                }
                if (aState.appVolume != activeVolume) {
                    activeVolume = aState.appVolume.coerceIn(0f, 1f)
                    applyDeckBVolume()
                }
            }
        }
    }

    fun updateSongsCatalog(songs: List<Song>) {
        allSongsCache = songs
        // If Deck B is empty and sync is on, mirror Deck A; if sync is off and songs exist, keep Deck A's current or first
        val currentB = _state.value.deckBSong
        val aSong = deckAPlayer.state.value.currentSong
        if (currentB == null) {
            val target = when {
                _state.value.syncSameSong && aSong != null -> aSong
                aSong != null -> aSong
                songs.isNotEmpty() -> songs.first()
                else -> null
            }
            if (target != null) {
                lastSyncedDeckASongId = if (_state.value.syncSameSong) aSong?.id else null
                loadDeckBSongInternal(
                    song = target,
                    initialPositionMs = if (_state.value.syncSameSong) deckAPlayer.currentPositionMsNow else 0L,
                    autoPlay = false
                )
            }
        }
    }

    fun onEnterDualPlayerUi() {
        val aState = deckAPlayer.state.value
        val aSong = aState.currentSong
        val currentB = _state.value.deckBSong
        if (_state.value.syncSameSong && aSong != null) {
            if (currentB?.id != aSong.id || !deckBPrepared) {
                lastSyncedDeckASongId = aSong.id
                val targetPos = computeSyncedDeckBTargetPosition(deckAPlayer.currentPositionMsNow)
                loadDeckBSongInternal(
                    song = aSong,
                    initialPositionMs = targetPos,
                    autoPlay = false
                )
            }
        } else if (currentB == null) {
            val seed = aSong ?: allSongsCache.firstOrNull()
            if (seed != null) {
                loadDeckBSongInternal(song = seed, initialPositionMs = 0L, autoPlay = false)
            }
        }
    }

    fun onExitDualPlayerUi() {
        cancelDelayTimers()
        stopDeckBFastForwardAndRewind()
        pauseDeckBImmediate()
    }

    fun setSyncSameSong(enabled: Boolean) {
        val prev = _state.value.syncSameSong
        if (prev == enabled) return
        _state.update { it.copy(syncSameSong = enabled) }
        prefsManager.saveDualSyncSameSong(enabled)

        if (enabled) {
            val aState = deckAPlayer.state.value
            val aSong = aState.currentSong
            if (aSong != null) {
                lastSyncedDeckASongId = aSong.id
                val aPos = deckAPlayer.currentPositionMsNow
                val bTargetPos = computeSyncedDeckBTargetPosition(aPos)
                if (_state.value.deckBSong?.id != aSong.id || !deckBPrepared) {
                    loadDeckBSongInternal(
                        song = aSong,
                        initialPositionMs = bTargetPos,
                        autoPlay = aState.isPlaying
                    )
                } else {
                    seekDeckBImmediate(bTargetPos)
                    if (aState.isPlaying && !_state.value.deckBIsPlaying) {
                        playDeckBImmediate()
                    } else if (!aState.isPlaying && _state.value.deckBIsPlaying) {
                        pauseDeckBImmediate()
                    }
                }
            }
        }
    }

    fun setDeckADelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)
        _state.update { it.copy(deckADelayMs = clamped) }
        prefsManager.saveDualDeckADelayMs(clamped)
        realignIfSyncedAndPlaying()
    }

    fun setDeckBDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)
        _state.update { it.copy(deckBDelayMs = clamped) }
        prefsManager.saveDualDeckBDelayMs(clamped)
        realignIfSyncedAndPlaying()
    }

    fun setBothDecksDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)
        _state.update {
            it.copy(
                deckADelayMs = clamped,
                deckBDelayMs = clamped
            )
        }
        prefsManager.saveDualDeckADelayMs(clamped)
        prefsManager.saveDualDeckBDelayMs(clamped)
        realignIfSyncedAndPlaying()
    }

    fun setPlaybackParams(speed: Float, pitch: Float) {
        activeSpeed = speed.coerceIn(0.25f, 3.0f)
        activePitch = pitch.coerceIn(0.5f, 2.0f)
        applyDeckBPlaybackParams()
    }

    /**
     * Re-aligns Deck B's playback position to match `(deckAPosition - (deckBDelay - deckADelay))`
     * whenever the user modifies delay values live during synced playback.
     */
    private fun realignIfSyncedAndPlaying() {
        val st = _state.value
        if (!st.syncSameSong) return
        val aPlaying = deckAPlayer.state.value.isPlaying
        val bPlaying = st.deckBIsPlaying
        if (!aPlaying && !bPlaying) return

        val aPos = deckAPlayer.currentPositionMsNow
        val targetBPos = computeSyncedDeckBTargetPosition(aPos)
        if (abs(targetBPos - st.deckBPositionMs) > 25L && deckBPrepared) {
            seekDeckBImmediate(targetBPos)
        }
    }

    private fun computeSyncedDeckBTargetPosition(deckAPosMs: Long): Long {
        val delta = _state.value.deckBDelayMs - _state.value.deckADelayMs
        val maxDur = _state.value.deckBDurationMs.takeIf { it > 0L }
            ?: deckAPlayer.currentDurationMsNow.takeIf { it > 0L }
            ?: Long.MAX_VALUE
        return (deckAPosMs - delta).coerceIn(0L, maxDur)
    }

    /**
     * Starts both decks from their current anchor position honoring each deck's delay timer.
     * Used by the Delay dialog's "Test Delay Play" button and by Play when synced.
     */
    fun triggerDelayedPlayBoth(fromPositionMs: Long? = null) {
        cancelDelayTimers()
        val st = _state.value
        val aSong = deckAPlayer.state.value.currentSong ?: allSongsCache.firstOrNull()
        val bSong = st.deckBSong ?: aSong ?: allSongsCache.firstOrNull()

        if (aSong == null && bSong == null) return

        if (fromPositionMs != null) {
            val clamped = fromPositionMs.coerceAtLeast(0L)
            deckAPlayer.seekTo(clamped)
            seekDeckBImmediate(clamped)
        } else {
            // Pause both cleanly before launching fresh countdowns
            deckAPlayer.pause()
            pauseDeckBImmediate()
            if (st.syncSameSong && aSong != null) {
                val anchorPos = deckAPlayer.currentPositionMsNow.coerceAtLeast(0L)
                if (st.deckBSong?.id != aSong.id || !deckBPrepared) {
                    loadDeckBSongInternal(aSong, initialPositionMs = anchorPos, autoPlay = false)
                } else {
                    seekDeckBImmediate(anchorPos)
                }
            }
        }

        val delayA = st.deckADelayMs.coerceIn(0L, MAX_DELAY_MS)
        val delayB = st.deckBDelayMs.coerceIn(0L, MAX_DELAY_MS)

        if (delayA == 0L) {
            startDeckAIfLoaded(aSong)
        } else {
            scheduleDeckADelayedPlay(delayA, aSong)
        }

        if (delayB == 0L) {
            startDeckBIfLoaded(bSong)
        } else {
            scheduleDeckBDelayedPlay(delayB, bSong)
        }
    }

    fun togglePlayPauseDeckA() {
        val st = _state.value
        if (st.syncSameSong) {
            if (deckAPlayer.state.value.isPlaying || st.deckBIsPlaying || st.deckAScheduledPlay || st.deckBScheduledPlay) {
                pauseBothDecks()
            } else {
                triggerDelayedPlayBoth()
            }
            return
        }

        // Independent Deck A
        if (deckAPlayer.state.value.isPlaying || st.deckAScheduledPlay) {
            cancelDeckADelayTimer()
            deckAPlayer.pause()
        } else {
            val song = deckAPlayer.state.value.currentSong ?: allSongsCache.firstOrNull() ?: return
            if (st.deckADelayMs > 0L) {
                scheduleDeckADelayedPlay(st.deckADelayMs, song)
            } else {
                startDeckAIfLoaded(song)
            }
        }
    }

    fun togglePlayPauseDeckB() {
        val st = _state.value
        if (st.syncSameSong) {
            togglePlayPauseDeckA()
            return
        }

        // Independent Deck B
        if (st.deckBIsPlaying || st.deckBScheduledPlay) {
            cancelDeckBDelayTimer()
            pauseDeckBImmediate()
        } else {
            val song = st.deckBSong ?: allSongsCache.firstOrNull() ?: return
            if (st.deckBDelayMs > 0L) {
                scheduleDeckBDelayedPlay(st.deckBDelayMs, song)
            } else {
                startDeckBIfLoaded(song)
            }
        }
    }

    fun pauseBothDecks() {
        cancelDelayTimers()
        deckAPlayer.pause()
        pauseDeckBImmediate()
    }

    fun seekDeckA(positionMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        deckAPlayer.seekTo(safePos)
        if (_state.value.syncSameSong) {
            val targetB = computeSyncedDeckBTargetPosition(safePos)
            seekDeckBImmediate(targetB)
        }
    }

    fun seekDeckB(positionMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        if (_state.value.syncSameSong) {
            val delta = _state.value.deckBDelayMs - _state.value.deckADelayMs
            val targetA = (safePos + delta).coerceAtLeast(0L)
            deckAPlayer.seekTo(targetA)
            seekDeckBImmediate(safePos)
        } else {
            seekDeckBImmediate(safePos)
        }
    }

    fun selectSongForDeckA(song: Song, autoPlay: Boolean = true) {
        cancelDeckADelayTimer()
        if (_state.value.syncSameSong) {
            lastSyncedDeckASongId = song.id
            cancelDeckBDelayTimer()
            val delayA = _state.value.deckADelayMs
            val delayB = _state.value.deckBDelayMs
            if (autoPlay && (delayA > 0L || delayB > 0L)) {
                deckAPlayer.loadSongSilently(song, 0L)
                loadDeckBSongInternal(song, initialPositionMs = 0L, autoPlay = false)
                triggerDelayedPlayBoth(fromPositionMs = 0L)
            } else {
                deckAPlayer.playSong(song, autoPlay = autoPlay, initialPositionMs = 0L)
                loadDeckBSongInternal(song, initialPositionMs = 0L, autoPlay = autoPlay)
            }
        } else {
            if (autoPlay && _state.value.deckADelayMs > 0L) {
                deckAPlayer.loadSongSilently(song, 0L)
                scheduleDeckADelayedPlay(_state.value.deckADelayMs, song)
            } else {
                deckAPlayer.playSong(song, autoPlay = autoPlay, initialPositionMs = 0L)
            }
        }
    }

    fun selectSongForDeckB(song: Song, autoPlay: Boolean = true) {
        if (_state.value.syncSameSong) {
            // Selecting a different song directly on Deck B switches seamlessly to Deck A too while synced
            selectSongForDeckA(song, autoPlay = autoPlay)
            return
        }
        cancelDeckBDelayTimer()
        if (autoPlay && _state.value.deckBDelayMs > 0L) {
            loadDeckBSongInternal(song, initialPositionMs = 0L, autoPlay = false)
            scheduleDeckBDelayedPlay(_state.value.deckBDelayMs, song)
        } else {
            loadDeckBSongInternal(song, initialPositionMs = 0L, autoPlay = autoPlay)
        }
    }

    fun nextDeckA() {
        cancelDeckADelayTimer()
        deckAPlayer.playNext()
    }

    fun previousDeckA() {
        cancelDeckADelayTimer()
        deckAPlayer.playPrevious()
    }

    fun nextDeckB() {
        if (_state.value.syncSameSong) {
            nextDeckA()
            return
        }
        val list = allSongsCache
        if (list.isEmpty()) return
        val cur = _state.value.deckBSong
        val next = pickNextSongForDeckB(list, cur, _state.value.deckBShuffleEnabled) ?: return
        selectSongForDeckB(next, autoPlay = true)
    }

    fun previousDeckB() {
        if (_state.value.syncSameSong) {
            previousDeckA()
            return
        }
        if (_state.value.deckBPositionMs > 3000L) {
            seekDeckBImmediate(0L)
            return
        }
        val list = allSongsCache
        if (list.isEmpty()) return
        val cur = _state.value.deckBSong
        val prev = pickPreviousSongForDeckB(list, cur, _state.value.deckBShuffleEnabled) ?: return
        selectSongForDeckB(prev, autoPlay = true)
    }

    fun toggleShuffleDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.toggleShuffle()
            return
        }
        _state.update { it.copy(deckBShuffleEnabled = !it.deckBShuffleEnabled) }
    }

    fun cycleRepeatDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.cycleRepeatMode()
            return
        }
        val next = when (_state.value.deckBRepeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(deckBRepeatMode = next) }
    }

    fun startFastForwardDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.startFastForward()
            return
        }
        if (!_state.value.deckBIsPlaying || !deckBPrepared) return
        _state.update { it.copy(deckBIsFastForwarding = true, deckBIsRewinding = false) }
        applyDeckBPlaybackParams(overrideSpeed = (activeSpeed * 2.0f).coerceAtMost(3.0f))
    }

    fun stopFastForwardDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.stopFastForward()
            return
        }
        if (!_state.value.deckBIsFastForwarding) return
        _state.update { it.copy(deckBIsFastForwarding = false) }
        applyDeckBPlaybackParams()
    }

    fun startRewindDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.startRewind()
            return
        }
        if (!deckBPrepared) return
        deckBRewindJob?.cancel()
        _state.update { it.copy(deckBIsRewinding = true, deckBIsFastForwarding = false) }
        deckBRewindJob = scope.launch {
            while (isActive) {
                val target = (_state.value.deckBPositionMs - 400L).coerceAtLeast(0L)
                seekDeckBImmediate(target)
                if (target <= 0L) break
                delay(180L)
            }
        }
    }

    fun stopRewindDeckB() {
        if (_state.value.syncSameSong) {
            deckAPlayer.stopRewind()
            return
        }
        deckBRewindJob?.cancel()
        deckBRewindJob = null
        if (_state.value.deckBIsRewinding) {
            _state.update { it.copy(deckBIsRewinding = false) }
        }
    }

    private fun stopDeckBFastForwardAndRewind() {
        deckBRewindJob?.cancel()
        deckBRewindJob = null
        if (_state.value.deckBIsFastForwarding || _state.value.deckBIsRewinding) {
            _state.update { it.copy(deckBIsFastForwarding = false, deckBIsRewinding = false) }
            applyDeckBPlaybackParams()
        }
    }

    private fun startDeckAIfLoaded(fallbackSong: Song?) {
        val current = deckAPlayer.state.value.currentSong
        if (current != null) {
            deckAPlayer.play()
        } else if (fallbackSong != null) {
            deckAPlayer.playSong(fallbackSong, autoPlay = true)
        }
    }

    private fun startDeckBIfLoaded(fallbackSong: Song?) {
        val current = _state.value.deckBSong
        if (current != null && deckBPrepared && deckBPlayer != null) {
            playDeckBImmediate()
        } else {
            val target = current ?: fallbackSong ?: return
            loadDeckBSongInternal(target, initialPositionMs = _state.value.deckBPositionMs, autoPlay = true)
        }
    }

    private fun scheduleDeckADelayedPlay(delayMs: Long, song: Song?) {
        deckADelayJob?.cancel()
        deckADelayJob = scope.launch {
            val startAt = SystemClock.elapsedRealtime()
            val endAt = startAt + delayMs
            _state.update { it.copy(deckAScheduledPlay = true, deckARemainingDelayMs = delayMs) }
            while (isActive) {
                val rem = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.update { it.copy(deckARemainingDelayMs = rem) }
                if (rem <= 0L) break
                delay(rem.coerceAtMost(40L))
            }
            _state.update { it.copy(deckAScheduledPlay = false, deckARemainingDelayMs = 0L) }
            startDeckAIfLoaded(song)
        }
    }

    private fun scheduleDeckBDelayedPlay(delayMs: Long, song: Song?) {
        deckBDelayJob?.cancel()
        deckBDelayJob = scope.launch {
            val startAt = SystemClock.elapsedRealtime()
            val endAt = startAt + delayMs
            _state.update { it.copy(deckBScheduledPlay = true, deckBRemainingDelayMs = delayMs) }
            while (isActive) {
                val rem = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.update { it.copy(deckBRemainingDelayMs = rem) }
                if (rem <= 0L) break
                delay(rem.coerceAtMost(40L))
            }
            _state.update { it.copy(deckBScheduledPlay = false, deckBRemainingDelayMs = 0L) }
            startDeckBIfLoaded(song)
        }
    }

    private fun cancelDeckADelayTimer() {
        deckADelayJob?.cancel()
        deckADelayJob = null
        if (_state.value.deckAScheduledPlay || _state.value.deckARemainingDelayMs != 0L) {
            _state.update { it.copy(deckAScheduledPlay = false, deckARemainingDelayMs = 0L) }
        }
    }

    private fun cancelDeckBDelayTimer() {
        deckBDelayJob?.cancel()
        deckBDelayJob = null
        if (_state.value.deckBScheduledPlay || _state.value.deckBRemainingDelayMs != 0L) {
            _state.update { it.copy(deckBScheduledPlay = false, deckBRemainingDelayMs = 0L) }
        }
    }

    private fun cancelDelayTimers() {
        cancelDeckADelayTimer()
        cancelDeckBDelayTimer()
    }

    private fun loadDeckBSongInternal(
        song: Song,
        initialPositionMs: Long = 0L,
        autoPlay: Boolean = false,
        startWithDelayIfPlaying: Boolean = false
    ) {
        val expectedGen = deckBGen.incrementAndGet()
        deckBPrepareJob?.cancel()
        deckBPrepared = false
        pendingDeckBSeekMs = initialPositionMs.coerceAtLeast(0L)
        pendingDeckBAutoPlay = autoPlay

        _state.update {
            it.copy(
                deckBSong = song,
                deckBPrepared = false,
                deckBIsPlaying = false,
                deckBPositionMs = initialPositionMs.coerceAtLeast(0L),
                deckBDurationMs = song.durationMs.coerceAtLeast(0L),
                deckBErrorMessage = null
            )
        }

        deckBPrepareJob = scope.launch(Dispatchers.IO) {
            val oldPlayer = synchronized(deckBLock) {
                val p = deckBPlayer
                deckBPlayer = null
                p
            }
            try {
                oldPlayer?.reset()
                oldPlayer?.release()
            } catch (_: Throwable) {}

            if (expectedGen != deckBGen.get()) return@launch

            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                player.setDataSource(context, song.uri)
                player.setOnCompletionListener {
                    scope.launch {
                        handleDeckBCompletion()
                    }
                }
                player.setOnErrorListener { _, what, extra ->
                    Log.w(tag, "Deck B MediaPlayer error what=$what extra=$extra")
                    scope.launch {
                        _state.update {
                            it.copy(
                                deckBIsPlaying = false,
                                deckBErrorMessage = "Cannot play track on Deck B"
                            )
                        }
                    }
                    true
                }
                player.prepare()
            } catch (t: Throwable) {
                Log.w(tag, "Failed preparing Deck B track: ${song.title}", t)
                try { player.release() } catch (_: Throwable) {}
                if (expectedGen == deckBGen.get()) {
                    _state.update {
                        it.copy(
                            deckBPrepared = false,
                            deckBIsPlaying = false,
                            deckBErrorMessage = "Unable to load track on Deck B"
                        )
                    }
                }
                return@launch
            }

            if (expectedGen != deckBGen.get()) {
                try { player.release() } catch (_: Throwable) {}
                return@launch
            }

            val dur = try { player.duration.toLong().coerceAtLeast(song.durationMs) } catch (_: Throwable) { song.durationMs }
            val seekTarget = pendingDeckBSeekMs.coerceIn(0L, dur.coerceAtLeast(0L))
            try {
                if (seekTarget > 0L) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        player.seekTo(seekTarget, MediaPlayer.SEEK_CLOSEST)
                    } else {
                        player.seekTo(seekTarget.toInt())
                    }
                }
                player.setVolume(activeVolume, activeVolume)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && (activeSpeed != 1f || activePitch != 1f)) {
                    val params = PlaybackParams().apply {
                        speed = activeSpeed
                        pitch = activePitch
                    }
                    player.playbackParams = params
                }
            } catch (_: Throwable) {}

            synchronized(deckBLock) {
                deckBPlayer = player
                deckBPrepared = true
                deckBPreparedSongId = song.id
            }

            withContext(Dispatchers.Main.immediate) {
                if (expectedGen != deckBGen.get()) return@withContext
                _state.update {
                    it.copy(
                        deckBPrepared = true,
                        deckBDurationMs = dur.coerceAtLeast(0L),
                        deckBPositionMs = seekTarget
                    )
                }
                if (startWithDelayIfPlaying) {
                    val delta = (_state.value.deckBDelayMs - _state.value.deckADelayMs).coerceAtLeast(0L)
                    if (delta > 0L) {
                        scheduleDeckBDelayedPlay(delta, song)
                    } else {
                        playDeckBImmediate()
                    }
                } else if (pendingDeckBAutoPlay) {
                    playDeckBImmediate()
                }
            }
        }
    }

    private fun playDeckBImmediate() {
        val player = synchronized(deckBLock) { deckBPlayer }
        if (player == null || !deckBPrepared) {
            val song = _state.value.deckBSong ?: return
            loadDeckBSongInternal(song, initialPositionMs = _state.value.deckBPositionMs, autoPlay = true)
            return
        }
        try {
            player.setVolume(activeVolume, activeVolume)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val targetSpeed = if (_state.value.deckBIsFastForwarding) {
                    (activeSpeed * 2.0f).coerceAtMost(3.0f)
                } else {
                    activeSpeed
                }
                val params = try { player.playbackParams } catch (_: Throwable) { PlaybackParams() }
                if (abs(params.speed - targetSpeed) > 0.01f || abs(params.pitch - activePitch) > 0.01f) {
                    params.speed = targetSpeed
                    params.pitch = activePitch
                    player.playbackParams = params
                }
            }
            if (!player.isPlaying) {
                player.start()
            }
            _state.update { it.copy(deckBIsPlaying = true, deckBErrorMessage = null) }
            startDeckBProgressTracker()
        } catch (t: Throwable) {
            Log.w(tag, "Failed starting Deck B playback", t)
            _state.update { it.copy(deckBIsPlaying = false) }
        }
    }

    private fun pauseDeckBImmediate() {
        stopDeckBProgressTracker()
        val player = synchronized(deckBLock) { deckBPlayer }
        try {
            if (player != null && deckBPrepared && player.isPlaying) {
                player.pause()
            }
        } catch (_: Throwable) {}
        _state.update { it.copy(deckBIsPlaying = false) }
    }

    private fun seekDeckBImmediate(positionMs: Long) {
        val maxDur = _state.value.deckBDurationMs.coerceAtLeast(0L)
        val clamped = if (maxDur > 0L) positionMs.coerceIn(0L, maxDur) else positionMs.coerceAtLeast(0L)
        pendingDeckBSeekMs = clamped
        val player = synchronized(deckBLock) { deckBPlayer }
        if (player != null && deckBPrepared) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    player.seekTo(clamped, MediaPlayer.SEEK_CLOSEST)
                } else {
                    player.seekTo(clamped.toInt())
                }
            } catch (_: Throwable) {}
        }
        _state.update { it.copy(deckBPositionMs = clamped) }
    }

    private fun applyDeckBVolume() {
        val player = synchronized(deckBLock) { deckBPlayer } ?: return
        try {
            player.setVolume(activeVolume, activeVolume)
        } catch (_: Throwable) {}
    }

    private fun applyDeckBPlaybackParams(overrideSpeed: Float? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val player = synchronized(deckBLock) { deckBPlayer } ?: return
        if (!deckBPrepared) return
        try {
            val targetSpeed = (overrideSpeed ?: activeSpeed).coerceIn(0.25f, 3.0f)
            val wasPlaying = player.isPlaying
            val params = PlaybackParams().apply {
                speed = targetSpeed
                pitch = activePitch
            }
            player.playbackParams = params
            if (!wasPlaying && player.isPlaying) {
                player.pause()
            }
        } catch (_: Throwable) {}
    }

    private fun handleDeckBCompletion() {
        val st = _state.value
        if (st.syncSameSong) {
            // In synced mode, Deck A drives playlist transitions; handle Repeat One if active on A
            val dur = st.deckBDurationMs.coerceAtLeast(0L)
            _state.update { it.copy(deckBIsPlaying = false, deckBPositionMs = dur) }
            return
        }
        when (st.deckBRepeatMode) {
            RepeatMode.ONE -> {
                seekDeckBImmediate(0L)
                playDeckBImmediate()
            }
            RepeatMode.ALL -> {
                val list = allSongsCache
                val next = pickNextSongForDeckB(list, st.deckBSong, st.deckBShuffleEnabled)
                if (next != null) {
                    selectSongForDeckB(next, autoPlay = true)
                } else {
                    pauseDeckBImmediate()
                }
            }
            RepeatMode.OFF -> {
                val list = allSongsCache
                val curIdx = list.indexOfFirst { it.id == st.deckBSong?.id }
                if (st.deckBShuffleEnabled || (curIdx >= 0 && curIdx < list.lastIndex)) {
                    val next = pickNextSongForDeckB(list, st.deckBSong, st.deckBShuffleEnabled)
                    if (next != null) {
                        selectSongForDeckB(next, autoPlay = true)
                        return
                    }
                }
                pauseDeckBImmediate()
                seekDeckBImmediate(0L)
            }
        }
    }

    private fun startDeckBProgressTracker() {
        deckBProgressJob?.cancel()
        deckBProgressJob = scope.launch {
            while (isActive) {
                val player = synchronized(deckBLock) { deckBPlayer }
                if (player != null && deckBPrepared) {
                    try {
                        if (player.isPlaying) {
                            val pos = player.currentPosition.toLong().coerceAtLeast(0L)
                            val dur = player.duration.toLong().coerceAtLeast(_state.value.deckBDurationMs)
                            _state.update { it.copy(deckBPositionMs = pos, deckBDurationMs = dur, deckBIsPlaying = true) }
                        } else if (_state.value.deckBIsPlaying) {
                            _state.update { it.copy(deckBIsPlaying = false) }
                        }
                    } catch (_: Throwable) {}
                }
                delay(50L)
            }
        }
    }

    private fun stopDeckBProgressTracker() {
        deckBProgressJob?.cancel()
        deckBProgressJob = null
    }

    private fun pickNextSongForDeckB(list: List<Song>, current: Song?, shuffle: Boolean): Song? {
        if (list.isEmpty()) return null
        if (list.size == 1) return list.first()
        if (shuffle) {
            val candidates = list.filter { it.id != current?.id }
            return candidates.ifEmpty { list }[Random.nextInt(candidates.ifEmpty { list }.size)]
        }
        val idx = list.indexOfFirst { it.id == current?.id }
        return if (idx < 0 || idx >= list.lastIndex) list.first() else list[idx + 1]
    }

    private fun pickPreviousSongForDeckB(list: List<Song>, current: Song?, shuffle: Boolean): Song? {
        if (list.isEmpty()) return null
        if (list.size == 1) return list.first()
        if (shuffle) {
            val candidates = list.filter { it.id != current?.id }
            return candidates.ifEmpty { list }[Random.nextInt(candidates.ifEmpty { list }.size)]
        }
        val idx = list.indexOfFirst { it.id == current?.id }
        return if (idx <= 0) list.last() else list[idx - 1]
    }

    fun release() {
        cancelDelayTimers()
        stopDeckBProgressTracker()
        stopDeckBFastForwardAndRewind()
        observeDeckAJob?.cancel()
        deckBPrepareJob?.cancel()
        val p = synchronized(deckBLock) {
            val tmp = deckBPlayer
            deckBPlayer = null
            deckBPrepared = false
            tmp
        }
        try {
            p?.reset()
            p?.release()
        } catch (_: Throwable) {}
        scope.cancel()
    }

    companion object {
        const val MIN_DELAY_MS = 0L
        const val MAX_DELAY_MS = 10_000L
    }
}

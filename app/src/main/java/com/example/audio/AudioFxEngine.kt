package com.example.audio

import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.model.AcousticReverbProfile
import com.example.model.AcousticSpace
import com.example.model.AudioFxState
import com.example.model.EQ_BAND_FREQS_HZ
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Native Android DSP audio effects engine attaching to [MediaPlayer]'s audio session.
 *
 * Signal chain:
 * - API 28+ ([DynamicsProcessing]): Input Gain (Preamp) -> 10-band Pre-EQ (+ Bass/Treble shelves)
 *   -> 10-band Post-EQ (Aquatics liquid LFO filter sweep) -> Output Limiter.
 * - API 24..27 fallback: [LoudnessEnhancer] (Preamp) + [Equalizer] (mapped 10-band + tone + aqua sweep).
 * - All API 24+: [BassBoost], [Virtualizer] (Stereo Expand 3D Width), and auxiliary
 *   [EnvironmentalReverb] (fallback [PresetReverb]) for acoustic spaces & echo reflections.
 *
 * All native calls are guarded so unsupported OEM audio HALs degrade gracefully without crashes.
 */
class AudioFxEngine {

    private val tag = "AudioFxEngine"
    private val lock = Any()

    private var attachedSessionId: Int = 0
    private var attachedPlayer: MediaPlayer? = null
    private var lastState: AudioFxState = AudioFxState()

    // API 28+ DSP processor
    private var dynamicsProcessing: DynamicsProcessing? = null

    // API 24..27 (or fallback) effects
    private var legacyEqualizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    // Insert effects (all API 24+)
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    // Auxiliary reverb effects (all API 24+)
    private var envReverb: EnvironmentalReverb? = null
    private var presetReverb: PresetReverb? = null
    private var auxEffectId: Int = 0

    // Aquatics LFO state
    private var aquaPhaseRad: Float = 0f
    private var lastAquaTickMs: Long = 0L

    /**
     * Attaches the DSP chain to [player]'s audio session. Re-uses existing effects if session
     * is unchanged; otherwise safely rebuilds insert effects for the new session.
     */
    fun attachSession(player: MediaPlayer?, sessionId: Int, currentState: AudioFxState) {
        synchronized(lock) {
            lastState = currentState.normalized()
            if (player == null || sessionId <= 0) {
                return
            }

            if (sessionId != attachedSessionId) {
                releaseSessionEffectsLocked()
                attachedSessionId = sessionId
                createSessionEffectsLocked(sessionId)
            }

            attachedPlayer = player
            if (auxEffectId == 0) {
                createAuxReverbLocked()
            }
            attachAuxToPlayerLocked(player)
            applyLocked(lastState)
        }
    }

    /**
     * Applies all DSP parameters to the currently attached audio effects.
     */
    fun apply(state: AudioFxState) {
        synchronized(lock) {
            lastState = state.normalized()
            applyLocked(lastState)
        }
    }

    /**
     * Smoothly advances the Aquatics liquid low-pass LFO modulation when playback is active.
     * Throttled internally to avoid unnecessary Binder IPC.
     */
    fun tickAquaLfo(dtSec: Float, isPlaying: Boolean) {
        synchronized(lock) {
            val state = lastState
            if (!state.enabled || state.aquaDepth <= 1f || !isPlaying) return
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastAquaTickMs < AQUA_TICK_INTERVAL_MS) return
            lastAquaTickMs = nowMs

            aquaPhaseRad = (aquaPhaseRad + dtSec * AQUA_LFO_RAD_PER_SEC) % TWO_PI
            val lfoNorm = (sin(aquaPhaseRad) * 0.5f + 0.5f) // 0..1

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
                applyAquaPostEqApi28Locked(state, lfoNorm)
            } else {
                applyLegacyEqLocked(state, lfoNorm)
            }
        }
    }

    /**
     * Detaches player reference when a [MediaPlayer] instance is being torn down.
     */
    fun detachPlayer(player: MediaPlayer?) {
        synchronized(lock) {
            if (attachedPlayer === player) {
                attachedPlayer = null
            }
        }
    }

    /**
     * Releases all native audio effect handles cleanly.
     */
    fun release() {
        synchronized(lock) {
            attachedPlayer = null
            releaseSessionEffectsLocked()
            releaseAuxReverbLocked()
            attachedSessionId = 0
        }
    }

    private fun createSessionEffectsLocked(sessionId: Int) {
        var dpCreated = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dpCreated = createDynamicsProcessingLocked(sessionId)
        }

        if (!dpCreated) {
            try {
                legacyEqualizer = Equalizer(0, sessionId).apply { enabled = false }
            } catch (t: Throwable) {
                Log.w(tag, "Equalizer init failed: ${t.message}")
                legacyEqualizer = null
            }
            try {
                loudnessEnhancer = LoudnessEnhancer(sessionId).apply { enabled = false }
            } catch (t: Throwable) {
                Log.w(tag, "LoudnessEnhancer init failed: ${t.message}")
                loudnessEnhancer = null
            }
        }

        try {
            bassBoost = BassBoost(0, sessionId).apply { enabled = false }
        } catch (t: Throwable) {
            Log.w(tag, "BassBoost init failed: ${t.message}")
            bassBoost = null
        }

        try {
            virtualizer = Virtualizer(0, sessionId).apply { enabled = false }
        } catch (t: Throwable) {
            Log.w(tag, "Virtualizer init failed: ${t.message}")
            virtualizer = null
        }
    }

    private fun createDynamicsProcessingLocked(sessionId: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                /* channelCount = */ 2,
                /* preEqInUse = */ true,
                /* preEqBandCount = */ EQ_BAND_COUNT,
                /* mbcInUse = */ false,
                /* mbcBandCount = */ 0,
                /* postEqInUse = */ true,
                /* postEqBandCount = */ EQ_BAND_COUNT,
                /* limiterInUse = */ true
            ).build()

            val dp = DynamicsProcessing(0, sessionId, config)

            // Initialize 10-band cutoff edges on Pre-EQ & Post-EQ
            val preEq = DynamicsProcessing.Eq(true, true, EQ_BAND_COUNT)
            val postEq = DynamicsProcessing.Eq(true, true, EQ_BAND_COUNT)
            for (i in 0 until EQ_BAND_COUNT) {
                preEq.setBand(i, DynamicsProcessing.EqBand(true, EQ_BAND_CUTOFF_HZ[i], 0f))
                postEq.setBand(i, DynamicsProcessing.EqBand(true, EQ_BAND_CUTOFF_HZ[i], 0f))
            }
            dp.setPreEqAllChannelsTo(preEq)
            dp.setPostEqAllChannelsTo(postEq)

            dp.setLimiterAllChannelsTo(
                DynamicsProcessing.Limiter(
                    /* inUse = */ true,
                    /* enabled = */ true,
                    /* linkGroup = */ 0,
                    /* attackTime = */ 4f,
                    /* releaseTime = */ 140f,
                    /* ratio = */ 12f,
                    /* threshold = */ -4f,
                    /* postGain = */ 0f
                )
            )
            dp.enabled = false
            dynamicsProcessing = dp
            true
        } catch (t: Throwable) {
            Log.w(tag, "DynamicsProcessing init failed, falling back to Equalizer: ${t.message}")
            dynamicsProcessing = null
            false
        }
    }

    private fun createAuxReverbLocked() {
        releaseAuxReverbLocked()
        try {
            val reverb = EnvironmentalReverb(0, 0).apply {
                enabled = false
            }
            envReverb = reverb
            auxEffectId = reverb.id
            return
        } catch (t: Throwable) {
            Log.w(tag, "EnvironmentalReverb unavailable, trying PresetReverb: ${t.message}")
            envReverb = null
        }

        try {
            val fallback = PresetReverb(0, 0).apply {
                preset = PresetReverb.PRESET_NONE
                enabled = false
            }
            presetReverb = fallback
            auxEffectId = fallback.id
        } catch (t: Throwable) {
            Log.w(tag, "PresetReverb unavailable: ${t.message}")
            presetReverb = null
            auxEffectId = 0
        }
    }

    private fun attachAuxToPlayerLocked(player: MediaPlayer) {
        if (auxEffectId == 0) return
        try {
            player.attachAuxEffect(auxEffectId)
            val sendLevel = computeAuxSendLevel(lastState)
            player.setAuxEffectSendLevel(sendLevel)
        } catch (t: Throwable) {
            Log.w(tag, "attachAuxEffect failed: ${t.message}")
        }
    }

    private fun applyLocked(state: AudioFxState) {
        val active = state.enabled
        val lfoNorm = (sin(aquaPhaseRad) * 0.5f + 0.5f)

        // 1. DynamicsProcessing (API 28+ true 10-band EQ + Preamp + Tone + Aquatics + Limiter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dp = dynamicsProcessing
            if (dp != null) {
                try {
                    dp.enabled = active
                    if (active) {
                        dp.setInputGainAllChannelsTo(state.preampDb.coerceIn(-12f, 12f))

                        val preEq = DynamicsProcessing.Eq(true, true, EQ_BAND_COUNT)
                        for (i in 0 until EQ_BAND_COUNT) {
                            val baseEq = state.eqBandsDb.getOrElse(i) { 0f }
                            val toneBias = computeToneShelfBias(i, state.bassDb, state.trebleDb)
                            val totalGain = (baseEq + toneBias).coerceIn(-15f, 15f)
                            preEq.setBand(i, DynamicsProcessing.EqBand(true, EQ_BAND_CUTOFF_HZ[i], totalGain))
                        }
                        dp.setPreEqAllChannelsTo(preEq)

                        applyAquaPostEqApi28Locked(state, lfoNorm)

                        dp.setLimiterAllChannelsTo(
                            if (state.limiterEnabled) {
                                DynamicsProcessing.Limiter(
                                    true, true, 0,
                                    4f, 140f, 12f, -4f, 0f
                                )
                            } else {
                                DynamicsProcessing.Limiter(
                                    true, false, 0,
                                    10f, 100f, 1.5f, 0f, 0f
                                )
                            }
                        )
                    }
                } catch (t: Throwable) {
                    Log.w(tag, "DynamicsProcessing apply failed: ${t.message}")
                }
            }
        }

        // 2. Legacy Equalizer + LoudnessEnhancer fallback (API 24..27 or DP unavailable)
        if (legacyEqualizer != null) {
            applyLegacyEqLocked(state, lfoNorm)
        }
        loudnessEnhancer?.let { enhancer ->
            try {
                enhancer.enabled = active && state.preampDb > 0.1f
                if (enhancer.enabled) {
                    val gainMb = (state.preampDb * 100f).roundToInt().coerceIn(0, 1200)
                    enhancer.setTargetGain(gainMb)
                }
            } catch (t: Throwable) {
                Log.w(tag, "LoudnessEnhancer apply failed: ${t.message}")
            }
        }

        // 3. BassBoost (supplements low-shelf punch when supported)
        bassBoost?.let { bb ->
            try {
                if (bb.strengthSupported) {
                    val bassStrength = if (active && state.bassDb > 0.1f) {
                        ((state.bassDb / 12f) * 850f).roundToInt().coerceIn(0, 1000).toShort()
                    } else {
                        0.toShort()
                    }
                    bb.enabled = bassStrength > 0
                    if (bb.enabled) bb.setStrength(bassStrength)
                } else {
                    bb.enabled = false
                }
            } catch (t: Throwable) {
                Log.w(tag, "BassBoost apply failed: ${t.message}")
            }
        }

        // 4. Virtualizer (Stereo Expand 3D Width: 100% -> neutral, >100% -> widens soundstage)
        virtualizer?.let { virt ->
            try {
                val expandStrength = if (active && state.stereoExpand > 100f) {
                    (((state.stereoExpand - 100f) / 100f) * 1000f).roundToInt().coerceIn(0, 1000).toShort()
                } else {
                    0.toShort()
                }
                if (virt.strengthSupported) {
                    virt.enabled = expandStrength > 0
                    if (virt.enabled) virt.setStrength(expandStrength)
                } else {
                    virt.enabled = false
                }
            } catch (t: Throwable) {
                Log.w(tag, "Virtualizer apply failed: ${t.message}")
            }
        }

        // 5. Reverb & Echo (Auxiliary EnvironmentalReverb / PresetReverb)
        applyAuxReverbLocked(state)
    }

    private fun applyAquaPostEqApi28Locked(state: AudioFxState, lfoNorm: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val dp = dynamicsProcessing ?: return
        try {
            val aquaNorm = (state.aquaDepth / 100f).coerceIn(0f, 1f)
            val isAquaSpace = state.space == AcousticSpace.AQUATICS
            val postEq = DynamicsProcessing.Eq(true, aquaNorm > 0.01f, EQ_BAND_COUNT)
            for (i in 0 until EQ_BAND_COUNT) {
                val cut = computeAquaBandCutDb(i, aquaNorm, isAquaSpace, lfoNorm)
                postEq.setBand(i, DynamicsProcessing.EqBand(true, EQ_BAND_CUTOFF_HZ[i], cut))
            }
            dp.setPostEqAllChannelsTo(postEq)
        } catch (t: Throwable) {
            Log.w(tag, "Post-EQ aqua modulation failed: ${t.message}")
        }
    }

    private fun applyLegacyEqLocked(state: AudioFxState, lfoNorm: Float) {
        val eq = legacyEqualizer ?: return
        try {
            val active = state.enabled
            eq.enabled = active
            if (!active) return

            val bandCount = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { (-1500).toShort() }.toFloat()
            val maxMb = range.getOrElse(1) { 1500.toShort() }.toFloat()
            val aquaNorm = (state.aquaDepth / 100f).coerceIn(0f, 1f)
            val isAquaSpace = state.space == AcousticSpace.AQUATICS

            for (b in 0 until bandCount) {
                val centerHz = (eq.getCenterFreq(b.toShort()) / 1000f).coerceAtLeast(20f)
                val targetIndex = findClosestEqBandIndex(centerHz)
                val baseDb = state.eqBandsDb.getOrElse(targetIndex) { 0f }
                val toneBias = computeToneShelfBias(targetIndex, state.bassDb, state.trebleDb)
                val aquaCut = computeAquaBandCutDb(targetIndex, aquaNorm, isAquaSpace, lfoNorm)
                val totalDb = baseDb + toneBias + aquaCut
                val targetMb = (totalDb * 100f).coerceIn(minMb, maxMb).roundToInt().toShort()
                eq.setBandLevel(b.toShort(), targetMb)
            }
        } catch (t: Throwable) {
            Log.w(tag, "Legacy Equalizer apply failed: ${t.message}")
        }
    }

    private fun applyAuxReverbLocked(state: AudioFxState) {
        val sendLevel = computeAuxSendLevel(state)
        val hasWetSignal = sendLevel > 0.005f

        envReverb?.let { rev ->
            try {
                if (hasWetSignal) {
                    val profile = effectiveReverbProfile(state)
                    rev.roomLevel = profile.roomLevelMb
                    rev.roomHFLevel = profile.roomHfLevelMb
                    rev.decayTime = profile.decayTimeMs.coerceIn(100, 20000)
                    rev.decayHFRatio = profile.decayHfRatioPm.coerceIn(100, 2000)
                    rev.reflectionsLevel = profile.reflectionsLevelMb.coerceIn(-9000, 1000)
                    rev.reflectionsDelay = profile.reflectionsDelayMs.coerceIn(0, 300)
                    rev.reverbLevel = profile.reverbLevelMb.coerceIn(-9000, 2000)
                    rev.reverbDelay = profile.reverbDelayMs.coerceIn(0, 100)
                    rev.diffusion = profile.diffusionPm.coerceIn(0, 1000)
                    rev.density = profile.densityPm.coerceIn(0, 1000)
                    rev.enabled = true
                } else {
                    rev.enabled = false
                }
            } catch (t: Throwable) {
                Log.w(tag, "EnvironmentalReverb apply failed: ${t.message}")
            }
        }

        presetReverb?.let { pr ->
            try {
                if (hasWetSignal) {
                    pr.preset = mapSpaceToPresetReverb(state.space)
                    pr.enabled = true
                } else {
                    pr.preset = PresetReverb.PRESET_NONE
                    pr.enabled = false
                }
            } catch (t: Throwable) {
                Log.w(tag, "PresetReverb apply failed: ${t.message}")
            }
        }

        attachedPlayer?.let { player ->
            try {
                player.setAuxEffectSendLevel(sendLevel)
            } catch (_: Throwable) {
                // Player may be transitioning states
            }
        }
    }

    private fun releaseSessionEffectsLocked() {
        try { dynamicsProcessing?.release() } catch (_: Throwable) {}
        dynamicsProcessing = null
        try { legacyEqualizer?.release() } catch (_: Throwable) {}
        legacyEqualizer = null
        try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        loudnessEnhancer = null
        try { bassBoost?.release() } catch (_: Throwable) {}
        bassBoost = null
        try { virtualizer?.release() } catch (_: Throwable) {}
        virtualizer = null
    }

    private fun releaseAuxReverbLocked() {
        try { envReverb?.release() } catch (_: Throwable) {}
        envReverb = null
        try { presetReverb?.release() } catch (_: Throwable) {}
        presetReverb = null
        auxEffectId = 0
    }

    companion object {
        private const val EQ_BAND_COUNT = 10
        private const val TWO_PI = (2.0 * PI).toFloat()
        private const val AQUA_LFO_RAD_PER_SEC = (2.0 * PI * 0.34).toFloat()
        private const val AQUA_TICK_INTERVAL_MS = 60L

        // Upper cutoff edges (Hz) centered logarithmically around 31..16000 Hz
        private val EQ_BAND_CUTOFF_HZ = floatArrayOf(
            44f, 88f, 177f, 354f, 707f, 1414f, 2828f, 5657f, 11314f, 20000f
        )

        /**
         * Computes combined auxiliary send level (0..1) from reverb mix and echo mix.
         */
        internal fun computeAuxSendLevel(state: AudioFxState): Float {
            if (!state.enabled) return 0f
            val rev = (state.reverbMix / 100f).coerceIn(0f, 1f)
            val echo = (state.echoMix / 80f).coerceIn(0f, 1f) * 0.55f
            return (rev * 0.78f + echo * 0.35f).coerceIn(0f, 1f)
        }

        /**
         * Maps bass/treble tone sliders onto smooth low-shelf (31..125 Hz) and high-shelf (4k..16k Hz) curves.
         */
        internal fun computeToneShelfBias(bandIndex: Int, bassDb: Float, trebleDb: Float): Float {
            return when (bandIndex) {
                0 -> bassDb * 0.65f
                1 -> bassDb * 0.50f
                2 -> bassDb * 0.25f
                7 -> trebleDb * 0.25f
                8 -> trebleDb * 0.50f
                9 -> trebleDb * 0.65f
                else -> 0f
            }
        }

        /**
         * Simulates the Sur Music Player submerged liquid low-pass filter + LFO wave sweep
         * by smoothly attenuating upper EQ bands (1k..16k Hz).
         */
        internal fun computeAquaBandCutDb(
            bandIndex: Int,
            aquaNorm: Float,
            isAquaSpace: Boolean,
            lfoNorm: Float
        ): Float {
            if (aquaNorm <= 0.01f) return 0f
            val sweep = if (isAquaSpace) (0.72f + lfoNorm * 0.52f) else (0.85f + lfoNorm * 0.28f)
            val baseCut = if (isAquaSpace) 1.0f else 0.70f
            return when (bandIndex) {
                5 -> -2.2f * aquaNorm * baseCut * sweep
                6 -> -5.0f * aquaNorm * baseCut * sweep
                7 -> -8.5f * aquaNorm * baseCut * sweep
                8 -> -12.0f * aquaNorm * baseCut * sweep
                9 -> -14.5f * aquaNorm * baseCut * sweep
                else -> 0f
            }.coerceIn(-15f, 0f)
        }

        internal fun findClosestEqBandIndex(freqHz: Float): Int {
            val targetLog = log2(freqHz.coerceAtLeast(20f))
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            EQ_BAND_FREQS_HZ.forEachIndexed { idx, bandHz ->
                val d = abs(log2(bandHz) - targetLog)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = idx
                }
            }
            return bestIdx
        }

        private fun effectiveReverbProfile(state: AudioFxState): AcousticReverbProfile {
            val base = state.space.reverbProfile ?: AcousticSpace.STUDIO.reverbProfile!!
            val echoNorm = (state.echoMix / 80f).coerceIn(0f, 1f)
            val revNorm = (state.reverbMix / 100f).coerceIn(0f, 1f)

            val extraReflDelay = (echoNorm * 140f).roundToInt()
            val extraReverbDelay = (echoNorm * 52f).roundToInt()
            val scaledDecay = (base.decayTimeMs * (0.65f + revNorm * 0.75f)).roundToInt().coerceIn(100, 12000)
            val reflLevel = (base.reflectionsLevelMb + (echoNorm * 550f).roundToInt()).coerceIn(-9000, 1000).toShort()

            return base.copy(
                decayTimeMs = scaledDecay,
                reflectionsDelayMs = (base.reflectionsDelayMs + extraReflDelay).coerceIn(0, 300),
                reverbDelayMs = (base.reverbDelayMs + extraReverbDelay).coerceIn(0, 100),
                reflectionsLevelMb = reflLevel
            )
        }

        private fun mapSpaceToPresetReverb(space: AcousticSpace): Short {
            return when (space) {
                AcousticSpace.OFF -> PresetReverb.PRESET_NONE
                AcousticSpace.ROOM -> PresetReverb.PRESET_SMALLROOM
                AcousticSpace.STUDIO -> PresetReverb.PRESET_PLATE
                AcousticSpace.CLUB -> PresetReverb.PRESET_MEDIUMROOM
                AcousticSpace.HALL,
                AcousticSpace.POWERAMP,
                AcousticSpace.SURROUND,
                AcousticSpace.VINYL -> PresetReverb.PRESET_LARGEHALL
                AcousticSpace.ARENA,
                AcousticSpace.CATHEDRAL,
                AcousticSpace.AQUATICS,
                AcousticSpace.CAVE -> PresetReverb.PRESET_LARGEROOM
            }
        }
    }
}

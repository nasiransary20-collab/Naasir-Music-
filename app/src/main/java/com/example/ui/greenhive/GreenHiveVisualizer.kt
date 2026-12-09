package com.example.ui.greenhive

import android.Manifest
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.rememberIsLifecycleActive
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class GreenHiveVisualizationStyle(
    val index: Int,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    LED_RETRO_BARS(
        index = 0,
        title = "Retro LED Meter",
        subtitle = "12-column green, yellow & red segmented VU beat bars",
        badge = "LED"
    ),
    RAINBOW_TOWER_MIRROR(
        index = 1,
        title = "Rainbow Spectrum",
        subtitle = "Mirror-reflected rainbow beat bars with gold waveform line",
        badge = "Spectrum"
    ),
    MESH_3D_RIBBON(
        index = 2,
        title = "3D Rainbow Mesh",
        subtitle = "Layered 3D rainbow frequency wave mesh reactive to beats",
        badge = "3D Mesh"
    ),
    NEON_LASER_STREAKS(
        index = 3,
        title = "Neon Laser Show",
        subtitle = "Dynamic cyan & magenta glowing laser beams pulsing on beats",
        badge = "Lasers"
    ),
    MIRROR_WAVEFORM(
        index = 4,
        title = "Dual Beat Wave",
        subtitle = "Symmetrical cyan & magenta beat waveform with white core",
        badge = "Wave"
    );

    companion object {
        fun fromIndex(index: Int): GreenHiveVisualizationStyle {
            return entries.firstOrNull { it.index == index } ?: LED_RETRO_BARS
        }
    }
}

private const val BAND_COUNT = 32
private const val WAVE_COUNT = 64

data class BeatAudioFrame(
    val bands: FloatArray = FloatArray(BAND_COUNT),
    val waveform: FloatArray = FloatArray(WAVE_COUNT),
    val beatPulse: Float = 0f,
    val bassEnergy: Float = 0f,
    val phase: Float = 0f,
    val isLiveAudioSynced: Boolean = false
) {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

@Composable
fun rememberGreenHiveAudioBeatFrame(
    audioSessionId: Int,
    isPlaying: Boolean,
    currentPositionMs: Long,
    hasRecordPermission: Boolean
): State<BeatAudioFrame> {
    val frameState = remember { mutableStateOf(BeatAudioFrame()) }
    var visualizerRef by remember { mutableStateOf<Visualizer?>(null) }
    var useGlobalMixFallback by remember(audioSessionId) { mutableStateOf(false) }
    val lifecycleActive = rememberIsLifecycleActive()

    DisposableEffect(audioSessionId, isPlaying, hasRecordPermission, useGlobalMixFallback, lifecycleActive) {
        var attached: Visualizer? = null
        if (isPlaying && hasRecordPermission && lifecycleActive) {
            fun openVisualizer(session: Int): Visualizer? {
                return try {
                    val range = Visualizer.getCaptureSizeRange()
                    val minSize = range.getOrNull(0) ?: 128
                    val maxSize = range.getOrNull(1) ?: 1024
                    val targetSize = 1024.coerceIn(minSize, maxSize)
                    Visualizer(session).apply {
                        enabled = false
                        captureSize = targetSize
                        try {
                            scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                        } catch (_: Throwable) {}
                        enabled = true
                    }
                } catch (_: Throwable) {
                    null
                }
            }

            attached = if (!useGlobalMixFallback && audioSessionId > 0) {
                openVisualizer(audioSessionId) ?: openVisualizer(0)
            } else {
                openVisualizer(0)
            }
        }
        visualizerRef = attached
        onDispose {
            visualizerRef = null
            try {
                attached?.enabled = false
                attached?.release()
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isPlaying, visualizerRef, hasRecordPermission, lifecycleActive) {
        if (!lifecycleActive) return@LaunchedEffect
        val prev = frameState.value
        val smoothBands = FloatArray(BAND_COUNT) { prev.bands[it] }
        val smoothWave = FloatArray(WAVE_COUNT) { prev.waveform[it] }
        val rawBands = FloatArray(BAND_COUNT)
        val rawWave = FloatArray(WAVE_COUNT)
        val bandPeaks = FloatArray(BAND_COUNT) { 0.35f }

        val activeVis = visualizerRef
        val capSize = try { activeVis?.captureSize ?: 512 } catch (_: Throwable) { 512 }
        val fftBytes = ByteArray(capSize)
        val waveBytes = ByteArray(capSize)

        var phase = prev.phase
        var rollingBassMean = 0.16f
        var prevBass = 0f
        var rollingRmsMean = 0.14f
        var prevRms = 0f
        var beatPulse = prev.beatPulse
        var zeroSignalFrames = 0
        var seenLiveSignal = false
        var lastNanos = 0L
        var lastEmitNanos = 0L
        var settledWhenPaused = false

        while (coroutineContext.isActive && !settledWhenPaused) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && frameNanos - lastEmitNanos < AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    return@withFrameNanos
                }
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.06f)
                lastNanos = frameNanos
                lastEmitNanos = frameNanos

                var gotRealFft = false
                var gotRealWave = false
                var instantBass = 0f
                var rmsEnergy = 0f

                if (isPlaying && activeVis != null) {
                    val fftStatus = try { activeVis.getFft(fftBytes) } catch (_: Throwable) { Visualizer.ERROR }
                    val waveStatus = try { activeVis.getWaveForm(waveBytes) } catch (_: Throwable) { Visualizer.ERROR }

                    if (waveStatus == Visualizer.SUCCESS && waveBytes.isNotEmpty()) {
                        var sumSq = 0f
                        val step = (waveBytes.size.toFloat() / WAVE_COUNT).coerceAtLeast(1f)
                        for (i in 0 until WAVE_COUNT) {
                            val idx = (i * step).toInt().coerceIn(0, waveBytes.lastIndex)
                            val sample = ((waveBytes[idx].toInt() and 0xFF) - 128) / 128f
                            sumSq += sample * sample
                            rawWave[i] = sample
                        }
                        rmsEnergy = sqrt(sumSq / WAVE_COUNT)
                        // Normalize waveform sharply by instantaneous RMS/peak so quiet or loud tracks fill crisply
                        val waveBoost = (1.6f / rmsEnergy.coerceIn(0.18f, 0.85f)).coerceIn(1.3f, 5.5f)
                        for (i in 0 until WAVE_COUNT) {
                            rawWave[i] = (rawWave[i] * waveBoost).coerceIn(-1f, 1f)
                        }
                        if (rmsEnergy > 0.002f) {
                            gotRealWave = true
                            seenLiveSignal = true
                        }
                    }

                    if (fftStatus == Visualizer.SUCCESS && fftBytes.size >= 8) {
                        val halfBins = fftBytes.size / 2
                        // Map 32 musical log-spaced bands across bins 1..(halfBins * 0.72) (~43Hz to ~15kHz)
                        val maxBin = (halfBins * 0.72f).toInt().coerceIn(8, halfBins - 1)
                        var fftEnergySum = 0f
                        var bassSum = 0f

                        for (b in 0 until BAND_COUNT) {
                            // Ensure every band gets distinct increasing bins from bass to treble
                            val loFrac = (b.toFloat() / BAND_COUNT).pow(1.85f)
                            val hiFrac = ((b + 1).toFloat() / BAND_COUNT).pow(1.85f)
                            val startBin = (1 + (loFrac * (maxBin - 1)).toInt()).coerceIn(1, maxBin - 1)
                            val endBin = maxOf(startBin, (1 + (hiFrac * (maxBin - 1)).toInt())).coerceIn(startBin, maxBin - 1)

                            var sumMag = 0f
                            var peakMag = 0f
                            val binSpan = (endBin - startBin + 1)
                            for (k in startBin..endBin) {
                                val re = fftBytes[2 * k].toInt()
                                val im = fftBytes[2 * k + 1].toInt()
                                val mag = hypot(re.toDouble(), im.toDouble()).toFloat() / 128f
                                sumMag += mag
                                if (mag > peakMag) peakMag = mag
                            }
                            val avgMag = sumMag / binSpan
                            // Blend peak & mean + perceptual log scaling so treble & snare transients pop clearly
                            val combined = peakMag * 0.65f + avgMag * 0.35f
                            val tiltGain = 1.0f + (b.toFloat() / BAND_COUNT) * 1.95f
                            val perceptual = (ln(1f + combined * 8.5f * tiltGain) / ln(9.5f)).coerceIn(0f, 1.4f)

                            // Fast-attack, gentle-decay per-band AGC ceiling keeps kick vs silence dynamic
                            if (perceptual > bandPeaks[b]) {
                                bandPeaks[b] = bandPeaks[b] * 0.65f + perceptual * 0.35f
                            } else {
                                bandPeaks[b] = (bandPeaks[b] * 0.994f).coerceAtLeast(0.28f)
                            }
                            val normalized = (perceptual / bandPeaks[b].coerceAtLeast(0.28f)).coerceIn(0f, 1f)
                            rawBands[b] = normalized
                            fftEnergySum += combined
                            if (b < 6) bassSum += normalized
                        }
                        instantBass = (bassSum / 6f).coerceIn(0f, 1f)
                        if (fftEnergySum > 0.008f) {
                            gotRealFft = true
                            seenLiveSignal = true
                        }
                    }

                    // If attached sessionId yields dead zero while playing, switch cleanly to output mix 0 once
                    if (!gotRealFft && !gotRealWave) {
                        zeroSignalFrames++
                        if (zeroSignalFrames > 18 && !useGlobalMixFallback && audioSessionId > 0) {
                            useGlobalMixFallback = true
                        }
                    } else {
                        zeroSignalFrames = 0
                    }
                }

                val liveSynced = isPlaying && (gotRealFft || gotRealWave || seenLiveSignal)

                if (liveSynced) {
                    // Pure real-audio beat/flux onset detector (NO fake 120 BPM timer!)
                    val bassFlux = (instantBass - prevBass).coerceAtLeast(0f)
                    val rmsFlux = (rmsEnergy - prevRms).coerceAtLeast(0f)
                    prevBass = instantBass
                    prevRms = rmsEnergy

                    rollingBassMean = rollingBassMean * 0.90f + instantBass * 0.10f
                    rollingRmsMean = rollingRmsMean * 0.90f + rmsEnergy * 0.10f

                    val isBassKick = instantBass > rollingBassMean * 1.15f && bassFlux > 0.035f
                    val isRmsHit = rmsEnergy > rollingRmsMean * 1.20f && rmsFlux > 0.025f
                    if (isBassKick || isRmsHit) {
                        val hitStrength = maxOf(
                            (bassFlux * 4.5f).coerceIn(0.45f, 1f),
                            (rmsFlux * 5.2f).coerceIn(0.45f, 1f)
                        )
                        beatPulse = maxOf(beatPulse, hitStrength)
                    } else {
                        beatPulse = (beatPulse - dt * 4.2f).coerceIn(0f, 1f)
                    }

                    // Advance phase ONLY proportional to real audio beat energy so motion surges on beats & holds in silence
                    phase += dt * (0.45f + instantBass * 3.8f + beatPulse * 4.6f)

                    for (i in 0 until BAND_COUNT) {
                        val target = if (gotRealFft) {
                            (rawBands[i] * (0.86f + 0.24f * beatPulse)).coerceIn(0f, 1f)
                        } else if (gotRealWave) {
                            // If FFT empty on exotic HAL, derive band shape from real RMS energy
                            val norm = i.toFloat() / (BAND_COUNT - 1)
                            val wIdx = (norm * (WAVE_COUNT - 1)).toInt()
                            (abs(rawWave[wIdx]) * 0.7f + rmsEnergy * 1.6f).coerceIn(0f, 1f)
                        } else {
                            // Real quiet passage -> smoothly drop down to silence
                            0.01f
                        }
                        // Ultra-snappy attack (0.78f) and responsive decay (0.28f) for razor-tight beat lock
                        val coeff = if (target > smoothBands[i]) 0.78f else 0.28f
                        smoothBands[i] = (smoothBands[i] + (target - smoothBands[i]) * coeff).coerceIn(0f, 1f)
                    }

                    for (i in 0 until WAVE_COUNT) {
                        val targetW = if (gotRealWave) {
                            rawWave[i]
                        } else if (gotRealFft) {
                            val bIdx = (i * BAND_COUNT / WAVE_COUNT).coerceIn(0, BAND_COUNT - 1)
                            val sign = if (i % 2 == 0) 1f else -1f
                            rawBands[bIdx] * sign * 0.75f
                        } else {
                            0f
                        }
                        smoothWave[i] = (smoothWave[i] + (targetW - smoothWave[i]) * 0.72f).coerceIn(-1f, 1f)
                    }
                } else if (!isPlaying) {
                    // Paused: settle smoothly to resting baseline, then suspend frame loop completely
                    beatPulse = (beatPulse - dt * 5f).coerceIn(0f, 1f)
                    phase += dt * 0.35f
                    var maxBand = 0f
                    for (i in 0 until BAND_COUNT) {
                        val v = (smoothBands[i] * 0.85f).coerceAtLeast(0.02f)
                        smoothBands[i] = v
                        if (v > maxBand) maxBand = v
                    }
                    for (i in 0 until WAVE_COUNT) {
                        smoothWave[i] = smoothWave[i] * 0.82f
                    }
                    if (maxBand <= 0.025f && beatPulse <= 0.005f) {
                        for (i in 0 until BAND_COUNT) smoothBands[i] = 0.02f
                        for (i in 0 until WAVE_COUNT) smoothWave[i] = 0f
                        settledWhenPaused = true
                    }
                } else {
                    // Permission not granted or Visualizer unavailable fallback: smooth organic visual pulse
                    phase += dt * 2.8f
                    val beatCycle = (currentPositionMs % 520L) / 520f
                    val kick = (1f - beatCycle).pow(2.8f)
                    instantBass = (0.20f + 0.65f * kick).coerceIn(0f, 1f)
                    beatPulse = if (beatCycle < 0.14f) 0.85f else (beatPulse - dt * 3.5f).coerceIn(0f, 1f)
                    for (i in 0 until BAND_COUNT) {
                        val norm = i.toFloat() / (BAND_COUNT - 1)
                        val t = (0.10f + (1f - norm * 0.6f) * instantBass * 0.62f + abs(sin(phase * 1.8f + norm * 6f)) * 0.32f).coerceIn(0.05f, 0.95f)
                        val coeff = if (t > smoothBands[i]) 0.55f else 0.22f
                        smoothBands[i] = (smoothBands[i] + (t - smoothBands[i]) * coeff).coerceIn(0.02f, 1f)
                    }
                    for (i in 0 until WAVE_COUNT) {
                        val norm = i.toFloat() / (WAVE_COUNT - 1)
                        val env = sin(norm * PI).toFloat()
                        val bIdx = (norm * (BAND_COUNT - 1)).toInt().coerceIn(0, BAND_COUNT - 1)
                        val targetW = (sin(norm * 16f + phase * 3f) * smoothBands[bIdx] * env).coerceIn(-1f, 1f)
                        smoothWave[i] = (smoothWave[i] + (targetW - smoothWave[i]) * 0.52f).coerceIn(-1f, 1f)
                    }
                }

                frameState.value = BeatAudioFrame(
                    bands = smoothBands.copyOf(),
                    waveform = smoothWave.copyOf(),
                    beatPulse = beatPulse,
                    bassEnergy = instantBass,
                    phase = phase,
                    isLiveAudioSynced = liveSynced
                )
            }
        }
    }

    return frameState
}

@Composable
fun GreenHiveVisualizerHero(
    styleIndex: Int,
    isPlaying: Boolean,
    audioSessionId: Int,
    currentPositionMs: Long,
    domeApexFractionInHero: Float,
    domeEdgeFractionInHero: Float = 0.90f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permCheckVersion by remember { mutableIntStateOf(0) }

    var hasRecordPermission by remember(permCheckVersion) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasRecordPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                permCheckVersion++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRecordPermission = granted
        permCheckVersion++
    }

    val style = GreenHiveVisualizationStyle.fromIndex(styleIndex)
    val frame by rememberGreenHiveAudioBeatFrame(
        audioSessionId = audioSessionId,
        isPlaying = isPlaying,
        currentPositionMs = currentPositionMs,
        hasRecordPermission = hasRecordPermission
    )
    val peakHolds = remember(style) { FloatArray(44) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040507))
            .testTag("green_hive_visualizer_canvas_${style.index}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val clearTop = 4.dp.toPx()
            val safeApexFraction = domeApexFractionInHero.coerceIn(0.45f, 0.92f)
            val domeApexY = h * safeApexFraction
            val domeEdgeY = h * domeEdgeFractionInHero.coerceIn(safeApexFraction, 0.98f)
            val arcBaseBottom = (domeEdgeY + 6.dp.toPx()).coerceAtMost(h)
            val centerX = w * 0.5f

            when (style) {
                GreenHiveVisualizationStyle.LED_RETRO_BARS -> {
                    drawRetroLedBars(w, clearTop, arcBaseBottom, frame.bands, peakHolds, isPlaying)
                }
                GreenHiveVisualizationStyle.RAINBOW_TOWER_MIRROR -> {
                    drawRainbowTowerMirror(w, clearTop, domeApexY, arcBaseBottom, frame, peakHolds, isPlaying)
                }
                GreenHiveVisualizationStyle.MESH_3D_RIBBON -> {
                    drawRainbow3DMesh(w, clearTop, domeApexY, arcBaseBottom, frame)
                }
                GreenHiveVisualizationStyle.NEON_LASER_STREAKS -> {
                    drawNeonLaserStreaks(w, 0f, (domeEdgeY + 12.dp.toPx()).coerceAtMost(h), centerX, domeApexY * 0.50f, frame)
                }
                GreenHiveVisualizationStyle.MIRROR_WAVEFORM -> {
                    val waveCenterY = clearTop + (domeApexY - clearTop) * 0.55f
                    val waveClearH = (domeApexY - clearTop + 44.dp.toPx()).coerceAtLeast(100f)
                    drawMirrorDualBeatWaveform(w, waveCenterY, waveClearH, frame)
                }
            }
        }

        if (!hasRecordPermission) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC161F06),
                border = BorderStroke(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 12.dp)
                    .clickable { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                    .testTag("enable_beat_sync_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Enable Live Beat Sync",
                        tint = GreenHiveColors.AcidLime,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Tap for Beat Sync",
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Style 0: 12-column Retro Segmented Green / Yellow / Red LED VU Meter
 */
private fun DrawScope.drawRetroLedBars(
    w: Float,
    clearTop: Float,
    clearBottom: Float,
    bands: FloatArray,
    peakHolds: FloatArray,
    isPlaying: Boolean
) {
    val cols = 12
    val rows = 16
    val padX = 14.dp.toPx()
    val usableW = (w - padX * 2f).coerceAtLeast(60f)
    val usableH = (clearBottom - clearTop - 4.dp.toPx()).coerceAtLeast(80f)
    val baseY = clearBottom

    val colSlotW = usableW / cols
    val colW = colSlotW * 0.74f
    val rowSlotH = usableH / rows
    val brickH = rowSlotH * 0.72f
    val brickRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())

    val neonGreen = Color(0xFF19FF2F)
    val dimGreen = Color(0xFF0A2A0C)
    val neonYellow = Color(0xFFFFEA14)
    val dimYellow = Color(0xFF2F2A05)
    val neonRed = Color(0xFFFF173A)
    val dimRed = Color(0xFF31070E)

    for (c in 0 until cols) {
        val bandStart = (c * bands.size) / cols
        val bandEnd = (((c + 1) * bands.size) / cols - 1).coerceAtLeast(bandStart)
        var energy = 0f
        for (b in bandStart..bandEnd) {
            if (bands[b] > energy) energy = bands[b]
        }

        if (energy >= peakHolds[c]) {
            peakHolds[c] = energy
        } else {
            peakHolds[c] = (peakHolds[c] - if (isPlaying) 0.022f else 0.04f).coerceAtLeast(energy)
        }

        val litRows = (energy * rows).toInt().coerceIn(0, rows)
        val peakRow = (peakHolds[c] * rows).toInt().coerceIn(0, rows - 1)
        val x = padX + c * colSlotW + (colSlotW - colW) * 0.5f

        for (r in 0 until rows) {
            val y = baseY - (r + 1) * rowSlotH + (rowSlotH - brickH) * 0.5f
            val isPeak = isPlaying && r == peakRow && peakRow >= 2
            val isLit = r < litRows || isPeak

            val (litCol, dimCol) = when {
                r >= 11 -> neonRed to dimRed
                r >= 7 -> neonYellow to dimYellow
                else -> neonGreen to dimGreen
            }

            if (isLit) {
                drawRoundRect(
                    color = litCol.copy(alpha = 0.28f),
                    topLeft = Offset(x - 1.5.dp.toPx(), y - 1.dp.toPx()),
                    size = Size(colW + 3.dp.toPx(), brickH + 2.dp.toPx()),
                    cornerRadius = brickRadius
                )
                drawRoundRect(
                    color = litCol,
                    topLeft = Offset(x, y),
                    size = Size(colW, brickH),
                    cornerRadius = brickRadius
                )
            } else {
                drawRoundRect(
                    color = dimCol,
                    topLeft = Offset(x, y),
                    size = Size(colW, brickH),
                    cornerRadius = brickRadius
                )
            }
        }
    }
}

/**
 * Style 1: Rainbow Spectrum Tower with Glossy Floor Reflection & Gold Upper Waveform Line
 */
private fun DrawScope.drawRainbowTowerMirror(
    w: Float,
    clearTop: Float,
    domeApexY: Float,
    clearBottom: Float,
    frame: BeatAudioFrame,
    peakHolds: FloatArray,
    isPlaying: Boolean
) {
    val barCount = 42
    val padX = 10.dp.toPx()
    val usableW = (w - padX * 2f).coerceAtLeast(60f)
    val slotW = usableW / barCount
    val barW = (slotW * 0.68f).coerceAtLeast(2.5.dp.toPx())

    val horizonY = (domeApexY - 20.dp.toPx()).coerceAtLeast(clearTop + 80f)
    val maxUpH = (horizonY - clearTop - 4.dp.toPx()).coerceAtLeast(60f)
    val maxMirrorH = (clearBottom - horizonY).coerceAtLeast(24f)

    for (i in 0 until barCount) {
        val norm = i.toFloat() / (barCount - 1)
        val centerDist = abs(norm - 0.5f) * 2f
        val bandPos = centerDist * (frame.bands.size - 1)
        val b0 = bandPos.toInt().coerceIn(0, frame.bands.lastIndex)
        val b1 = (b0 + 1).coerceIn(0, frame.bands.lastIndex)
        val frac = bandPos - b0
        val interpolated = frame.bands[b0] * (1f - frac) + frame.bands[b1] * frac
        val raw = (interpolated * (1.0f + frame.beatPulse * 0.14f)).coerceIn(0.02f, 1.0f)

        if (raw >= peakHolds[i]) {
            peakHolds[i] = raw
        } else {
            peakHolds[i] = (peakHolds[i] - if (isPlaying) 0.022f else 0.04f).coerceAtLeast(raw)
        }

        val hue = (275f - (1f - centerDist) * 275f + 360f) % 360f
        val topColor = Color.hsv(hue, 0.95f, 1.0f)
        val midColor = Color.hsv((hue + 28f) % 360f, 0.92f, 0.96f)
        val baseColor = Color.hsv((hue + 52f) % 360f, 0.90f, 0.78f)

        val barH = maxUpH * raw
        val x = padX + i * slotW + (slotW - barW) * 0.5f

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, midColor, baseColor),
                startY = horizonY - barH,
                endY = horizonY
            ),
            topLeft = Offset(x, horizonY - barH),
            size = Size(barW, barH)
        )

        val peakY = horizonY - maxUpH * peakHolds[i] - 3.dp.toPx()
        drawRect(
            color = topColor,
            topLeft = Offset(x, peakY),
            size = Size(barW, 2.dp.toPx())
        )

        val reflH = (barH * 0.42f).coerceAtMost(maxMirrorH)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseColor.copy(alpha = 0.42f), Color.Transparent),
                startY = horizonY + 2.dp.toPx(),
                endY = horizonY + 2.dp.toPx() + reflH
            ),
            topLeft = Offset(x, horizonY + 2.dp.toPx()),
            size = Size(barW, reflH)
        )
    }

    // Glowing Gold-Yellow live PCM waveform directly synced to audio
    val waveCenterY = clearTop + (horizonY - clearTop) * 0.28f
    val waveAmp = (horizonY - clearTop) * 0.20f
    val wavePath = Path()
    for (i in frame.waveform.indices) {
        val t = i.toFloat() / (frame.waveform.size - 1)
        val wx = padX + usableW * t
        val wy = waveCenterY + frame.waveform[i] * waveAmp
        if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
    }
    drawPath(
        path = wavePath,
        color = Color(0xFFFFD600).copy(alpha = 0.35f),
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = wavePath,
        color = Color(0xFFFFF176),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Style 2: 3D Rainbow Wireframe Wave Mesh Driven Strictly by Real Spectrum + Waveform
 */
private fun DrawScope.drawRainbow3DMesh(
    w: Float,
    clearTop: Float,
    domeApexY: Float,
    arcBaseBottom: Float,
    frame: BeatAudioFrame
) {
    val layers = 7
    val points = 48
    val spanH = (domeApexY - clearTop).coerceAtLeast(100f)
    val maxAmp = spanH * 0.88f
    val meshHueStops = listOf(
        Color(0xFFFF7A00),
        Color(0xFFFF1E8A),
        Color(0xFFD500F9),
        Color(0xFFE0F7FA),
        Color(0xFF00E5FF),
        Color(0xFF1DE9B6),
        Color(0xFFEEFF41)
    )
    val ridgeBrush = Brush.horizontalGradient(colors = meshHueStops)
    val verticalCurtainBrush = Brush.horizontalGradient(
        colors = meshHueStops.map { it.copy(alpha = 0.28f) }
    )

    val frontRidgePts = ArrayList<Offset>(points)

    for (layer in (layers - 1) downTo 0) {
        val depthFrac = layer.toFloat() / (layers - 1)
        val yBase = domeApexY - 6.dp.toPx() - depthFrac * spanH * 0.14f
        val xOffset = depthFrac * 10.dp.toPx()
        val layerScale = 1f - depthFrac * 0.36f
        val alpha = (1f - depthFrac * 0.72f).coerceIn(0.18f, 1f)
        val path = Path()

        for (i in 0 until points) {
            val t = i.toFloat() / (points - 1)
            val x = (w * t) + xOffset * (t - 0.5f)
            val bPos = t * (frame.bands.size - 1)
            val b0 = bPos.toInt().coerceIn(0, frame.bands.lastIndex)
            val b1 = (b0 + 1).coerceIn(0, frame.bands.lastIndex)
            val bandVal = frame.bands[b0] * (1f - (bPos - b0)) + frame.bands[b1] * (bPos - b0)
            val wIdx = (t * (frame.waveform.size - 1)).toInt().coerceIn(0, frame.waveform.lastIndex)
            val waveDetail = abs(frame.waveform[wIdx]) * 0.42f

            val spike = (bandVal * 0.78f + waveDetail + frame.beatPulse * 0.22f)
            val envelope = 0.22f + 0.78f * sin(t * PI).toFloat()
            val y = (yBase - (spike * maxAmp * layerScale * envelope)).coerceAtLeast(clearTop)

            if (layer == 0) {
                frontRidgePts.add(Offset(x, y))
            }
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = ridgeBrush,
            alpha = alpha,
            style = Stroke(
                width = if (layer == 0) 2.8.dp.toPx() else 1.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    val floorY = arcBaseBottom
    for (pt in frontRidgePts) {
        drawLine(
            brush = verticalCurtainBrush,
            start = pt,
            end = Offset(pt.x, floorY),
            strokeWidth = 1.dp.toPx()
        )
    }
}

/**
 * Style 3: Neon Cyan & Hot Magenta Intersecting Laser Streaks Pulsing on Real Beats
 */
private fun DrawScope.drawNeonLaserStreaks(
    w: Float,
    clearTop: Float,
    clearBottom: Float,
    centerX: Float,
    centerY: Float,
    frame: BeatAudioFrame
) {
    val cyan = Color(0xFF00F0FF)
    val magenta = Color(0xFFFF18C6)
    val clearH = (clearBottom - clearTop).coerceAtLeast(80f)
    val p = frame.phase
    val beatBoost = 0.65f + frame.beatPulse * 1.65f + frame.bassEnergy * 0.85f

    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(magenta.copy(alpha = (0.18f + 0.68f * frame.beatPulse).coerceIn(0.12f, 0.85f)), Color.Transparent),
            start = Offset(w * 0.05f, clearTop),
            end = Offset(centerX + w * 0.18f * sin(p * 0.85f), clearBottom)
        ),
        start = Offset(w * 0.05f, clearTop),
        end = Offset(centerX + w * 0.18f * sin(p * 0.85f), clearBottom),
        strokeWidth = (20f * beatBoost).dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(cyan.copy(alpha = (0.18f + 0.68f * frame.beatPulse).coerceIn(0.12f, 0.85f)), Color.Transparent),
            start = Offset(w * 0.85f, clearTop),
            end = Offset(centerX - w * 0.22f * cos(p * 0.95f), clearBottom)
        ),
        start = Offset(w * 0.85f, clearTop),
        end = Offset(centerX - w * 0.22f * cos(p * 0.95f), clearBottom),
        strokeWidth = (17f * beatBoost).dp.toPx(),
        cap = StrokeCap.Round
    )

    val streakCount = 14
    for (i in 0 until streakCount) {
        val isCyan = i % 2 == 0
        val color = if (isCyan) cyan else magenta
        val bIdx = (i * 2) % frame.bands.size
        val energy = frame.bands[bIdx]

        val angleSeed = i * 0.73f + p * (0.55f + (i % 4) * 0.14f) * (if (isCyan) 1f else -1f)
        val spanX = w * (0.28f + 0.26f * energy + 0.08f * frame.beatPulse)
        val spanY = clearH * (0.24f + 0.26f * energy + 0.08f * frame.beatPulse)

        val sx = centerX + cos(angleSeed) * spanX
        val sy = centerY + sin(angleSeed * 1.15f) * spanY
        val ex = centerX - cos(angleSeed + 0.9f) * spanX
        val ey = centerY - sin(angleSeed * 0.85f + 0.7f) * spanY
        val cx = centerX + sin(angleSeed * 2.1f) * w * 0.18f * beatBoost
        val cy = centerY + cos(angleSeed * 1.7f) * clearH * 0.18f * beatBoost

        val path = Path().apply {
            moveTo(sx, sy)
            quadraticTo(cx, cy, ex, ey)
        }

        val glowW = (3.5f + 6.5f * energy + 4.5f * frame.beatPulse).dp.toPx()
        val coreW = (1.2f + 1.8f * energy).dp.toPx()

        drawPath(
            path = path,
            color = color.copy(alpha = (0.16f + 0.42f * energy).coerceIn(0.12f, 0.62f)),
            style = Stroke(width = glowW, cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = coreW * 1.35f, cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = (0.55f + 0.4f * frame.beatPulse).coerceIn(0.45f, 0.95f)),
            style = Stroke(width = coreW * 0.52f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Style 4: Symmetrical Dual-Color Cyan & Hot Magenta Beat Waveform Driven by Real Audio Waveform
 */
private fun DrawScope.drawMirrorDualBeatWaveform(
    w: Float,
    centerY: Float,
    clearHeight: Float,
    frame: BeatAudioFrame
) {
    val cyan = Color(0xFF00E5FF)
    val magenta = Color(0xFFD91BFF)
    val maxAmp = clearHeight * 0.46f
    val padX = 12.dp.toPx()
    val usableW = (w - padX * 2f).coerceAtLeast(40f)
    val count = frame.waveform.size

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0D2866).copy(alpha = 0.45f + 0.40f * frame.beatPulse), Color.Transparent),
            center = Offset(w * 0.5f, centerY),
            radius = w * 0.55f
        ),
        center = Offset(w * 0.5f, centerY),
        radius = w * 0.55f
    )

    fun buildSymmetricWavePath(shiftIdx: Int, ampGain: Float, mirrorScale: Float): Path {
        val topPts = ArrayList<Offset>(count)
        val botPts = ArrayList<Offset>(count)
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val x = padX + usableW * t
            val shifted = (i + shiftIdx).coerceIn(0, count - 1)
            val bIdx = (t * (frame.bands.size - 1)).toInt().coerceIn(0, frame.bands.lastIndex)
            val envelope = sin(t * PI).toFloat().pow(0.55f)
            val waveEnergy = abs(frame.waveform[shifted]) * 0.68f + frame.bands[bIdx] * 0.42f
            val hOffset = (waveEnergy * maxAmp * ampGain * envelope * (0.82f + 0.42f * frame.beatPulse))
                .coerceAtLeast(1.5.dp.toPx())
            topPts.add(Offset(x, centerY - hOffset))
            botPts.add(Offset(x, centerY + hOffset * mirrorScale))
        }
        return Path().apply {
            moveTo(topPts.first().x, centerY)
            topPts.forEach { lineTo(it.x, it.y) }
            lineTo(topPts.last().x, centerY)
            for (k in botPts.indices.reversed()) {
                lineTo(botPts[k].x, botPts[k].y)
            }
            close()
        }
    }

    val cyanPath = buildSymmetricWavePath(shiftIdx = 0, ampGain = 1.0f, mirrorScale = 1.0f)
    val magentaPath = buildSymmetricWavePath(shiftIdx = 3, ampGain = 0.92f, mirrorScale = 0.96f)
    val whiteCorePath = buildSymmetricWavePath(shiftIdx = 1, ampGain = 0.44f, mirrorScale = 0.90f)

    drawPath(path = magentaPath, color = magenta.copy(alpha = 0.72f))
    drawPath(path = cyanPath, color = cyan.copy(alpha = 0.68f), blendMode = BlendMode.Plus)
    drawPath(path = whiteCorePath, color = Color.White.copy(alpha = 0.88f))

    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, cyan, Color.White, magenta, Color.Transparent)
        ),
        start = Offset(padX, centerY),
        end = Offset(w - padX, centerY),
        strokeWidth = 2.dp.toPx()
    )
}

@Composable
fun GreenHiveVisualizationStyleMiniPreview(
    style: GreenHiveVisualizationStyle,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) GreenHiveColors.AcidLime else GreenHiveColors.SageBorder

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF07090C))
            .border(1.3.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            when (style) {
                GreenHiveVisualizationStyle.LED_RETRO_BARS -> {
                    val heights = intArrayOf(4, 6, 5, 3)
                    val bw = (w * 0.14f)
                    val gap = (w * 0.19f)
                    heights.forEachIndexed { col, bricks ->
                        val bx = w * 0.15f + col * gap
                        for (r in 0 until bricks) {
                            val by = h * 0.80f - r * (h * 0.11f)
                            val c = when {
                                r >= 5 -> Color(0xFFFF173A)
                                r >= 3 -> Color(0xFFFFEA14)
                                else -> Color(0xFF19FF2F)
                            }
                            drawRoundRect(c, Offset(bx, by), Size(bw, h * 0.075f), CornerRadius(1.dp.toPx()))
                        }
                    }
                }
                GreenHiveVisualizationStyle.RAINBOW_TOWER_MIRROR -> {
                    val cols = listOf(0.35f, 0.65f, 0.95f, 0.72f, 0.45f)
                    val colors = listOf(Color(0xFFAA00FF), Color(0xFF00E676), Color(0xFFFF1744), Color(0xFF00E5FF), Color(0xFF651FFF))
                    cols.forEachIndexed { i, f ->
                        val bx = w * 0.16f + i * (w * 0.14f)
                        val bh = h * 0.46f * f
                        drawRect(colors[i], Offset(bx, h * 0.68f - bh), Size(w * 0.09f, bh))
                        drawRect(colors[i].copy(alpha = 0.35f), Offset(bx, h * 0.70f), Size(w * 0.09f, bh * 0.35f))
                    }
                }
                GreenHiveVisualizationStyle.MESH_3D_RIBBON -> {
                    val brush = Brush.horizontalGradient(listOf(Color(0xFFFF6D00), Color(0xFFFF1E8A), Color(0xFF00E5FF), Color(0xFFEEFF41)))
                    val p = Path().apply {
                        moveTo(w * 0.12f, cy + h * 0.06f)
                        cubicTo(w * 0.28f, h * 0.22f, w * 0.44f, h * 0.62f, cx, h * 0.30f)
                        cubicTo(w * 0.64f, h * 0.18f, w * 0.76f, h * 0.66f, w * 0.88f, cy)
                    }
                    drawPath(p, brush = brush, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                GreenHiveVisualizationStyle.NEON_LASER_STREAKS -> {
                    drawLine(Color(0xFFFF18C6), Offset(w * 0.14f, h * 0.18f), Offset(w * 0.84f, h * 0.78f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFF00F0FF), Offset(w * 0.82f, h * 0.16f), Offset(w * 0.18f, h * 0.82f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.20f, h * 0.68f), Offset(w * 0.86f, h * 0.42f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                }
                GreenHiveVisualizationStyle.MIRROR_WAVEFORM -> {
                    val p = Path().apply {
                        moveTo(w * 0.12f, cy)
                        lineTo(w * 0.28f, h * 0.34f)
                        lineTo(w * 0.42f, h * 0.20f)
                        lineTo(w * 0.56f, h * 0.38f)
                        lineTo(w * 0.72f, h * 0.24f)
                        lineTo(w * 0.88f, cy)
                        lineTo(w * 0.72f, h * 0.76f)
                        lineTo(w * 0.56f, h * 0.62f)
                        lineTo(w * 0.42f, h * 0.80f)
                        lineTo(w * 0.28f, h * 0.66f)
                        close()
                    }
                    drawPath(p, color = Color(0xFFD91BFF).copy(alpha = 0.7f))
                    drawLine(Color.White, Offset(w * 0.12f, cy), Offset(w * 0.88f, cy), strokeWidth = 1.5.dp.toPx())
                }
            }
        }
    }
}

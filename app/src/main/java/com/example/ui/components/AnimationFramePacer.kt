package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos

/**
 * Global animation frame rate ceiling (60 FPS) to keep animations crisp and fluid
 * on 60/90/120/144Hz displays without redundant GPU/CPU wakeups, plus lifecycle
 * awareness so overlays and backgrounded screens suspend work completely.
 */
object AnimationFramePacer {
    const val TARGET_MAX_FPS: Int = 60
    const val MIN_FRAME_INTERVAL_NANOS: Long = 1_000_000_000L / TARGET_MAX_FPS

    fun minIntervalNanosForFps(targetFps: Int): Long {
        val clamped = targetFps.coerceIn(15, TARGET_MAX_FPS)
        return 1_000_000_000L / clamped
    }
}

/**
 * Observes the nearest ViewTree LifecycleOwner cleanly without throwing inside
 * standalone overlay ComposeViews. Suspends animations automatically when STOP/PAUSE occurs.
 */
@Composable
fun rememberIsLifecycleActive(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _: LifecycleOwner, _: Lifecycle.Event ->
            isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isStarted
}

/**
 * Emits a monotonically repeating [0f, targetValue) phase capped to [targetFps] (max 60 FPS).
 * Completely suspends coroutine execution and frame callbacks when [isActive] is false.
 */
@Composable
fun rememberCappedAnimationPhase(
    isActive: Boolean,
    cycleDurationMs: Int,
    targetValue: Float = 1f,
    targetFps: Int = AnimationFramePacer.TARGET_MAX_FPS,
    initialPhase: Float = 0f,
    reverseOnPauseReset: Boolean = false
): State<Float> {
    val phaseState = remember { mutableFloatStateOf(initialPhase) }
    val safeCycleMs = cycleDurationMs.coerceAtLeast(100)
    val minIntervalNs = remember(targetFps) { AnimationFramePacer.minIntervalNanosForFps(targetFps) }

    LaunchedEffect(isActive, safeCycleMs, targetValue, minIntervalNs) {
        if (!isActive) {
            if (reverseOnPauseReset) {
                phaseState.floatValue = initialPhase
            }
            return@LaunchedEffect
        }
        var lastClockNanos = 0L
        var lastEmitNanos = 0L
        var accum = phaseState.floatValue
        val unitsPerNano = targetValue / (safeCycleMs * 1_000_000f)

        while (coroutineContext.isActive) {
            withFrameNanos { frameNanos ->
                if (lastClockNanos == 0L) {
                    lastClockNanos = frameNanos
                    lastEmitNanos = frameNanos
                    return@withFrameNanos
                }
                val sinceEmit = frameNanos - lastEmitNanos
                if (sinceEmit >= minIntervalNs) {
                    val dtNanos = (frameNanos - lastClockNanos).coerceIn(0L, 100_000_000L)
                    lastClockNanos = frameNanos
                    lastEmitNanos = frameNanos
                    accum = (accum + dtNanos * unitsPerNano) % targetValue
                    phaseState.floatValue = accum
                }
            }
        }
    }
    return phaseState
}

/**
 * Emits a smooth sinusoidal oscillation between [minValue] and [maxValue] capped at [targetFps].
 * Holds steadily at [pausedValue] and schedules zero wakeups when [isActive] is false.
 */
@Composable
fun rememberCappedOscillation(
    isActive: Boolean,
    minValue: Float,
    maxValue: Float,
    halfCycleMs: Int,
    targetFps: Int = AnimationFramePacer.TARGET_MAX_FPS,
    pausedValue: Float = maxValue,
    initialPhaseRad: Float = 0f
): State<Float> {
    val valueState = remember { mutableFloatStateOf(if (isActive) minValue else pausedValue) }
    val fullCycleMs = (halfCycleMs.coerceAtLeast(100)) * 2
    val minIntervalNs = remember(targetFps) { AnimationFramePacer.minIntervalNanosForFps(targetFps) }

    LaunchedEffect(isActive, minValue, maxValue, fullCycleMs, minIntervalNs, pausedValue) {
        if (!isActive) {
            valueState.floatValue = pausedValue
            return@LaunchedEffect
        }
        var lastClockNanos = 0L
        var lastEmitNanos = 0L
        var phaseRad = initialPhaseRad
        val twoPi = (2.0 * PI).toFloat()
        val radPerNano = twoPi / (fullCycleMs * 1_000_000f)

        while (coroutineContext.isActive) {
            withFrameNanos { frameNanos ->
                if (lastClockNanos == 0L) {
                    lastClockNanos = frameNanos
                    lastEmitNanos = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNanos >= minIntervalNs) {
                    val dtNanos = (frameNanos - lastClockNanos).coerceIn(0L, 100_000_000L)
                    lastClockNanos = frameNanos
                    lastEmitNanos = frameNanos
                    phaseRad = (phaseRad + dtNanos * radPerNano) % twoPi
                    val t = 0.5f - 0.5f * cos(phaseRad)
                    valueState.floatValue = minValue + (maxValue - minValue) * t
                }
            }
        }
    }
    return valueState
}

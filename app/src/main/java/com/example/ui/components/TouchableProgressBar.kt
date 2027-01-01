package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LocalThemePalette
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin

/**
 * High-precision, touch-responsive progress bar supporting:
 * - Wave mode: gentle slow live sine wave on the played portion while playing, smoothly
 *   stopping/flattening when paused, a flat unplayed remainder track, and a vertically stationary thumb stick.
 * - Flat mode: clean linear track throughout.
 */
@Composable
fun TouchableProgressBar(
    currentPositionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    wavy: Boolean = true,
    waveAmplitude: Dp = 4.6.dp,
    wavelength: Dp = 24.dp,
    barHeight: Dp = 6.dp,
    touchTargetHeight: Dp = 36.dp,
    activeColor: Color = Color.Unspecified,
    activeGradient: List<Color>? = null,
    inactiveColor: Color = Color.Unspecified,
    thumbColor: Color = Color.Unspecified,
    thumbGlowColor: Color = Color.Unspecified,
    showThumb: Boolean = true,
    tag: String = "touchable_progress_bar"
) {
    val palette = LocalThemePalette.current
    val colorScheme = MaterialTheme.colorScheme
    val resolvedActiveColor = if (activeColor != Color.Unspecified) activeColor else palette.seekBarActiveTrack
    val resolvedInactiveColor = if (inactiveColor != Color.Unspecified) {
        inactiveColor
    } else {
        colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }
    val resolvedThumbColor = if (thumbColor != Color.Unspecified) thumbColor else colorScheme.primary
    val resolvedThumbGlowColor = if (thumbGlowColor != Color.Unspecified) thumbGlowColor else colorScheme.secondary.copy(alpha = 0.45f)
    val resolvedGradient = activeGradient ?: listOf(resolvedActiveColor, colorScheme.primary)

    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragProgressFraction by remember { mutableFloatStateOf(0f) }

    val currentFraction = if (isDragging) {
        dragProgressFraction
    } else {
        (currentPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }

    val lifecycleActive = rememberIsLifecycleActive()
    var wavePhase by remember { mutableFloatStateOf(0f) }
    val amplitudeScale by animateFloatAsState(
        targetValue = if (wavy && isPlaying) 1.0f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "wavy_seekbar_amplitude"
    )

    LaunchedEffect(wavy, isPlaying, lifecycleActive) {
        if (!wavy || !isPlaying || !lifecycleActive) return@LaunchedEffect
        var lastFrameNanos = 0L
        var lastEmitNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val slowSpeedRadPerSec = 2.1f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNanos >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    wavePhase = (wavePhase + slowSpeedRadPerSec * dtSec) % twoPi
                }
            }
        }
    }

    val activeWavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchTargetHeight)
            .testTag(tag)
            .pointerInput(safeDuration) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width
                    if (width > 0) {
                        val fraction = (down.position.x / width).coerceIn(0f, 1f)
                        dragProgressFraction = fraction
                        isDragging = true
                        onSeekTo((fraction * safeDuration).toLong())
                    }

                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            change.consume()
                            if (width > 0) {
                                val fraction = (change.position.x / width).coerceIn(0f, 1f)
                                dragProgressFraction = fraction
                                onSeekTo((fraction * safeDuration).toLong())
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    isDragging = false
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(touchTargetHeight)
                .padding(horizontal = 4.dp)
        ) {
            val width = size.width
            val height = size.height
            if (width <= 2f) return@Canvas

            val yCenter = height / 2f
            val activeStrokePx = (barHeight.toPx() * 0.72f).coerceIn(3.dp.toPx(), 5.2.dp.toPx())
            val inactiveStrokePx = (activeStrokePx * 0.78f).coerceAtLeast(2.4.dp.toPx())
            val activeWidth = (width * currentFraction).coerceIn(0f, width)
            val ampPx = waveAmplitude.toPx() * amplitudeScale

            // 1. Background Unplayed Track (activeWidth .. width): ALWAYS crisp flat horizontal line
            if (activeWidth < width - 0.5f) {
                drawLine(
                    color = resolvedInactiveColor,
                    start = Offset(activeWidth, yCenter),
                    end = Offset(width, yCenter),
                    strokeWidth = inactiveStrokePx,
                    cap = StrokeCap.Round
                )
            }

            // 2. Active Played Progress (0f .. activeWidth): slow live wave while playing, flat when paused or Flat mode
            if (activeWidth > 1f) {
                if (ampPx > 0.25f && activeWidth > 6f) {
                    val wavelengthPx = wavelength.toPx().coerceAtLeast(12f)
                    val stepPx = 1.8.dp.toPx().coerceAtLeast(1.4f)
                    val edgeFadePx = minOf(8.dp.toPx(), activeWidth * 0.28f)
                    val twoPi = (2.0 * PI).toFloat()

                    activeWavePath.reset()
                    var x = 0f
                    var first = true
                    while (true) {
                        val cx = x.coerceAtMost(activeWidth)
                        val startEnv = if (cx < edgeFadePx && edgeFadePx > 0f) {
                            sin((cx / edgeFadePx) * (PI / 2.0)).toFloat()
                        } else {
                            1f
                        }
                        val endDist = activeWidth - cx
                        val endEnv = if (endDist < edgeFadePx && edgeFadePx > 0f) {
                            sin((endDist / edgeFadePx) * (PI / 2.0)).toFloat()
                        } else {
                            1f
                        }
                        val env = minOf(startEnv, endEnv)
                        val y = yCenter + ampPx * env * sin((cx / wavelengthPx) * twoPi - wavePhase)
                        if (first) {
                            activeWavePath.moveTo(cx, y)
                            first = false
                        } else {
                            activeWavePath.lineTo(cx, y)
                        }
                        if (cx >= activeWidth) break
                        x += stepPx
                    }
                    drawPath(
                        path = activeWavePath,
                        brush = Brush.horizontalGradient(
                            colors = resolvedGradient,
                            startX = 0f,
                            endX = width.coerceAtLeast(1f)
                        ),
                        style = Stroke(
                            width = activeStrokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = resolvedGradient,
                            startX = 0f,
                            endX = width.coerceAtLeast(1f)
                        ),
                        start = Offset(0f, yCenter),
                        end = Offset(activeWidth, yCenter),
                        strokeWidth = activeStrokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Vertically Stationary Pill Stick Thumb (crisp blue capsule with white inner core)
            if (showThumb) {
                val pillWidth = if (isDragging) 7.6.dp.toPx() else 6.6.dp.toPx()
                val pillHeight = if (isDragging) 20.dp.toPx() else 17.dp.toPx()
                val pillHalfW = pillWidth / 2f
                val thumbX = activeWidth.coerceIn(pillHalfW, (width - pillHalfW).coerceAtLeast(pillHalfW))

                // Soft outer halo
                drawRoundRect(
                    color = resolvedThumbGlowColor.copy(alpha = if (isDragging) 0.45f else 0.25f),
                    topLeft = Offset(thumbX - pillHalfW - 2.2.dp.toPx(), yCenter - pillHeight / 2f - 2.2.dp.toPx()),
                    size = Size(pillWidth + 4.4.dp.toPx(), pillHeight + 4.4.dp.toPx()),
                    cornerRadius = CornerRadius(pillWidth, pillWidth)
                )

                // Crisp solid theme pill outline body anchored cleanly at yCenter
                drawRoundRect(
                    color = resolvedThumbColor,
                    topLeft = Offset(thumbX - pillHalfW, yCenter - pillHeight / 2f),
                    size = Size(pillWidth, pillHeight),
                    cornerRadius = CornerRadius(pillHalfW, pillHalfW)
                )

                // Crisp white inner pill center ("0" capsule look)
                val innerW = (pillWidth - 3.dp.toPx()).coerceAtLeast(2.dp.toPx())
                val innerH = (pillHeight - 5.2.dp.toPx()).coerceAtLeast(5.dp.toPx())
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(thumbX - innerW / 2f, yCenter - innerH / 2f),
                    size = Size(innerW, innerH),
                    cornerRadius = CornerRadius(innerW / 2f, innerW / 2f)
                )
            }
        }
    }
}

@Composable
fun MiniPlayerProgressTrack(
    progress: Float,
    isPlaying: Boolean,
    isWavy: Boolean,
    trackBgColor: Color,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val lifecycleActive = rememberIsLifecycleActive()
    var wavePhase by remember { mutableFloatStateOf(0f) }
    val amplitudeScale by animateFloatAsState(
        targetValue = if (isWavy && isPlaying) 1.0f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "mini_player_wavy_amplitude"
    )

    LaunchedEffect(isWavy, isPlaying, lifecycleActive) {
        if (!isWavy || !isPlaying || !lifecycleActive) return@LaunchedEffect
        var lastFrameNanos = 0L
        var lastEmitNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val speedRadPerSec = 2.4f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNanos >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    wavePhase = (wavePhase + speedRadPerSec * dtSec) % twoPi
                }
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
    ) {
        val w = size.width
        val cy = size.height / 2f
        if (w <= 2f) return@Canvas

        val strokePx = 2.4.dp.toPx()
        val activeW = (w * clampedProgress).coerceIn(0f, w)

        if (activeW < w - 0.5f) {
            drawLine(
                color = trackBgColor,
                start = Offset(activeW, cy),
                end = Offset(w, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        if (activeW > 1f) {
            val ampPx = 1.55.dp.toPx() * amplitudeScale
            val brush = Brush.horizontalGradient(
                colors = gradientColors,
                startX = 0f,
                endX = w.coerceAtLeast(1f)
            )
            if (ampPx > 0.2f && activeW > 8f) {
                val wavelengthPx = 16.dp.toPx()
                val stepPx = 1.6.dp.toPx().coerceAtLeast(1.2f)
                val edgeFadePx = minOf(6.dp.toPx(), activeW * 0.28f)
                val twoPi = (2.0 * PI).toFloat()

                wavePath.reset()
                var x = 0f
                var first = true
                while (true) {
                    val cx = x.coerceAtMost(activeW)
                    val startEnv = if (cx < edgeFadePx && edgeFadePx > 0f) {
                        sin((cx / edgeFadePx) * (PI / 2.0)).toFloat()
                    } else 1f
                    val endDist = activeW - cx
                    val endEnv = if (endDist < edgeFadePx && edgeFadePx > 0f) {
                        sin((endDist / edgeFadePx) * (PI / 2.0)).toFloat()
                    } else 1f
                    val env = minOf(startEnv, endEnv)
                    val y = cy + ampPx * env * sin((cx / wavelengthPx) * twoPi - wavePhase)
                    if (first) {
                        wavePath.moveTo(cx, y)
                        first = false
                    } else {
                        wavePath.lineTo(cx, y)
                    }
                    if (cx >= activeW) break
                    x += stepPx
                }
                drawPath(
                    path = wavePath,
                    brush = brush,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawLine(
                    brush = brush,
                    start = Offset(0f, cy),
                    end = Offset(activeW, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


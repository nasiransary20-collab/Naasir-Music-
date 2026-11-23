package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.model.EdgeLightingSettings
import com.example.model.EdgeLightingShape

/**
 * Global Dynamic Edge Lighting Overlay
 * Hardware-accelerated & intelligently suspended when media isn't active or UI is backgrounded:
 * - Edge lighting renders globally ONLY when active playback is running (or [forcePreview] is enabled).
 * - Immediately suspends animation loops and GPU draws when paused, stopped, or backgrounded.
 * - Caps frame rate to 60 FPS with pre-allocated Shader/Matrix caches for silky-smooth zero-jank rendering.
 */
@Composable
fun EdgeLightingOverlay(
    settings: EdgeLightingSettings,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    forcePreview: Boolean = false
) {
    val lifecycleActive = rememberIsLifecycleActive()
    val shouldRender = settings.isEnabled && (isPlaying || forcePreview) && lifecycleActive

    AnimatedVisibility(
        visible = shouldRender,
        enter = fadeIn(animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(250)),
        modifier = modifier
    ) {
        EdgeLightingContent(
            settings = settings,
            isPlaying = isPlaying || forcePreview,
            lifecycleActive = lifecycleActive
        )
    }
}

@Composable
private fun EdgeLightingContent(
    settings: EdgeLightingSettings,
    isPlaying: Boolean,
    lifecycleActive: Boolean
) {
    val isActiveLoop = settings.isEnabled && isPlaying && lifecycleActive
    val durationMs = (settings.animationSpeedSec * 1000).toInt().coerceIn(800, 6000)

    val phase by rememberCappedAnimationPhase(
        isActive = isActiveLoop,
        cycleDurationMs = durationMs,
        targetValue = 1f,
        targetFps = AnimationFramePacer.TARGET_MAX_FPS
    )

    val pulseAlpha by rememberCappedOscillation(
        isActive = isActiveLoop,
        minValue = if (settings.musicReactive && isPlaying) 0.65f else 0.90f,
        maxValue = 1.0f,
        halfCycleMs = if (isPlaying) 400 else 1400,
        targetFps = AnimationFramePacer.TARGET_MAX_FPS,
        pausedValue = 0.90f
    )

    val colors = settings.style.colors
    val strokeWidthDp = settings.strokeWidthDp.coerceIn(8.0f, 18.0f).dp
    val cornerRadiusDp = settings.cornerRadiusDp.coerceIn(0f, 32f).dp

    val colorInts = remember(colors) {
        IntArray(colors.size) { i -> colors[i].toArgb() }
    }
    val positions = remember(colors.size) {
        FloatArray(colors.size) { i -> i.toFloat() / (colors.size - 1).coerceAtLeast(1) }
    }

    val shaderMatrix = remember { Matrix() }
    var cachedSize by remember { mutableStateOf(Size.Zero) }
    var cachedColorsRef by remember { mutableStateOf(colorInts) }
    var cachedShader by remember { mutableStateOf<SweepGradient?>(null) }
    var cachedBrush by remember { mutableStateOf<ShaderBrush?>(null) }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val sw = strokeWidthDp.toPx()

        if (w <= 0f || h <= 0f) return@Canvas

        val centerX = w / 2f
        val centerY = h / 2f

        if (cachedShader == null || cachedSize != size || cachedColorsRef !== colorInts) {
            val shader = SweepGradient(centerX, centerY, colorInts, positions)
            cachedShader = shader
            cachedBrush = ShaderBrush(shader)
            cachedSize = size
            cachedColorsRef = colorInts
        }

        val sweepShader = cachedShader ?: return@Canvas
        val brush = cachedBrush ?: return@Canvas

        shaderMatrix.setRotate(phase * 360f, centerX, centerY)
        sweepShader.setLocalMatrix(shaderMatrix)

        val crPx = cornerRadiusDp.toPx()
        val cornerRadius = CornerRadius(crPx, crPx)

        when (settings.shape) {
            EdgeLightingShape.SOLID_LINE -> {
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = sw * 1.6f),
                    alpha = (0.35f * pulseAlpha).coerceIn(0f, 1f)
                )

                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = sw),
                    alpha = pulseAlpha
                )
            }
            EdgeLightingShape.NEON_DOTS -> {
                val dotDash = PathEffect.dashPathEffect(floatArrayOf(sw * 1.5f, sw * 2.5f), phase * 100f)
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = sw * 1.3f, pathEffect = dotDash),
                    alpha = pulseAlpha
                )
            }
            EdgeLightingShape.STARS, EdgeLightingShape.HEARTS, EdgeLightingShape.MUSIC_NOTES -> {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 2.5f, sw * 4f), phase * 120f)
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = sw * 1.5f, pathEffect = dashEffect),
                    alpha = pulseAlpha
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = sw * 0.8f),
                    alpha = pulseAlpha
                )
            }
        }
    }
}

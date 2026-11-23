package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Auto-scrolling song title text:
 * Scrolls across when text exceeds container width, reaches the end,
 * waits 3 seconds, returns to the start, waits 3 seconds, and repeats.
 */
@Composable
fun AutoScrollText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign = TextAlign.Start,
    scrollSpeedPxPerSec: Float = 38f,
    initialDelayMs: Long = 3000L,
    enabled: Boolean = true
) {
    val density = LocalDensity.current
    val textSettings = LocalAppTextEditSettings.current
    val textMeasurer = rememberTextMeasurer()
    val scrollState = rememberScrollState()

    var containerWidthPx by remember { mutableIntStateOf(0) }

    val measuredText = if (textSettings.isEnabled && textSettings.isAllCaps) text.uppercase() else text
    val resolvedStyle = remember(style, fontWeight, textSettings, density) {
        val baseWithWeight = style.copy(fontWeight = fontWeight ?: style.fontWeight)
        resolveAppMergedTextStyle(baseWithWeight, textSettings, density)
    }

    // Measure intrinsic text width in pixels
    val textLayoutResult = remember(measuredText, resolvedStyle, density) {
        textMeasurer.measure(
            text = measuredText,
            style = resolvedStyle
        )
    }
    val textWidthPx = textLayoutResult.size.width

    val isOverflowing = containerWidthPx > 0 && textWidthPx > containerWidthPx
    val maxScrollOffset = if (isOverflowing) (textWidthPx - containerWidthPx) else 0

    val lifecycleActive = rememberIsLifecycleActive()

    // Auto-scroll loop: Start -> End -> Wait 3s -> Return to Start -> Wait 3s -> Repeat (suspended when disabled or in background)
    LaunchedEffect(text, isOverflowing, maxScrollOffset, initialDelayMs, lifecycleActive, enabled) {
        if (!enabled || !isOverflowing || maxScrollOffset <= 0 || !lifecycleActive) {
            scrollState.scrollTo(0)
            return@LaunchedEffect
        }

        var isFirstRun = true
        while (isActive) {
            // 1. Initial pause at the start
            scrollState.scrollTo(0)
            val waitAtStart = if (isFirstRun) initialDelayMs else 3000L
            isFirstRun = false
            delay(waitAtStart)

            if (!isActive) break

            // 2. Smoothly scroll to the end capped at 60 FPS
            val durationMs = ((maxScrollOffset / scrollSpeedPxPerSec) * 1000).toInt().coerceAtLeast(1000)
            var startNanos = 0L
            var lastEmitNanos = 0L
            var doneForward = false
            while (isActive && !doneForward) {
                androidx.compose.runtime.withFrameNanos { frameNanos ->
                    if (startNanos == 0L) {
                        startNanos = frameNanos
                        lastEmitNanos = frameNanos
                        return@withFrameNanos
                    }
                    if (frameNanos - lastEmitNanos < AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) return@withFrameNanos
                    lastEmitNanos = frameNanos
                    val elapsedMs = (frameNanos - startNanos) / 1_000_000f
                    val fraction = (elapsedMs / durationMs.toFloat()).coerceIn(0f, 1f)
                    val targetScroll = (fraction * maxScrollOffset).toInt()
                    if (scrollState.value != targetScroll) {
                        scrollState.dispatchRawDelta((targetScroll - scrollState.value).toFloat())
                    }
                    if (fraction >= 1f) doneForward = true
                }
            }

            if (!isActive) break

            // 3. Wait 3 seconds after going to the last text
            delay(3000L)

            if (!isActive) break

            // 4. Smoothly return to start in 500ms capped at 60 FPS
            val returnDurationMs = 500f
            var returnStartNanos = 0L
            var returnLastEmit = 0L
            var doneReturn = false
            while (isActive && !doneReturn) {
                androidx.compose.runtime.withFrameNanos { frameNanos ->
                    if (returnStartNanos == 0L) {
                        returnStartNanos = frameNanos
                        returnLastEmit = frameNanos
                        return@withFrameNanos
                    }
                    if (frameNanos - returnLastEmit < AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) return@withFrameNanos
                    returnLastEmit = frameNanos
                    val elapsedMs = (frameNanos - returnStartNanos) / 1_000_000f
                    val fraction = (elapsedMs / returnDurationMs).coerceIn(0f, 1f)
                    val targetScroll = ((1f - fraction) * maxScrollOffset).toInt()
                    if (scrollState.value != targetScroll) {
                        scrollState.dispatchRawDelta((targetScroll - scrollState.value).toFloat())
                    }
                    if (fraction >= 1f) doneReturn = true
                }
            }
            scrollState.scrollTo(0)
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerWidthPx = it.width },
        contentAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
    ) {
        if (isOverflowing) {
            // Use scrollState for the automated 3-second cycle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState, enabled = false)
            ) {
                Text(
                    text = text,
                    color = color,
                    style = style,
                    fontWeight = fontWeight,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else {
            Text(
                text = text,
                color = color,
                style = style,
                fontWeight = fontWeight,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

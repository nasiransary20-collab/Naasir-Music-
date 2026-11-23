package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LocalThemePalette
import kotlin.math.PI

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = Color.Unspecified,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 18.dp
) {
    val resolvedBarColor = if (barColor != Color.Unspecified) barColor else LocalThemePalette.current.primaryAccent
    val lifecycleActive = rememberIsLifecycleActive()
    val animActive = isPlaying && lifecycleActive

    val currentH1 by rememberCappedOscillation(
        isActive = animActive,
        minValue = 0.25f,
        maxValue = 0.95f,
        halfCycleMs = 400,
        targetFps = 45,
        pausedValue = 0.3f
    )
    val currentH2 by rememberCappedOscillation(
        isActive = animActive,
        minValue = 0.35f,
        maxValue = 0.85f,
        halfCycleMs = 550,
        targetFps = 45,
        pausedValue = 0.6f,
        initialPhaseRad = PI.toFloat() * 0.75f
    )
    val currentH3 by rememberCappedOscillation(
        isActive = animActive,
        minValue = 0.3f,
        maxValue = 1.0f,
        halfCycleMs = 450,
        targetFps = 45,
        pausedValue = 0.4f,
        initialPhaseRad = PI.toFloat() * 1.4f
    )

    Canvas(
        modifier = modifier
            .width(barWidth * 3 + 4.dp)
            .height(maxHeight)
    ) {
        val barW = barWidth.toPx()
        val spacing = 2.dp.toPx()
        val totalH = size.height
        val cr = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        val heights = floatArrayOf(currentH1, currentH2, currentH3)
        for (i in 0..2) {
            val barH = (totalH * heights[i]).coerceAtLeast(2.dp.toPx())
            val left = i * (barW + spacing)
            val top = totalH - barH
            drawRoundRect(
                color = resolvedBarColor,
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                cornerRadius = cr
            )
        }
    }
}

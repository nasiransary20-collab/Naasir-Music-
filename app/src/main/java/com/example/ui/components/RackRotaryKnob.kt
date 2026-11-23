package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RackRotaryKnob(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    title: String,
    readoutText: String,
    minLabel: String = "",
    maxLabel: String = "",
    modifier: Modifier = Modifier,
    knobSize: Dp = 76.dp,
    activeColor: Color = Color(0xFF00E5FF),
    isEnabled: Boolean = true,
    testTag: String = ""
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var currentFraction by remember(value) { mutableFloatStateOf(normalized) }
    val effectiveColor = if (isEnabled) activeColor else MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(isEnabled, valueRange) {
                    if (!isEnabled) return@pointerInput
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y + dragAmount.x) / 180f
                        currentFraction = (currentFraction + delta).coerceIn(0f, 1f)
                        val newVal = valueRange.start + currentFraction * span
                        onValueChange(newVal.coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
            val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 4.dp.toPx()
                val arcInset = strokeWidth * 1.5f
                val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
                val arcTopLeft = Offset(arcInset, arcInset)

                // Background Track Arc (270 degrees from 135 deg to 405 deg)
                drawArc(
                    color = outlineColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Active Arc
                drawArc(
                    color = effectiveColor,
                    startAngle = 135f,
                    sweepAngle = 270f * currentFraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Metallic Inner Dial
                val radius = size.minDimension * 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(surfaceVariantColor, surfaceVariantColor.copy(alpha = 0.7f)),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = effectiveColor.copy(alpha = if (isEnabled) 0.55f else 0.25f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Pointer Notch
                val angleRad = Math.toRadians((135.0 + 270.0 * currentFraction))
                val startPt = Offset(
                    x = center.x + (radius * 0.35f) * cos(angleRad).toFloat(),
                    y = center.y + (radius * 0.35f) * sin(angleRad).toFloat()
                )
                val endPt = Offset(
                    x = center.x + (radius * 0.85f) * cos(angleRad).toFloat(),
                    y = center.y + (radius * 0.85f) * sin(angleRad).toFloat()
                )
                drawLine(
                    color = effectiveColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = readoutText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = effectiveColor,
            fontSize = 11.sp
        )

        if (minLabel.isNotBlank() || maxLabel.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = minLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp
                )
                Text(
                    text = maxLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp
                )
            }
        }
    }
}

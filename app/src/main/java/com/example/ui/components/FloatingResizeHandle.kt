package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

object FloatingResizeBounds {
    const val MIN_SCALE = 0.78f
    const val MAX_SCALE = 1.32f
}

/**
 * Tactile corner resize grip for Floating Player overlays.
 * Uses root-anchored pointer coordinates so dragging to resize a WindowManager
 * overlay remains 1:1 smooth with zero feedback oscillation.
 */
@Composable
fun FloatingResizeCornerHandle(
    uiScale: Float,
    isLightSurface: Boolean,
    accentColor: Color,
    onResizeDelta: (Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lastRootPos by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }

    val clampedScale = uiScale.coerceIn(FloatingResizeBounds.MIN_SCALE, FloatingResizeBounds.MAX_SCALE)
    val badgeSize = (20f * clampedScale).dp

    Box(
        modifier = modifier
            .size(badgeSize)
            .onGloballyPositioned { handleCoords = it }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (isDragging) {
                        listOf(accentColor.copy(alpha = 0.34f), accentColor.copy(alpha = 0.22f))
                    } else if (isLightSurface) {
                        listOf(Color.White.copy(alpha = 0.86f), Color(0xFFD5DCE8).copy(alpha = 0.84f))
                    } else {
                        listOf(Color(0xFF2B313D).copy(alpha = 0.88f), Color(0xFF151922).copy(alpha = 0.90f))
                    }
                )
            )
            .border(
                width = (0.9f * clampedScale).dp,
                color = if (isDragging) {
                    accentColor
                } else if (isLightSurface) {
                    Color.White.copy(alpha = 0.92f)
                } else {
                    accentColor.copy(alpha = 0.55f)
                },
                shape = CircleShape
            )
            .pointerInput(onResizeDelta, onResizeEnd) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val origin = handleCoords?.let {
                            if (it.isAttached) it.positionInRoot() else Offset.Zero
                        } ?: Offset.Zero
                        lastRootPos = origin + startOffset
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val coords = handleCoords
                        if (coords != null && coords.isAttached) {
                            val currentRootPos = coords.positionInRoot() + change.position
                            val dx = currentRootPos.x - lastRootPos.x
                            val dy = currentRootPos.y - lastRootPos.y
                            lastRootPos = currentRootPos
                            if (dx != 0f || dy != 0f) {
                                onResizeDelta(dx, dy)
                            }
                        } else {
                            onResizeDelta(dragAmount.x, dragAmount.y)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        onResizeEnd()
                    },
                    onDragCancel = {
                        isDragging = false
                        onResizeEnd()
                    }
                )
            }
            .testTag("floating_player_btn_resize"),
        contentAlignment = Alignment.Center
    ) {
        val gripTint = if (isDragging) {
            accentColor
        } else if (isLightSurface) {
            Color(0xFF39414E)
        } else {
            Color(0xFFD3DCEB)
        }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding((4.5f * clampedScale).dp)
        ) {
            val w = size.width
            val h = size.height
            val stroke = (1.35f * clampedScale).dp.toPx().coerceAtLeast(1f)
            // Two crisp diagonal resize grip lines (corner drag affordance)
            drawLine(
                color = gripTint,
                start = Offset(w * 0.20f, h * 0.85f),
                end = Offset(w * 0.85f, h * 0.20f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = gripTint,
                start = Offset(w * 0.56f, h * 0.88f),
                end = Offset(w * 0.88f, h * 0.56f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

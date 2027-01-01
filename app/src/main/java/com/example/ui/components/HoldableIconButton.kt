package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared modifier for Next / Previous transport buttons across every app UI:
 * - Short tap (< [holdThresholdMs]): fires [onClick] cleanly without starting/stopping seek.
 * - Long-press hold (>= [holdThresholdMs]): fires [onHoldStart], holds 2x seek until pointer release/cancel,
 *   then ALWAYS fires [onHoldEnd] without firing [onClick].
 */
fun Modifier.holdableTransportGesture(
    enabled: Boolean = true,
    holdThresholdMs: Long = 350L,
    onClick: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    onPressedChange: (Boolean) -> Unit = {}
): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnHoldStart by rememberUpdatedState(onHoldStart)
    val currentOnHoldEnd by rememberUpdatedState(onHoldEnd)
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)

    this
        .semantics(mergeDescendants = true) {
            role = Role.Button
            if (enabled) {
                onClick(action = {
                    currentOnClick()
                    true
                })
                onLongClick(action = {
                    currentOnHoldStart()
                    true
                })
            }
        }
        .pointerInput(enabled, holdThresholdMs) {
            if (!enabled) {
                currentOnPressedChange(false)
                return@pointerInput
            }
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                currentOnPressedChange(true)
                var isHoldingTriggered = false
                val timerJob = coroutineScope.launch {
                    delay(holdThresholdMs)
                    isHoldingTriggered = true
                    currentOnHoldStart()
                }

                var isReleased = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            isReleased = true
                            break
                        }
                    }
                } finally {
                    currentOnPressedChange(false)
                    timerJob.cancel()
                    if (isHoldingTriggered) {
                        currentOnHoldEnd()
                    } else if (isReleased) {
                        currentOnClick()
                    }
                }
            }
        }
}

/**
 * An interactive playback button that supports both single-tap clicks and sustained long-press holding.
 *
 * - Single Tap (< 350ms): Executes [onClick] normally.
 * - Long-Press Hold (>= 350ms): Fires [onHoldStart], remains active while holding,
 *   and fires [onHoldEnd] immediately upon release, WITHOUT firing [onClick].
 */
@Composable
fun HoldableIconButton(
    onClick: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isHolding: Boolean = false,
    activeGlowColor: Color = Color.Unspecified,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val springBounceEnabled = LocalSpringBounceEnabled.current
    val clickAnimationStyle = LocalClickAnimationStyle.current
    val btnStyle = LocalAppButtonStyleSettings.current
    var isPressed by remember { mutableStateOf(false) }

    val baseGlow = if (activeGlowColor != Color.Unspecified) {
        activeGlowColor
    } else {
        MaterialTheme.colorScheme.primary
    }
    val resolvedGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(baseGlow) else baseGlow
    val buttonShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
    val styledPrimary = if (btnStyle.isEnabled) btnStyle.resolvePrimaryColor(baseGlow) else baseGlow
    val styledBorder = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(primaryFallback = baseGlow, isOutlinedVariant = false)
    } else null

    val isCompactButton = size <= 40.dp
    val holdScale = if (isCompactButton) 1.10f else 1.18f
    val popScale = if (isCompactButton) 1.07f else 1.12f
    val wobbleScale = if (isCompactButton) 1.06f else 1.10f

    val targetScaleX = when {
        isHolding -> holdScale
        !springBounceEnabled || !isPressed -> 1.0f
        clickAnimationStyle == ClickAnimationStyle.ELASTIC_POP -> popScale
        clickAnimationStyle == ClickAnimationStyle.JELLY_WOBBLE -> wobbleScale
        clickAnimationStyle == ClickAnimationStyle.NEON_PULSE_GLOW -> 0.94f
        else -> 0.88f
    }

    val targetScaleY = when {
        isHolding -> holdScale
        !springBounceEnabled || !isPressed -> 1.0f
        clickAnimationStyle == ClickAnimationStyle.JELLY_WOBBLE -> if (isCompactButton) 0.90f else 0.86f
        else -> targetScaleX
    }

    val scaleX by animateFloatAsState(
        targetValue = targetScaleX,
        animationSpec = if (isPressed && !isHolding) {
            spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
        } else {
            spring(
                dampingRatio = if (clickAnimationStyle == ClickAnimationStyle.JELLY_WOBBLE) 0.26f else 0.36f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "hold_scale_x"
    )

    val scaleY by animateFloatAsState(
        targetValue = targetScaleY,
        animationSpec = spring(
            dampingRatio = if (clickAnimationStyle == ClickAnimationStyle.JELLY_WOBBLE) 0.25f else 0.36f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hold_scale_y"
    )

    val tiltDeg by animateFloatAsState(
        targetValue = if (springBounceEnabled && isPressed && !isHolding && clickAnimationStyle == ClickAnimationStyle.TILT_SWING) -6f else 0f,
        animationSpec = spring(dampingRatio = 0.30f, stiffness = Spring.StiffnessMediumLow),
        label = "hold_tilt"
    )

    val shiftYFactor by animateFloatAsState(
        targetValue = if (springBounceEnabled && isPressed && !isHolding && clickAnimationStyle == ClickAnimationStyle.PRESS_3D_DEPTH) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessHigh),
        label = "hold_shift_y"
    )

    val glowAlpha by animateFloatAsState(
        targetValue = when {
            !springBounceEnabled -> 0f
            isHolding -> 0.56f
            isPressed && clickAnimationStyle == ClickAnimationStyle.NEON_PULSE_GLOW -> 0.78f
            isPressed -> 0.48f
            else -> 0.14f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "hold_shadow_glow"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = if (clickAnimationStyle == ClickAnimationStyle.JELLY_WOBBLE) scaleY else scaleX
                if (shiftYFactor > 0.001f) this.translationY = shiftYFactor * 3.dp.toPx()
                if (kotlin.math.abs(tiltDeg) > 0.01f) this.rotationZ = tiltDeg
            }
            .drawBehind {
                if (springBounceEnabled && glowAlpha > 0.005f) {
                    val spread = when {
                        isCompactButton && (isPressed || isHolding) -> 6.dp.toPx()
                        isCompactButton -> 3.5.dp.toPx()
                        (isPressed || isHolding) && clickAnimationStyle == ClickAnimationStyle.NEON_PULSE_GLOW -> 15.dp.toPx()
                        isPressed || isHolding -> 10.dp.toPx()
                        else -> 6.dp.toPx()
                    }
                    val r = (this.size.minDimension / 2f) + spread
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to resolvedGlow.copy(alpha = glowAlpha * 0.85f),
                                0.55f to resolvedGlow.copy(alpha = glowAlpha * 0.40f),
                                1.0f to Color.Transparent
                            ),
                            center = center,
                            radius = r
                        ),
                        radius = r,
                        center = center
                    )
                }
            }
            .clip(buttonShape)
            .then(
                when {
                    isHolding && activeGlowColor != Color.Unspecified -> {
                        Modifier.background(resolvedGlow.copy(alpha = 0.25f), buttonShape)
                    }
                    btnStyle.isEnabled -> {
                        Modifier.background(styledPrimary.copy(alpha = 0.14f), buttonShape)
                    }
                    else -> Modifier
                }
            )
            .then(
                if (styledBorder != null) {
                    Modifier.border(
                        width = (styledBorder.width * 0.7f).coerceIn(0.6.dp, 1.8.dp),
                        brush = styledBorder.brush,
                        shape = buttonShape
                    )
                } else Modifier
            )
            .indication(interactionSource, ripple(bounded = true, radius = size / 2))
            .holdableTransportGesture(
                enabled = true,
                onClick = onClick,
                onHoldStart = onHoldStart,
                onHoldEnd = onHoldEnd,
                onPressedChange = { isPressed = it }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (btnStyle.isEnabled && btnStyle.useCustomTextColor) {
            CompositionLocalProvider(LocalContentColor provides Color(btnStyle.textColorHex)) {
                content()
            }
        } else {
            content()
        }
    }
}

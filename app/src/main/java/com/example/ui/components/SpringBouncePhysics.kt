package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.hypot

/**
 * Global CompositionLocal controlling whether tactile Click Animations
 * with colored shadow shades are active across all UIs.
 */
val LocalSpringBounceEnabled = compositionLocalOf { true }

/**
 * Available tactile click animation presets selectable inside Look & Feel -> Click Animation.
 */
enum class ClickAnimationStyle(
    val id: String,
    val title: String,
    val subtitle: String
) {
    SPRING_BOUNCE(
        id = "spring_bounce",
        title = "Spring Bounce Effects",
        subtitle = "Tactile squish press with bouncy overshoot rebound & shadow shade"
    ),
    NEON_PULSE_GLOW(
        id = "neon_pulse_glow",
        title = "Pulse Glow Ripple",
        subtitle = "Radiant expanding halo bloom & luminous pulse flash on tap"
    ),
    JELLY_WOBBLE(
        id = "jelly_wobble",
        title = "Jelly Wobble",
        subtitle = "Playful asymmetric squash-and-stretch wobble snap on release"
    ),
    PRESS_3D_DEPTH(
        id = "press_3d_depth",
        title = "3D Tactile Depth",
        subtitle = "Physical key-cap push downward with crisp elevation shadow shift"
    ),
    ELASTIC_POP(
        id = "elastic_pop",
        title = "Elastic Pop Zoom",
        subtitle = "Energetic outward pop-up zoom on press with soft colored aura"
    ),
    TILT_SWING(
        id = "tilt_swing",
        title = "Dynamic Tilt Swing",
        subtitle = "Subtle micro-tilt angle swing & damped pendulum rebound on touch"
    );

    companion object {
        fun fromId(id: String?): ClickAnimationStyle {
            return entries.firstOrNull { it.id == id } ?: SPRING_BOUNCE
        }
    }
}

val LocalClickAnimationStyle = compositionLocalOf { ClickAnimationStyle.SPRING_BOUNCE }

/**
 * Applies hardware-accelerated tactile click-animation physics (6 distinct styles)
 * paired with an animated colored shadow shade halo that blooms underneath the
 * interactive surface.
 *
 * Uses [PointerEventPass.Initial] without consuming pointer events so it composes
 * safely alongside `clickable`, `combinedClickable`, `HoldableIconButton`, `Switch`,
 * and scrollable `LazyColumn` / `LazyRow` containers.
 */
fun Modifier.springBounce(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    shadowColor: Color = Color.Unspecified,
    pressedScale: Float = 0.92f,
    restingGlowAlpha: Float = 0.14f,
    pressedGlowAlpha: Float = 0.48f,
    glowSpreadDp: Dp = 8.dp,
    cornerRadiusDp: Dp = 16.dp,
    isCircle: Boolean = false
): Modifier = composed {
    val globalEnabled = LocalSpringBounceEnabled.current
    val activeStyle = LocalClickAnimationStyle.current
    val active = globalEnabled && enabled
    if (!active) return@composed this

    val resolvedShadowColor = if (shadowColor == Color.Unspecified) {
        MaterialTheme.colorScheme.primary
    } else {
        shadowColor
    }

    var isPressed by remember { mutableStateOf(false) }
    val viewConfig = LocalViewConfiguration.current

    val targetScaleX = when (activeStyle) {
        ClickAnimationStyle.SPRING_BOUNCE -> pressedScale
        ClickAnimationStyle.NEON_PULSE_GLOW -> (pressedScale + 0.05f).coerceAtMost(0.98f)
        ClickAnimationStyle.JELLY_WOBBLE -> (2f - pressedScale).coerceIn(1.03f, 1.09f)
        ClickAnimationStyle.PRESS_3D_DEPTH -> (pressedScale + 0.03f).coerceAtMost(0.97f)
        ClickAnimationStyle.ELASTIC_POP -> (2f - pressedScale).coerceIn(1.04f, 1.10f)
        ClickAnimationStyle.TILT_SWING -> (pressedScale + 0.02f).coerceAtMost(0.96f)
    }

    val targetScaleY = if (activeStyle == ClickAnimationStyle.JELLY_WOBBLE) {
        (pressedScale - 0.03f).coerceAtLeast(0.84f)
    } else {
        targetScaleX
    }

    val pressedGlow = when (activeStyle) {
        ClickAnimationStyle.NEON_PULSE_GLOW -> (pressedGlowAlpha * 1.4f).coerceAtMost(0.85f)
        ClickAnimationStyle.PRESS_3D_DEPTH -> (pressedGlowAlpha * 0.65f)
        else -> pressedGlowAlpha
    }

    val pressedSpread = when (activeStyle) {
        ClickAnimationStyle.NEON_PULSE_GLOW -> 1.95f
        ClickAnimationStyle.ELASTIC_POP -> 1.55f
        ClickAnimationStyle.PRESS_3D_DEPTH -> 0.72f
        else -> 1.35f
    }

    val animSpec = when (activeStyle) {
        ClickAnimationStyle.JELLY_WOBBLE -> if (isPressed) {
            spring<Float>(dampingRatio = 0.54f, stiffness = Spring.StiffnessMedium)
        } else {
            spring<Float>(dampingRatio = 0.26f, stiffness = Spring.StiffnessMediumLow)
        }
        ClickAnimationStyle.PRESS_3D_DEPTH -> spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessHigh)
        ClickAnimationStyle.ELASTIC_POP -> spring<Float>(dampingRatio = 0.34f, stiffness = Spring.StiffnessMedium)
        ClickAnimationStyle.NEON_PULSE_GLOW -> spring<Float>(
            dampingRatio = if (isPressed) 0.58f else 0.40f,
            stiffness = Spring.StiffnessMediumLow
        )
        ClickAnimationStyle.TILT_SWING -> spring<Float>(
            dampingRatio = if (isPressed) 0.56f else 0.30f,
            stiffness = Spring.StiffnessMediumLow
        )
        ClickAnimationStyle.SPRING_BOUNCE -> if (isPressed) {
            spring<Float>(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
        } else {
            spring<Float>(dampingRatio = 0.36f, stiffness = Spring.StiffnessMediumLow)
        }
    }

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = animSpec,
        label = "clickAnimProgress"
    )

    val scaleX = 1f + (targetScaleX - 1f) * pressProgress
    val scaleY = if (activeStyle == ClickAnimationStyle.JELLY_WOBBLE) {
        1f + (targetScaleY - 1f) * pressProgress
    } else {
        scaleX
    }
    val shiftYFactor = if (activeStyle == ClickAnimationStyle.PRESS_3D_DEPTH) pressProgress else 0f
    val tiltDeg = if (activeStyle == ClickAnimationStyle.TILT_SWING) -2.4f * pressProgress else 0f
    val glowAlpha = (restingGlowAlpha + (pressedGlow - restingGlowAlpha) * pressProgress).coerceIn(0f, 1f)
    val spreadScale = (1f + (pressedSpread - 1f) * pressProgress).coerceAtLeast(0.5f)

    this
        .pointerInput(active) {
            val maxSlop = viewConfig.touchSlop * 2.2f
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val startPos = down.position
                isPressed = true
                try {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (pointer == null || !pointer.pressed) {
                            break
                        }
                        val dx = pointer.position.x - startPos.x
                        val dy = pointer.position.y - startPos.y
                        if (hypot(dx, dy) > maxSlop) {
                            // User is scrolling/dragging; release squish cleanly
                            break
                        }
                    }
                } finally {
                    isPressed = false
                }
            }
        }
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
            if (shiftYFactor > 0.001f) {
                this.translationY = shiftYFactor * 4.dp.toPx()
            }
            if (kotlin.math.abs(tiltDeg) > 0.01f) {
                this.rotationZ = tiltDeg
            }
        }
        .drawBehind {
            if (glowAlpha > 0.005f && resolvedShadowColor.alpha > 0f) {
                val spreadPx = glowSpreadDp.toPx() * spreadScale
                if (isCircle) {
                    val baseRadius = (size.minDimension / 2f).coerceAtLeast(1f)
                    val outerRadius = baseRadius + spreadPx
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to resolvedShadowColor.copy(alpha = glowAlpha * 0.85f),
                                0.55f to resolvedShadowColor.copy(alpha = glowAlpha * 0.42f),
                                1.0f to Color.Transparent
                            ),
                            center = center,
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center
                    )
                } else {
                    val cornerPx = cornerRadiusDp.toPx()
                    val restingFactor = 0.65f + 0.35f * pressProgress
                    val outerSpread = spreadPx * restingFactor
                    val yOffset = if (activeStyle == ClickAnimationStyle.PRESS_3D_DEPTH) {
                        -outerSpread * 0.2f
                    } else {
                        -outerSpread * 0.65f
                    }
                    drawRoundRect(
                        color = resolvedShadowColor.copy(alpha = glowAlpha * 0.18f),
                        topLeft = Offset(-outerSpread, yOffset),
                        size = Size(size.width + outerSpread * 2f, size.height + outerSpread * 1.45f),
                        cornerRadius = CornerRadius(cornerPx + outerSpread, cornerPx + outerSpread)
                    )
                    val innerSpread = spreadPx * 0.42f * restingFactor
                    drawRoundRect(
                        color = resolvedShadowColor.copy(alpha = glowAlpha * 0.32f),
                        topLeft = Offset(-innerSpread, -innerSpread * 0.35f),
                        size = Size(size.width + innerSpread * 2f, size.height + innerSpread * 1.25f),
                        cornerRadius = CornerRadius(cornerPx + innerSpread, cornerPx + innerSpread)
                    )
                }
            }
        }
}

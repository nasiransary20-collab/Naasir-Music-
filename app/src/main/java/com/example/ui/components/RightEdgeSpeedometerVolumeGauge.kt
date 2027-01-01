package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppTextFontStyle
import com.example.model.VolumeGaugePosition
import com.example.model.VolumeGaugeSettings
import com.example.model.VolumeGaugeTheme
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Curved Rotating-Dial Speedometer Volume HUD with Direct Touch Drag:
 *
 * 1. Right-Edge Curved Arc Layout & Geometry:
 *    - Flush against the screen edge (default Right bezel), vertically centered.
 *    - Semi-translucent dark OLED capsule bowing inwards from the edge.
 *    - Rotating Radial Calibration Track:
 *      * Circular arc path with tick marks and round step numbers (... 20, 30, 40, 50, 60, 70, 80 ...).
 *      * Dynamic rotation aligns the nearest multiple of 10 under the indicator lens at the focal baseline.
 *    - Magnifier Glass Pill Capsule:
 *      * Fixed rounded-rectangle glass capsule with neon violet glowing border directly on the arc track at the focal baseline.
 *    - Focal Numeric Readout:
 *      * Real-time volume integer in bold glowing amber/peach (#FFD1A4) inside the inner curve.
 *
 * 2. Direct Touch Drag & Gesture Control:
 *    - Vertical drag gestures directly update volume, cancel auto-dismiss timer on touch,
 *      fire haptic ticks on integer change, and restart 2-second debounce timer on release.
 *    - Full synchronization between on-screen touch drag and physical volume keys.
 */
@Composable
fun RightEdgeSpeedometerVolumeGauge(
    visible: Boolean,
    volumeLevel: Float, // 0.0f to 1.0f
    settings: VolumeGaugeSettings,
    onVolumeChange: (Float) -> Unit,
    onTouchHold: () -> Unit = {},
    onTouchRelease: () -> Unit = {},
    modifier: Modifier = Modifier,
    fillScreen: Boolean = true
) {
    val isLeft = settings.position == VolumeGaugePosition.LEFT

    val enterTransition = if (isLeft) {
        slideInHorizontally(initialOffsetX = { -it }) + fadeIn()
    } else {
        slideInHorizontally(initialOffsetX = { it }) + fadeIn()
    }

    val exitTransition = if (isLeft) {
        slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
    } else {
        slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
    }

    val alignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd

    val containerModifier = if (fillScreen) {
        modifier.fillMaxSize()
    } else {
        modifier
    }

    AnimatedVisibility(
        visible = visible,
        enter = enterTransition,
        exit = exitTransition,
        modifier = containerModifier
    ) {
        Box(
            modifier = if (fillScreen) Modifier.fillMaxSize() else Modifier,
            contentAlignment = alignment
        ) {
            if (settings.theme == VolumeGaugeTheme.CASSATE_FADER) {
                CassateVerticalFaderVolumeHud(
                    volumeLevel = volumeLevel.coerceIn(0.0f, 1.0f),
                    settings = settings,
                    onVolumeChange = onVolumeChange,
                    onTouchHold = onTouchHold,
                    onTouchRelease = onTouchRelease
                )
            } else {
                CurvedSpeedometerVolumeHud(
                    volumeLevel = volumeLevel.coerceIn(0.0f, 1.0f),
                    settings = settings,
                    onVolumeChange = onVolumeChange,
                    onTouchHold = onTouchHold,
                    onTouchRelease = onTouchRelease
                )
            }
        }
    }
}

@Composable
private fun CassateVerticalFaderVolumeHud(
    volumeLevel: Float,
    settings: VolumeGaugeSettings,
    onVolumeChange: (Float) -> Unit,
    onTouchHold: () -> Unit,
    onTouchRelease: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val isLeft = settings.position == VolumeGaugePosition.LEFT
    val density = LocalDensity.current

    val clampedFraction = volumeLevel.coerceIn(0f, 1f)
    val volumePercent = (clampedFraction * 100f).coerceIn(0f, 100f)
    val percentageInt = volumePercent.roundToInt()

    val animatedFraction by animateFloatAsState(
        targetValue = clampedFraction,
        animationSpec = tween(durationMillis = 70, easing = LinearEasing),
        label = "cassate_fader_level"
    )

    var lastHapticInt by remember { mutableIntStateOf(percentageInt) }
    var isDragging by remember { androidx.compose.runtime.mutableStateOf(false) }
    var currentVolFraction by remember { mutableFloatStateOf(clampedFraction) }
    if (!isDragging) {
        currentVolFraction = clampedFraction
    }
    val latestOnVolumeChange by androidx.compose.runtime.rememberUpdatedState(onVolumeChange)
    val latestOnTouchHold by androidx.compose.runtime.rememberUpdatedState(onTouchHold)
    val latestOnTouchRelease by androidx.compose.runtime.rememberUpdatedState(onTouchRelease)

    fun checkAndFireHaptic(newInt: Int) {
        if (settings.hapticEnabled && newInt != lastHapticInt) {
            lastHapticInt = newInt
            try {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Throwable) {}
            com.example.util.HapticFeedbackHelper.triggerTick(context)
        }
    }

    val textPaint = remember(density, isLeft) {
        Paint().apply {
            isAntiAlias = true
            textAlign = if (isLeft) Paint.Align.LEFT else Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = with(density) { 10.5.sp.toPx() }
        }
    }

    val hudWidth = 98.dp
    val hudHeight = 296.dp
    val verticalPaddingDp = 32.dp

    val contourShape = if (isLeft) {
        RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 20.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 0.dp, bottomEnd = 0.dp)
    }

    val amberGold = Color(0xFFE5A95E)
    val amberMinor = Color(0xFF9F7744)
    val crimsonRed = Color(0xFFE52822)

    Box(
        modifier = Modifier
            .width(hudWidth)
            .height(hudHeight)
            .testTag("cassate_fader_volume_hud")
            .semantics {
                contentDescription = "Cassate Volume Fader"
                stateDescription = "${percentageInt}%"
            }
            .shadow(
                elevation = 14.dp,
                shape = contourShape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.78f)
            )
            .clip(contourShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF25282D),
                        Color(0xFF1C1E22),
                        Color(0xFF141619)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF7B828C).copy(alpha = 0.75f),
                        Color(0xFF42464D),
                        Color(0xFF23252A)
                    )
                ),
                shape = contourShape
            )
            .pointerInput(Unit) {
                val topPadPx = verticalPaddingDp.toPx()
                val trackSpanPx = (size.height - topPadPx * 2f).coerceAtLeast(1f)
                detectTapGestures(
                    onPress = {
                        latestOnTouchHold()
                        tryAwaitRelease()
                        latestOnTouchRelease()
                    },
                    onTap = { offset ->
                        latestOnTouchHold()
                        val tappedRatio = (1f - ((offset.y - topPadPx) / trackSpanPx)).coerceIn(0f, 1f)
                        val newInt = (tappedRatio * 100f).roundToInt()
                        checkAndFireHaptic(newInt)
                        currentVolFraction = tappedRatio
                        latestOnVolumeChange(tappedRatio)
                        latestOnTouchRelease()
                    }
                )
            }
            .pointerInput(Unit) {
                val topPadPx = verticalPaddingDp.toPx()
                val trackSpanPx = (size.height - topPadPx * 2f).coerceAtLeast(1f)
                detectVerticalDragGestures(
                    onDragStart = {
                        isDragging = true
                        latestOnTouchHold()
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnTouchRelease()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnTouchRelease()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        latestOnTouchHold()
                        val delta = -dragAmount / trackSpanPx
                        val targetVolume = (currentVolFraction + delta).coerceIn(0f, 1f)
                        currentVolFraction = targetVolume
                        val newInt = (targetVolume * 100f).roundToInt()
                        checkAndFireHaptic(newInt)
                        latestOnVolumeChange(targetVolume)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topPad = verticalPaddingDp.toPx()
            val bottomPad = (h - topPad).coerceAtLeast(topPad + 1f)
            val trackSpan = bottomPad - topPad

            // 1. Subtle brushed charcoal horizontal metal grain
            val grainStep = 2.6.dp.toPx()
            var gy = 0f
            var gIdx = 0
            while (gy < h) {
                val alpha = if (gIdx % 3 == 0) 0.035f else 0.015f
                drawLine(
                    color = if (gIdx % 2 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 1.4f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 0.8.dp.toPx()
                )
                gy += grainStep
                gIdx++
            }

            // Key horizontal geometry mirrored cleanly for Left vs Right edge
            val slotCenterX = if (isLeft) w - 69.dp.toPx() else 69.dp.toPx()
            val tickEdgeX = if (isLeft) w - 43.dp.toPx() else 43.dp.toPx()
            val numX = if (isLeft) w - 27.dp.toPx() else 27.dp.toPx()

            val activeCenterY = bottomPad - animatedFraction * trackSpan

            // 2. Subtle warm amber ambient glow halo behind active fader position
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        amberGold.copy(alpha = 0.19f),
                        amberGold.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(slotCenterX, activeCenterY),
                    radius = 44.dp.toPx()
                ),
                radius = 44.dp.toPx(),
                center = Offset(slotCenterX, activeCenterY)
            )

            // 3. Calibrated scale ticks (0..100 in steps of 5) & bold numerals (0, 10..100)
            for (v in 0..100 step 5) {
                val frac = v / 100f
                val y = bottomPad - frac * trackSpan
                val isMajor = v % 10 == 0
                val tickLen = if (isMajor) 11.dp.toPx() else 6.dp.toPx()
                val tickStartX = if (isLeft) tickEdgeX else tickEdgeX - tickLen
                val tickEndX = if (isLeft) tickEdgeX + tickLen else tickEdgeX
                val tickColor = if (isMajor) amberGold else amberMinor
                val tickWidth = if (isMajor) 1.9.dp.toPx() else 1.3.dp.toPx()

                drawLine(
                    color = tickColor,
                    start = Offset(tickStartX, y),
                    end = Offset(tickEndX, y),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val distFromKnob = kotlin.math.abs(y - activeCenterY)
                    val highlightBoost = (1f - (distFromKnob / 28.dp.toPx()).coerceIn(0f, 1f))
                    val inkColor = lerp(amberGold, Color(0xFFFFD8A3), highlightBoost * 0.65f)
                    textPaint.color = android.graphics.Color.argb(
                        (230 + (highlightBoost * 25).roundToInt()).coerceIn(0, 255),
                        (inkColor.red * 255).roundToInt(),
                        (inkColor.green * 255).roundToInt(),
                        (inkColor.blue * 255).roundToInt()
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$v",
                        numX,
                        y + textPaint.textSize * 0.35f,
                        textPaint
                    )
                }
            }

            // 4. Recessed CNC-milled vertical fader channel + top/bottom semi-circular wells
            val wellW = 16.dp.toPx()
            val wellTop = topPad - 17.dp.toPx()
            val wellBot = bottomPad + 17.dp.toPx()
            val wellH = wellBot - wellTop
            val wellRadius = wellW / 2f

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF15171A),
                        Color(0xFF282B31),
                        Color(0xFF33373E),
                        Color(0xFF1D1F23)
                    ),
                    startX = slotCenterX - wellRadius,
                    endX = slotCenterX + wellRadius
                ),
                topLeft = Offset(slotCenterX - wellRadius, wellTop),
                size = Size(wellW, wellH),
                cornerRadius = CornerRadius(wellRadius, wellRadius)
            )
            // Outer machined metallic bevel around recessed well
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.72f),
                        Color(0xFF565B63).copy(alpha = 0.75f)
                    ),
                    startX = slotCenterX - wellRadius,
                    endX = slotCenterX + wellRadius
                ),
                topLeft = Offset(slotCenterX - wellRadius, wellTop),
                size = Size(wellW, wellH),
                cornerRadius = CornerRadius(wellRadius, wellRadius),
                style = Stroke(width = 1.dp.toPx())
            )

            // Deep dark inner vertical slit
            val slitW = 5.4.dp.toPx()
            val slitTop = topPad - 11.dp.toPx()
            val slitBot = bottomPad + 11.dp.toPx()
            val slitH = slitBot - slitTop
            drawRoundRect(
                color = Color(0xFF060708),
                topLeft = Offset(slotCenterX - slitW / 2f, slitTop),
                size = Size(slitW, slitH),
                cornerRadius = CornerRadius(slitW / 2f, slitW / 2f)
            )

            // 5. Realistic 3D Brushed-Silver Ridged Fader Cap with Crimson Center Pointer Line
            val capW = 32.dp.toPx()
            val capH = 52.dp.toPx()
            val capLeft = slotCenterX - capW / 2f
            val capTop = activeCenterY - capH / 2f
            val capCorner = 5.dp.toPx()

            // Cast drop shadow onto panel and track
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.62f),
                topLeft = Offset(capLeft - 1.dp.toPx(), capTop + 3.dp.toPx()),
                size = Size(capW + 2.dp.toPx(), capH + 2.dp.toPx()),
                cornerRadius = CornerRadius(capCorner + 1.dp.toPx(), capCorner + 1.dp.toPx())
            )

            val capPath = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = capLeft,
                        top = capTop,
                        right = capLeft + capW,
                        bottom = capTop + capH,
                        cornerRadius = CornerRadius(capCorner, capCorner)
                    )
                )
            }

            clipPath(capPath) {
                // Base vertical metallic shading: top chamfer highlight -> satin body -> bottom chamfer
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF7B8088),
                            0.08f to Color(0xFFF3F5F7),
                            0.18f to Color(0xFFBCC1C9),
                            0.46f to Color(0xFF9398A1),
                            0.50f to Color(0xFF7E838C),
                            0.54f to Color(0xFFB7BCC4),
                            0.82f to Color(0xFFDFE3E8),
                            0.92f to Color(0xFF8B9098),
                            1.00f to Color(0xFF42464D)
                        ),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH)
                )

                // Subtle horizontal sheen across top/bottom angled facets
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF4A4E55).copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.10f),
                            Color(0xFF3E4248).copy(alpha = 0.55f)
                        ),
                        startX = capLeft,
                        endX = capLeft + capW
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH)
                )

                // Upper & Lower tactile machined ridges (5 grooves above center, 5 below center)
                val ridgeInset = 1.6.dp.toPx()
                val upperStartY = capTop + capH * 0.22f
                val upperEndY = activeCenterY - 4.8.dp.toPx()
                val lowerStartY = activeCenterY + 4.8.dp.toPx()
                val lowerEndY = capTop + capH * 0.78f

                for (i in 0..4) {
                    val ryTop = upperStartY + (upperEndY - upperStartY) * (i / 4f)
                    drawLine(
                        color = Color(0xFF4E535A).copy(alpha = 0.88f),
                        start = Offset(capLeft + ridgeInset, ryTop),
                        end = Offset(capLeft + capW - ridgeInset, ryTop),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(capLeft + ridgeInset, ryTop + 1.0.dp.toPx()),
                        end = Offset(capLeft + capW - ridgeInset, ryTop + 1.0.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx()
                    )

                    val ryBot = lowerStartY + (lowerEndY - lowerStartY) * (i / 4f)
                    drawLine(
                        color = Color(0xFF4E535A).copy(alpha = 0.88f),
                        start = Offset(capLeft + ridgeInset, ryBot),
                        end = Offset(capLeft + capW - ridgeInset, ryBot),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(capLeft + ridgeInset, ryBot + 1.0.dp.toPx()),
                        end = Offset(capLeft + capW - ridgeInset, ryBot + 1.0.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                // Precision Red Indicator Channel right at exact activeCenterY
                val redHalfH = 1.8.dp.toPx()
                drawLine(
                    color = Color(0xFF541010),
                    start = Offset(capLeft, activeCenterY - redHalfH - 0.5.dp.toPx()),
                    end = Offset(capLeft + capW, activeCenterY - redHalfH - 0.5.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFC61D19),
                            crimsonRed,
                            Color(0xFFFF5954),
                            crimsonRed,
                            Color(0xFFAA1410)
                        ),
                        startY = activeCenterY - redHalfH,
                        endY = activeCenterY + redHalfH
                    ),
                    topLeft = Offset(capLeft + 0.5.dp.toPx(), activeCenterY - redHalfH),
                    size = Size(capW - 1.dp.toPx(), redHalfH * 2f)
                )
            }

            // Crisp metallic outer edge bevel on the fader cap
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color(0xFF8B9099).copy(alpha = 0.55f),
                        Color(0xFF282A2F).copy(alpha = 0.85f)
                    ),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capCorner, capCorner),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun CurvedSpeedometerVolumeHud(
    volumeLevel: Float,
    settings: VolumeGaugeSettings,
    onVolumeChange: (Float) -> Unit,
    onTouchHold: () -> Unit,
    onTouchRelease: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val isLeft = settings.position == VolumeGaugePosition.LEFT
    val density = LocalDensity.current

    val volumePercent = (volumeLevel * 100f).coerceIn(0f, 100f)
    val percentageInt = volumePercent.roundToInt()

    // Smooth rotational animation to eliminate flickering or jumping
    val animatedVolume by animateFloatAsState(
        targetValue = volumePercent,
        animationSpec = tween(durationMillis = 80, easing = LinearEasing),
        label = "volume_hud_arc_rotation"
    )

    // Remember last haptic tick integer
    var lastHapticInt by remember { mutableIntStateOf(percentageInt) }
    var currentVolFraction by remember(volumeLevel) { mutableFloatStateOf(volumeLevel) }

    fun checkAndFireHaptic(newInt: Int) {
        if (settings.hapticEnabled && newInt != lastHapticInt) {
            lastHapticInt = newInt
            try {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Throwable) {}
            com.example.util.HapticFeedbackHelper.triggerTick(context)
        }
    }

    val volumeIcon = when {
        percentageInt == 0 -> Icons.Default.VolumeMute
        percentageInt < 50 -> Icons.Default.VolumeDown
        else -> Icons.Default.VolumeUp
    }

    val appTextEdit = LocalAppTextEditSettings.current
    val customFontStyle = AppTextFontStyle.fromIndex(appTextEdit.fontStyleIndex)
    val customTypeface = remember(context, appTextEdit.isEnabled, customFontStyle.fontResId, appTextEdit.isItalic) {
        val loaded = if (appTextEdit.isEnabled && customFontStyle.fontResId != null) {
            try {
                androidx.core.content.res.ResourcesCompat.getFont(context, customFontStyle.fontResId)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
        val base = loaded ?: Typeface.MONOSPACE
        val styleFlag = if (appTextEdit.isEnabled && appTextEdit.isItalic) Typeface.BOLD_ITALIC else Typeface.BOLD
        Typeface.create(base, styleFlag)
    }

    // Pre-create paint for native canvas text rendering
    val textPaint = remember(density, customTypeface) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = customTypeface
            textSize = with(density) { 9.5.sp.toPx() }
        }
    }

    // Dynamic Fitted Dimensions: Ultra-compact container hugging the dial and indicator
    val hudWidth = 106.dp
    val hudHeight = 236.dp

    // Curved Organic Pill Contour:
    // When right-docked: flush against right screen bezel (0dp corners), inner left side curves smoothly
    // following the speedometer arc curvature (radius = half height).
    val contourShape = if (isLeft) {
        RoundedCornerShape(
            topStart = 0.dp,
            bottomStart = 0.dp,
            topEnd = hudHeight / 2,
            bottomEnd = hudHeight / 2
        )
    } else {
        RoundedCornerShape(
            topStart = hudHeight / 2,
            bottomStart = hudHeight / 2,
            topEnd = 0.dp,
            bottomEnd = 0.dp
        )
    }

    val colorScheme = MaterialTheme.colorScheme
    val isLightTheme = colorScheme.background.luminance() > 0.5f
    val isAppMatched = settings.theme == VolumeGaugeTheme.APP_THEME

    val themePrimary = if (isAppMatched) colorScheme.primary else settings.theme.primaryColor
    val themeGlow = if (isAppMatched) colorScheme.secondary else settings.theme.glowColor
    val effectiveGradientColors = if (isAppMatched) {
        listOf(themePrimary, themeGlow)
    } else {
        settings.theme.gradientColors
    }
    val hasMultiStopGradient = !isAppMatched && effectiveGradientColors.size > 2

    fun getThemeColorForValue(value: Float, alpha: Float = 1.0f): Color {
        if (effectiveGradientColors.size <= 1) return themePrimary.copy(alpha = alpha)
        val norm = (value / 100f).coerceIn(0f, 1f) * (effectiveGradientColors.size - 1)
        val idx = norm.toInt().coerceIn(0, effectiveGradientColors.size - 2)
        val fraction = norm - idx
        val c1 = effectiveGradientColors[idx]
        val c2 = effectiveGradientColors[idx + 1]
        return Color(
            red = c1.red + fraction * (c2.red - c1.red),
            green = c1.green + fraction * (c2.green - c1.green),
            blue = c1.blue + fraction * (c2.blue - c1.blue),
            alpha = alpha
        )
    }

    val focalColor = if (hasMultiStopGradient) {
        getThemeColorForValue(animatedVolume, alpha = 1f)
    } else {
        themePrimary
    }

    val focalGlow = if (hasMultiStopGradient) {
        getThemeColorForValue(animatedVolume, alpha = 0.92f)
    } else {
        themeGlow
    }

    // High-contrast ink color for light/dark HUD surfaces (keeps even bright neon presets crisp in Light mode)
    val highContrastAccent = if (isLightTheme && focalColor.luminance() > 0.42f) {
        lerp(focalColor, colorScheme.onSurface, 0.45f)
    } else {
        focalColor
    }

    val hudSurfaceColor = if (isLightTheme) {
        colorScheme.surface.copy(alpha = 0.97f)
    } else {
        colorScheme.surface.copy(alpha = 0.95f)
    }

    // Razor-sharp contour outline stroke synchronized with theme accent
    val contourBorder = BorderStroke(
        width = if (isLightTheme) 1.8.dp else 1.6.dp,
        brush = Brush.verticalGradient(effectiveGradientColors)
    )

    // Dynamic Fitted Speedometer HUD Container
    Box(
        modifier = Modifier
            .width(hudWidth)
            .height(hudHeight)
            .testTag("curved_speedometer_volume_hud")
            .shadow(
                elevation = 12.dp,
                shape = contourShape,
                ambientColor = if (isLightTheme) themePrimary.copy(alpha = 0.25f) else focalGlow.copy(alpha = 0.45f),
                spotColor = if (isLightTheme) themePrimary.copy(alpha = 0.35f) else focalColor.copy(alpha = 0.55f)
            )
            .clip(contourShape)
            .background(hudSurfaceColor)
            .border(border = contourBorder, shape = contourShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onTouchHold()
                        tryAwaitRelease()
                        onTouchRelease()
                    },
                    onTap = { offset ->
                        onTouchHold()
                        // Vertical tap: top = 100%, bottom = 0%
                        val tappedRatio = (1.0f - (offset.y / size.height.toFloat())).coerceIn(0.0f, 1.0f)
                        val newInt = (tappedRatio * 100f).roundToInt()
                        checkAndFireHaptic(newInt)
                        currentVolFraction = tappedRatio
                        onVolumeChange(tappedRatio)
                        onTouchRelease()
                    }
                )
            }
            .pointerInput(Unit) {
                val dragSensitivity = 210.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = {
                        onTouchHold()
                    },
                    onDragEnd = {
                        onTouchRelease()
                    },
                    onDragCancel = {
                        onTouchRelease()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onTouchHold()
                        // Dragging upwards decreases Y offset (negative dragAmount), thus increasing volume
                        val delta = -dragAmount / dragSensitivity
                        val targetVolume = (currentVolFraction + delta).coerceIn(0.0f, 1.0f)
                        currentVolFraction = targetVolume
                        val newInt = (targetVolume * 100f).roundToInt()
                        checkAndFireHaptic(newInt)
                        onVolumeChange(targetVolume)
                    }
                )
            }
    ) {
        // 1. Rotating Radial Calibration Track Canvas (Curved Arc + Ticks + Rotating Step Numbers)
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f

            // Curved Arc Geometry: snug radius and center synchronized with the contour
            val arcRadius = 112.dp.toPx()
            val arcCenterX = if (isLeft) -90.dp.toPx() else w + 90.dp.toPx()

            // Angular step per 10 volume units
            val angleStepRad = 0.145f

            // 1a. Draw clear base arc track guideline
            val baselineAngleSpan = 0.74f
            for (step in -20..20) {
                val th1 = (step / 20f) * baselineAngleSpan
                val th2 = ((step + 1) / 20f) * baselineAngleSpan
                val x1 = if (isLeft) arcCenterX + arcRadius * cos(th1) else arcCenterX - arcRadius * cos(th1)
                val y1 = centerY - arcRadius * sin(th1)
                val x2 = if (isLeft) arcCenterX + arcRadius * cos(th2) else arcCenterX - arcRadius * cos(th2)
                val y2 = centerY - arcRadius * sin(th2)
                drawLine(
                    color = highContrastAccent.copy(alpha = if (isLightTheme) 0.38f else 0.34f),
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // 1b. Draw Tick Marks along the circular arc
            // k ranges from 0 to 100 in steps of 2
            for (k in 0..100 step 2) {
                val theta = (k - animatedVolume) / 10f * angleStepRad

                // Visible range: |theta| <= 0.72 rad
                if (kotlin.math.abs(theta) <= 0.72f) {
                    val fadeFactor = (1.0f - (kotlin.math.abs(theta) / 0.72f).pow(2f)).coerceIn(0.22f, 1.0f)

                    val arcX = if (isLeft) arcCenterX + arcRadius * cos(theta) else arcCenterX - arcRadius * cos(theta)
                    val arcY = centerY - arcRadius * sin(theta)

                    val radialDirX = if (isLeft) cos(theta) else -cos(theta)
                    val radialDirY = -sin(theta)

                    val isMajor = k % 10 == 0
                    val isMedium = k % 5 == 0

                    val tickLength = when {
                        isMajor -> 10.5.dp.toPx()
                        isMedium -> 7.dp.toPx()
                        else -> 4.2.dp.toPx()
                    }

                    val tickStroke = when {
                        isMajor -> 2.2.dp.toPx()
                        isMedium -> 1.5.dp.toPx()
                        else -> 1.1.dp.toPx()
                    }

                    val rawMarkColor = if (hasMultiStopGradient) {
                        getThemeColorForValue(k.toFloat(), alpha = 1f)
                    } else {
                        themePrimary
                    }
                    val markColor = if (isLightTheme && rawMarkColor.luminance() > 0.45f) {
                        lerp(rawMarkColor, colorScheme.onSurface, 0.42f)
                    } else {
                        rawMarkColor
                    }

                    val tickColor = when {
                        isMajor -> markColor.copy(alpha = fadeFactor)
                        isMedium -> (if (hasMultiStopGradient) markColor else themeGlow).let { base ->
                            if (isLightTheme && base.luminance() > 0.45f) lerp(base, colorScheme.onSurface, 0.35f) else base
                        }.copy(alpha = (fadeFactor * 0.92f).coerceIn(0.25f, 1f))
                        else -> colorScheme.onSurfaceVariant.copy(
                            alpha = (fadeFactor * if (isLightTheme) 0.58f else 0.65f).coerceIn(0.18f, 0.75f)
                        )
                    }

                    drawLine(
                        color = tickColor,
                        start = Offset(arcX, arcY),
                        end = Offset(arcX + tickLength * radialDirX, arcY + tickLength * radialDirY),
                        strokeWidth = tickStroke
                    )
                }
            }

            // 1c. Draw Round Step Numbers (... 20, 30, 40, 50, 60, 70, 80 ...)
            // Numbers fit snugly inside ticks, skipping immediate focal center (|theta| < 0.12f)
            for (stepNum in 0..100 step 10) {
                val theta = (stepNum - animatedVolume) / 10f * angleStepRad

                if (kotlin.math.abs(theta) in 0.12f..0.70f) {
                    val fadeFactor = (1.0f - (kotlin.math.abs(theta) / 0.70f).pow(1.6f)).coerceIn(0.32f, 1.0f)

                    // Positioned snugly on the inner radial lane
                    val numberDistance = arcRadius + 18.dp.toPx()
                    val numX = if (isLeft) arcCenterX + numberDistance * cos(theta) else arcCenterX - numberDistance * cos(theta)
                    val numY = centerY - numberDistance * sin(theta)

                    val numColor = when {
                        appTextEdit.isEnabled && appTextEdit.useCustomTextColor -> Color(appTextEdit.textColorHex)
                        hasMultiStopGradient -> {
                            val raw = getThemeColorForValue(stepNum.toFloat(), alpha = 1f)
                            if (isLightTheme && raw.luminance() > 0.45f) lerp(raw, colorScheme.onSurface, 0.48f) else raw
                        }
                        else -> colorScheme.onSurface
                    }

                    val effectiveAlpha = if (appTextEdit.isEnabled) fadeFactor * appTextEdit.opacity else fadeFactor
                    val alphaByte = (effectiveAlpha * 245).roundToInt().coerceIn(60, 245)
                    textPaint.color = android.graphics.Color.argb(
                        alphaByte,
                        (numColor.red * 255).roundToInt(),
                        (numColor.green * 255).roundToInt(),
                        (numColor.blue * 255).roundToInt()
                    )
                    textPaint.isFakeBoldText = true
                    textPaint.textSize = with(density) { 10.sp.toPx() }

                    drawContext.canvas.nativeCanvas.drawText(
                        "$stepNum",
                        numX,
                        numY + textPaint.textSize * 0.35f,
                        textPaint
                    )
                }
            }

            // 1d. Crisp focal baseline indicator needle on the arc with high-contrast dot
            val focalArcX = if (isLeft) arcCenterX + arcRadius else arcCenterX - arcRadius
            val needleLen = 7.dp.toPx()
            val needleStart = if (isLeft) focalArcX + needleLen else focalArcX - needleLen
            drawLine(
                color = highContrastAccent,
                start = Offset(needleStart, centerY),
                end = Offset(focalArcX, centerY),
                strokeWidth = 3.dp.toPx()
            )
            drawCircle(
                color = highContrastAccent,
                radius = 3.6.dp.toPx(),
                center = Offset(focalArcX, centerY)
            )
            drawCircle(
                color = colorScheme.surface,
                radius = 1.4.dp.toPx(),
                center = Offset(focalArcX, centerY)
            )
        }

        // 2. Magnifier Lens Capsule Container with Embedded Real-Time Volume Readout
        // Snug 5dp internal padding from the curved front border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isLeft) (hudWidth - 53.dp) else 5.dp,
                    end = if (isLeft) 5.dp else (hudWidth - 53.dp)
                ),
            contentAlignment = if (isLeft) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Docked Volume Icon & "VOL" label neatly centered just above the theme badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = volumeIcon,
                        contentDescription = "Volume Icon",
                        tint = highContrastAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "VOL",
                        color = highContrastAccent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Magnifier Lens Capsule: solid high-contrast theme badge for instant readability
                val capsuleBorderBrush = if (hasMultiStopGradient) {
                    Brush.horizontalGradient(effectiveGradientColors)
                } else {
                    SolidColor(themeGlow.copy(alpha = 0.65f))
                }

                val capsuleFillBrush = if (hasMultiStopGradient) {
                    Brush.verticalGradient(
                        listOf(
                            colorScheme.surfaceVariant,
                            colorScheme.surfaceContainerHigh
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            focalColor,
                            lerp(focalColor, focalGlow, 0.35f)
                        )
                    )
                }

                val readoutTextColor = if (hasMultiStopGradient) {
                    colorScheme.onSurface
                } else if (focalColor.luminance() > 0.45f) {
                    Color(0xFF04101A)
                } else {
                    Color.White
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 50.dp, height = 34.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(10.dp),
                            ambientColor = focalGlow.copy(alpha = 0.4f),
                            spotColor = focalColor.copy(alpha = 0.45f)
                        )
                        .background(
                            brush = capsuleFillBrush,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .border(1.5.dp, capsuleBorderBrush, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "$percentageInt",
                        color = readoutTextColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = (-0.5).sp
                    )
                }
            }
        }
    }
}

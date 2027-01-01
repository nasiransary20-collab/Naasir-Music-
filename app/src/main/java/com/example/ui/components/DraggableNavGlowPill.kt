package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.NavPillSettings
import com.example.model.NavPillSpringStyle
import com.example.viewmodel.AppTab
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalNavPillSettings = compositionLocalOf { NavPillSettings() }

/**
 * Shared spring-physics draggable glowing pill container for the 4-tab bottom navigation bar.
 * Works across all UI themes (Green Hive, Neon UI, Classic Dark/Light, Neo Light, Walkman, Custom)
 * whenever the bottom navigation bar is visible and [LocalNavPillSettings] is enabled.
 */
@Composable
fun DraggableNavGlowPillContainer(
    tabs: List<AppTab>,
    selectedIndex: Int,
    onSelectTab: (AppTab) -> Unit,
    pillGlowColor: Color,
    pillSecondaryGlowColor: Color = pillGlowColor,
    pillFillColor: Color = pillGlowColor.copy(alpha = 0.18f),
    pillBorderColor: Color = pillGlowColor.copy(alpha = 0.65f),
    horizontalPadding: Dp = 0.dp,
    pillHorizontalInset: Dp = 6.dp,
    pillVerticalInset: Dp = 6.dp,
    cornerRadius: Dp = 18.dp,
    modifier: Modifier = Modifier,
    overrideNavPillSettings: NavPillSettings? = null,
    content: @Composable (dragHoverIndex: Int?) -> Unit
) {
    val navPillSettings = overrideNavPillSettings ?: LocalNavPillSettings.current
    if (!navPillSettings.enabled) {
        Box(modifier = modifier.fillMaxWidth()) {
            content(null)
        }
        return
    }

    val activeStyle = navPillSettings.style
    val (springDamping, springStiffness) = when (activeStyle) {
        NavPillSpringStyle.GLOWING_PILL -> 0.56f to 420f
        NavPillSpringStyle.LIQUID_JELLY -> 0.34f to 300f
        NavPillSpringStyle.MAGNETIC_PLASMA -> 0.72f to 620f
        NavPillSpringStyle.AURORA_SHIMMER -> 0.46f to 360f
        NavPillSpringStyle.CYBER_PULSE_RING -> 0.42f to 480f
    }

    val tabCount = tabs.size.coerceAtLeast(1)
    val maxSlotFloat = (tabCount - 1).toFloat().coerceAtLeast(0f)
    val initialSlot = if (selectedIndex in tabs.indices) selectedIndex.toFloat() else 0f

    val pillProgress = remember(tabCount) { Animatable(initialSlot) }
    val dragBoost = remember { Animatable(0f) }
    val pillAlpha = remember { Animatable(if (selectedIndex in tabs.indices) 1f else 0f) }
    val pulseWave = remember { Animatable(0f) }

    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableStateOf<Int?>(null) }
    var barWidthPx by remember { mutableIntStateOf(0) }
    var barHeightPx by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val currentTabs by rememberUpdatedState(tabs)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentStyle by rememberUpdatedState(activeStyle)
    val horizontalPaddingPx = with(density) { horizontalPadding.toPx() }
    val pillHorizontalInsetPx = with(density) { pillHorizontalInset.toPx() }
    val pillVerticalInsetPx = with(density) { pillVerticalInset.toPx() }

    LaunchedEffect(selectedIndex, isDragging, tabCount, activeStyle) {
        if (!isDragging) {
            if (selectedIndex in tabs.indices) {
                pillAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                launch {
                    pillProgress.animateTo(
                        targetValue = selectedIndex.toFloat(),
                        animationSpec = spring(
                            dampingRatio = springDamping,
                            stiffness = springStiffness
                        )
                    )
                }
                if (activeStyle == NavPillSpringStyle.CYBER_PULSE_RING) {
                    pulseWave.snapTo(0f)
                    pulseWave.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 520)
                    )
                }
            } else {
                pillAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                barWidthPx = size.width
                barHeightPx = size.height
            }
            .pointerInput(tabCount, horizontalPaddingPx, activeStyle) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val usableWidth = (barWidthPx - horizontalPaddingPx * 2f).coerceAtLeast(1f)
                    val slotWidth = usableWidth / tabCount.toFloat()
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var activePointerId = down.id
                    var totalDx = 0f
                    var totalDy = 0f
                    var dragStarted = false
                    var finishedWithUp = false
                    var lastHapticSlot = currentSelectedIndex.takeIf { it in currentTabs.indices } ?: -1

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                                ?: break
                            activePointerId = change.id

                            if (!dragStarted) {
                                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                    break
                                }
                                if (change.isConsumed) {
                                    break
                                }
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                if (abs(totalDy) > viewConfig.touchSlop * 1.4f && abs(totalDy) > abs(totalDx)) {
                                    break
                                }
                                if (abs(totalDx) > viewConfig.touchSlop && abs(totalDx) >= abs(totalDy)) {
                                    dragStarted = true
                                    change.consume()
                                    isDragging = true
                                    val targetSlot = ((change.position.x - horizontalPaddingPx) / slotWidth - 0.5f)
                                        .coerceIn(0f, maxSlotFloat)
                                    val initialHover = targetSlot.roundToInt().coerceIn(0, currentTabs.lastIndex)
                                    dragHoverIndex = initialHover
                                    if (initialHover != lastHapticSlot) {
                                        lastHapticSlot = initialHover
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    scope.launch {
                                        pillAlpha.snapTo(1f)
                                        dragBoost.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.58f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                    scope.launch {
                                        pillProgress.snapTo(targetSlot)
                                    }
                                }
                            } else {
                                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    finishedWithUp = true
                                    break
                                } else {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val slotFloat = ((change.position.x - horizontalPaddingPx) / slotWidth - 0.5f)
                                        .coerceIn(0f, maxSlotFloat)
                                    val hovered = slotFloat.roundToInt().coerceIn(0, currentTabs.lastIndex)
                                    dragHoverIndex = hovered
                                    if (hovered != lastHapticSlot) {
                                        lastHapticSlot = hovered
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (currentStyle == NavPillSpringStyle.CYBER_PULSE_RING) {
                                            scope.launch {
                                                pulseWave.snapTo(0f)
                                                pulseWave.animateTo(1f, tween(380))
                                            }
                                        }
                                    }
                                    scope.launch {
                                        pillProgress.snapTo(slotFloat)
                                    }
                                }
                            }
                        }
                    } finally {
                        if (dragStarted) {
                            val vx = if (finishedWithUp) {
                                velocityTracker.calculateVelocity().x
                            } else {
                                0f
                            }
                            val slotVelocity = (vx / slotWidth).coerceIn(-14f, 14f)
                            val projectedSlot = (pillProgress.value + slotVelocity * 0.085f)
                                .coerceIn(0f, maxSlotFloat)
                            val snappedIndex = projectedSlot.roundToInt().coerceIn(0, currentTabs.lastIndex)

                            isDragging = false
                            dragHoverIndex = null

                            if (snappedIndex != currentSelectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnSelectTab(currentTabs[snappedIndex])
                            }

                            scope.launch {
                                dragBoost.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.52f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            scope.launch {
                                pillProgress.animateTo(
                                    targetValue = snappedIndex.toFloat(),
                                    initialVelocity = slotVelocity,
                                    animationSpec = spring(
                                        dampingRatio = springDamping,
                                        stiffness = springStiffness
                                    )
                                )
                            }
                        }
                    }
                }
            }
    ) {
        val usableWidthPx = (barWidthPx - horizontalPaddingPx * 2f).coerceAtLeast(0f)
        val slotWidthPx = if (tabCount > 0) usableWidthPx / tabCount else 0f
        val pillWidthPx = (slotWidthPx - pillHorizontalInsetPx * 2f).coerceAtLeast(0f)
        val pillHeightPx = (barHeightPx - pillVerticalInsetPx * 2f).coerceAtLeast(0f)

        if (pillWidthPx > 0f && pillHeightPx > 0f) {
            val pillX = horizontalPaddingPx + pillProgress.value * slotWidthPx + pillHorizontalInsetPx
            val pillY = pillVerticalInsetPx
            val boost = dragBoost.value
            val alphaValue = pillAlpha.value.coerceIn(0f, 1f)
            val pillWidthDp = with(density) { pillWidthPx.toDp() }
            val pillHeightDp = with(density) { pillHeightPx.toDp() }
            val absVel = abs(pillProgress.velocity).coerceIn(0f, 8f)
            val auroraHighlight = Color(0xFF00E5FF)

            Box(
                modifier = Modifier
                    .offset { IntOffset(x = pillX.roundToInt(), y = pillY.roundToInt()) }
                    .size(width = pillWidthDp, height = pillHeightDp)
                    .graphicsLayer {
                        when (activeStyle) {
                            NavPillSpringStyle.LIQUID_JELLY -> {
                                val stretch = (absVel * 0.032f).coerceAtMost(0.24f)
                                scaleX = 1f + 0.06f * boost + stretch
                                scaleY = (1f + 0.04f * boost - stretch * 0.45f).coerceAtLeast(0.84f)
                            }
                            NavPillSpringStyle.CYBER_PULSE_RING -> {
                                val scale = 1f + 0.085f * boost
                                scaleX = scale
                                scaleY = scale
                                translationY = -2.dp.toPx() * boost
                            }
                            NavPillSpringStyle.MAGNETIC_PLASMA -> {
                                val scale = 1f + 0.045f * boost
                                scaleX = scale
                                scaleY = scale
                            }
                            else -> {
                                val scale = 1f + 0.065f * boost
                                scaleX = scale
                                scaleY = scale
                            }
                        }
                        alpha = alphaValue
                    }
                    .drawBehind {
                        if (alphaValue <= 0.01f) return@drawBehind
                        val r = when (activeStyle) {
                            NavPillSpringStyle.MAGNETIC_PLASMA -> 14.dp.toPx()
                            NavPillSpringStyle.CYBER_PULSE_RING -> (size.height / 2f)
                            else -> cornerRadius.toPx()
                        }
                        val outerSpread = (10.dp + 7.dp * boost).toPx()
                        val innerSpread = (4.dp + 4.dp * boost).toPx()

                        when (activeStyle) {
                            NavPillSpringStyle.GLOWING_PILL -> {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.0f to pillGlowColor.copy(alpha = 0.34f + 0.24f * boost),
                                            0.55f to pillSecondaryGlowColor.copy(alpha = 0.16f + 0.14f * boost),
                                            1.0f to Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        radius = (size.maxDimension * 0.72f + outerSpread)
                                    ),
                                    radius = size.maxDimension * 0.72f + outerSpread,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            pillGlowColor.copy(alpha = 0.16f + 0.16f * boost),
                                            pillSecondaryGlowColor.copy(alpha = 0.20f + 0.16f * boost),
                                            pillGlowColor.copy(alpha = 0.16f + 0.16f * boost)
                                        )
                                    ),
                                    topLeft = Offset(-outerSpread * 0.35f, -outerSpread * 0.25f),
                                    size = Size(size.width + outerSpread * 0.70f, size.height + outerSpread * 0.50f),
                                    cornerRadius = CornerRadius(r + outerSpread * 0.4f, r + outerSpread * 0.4f)
                                )
                                drawRoundRect(
                                    color = pillGlowColor.copy(alpha = 0.22f + 0.22f * boost),
                                    topLeft = Offset(-innerSpread * 0.45f, -innerSpread * 0.35f),
                                    size = Size(size.width + innerSpread * 0.90f, size.height + innerSpread * 0.70f),
                                    cornerRadius = CornerRadius(r + innerSpread * 0.4f, r + innerSpread * 0.4f)
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            pillFillColor.copy(alpha = (pillFillColor.alpha + 0.14f * boost).coerceAtMost(0.55f)),
                                            pillSecondaryGlowColor.copy(alpha = (pillFillColor.alpha * 0.65f + 0.10f * boost).coerceAtMost(0.45f))
                                        )
                                    ),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            pillBorderColor.copy(alpha = (pillBorderColor.alpha + 0.25f * boost).coerceAtMost(1f)),
                                            pillSecondaryGlowColor.copy(alpha = (pillBorderColor.alpha + 0.25f * boost).coerceAtMost(1f)),
                                            pillBorderColor.copy(alpha = (pillBorderColor.alpha + 0.25f * boost).coerceAtMost(1f))
                                        )
                                    ),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = (1.35.dp + 0.75.dp * boost).toPx())
                                )
                            }

                            NavPillSpringStyle.LIQUID_JELLY -> {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            pillGlowColor.copy(alpha = 0.36f + 0.26f * boost),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = size.maxDimension * 0.78f + outerSpread
                                    ),
                                    radius = size.maxDimension * 0.78f + outerSpread,
                                    center = center
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            pillGlowColor.copy(alpha = 0.32f + 0.18f * boost),
                                            pillSecondaryGlowColor.copy(alpha = 0.18f + 0.14f * boost)
                                        )
                                    ),
                                    cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                                )
                                // Glossy top liquid highlight streak
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.24f + 0.12f * boost),
                                    topLeft = Offset(size.width * 0.14f, 3.dp.toPx()),
                                    size = Size(size.width * 0.72f, size.height * 0.24f),
                                    cornerRadius = CornerRadius(size.height * 0.2f, size.height * 0.2f)
                                )
                                drawRoundRect(
                                    color = pillBorderColor.copy(alpha = (0.78f + 0.20f * boost).coerceAtMost(1f)),
                                    cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }

                            NavPillSpringStyle.MAGNETIC_PLASMA -> {
                                drawRoundRect(
                                    color = pillGlowColor.copy(alpha = 0.18f + 0.22f * boost),
                                    topLeft = Offset(-innerSpread * 0.4f, -innerSpread * 0.3f),
                                    size = Size(size.width + innerSpread * 0.8f, size.height + innerSpread * 0.6f),
                                    cornerRadius = CornerRadius(r + 4.dp.toPx(), r + 4.dp.toPx())
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            pillFillColor.copy(alpha = 0.26f + 0.16f * boost),
                                            Color.Transparent,
                                            pillFillColor.copy(alpha = 0.22f + 0.14f * boost)
                                        )
                                    ),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                // Double plasma rail border + crisp laser bars top & bottom
                                drawRoundRect(
                                    color = pillGlowColor.copy(alpha = 0.85f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                val barInset = size.width * 0.22f
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, pillGlowColor, Color.White, pillGlowColor, Color.Transparent)
                                    ),
                                    start = Offset(barInset, 1.dp.toPx()),
                                    end = Offset(size.width - barInset, 1.dp.toPx()),
                                    strokeWidth = (2.6.dp + 1.dp * boost).toPx()
                                )
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, pillSecondaryGlowColor, Color.White, pillSecondaryGlowColor, Color.Transparent)
                                    ),
                                    start = Offset(barInset, size.height - 1.dp.toPx()),
                                    end = Offset(size.width - barInset, size.height - 1.dp.toPx()),
                                    strokeWidth = (2.2.dp + 1.dp * boost).toPx()
                                )
                            }

                            NavPillSpringStyle.AURORA_SHIMMER -> {
                                val auroraBrush = Brush.linearGradient(
                                    colors = listOf(
                                        pillGlowColor.copy(alpha = 0.38f + 0.18f * boost),
                                        auroraHighlight.copy(alpha = 0.28f + 0.18f * boost),
                                        pillSecondaryGlowColor.copy(alpha = 0.36f + 0.18f * boost)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            pillGlowColor.copy(alpha = 0.22f),
                                            auroraHighlight.copy(alpha = 0.28f),
                                            pillSecondaryGlowColor.copy(alpha = 0.22f)
                                        )
                                    ),
                                    topLeft = Offset(-outerSpread * 0.4f, -outerSpread * 0.3f),
                                    size = Size(size.width + outerSpread * 0.8f, size.height + outerSpread * 0.6f),
                                    cornerRadius = CornerRadius(r + 6.dp.toPx(), r + 6.dp.toPx())
                                )
                                drawRoundRect(
                                    brush = auroraBrush,
                                    cornerRadius = CornerRadius(r, r)
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(pillGlowColor, auroraHighlight, pillSecondaryGlowColor)
                                    ),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = (1.6.dp + 0.7.dp * boost).toPx())
                                )
                            }

                            NavPillSpringStyle.CYBER_PULSE_RING -> {
                                val p = pulseWave.value
                                val ringRadiusExpand = (6.dp.toPx() + 14.dp.toPx() * p)
                                val ringAlpha = ((1f - p) * 0.68f).coerceAtLeast(0.10f)
                                drawRoundRect(
                                    color = pillGlowColor.copy(alpha = ringAlpha),
                                    topLeft = Offset(-ringRadiusExpand * 0.5f, -ringRadiusExpand * 0.35f),
                                    size = Size(size.width + ringRadiusExpand, size.height + ringRadiusExpand * 0.7f),
                                    cornerRadius = CornerRadius(r + ringRadiusExpand * 0.5f, r + ringRadiusExpand * 0.5f),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                                drawRoundRect(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            pillGlowColor.copy(alpha = 0.34f + 0.20f * boost),
                                            pillFillColor.copy(alpha = 0.22f)
                                        ),
                                        center = center,
                                        radius = size.maxDimension * 0.7f
                                    ),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                drawRoundRect(
                                    color = pillBorderColor.copy(alpha = 0.92f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = (1.8.dp + 0.7.dp * boost).toPx())
                                )
                            }
                        }
                    }
                    .testTag("nav_glow_pill")
            )
        }

        content(if (isDragging) dragHoverIndex else null)
    }
}

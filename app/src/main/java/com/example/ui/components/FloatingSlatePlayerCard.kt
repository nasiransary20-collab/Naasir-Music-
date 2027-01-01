package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppButtonStyleSettings
import com.example.model.Song
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Slate Floating Player Card (Proportionally Resizable, Zero-Overlap).
 *
 * Brushed frosted-silver slate chassis encased in a translucent glass bevel rim featuring:
 * - Left matte obsidian circular dial with cyan-to-violet glowing halo ring, `-` / `+` volume controls,
 *   and 9 glowing cyan waveform bars
 * - Top-right dismiss `x` button & bottom-right corner drag-resize grip
 * - Bold dark Song Title & Artist subtitle
 * - Interactive glowing cyan seekbar with cyan orb thumb and two-digit MM:SS timestamps below
 * - 3 raised matte obsidian transport orbs (`<<`, glowing cyan-ringed `||` / Play, `>>`)
 */
@Composable
fun FloatingSlatePlayerCard(
    currentSong: Song?,
    isPlaying: Boolean,
    isPreviewMode: Boolean,
    currentPosMs: Long,
    durationMs: Long,
    volumeFraction: Float,
    buttonStyle: AppButtonStyleSettings,
    rainbowEdgeEnabled: Boolean,
    rainbowAngle: Float,
    borderSizeDp: Float,
    windowOpacity: Float,
    seekBarWavy: Boolean,
    wavePhase: Float,
    waveScale: Float,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStartFastForward: (() -> Unit)? = null,
    onStopFastForward: (() -> Unit)? = null,
    onStartRewind: (() -> Unit)? = null,
    onStopRewind: (() -> Unit)? = null,
    onSeekTo: (Long) -> Unit,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onDragWindow: (Float, Float) -> Unit,
    onResizeDelta: (Float, Float) -> Unit = { _, _ -> },
    onResizeEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeOpacity = windowOpacity.coerceIn(0.20f, 1.0f)

    val rainbowIntColors = remember {
        intArrayOf(
            0xFF4BF6FF.toInt(),
            0xFF8E68FF.toInt(),
            0xFFE25CFF.toInt(),
            0xFF3FD8FF.toInt(),
            0xFF7B61FF.toInt(),
            0xFF4BF6FF.toInt()
        )
    }
    val rainbowPositions = remember { floatArrayOf(0f, 0.2f, 0.42f, 0.65f, 0.84f, 1f) }
    val rainbowMatrix = remember { Matrix() }
    var cachedCardSize by remember { mutableStateOf(Size.Zero) }
    var cachedRainbowShader by remember { mutableStateOf<SweepGradient?>(null) }
    var cachedRainbowBrush by remember { mutableStateOf<ShaderBrush?>(null) }

    var volumeToastTick by remember { mutableIntStateOf(0) }
    var showVolumeBadge by remember { mutableStateOf(false) }

    LaunchedEffect(volumeToastTick) {
        if (volumeToastTick > 0) {
            showVolumeBadge = true
            delay(1300L)
            showVolumeBadge = false
        }
    }

    val currentDensity = LocalDensity.current
    val boundedDensity = remember(currentDensity) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.08f)
        )
    }

    CompositionLocalProvider(LocalDensity provides boundedDensity) {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val baseW = 352f
            val baseH = 196f
            val s = minOf(maxWidth / baseW.dp, maxHeight / baseH.dp).coerceIn(0.65f, 1.45f)

            val outerCorner = (30f * s).dp
            val innerCorner = (25f * s).dp
            val outerShape = RoundedCornerShape(outerCorner)
            val innerPlateShape = RoundedCornerShape(innerCorner)

            Box(
                modifier = Modifier
                    .size((baseW * s).dp, (baseH * s).dp)
                    .alpha(safeOpacity)
                    .shadow(
                        elevation = (14f * s).dp,
                        shape = outerShape,
                        ambientColor = Color(0xFF151922).copy(alpha = 0.65f),
                        spotColor = Color(0xFF0A0D12).copy(alpha = 0.72f)
                    )
                    .clip(outerShape)
                    // Outer thick translucent frosted-glass rim bezel
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFF1F5FB).copy(alpha = 0.90f),
                                Color(0xFFC8D0DC).copy(alpha = 0.82f),
                                Color(0xFF8C96A7).copy(alpha = 0.86f)
                            ),
                            start = Offset.Zero,
                            end = Offset(720f * s, 460f * s)
                        )
                    )
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            if (!change.isConsumed) {
                                change.consume()
                                onDragWindow(dragAmount.x, dragAmount.y)
                            }
                        }
                    }
                    .testTag("floating_desktop_player_overlay")
            ) {
                // Specular outer glass edge & optional Rainbow Edge Lighting
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 4f || size.height <= 4f) return@Canvas
                    val cornerPx = outerCorner.toPx()

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.86f),
                                Color.Transparent,
                                Color(0xFF3E4656).copy(alpha = 0.34f)
                            )
                        ),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = (1.8f * s).dp.toPx())
                    )

                    if (rainbowEdgeEnabled) {
                        try {
                            if (cachedRainbowShader == null || cachedCardSize != size) {
                                val shader = SweepGradient(center.x, center.y, rainbowIntColors, rainbowPositions)
                                cachedRainbowShader = shader
                                cachedRainbowBrush = ShaderBrush(shader)
                                cachedCardSize = size
                            }
                            val sweepShader = cachedRainbowShader
                            val brush = cachedRainbowBrush
                            if (sweepShader != null && brush != null) {
                                rainbowMatrix.setRotate(rainbowAngle, center.x, center.y)
                                sweepShader.setLocalMatrix(rainbowMatrix)
                                drawRoundRect(
                                    brush = brush,
                                    size = size,
                                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                                    style = Stroke(width = (borderSizeDp.coerceIn(1.5f, 8.0f) * s).dp.toPx() * 0.55f)
                                )
                            }
                        } catch (_: Throwable) {}
                    }
                }

                // Inner Brushed Satin Silver Slate Faceplate
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((5f * s).dp)
                        .clip(innerPlateShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFE0E6F0),
                                    Color(0xFFCBD2DE),
                                    Color(0xFFB5BECA),
                                    Color(0xFF9EA8B8)
                                ),
                                start = Offset.Zero,
                                end = Offset(700f * s, 440f * s)
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.58f), Color.Transparent),
                                    center = Offset(size.width * 0.24f, size.height * 0.14f),
                                    radius = size.width * 0.55f
                                ),
                                radius = size.width * 0.55f,
                                center = Offset(size.width * 0.24f, size.height * 0.14f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF6B7484).copy(alpha = 0.28f), Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.88f),
                                    radius = size.width * 0.50f
                                ),
                                radius = size.width * 0.50f,
                                center = Offset(size.width * 0.90f, size.height * 0.88f)
                            )
                        }
                        .border(
                            width = (1f * s).dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.78f),
                                    Color(0xFFB8C2D1).copy(alpha = 0.45f),
                                    Color(0xFF6E7786).copy(alpha = 0.45f)
                                )
                            ),
                            shape = innerPlateShape
                        )
                ) {
                    // Top-Right Dismiss "x" Button (strictly bounded in top-right clear slot)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = (6f * s).dp, end = (7f * s).dp)
                            .size((24f * s).dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("floating_player_btn_dismiss"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Floating Player",
                            tint = Color(0xFF3E4654),
                            modifier = Modifier.size((15f * s).dp)
                        )
                    }

                    // Bottom-Right Corner Resize Grip Handle (strictly clear of >> orb)
                    FloatingResizeCornerHandle(
                        uiScale = s,
                        isLightSurface = true,
                        accentColor = Color(0xFF28CBE2),
                        onResizeDelta = onResizeDelta,
                        onResizeEnd = onResizeEnd,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = (7f * s).dp, bottom = (6f * s).dp)
                    )

                    // Main Horizontal Hardware Layout: [Left Obsidian Waveform Dial] | [Right Track Info + Seekbar + 3 Orbs]
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = (14f * s).dp,
                                end = (16f * s).dp,
                                top = (12f * s).dp,
                                bottom = (12f * s).dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT: Matte Obsidian Circular Dial with Cyan-Violet Halo, - / + Volume Zones, & 9 Cyan Bars
                        SlateWaveformDial(
                            uiScale = s,
                            isPlaying = isPlaying,
                            wavePhase = wavePhase,
                            volumeFraction = volumeFraction,
                            showVolumeBadge = showVolumeBadge,
                            onVolumeDown = {
                                volumeToastTick++
                                onVolumeDown()
                            },
                            onVolumeUp = {
                                volumeToastTick++
                                onVolumeUp()
                            },
                            onCenterClick = onOpenApp,
                            modifier = Modifier.size((126f * s).dp)
                        )

                        Spacer(modifier = Modifier.width((12f * s).dp))

                        // RIGHT: Title & Artist / Seekbar & MM:SS / 3 Matte Obsidian Transport Orbs
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top Block: Song Title & Artist Subtitle (with explicit right clearance for X button)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = (4f * s).dp, end = (26f * s).dp)
                                    .clickable(onClick = onOpenApp)
                            ) {
                                val displayTitle = remember(currentSong?.id, currentSong?.title) {
                                    currentSong?.title?.takeIf { it.isNotBlank() } ?: "Pathfinder"
                                }
                                val displayArtist = remember(currentSong?.id, currentSong?.artist) {
                                    currentSong?.artist?.takeIf {
                                        it.isNotBlank() &&
                                            !it.equals("<unknown>", ignoreCase = true) &&
                                            !it.equals("Unknown Artist", ignoreCase = true)
                                    } ?: "Darkside"
                                }

                                AutoScrollText(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = (18f * s).sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3f * s).sp
                                    ),
                                    color = Color(0xFF171B24),
                                    enabled = isPlaying || isPreviewMode,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height((1f * s).dp))
                                Text(
                                    text = displayArtist,
                                    fontSize = (12f * s).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF474F5E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Middle Block: Glowing Cyan Seekbar + MM:SS Timestamps Beneath
                            SlateFloatingSeekSection(
                                uiScale = s,
                                currentSong = currentSong,
                                currentPosMs = currentPosMs,
                                durationMs = durationMs,
                                seekBarWavy = seekBarWavy,
                                wavePhase = wavePhase,
                                waveScale = waveScale,
                                onSeekTo = onSeekTo
                            )

                            // Bottom Block: 3 Matte Obsidian Transport Orbs (<<  ||  >>)
                            // Right padding ensures >> never enters BottomEnd resize handle zone
                            val orbShape: Shape = if (buttonStyle.isEnabled) buttonStyle.resolveOrbShape() else CircleShape
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = (14f * s).dp, bottom = (2f * s).dp),
                                horizontalArrangement = Arrangement.spacedBy((12f * s).dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SlateObsidianOrb(
                                    uiScale = s,
                                    sizeDp = (38f * s).dp,
                                    shape = orbShape,
                                    hasCyanHalo = false,
                                    testTag = "floating_btn_previous",
                                    onClick = onPrevious,
                                    onHoldStart = onStartRewind,
                                    onHoldEnd = onStopRewind
                                ) {
                                    SlateDoubleChevronIcon(
                                        uiScale = s,
                                        pointRight = false,
                                        tint = Color(0xFFD0D8E4),
                                        modifier = Modifier.size((15f * s).dp)
                                    )
                                }

                                SlateObsidianOrb(
                                    uiScale = s,
                                    sizeDp = (48f * s).dp,
                                    shape = orbShape,
                                    hasCyanHalo = true,
                                    testTag = "floating_btn_play_pause",
                                    onClick = onTogglePlayPause
                                ) {
                                    if (isPlaying) {
                                        Canvas(modifier = Modifier.size((16f * s).dp)) {
                                            val barW = (4.4f * s).dp.toPx()
                                            val barH = size.height * 0.86f
                                            val gap = (3.6f * s).dp.toPx()
                                            val leftX = size.width / 2f - barW - gap / 2f
                                            val rightX = size.width / 2f + gap / 2f
                                            val topY = (size.height - barH) / 2f
                                            val corner = (1.5f * s).dp.toPx()
                                            val cyanBrush = Brush.verticalGradient(
                                                listOf(Color(0xFF75FAFF), Color(0xFF28CFE6), Color(0xFF179AB3))
                                            )
                                            drawRoundRect(
                                                brush = cyanBrush,
                                                topLeft = Offset(leftX, topY),
                                                size = Size(barW, barH),
                                                cornerRadius = CornerRadius(corner, corner)
                                            )
                                            drawRoundRect(
                                                brush = cyanBrush,
                                                topLeft = Offset(rightX, topY),
                                                size = Size(barW, barH),
                                                cornerRadius = CornerRadius(corner, corner)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color(0xFF5BF5FF),
                                            modifier = Modifier.size((23f * s).dp)
                                        )
                                    }
                                }

                                SlateObsidianOrb(
                                    uiScale = s,
                                    sizeDp = (38f * s).dp,
                                    shape = orbShape,
                                    hasCyanHalo = false,
                                    testTag = "floating_btn_next",
                                    onClick = onNext,
                                    onHoldStart = onStartFastForward,
                                    onHoldEnd = onStopFastForward
                                ) {
                                    SlateDoubleChevronIcon(
                                        uiScale = s,
                                        pointRight = true,
                                        tint = Color(0xFFD0D8E4),
                                        modifier = Modifier.size((15f * s).dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlateWaveformDial(
    uiScale: Float,
    isPlaying: Boolean,
    wavePhase: Float,
    volumeFraction: Float,
    showVolumeBadge: Boolean,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cyanVioletRingBrush = remember {
        Brush.sweepGradient(
            0.00f to Color(0xFF9E70FF),
            0.14f to Color(0xFFA76EFF),
            0.26f to Color(0xFF5A98FF),
            0.38f to Color(0xFF2FE2FF),
            0.52f to Color(0xFF66FAFF),
            0.66f to Color(0xFF39E6FF),
            0.78f to Color(0xFF7B8BFF),
            0.90f to Color(0xFF9F70FF),
            1.00f to Color(0xFF9E70FF)
        )
    }

    Box(
        modifier = modifier
            .drawBehind {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color(0xFFE7EEF8).copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = Offset(cx - r * 0.24f, cy - r * 0.24f),
                        radius = r * 1.28f
                    ),
                    radius = r * 1.28f,
                    center = Offset(cx - r * 0.24f, cy - r * 0.24f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1F2430).copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx + r * 0.20f, cy + r * 0.22f),
                        radius = r * 1.22f
                    ),
                    radius = r * 1.22f,
                    center = Offset(cx + r * 0.20f, cy + r * 0.22f)
                )

                drawCircle(
                    brush = cyanVioletRingBrush,
                    radius = r * 0.90f,
                    center = Offset(cx, cy),
                    alpha = 0.36f,
                    style = Stroke(width = (7.5f * uiScale).dp.toPx())
                )

                drawCircle(
                    brush = cyanVioletRingBrush,
                    radius = r * 0.89f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2.6f * uiScale).dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((108f * uiScale).dp)
                .shadow(
                    elevation = (10f * uiScale).dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF12161E),
                    spotColor = Color(0xFF0A0D12)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF272C37),
                            Color(0xFF171B23),
                            Color(0xFF0F1218)
                        )
                    )
                )
                .border(
                    width = (1f * uiScale).dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFF4D5668).copy(alpha = 0.72f),
                            Color(0xFF1E232D),
                            Color(0xFF6B5EE0).copy(alpha = 0.42f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF33E4FA).copy(alpha = if (isPlaying) 0.20f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = w * 0.38f
                    ),
                    radius = w * 0.38f,
                    center = Offset(cx, cy)
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.055f),
                    radius = w * 0.44f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (0.9f * uiScale).dp.toPx())
                )

                val markStroke = (1.5f * uiScale).dp.toPx()
                val markArm = (3.1f * uiScale).dp.toPx()
                val markColor = Color(0xFFBAC5D6)
                val leftX = w * 0.135f
                drawLine(
                    color = markColor,
                    start = Offset(leftX - markArm, cy),
                    end = Offset(leftX + markArm, cy),
                    strokeWidth = markStroke,
                    cap = StrokeCap.Round
                )

                val rightX = w * 0.865f
                drawLine(
                    color = markColor,
                    start = Offset(rightX - markArm, cy),
                    end = Offset(rightX + markArm, cy),
                    strokeWidth = markStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = markColor,
                    start = Offset(rightX, cy - markArm),
                    end = Offset(rightX, cy + markArm),
                    strokeWidth = markStroke,
                    cap = StrokeCap.Round
                )

                val baseHeights = floatArrayOf(0.14f, 0.36f, 0.66f, 0.98f, 0.42f, 0.78f, 0.50f, 0.30f, 0.14f)
                val barCount = baseHeights.size
                val barW = (2.5f * uiScale).dp.toPx()
                val barGap = (2.6f * uiScale).dp.toPx()
                val totalW = barCount * barW + (barCount - 1) * barGap
                val startX = cx - totalW / 2f
                val maxBarH = h * 0.34f
                val minBarH = (2.8f * uiScale).dp.toPx()
                val barBrush = Brush.verticalGradient(
                    listOf(Color(0xFF7CFAFF), Color(0xFF2DD3EA), Color(0xFF1591AB))
                )

                baseHeights.forEachIndexed { idx, baseFrac ->
                    val animFrac = if (isPlaying) {
                        val ripple = 0.82f + 0.22f * sin(wavePhase * 1.4f + idx * 0.85f)
                        (baseFrac * ripple).coerceIn(0.12f, 1.0f)
                    } else {
                        baseFrac
                    }
                    val bh = (maxBarH * animFrac).coerceAtLeast(minBarH)
                    val bx = startX + idx * (barW + barGap)
                    val by = cy - bh / 2f
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(bx, by),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width((32f * uiScale).dp)
                        .fillMaxHeight()
                        .clickable(onClick = onVolumeDown)
                        .testTag("floating_btn_volume_down")
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onCenterClick)
                        .testTag("floating_player_disc_thumb")
                )
                Box(
                    modifier = Modifier
                        .width((32f * uiScale).dp)
                        .fillMaxHeight()
                        .clickable(onClick = onVolumeUp)
                        .testTag("floating_btn_volume_up")
                )
            }

            AnimatedVisibility(
                visible = showVolumeBadge,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (9f * uiScale).dp)
            ) {
                val pct = (volumeFraction.coerceIn(0f, 1f) * 100f).roundToInt()
                val pillCorner = (8f * uiScale).dp
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(pillCorner))
                        .background(Color(0xFF10141C).copy(alpha = 0.86f))
                        .border((0.7f * uiScale).dp, Color(0xFF4BE8FA).copy(alpha = 0.55f), RoundedCornerShape(pillCorner))
                        .padding(horizontal = (6f * uiScale).dp, vertical = (1f * uiScale).dp)
                ) {
                    Text(
                        text = "$pct%",
                        color = Color(0xFF7AF8FF),
                        fontSize = (9.5f * uiScale).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SlateFloatingSeekSection(
    uiScale: Float,
    currentSong: Song?,
    currentPosMs: Long,
    durationMs: Long,
    seekBarWavy: Boolean,
    wavePhase: Float,
    waveScale: Float,
    onSeekTo: (Long) -> Unit
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val activeFraction = when {
        isScrubbing -> scrubFraction
        currentSong == null && currentPosMs == 0L -> 0.52f
        else -> (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val displayPosMs = when {
        isScrubbing -> (scrubFraction * safeDuration).toLong()
        currentSong == null && currentPosMs == 0L -> 114_000L
        else -> currentPosMs
    }
    val displayDurationMs = if (currentSong == null && durationMs <= 1L) 225_000L else safeDuration

    val wavePath = remember { Path() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height((16f * uiScale).dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        if (size.width <= 0) return@detectTapGestures
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekTo((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (size.width <= 0) return@detectDragGestures
                            isScrubbing = true
                            scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDrag = { change, _ ->
                            if (size.width <= 0) return@detectDragGestures
                            change.consume()
                            scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekTo((scrubFraction * safeDuration).toLong())
                        },
                        onDragEnd = {
                            onSeekTo((scrubFraction * safeDuration).toLong())
                            isScrubbing = false
                        },
                        onDragCancel = { isScrubbing = false }
                    )
                }
                .testTag("floating_player_seekbar")
        ) {
            val cy = size.height / 2f
            val barW = size.width
            if (barW <= 4f) return@Canvas

            val trackStroke = (2.8f * uiScale).dp.toPx()
            val activeW = (barW * activeFraction).coerceIn(0f, barW)

            drawLine(
                color = Color(0xFF6B7382).copy(alpha = 0.72f),
                start = Offset(0f, cy),
                end = Offset(barW, cy),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )

            if (activeW > 2f) {
                val cyanTrackBrush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF174F63), Color(0xFF28CBE2), Color(0xFF7AF9FF)),
                    startX = 0f,
                    endX = activeW.coerceAtLeast(16f)
                )
                val amp = (1.8f * uiScale).dp.toPx() * waveScale
                if (seekBarWavy && amp > 0.25f && activeW > 8f) {
                    val wl = (14f * uiScale).dp.toPx()
                    val step = (1.5f * uiScale).dp.toPx().coerceAtLeast(1f)
                    val twoPi = (2.0 * PI).toFloat()
                    wavePath.reset()
                    var x = 0f
                    var first = true
                    while (true) {
                        val cx = x.coerceAtMost(activeW)
                        val y = cy + amp * sin((cx / wl) * twoPi - wavePhase)
                        if (first) {
                            wavePath.moveTo(cx, y)
                            first = false
                        } else {
                            wavePath.lineTo(cx, y)
                        }
                        if (cx >= activeW) break
                        x += step
                    }
                    drawPath(
                        path = wavePath,
                        color = Color(0xFF39E8FF).copy(alpha = 0.26f),
                        style = Stroke(width = trackStroke * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = wavePath,
                        brush = cyanTrackBrush,
                        style = Stroke(width = trackStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                } else {
                    drawLine(
                        color = Color(0xFF39E8FF).copy(alpha = 0.28f),
                        start = Offset(0f, cy),
                        end = Offset(activeW, cy),
                        strokeWidth = trackStroke * 2.1f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = cyanTrackBrush,
                        start = Offset(0f, cy),
                        end = Offset(activeW, cy),
                        strokeWidth = trackStroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            val thumbR = (5f * uiScale).dp.toPx()
            val thumbX = activeW.coerceIn(thumbR, barW - thumbR)
            drawCircle(
                color = Color(0xFF4CF4FF).copy(alpha = 0.42f),
                radius = thumbR + (2.6f * uiScale).dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFC4FEFF), Color(0xFF42E6FA), Color(0xFF19AAC2)),
                    center = Offset(thumbX - (1.1f * uiScale).dp.toPx(), cy - (1.1f * uiScale).dp.toPx())
                ),
                radius = thumbR,
                center = Offset(thumbX, cy)
            )
        }

        Spacer(modifier = Modifier.height((2f * uiScale).dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatSlateTwoDigitTime(displayPosMs),
                fontSize = (11f * uiScale).sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF444C5B)
            )
            Text(
                text = formatSlateTwoDigitTime(displayDurationMs),
                fontSize = (11f * uiScale).sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF444C5B)
            )
        }
    }
}

@Composable
private fun SlateObsidianOrb(
    uiScale: Float,
    sizeDp: Dp,
    shape: Shape,
    hasCyanHalo: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .drawBehind {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.Transparent
                        ),
                        center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                        radius = r * 1.45f
                    ),
                    radius = r * 1.45f,
                    center = Offset(cx - r * 0.28f, cy - r * 0.28f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF191D26).copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx + r * 0.24f, cy + r * 0.26f),
                        radius = r * 1.38f
                    ),
                    radius = r * 1.38f,
                    center = Offset(cx + r * 0.24f, cy + r * 0.26f)
                )

                if (hasCyanHalo) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF45F2FF).copy(alpha = 0.56f),
                                Color(0xFF28D0E8).copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = r * 1.36f
                        ),
                        radius = r * 1.36f,
                        center = Offset(cx, cy)
                    )
                }
            }
            .shadow(
                elevation = ((if (hasCyanHalo) 10f else 6f) * uiScale).dp,
                shape = shape,
                ambientColor = if (hasCyanHalo) Color(0xFF39E8FF) else Color(0xFF171B24),
                spotColor = Color(0xFF0E1117)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF292F3B),
                        Color(0xFF181C24),
                        Color(0xFF101319)
                    )
                )
            )
            .border(
                width = ((if (hasCyanHalo) 1.8f else 1f) * uiScale).dp,
                brush = if (hasCyanHalo) {
                    Brush.linearGradient(
                        listOf(Color(0xFF7DFBFF), Color(0xFF2AD2E8), Color(0xFF69F6FF))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF515A6C).copy(alpha = 0.72f),
                            Color(0xFF1E232D),
                            Color(0xFF0D1016)
                        )
                    )
                },
                shape = shape
            )
            .then(
                if (onHoldStart != null && onHoldEnd != null) {
                    Modifier.holdableTransportGesture(
                        onClick = onClick,
                        onHoldStart = onHoldStart,
                        onHoldEnd = onHoldEnd
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SlateDoubleChevronIcon(
    uiScale: Float,
    pointRight: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val triW = w * 0.42f
        val halfH = h * 0.34f
        val cy = h / 2f
        val stroke = Stroke(width = (1.35f * uiScale).dp.toPx().coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun drawTriangle(leftEdgeX: Float, rightEdgeX: Float) {
            val path = Path().apply {
                if (pointRight) {
                    moveTo(leftEdgeX, cy - halfH)
                    lineTo(rightEdgeX, cy)
                    lineTo(leftEdgeX, cy + halfH)
                    close()
                } else {
                    moveTo(rightEdgeX, cy - halfH)
                    lineTo(leftEdgeX, cy)
                    lineTo(rightEdgeX, cy + halfH)
                    close()
                }
            }
            drawPath(path = path, color = tint, style = stroke)
        }

        val firstLeft = w * 0.08f
        val secondLeft = w * 0.48f
        drawTriangle(firstLeft, firstLeft + triW)
        drawTriangle(secondLeft, secondLeft + triW)
    }
}

private fun formatSlateTwoDigitTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

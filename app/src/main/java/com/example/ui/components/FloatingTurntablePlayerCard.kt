package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppButtonStyleSettings
import com.example.model.FloatingPlayerAppearance
import com.example.model.Song
import com.example.util.AppImageLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile Hardware Turntable Vinyl Pill Floating Player Card (Proportionally Resizable, Zero-Overlap).
 * Features:
 * - Stadium pill brushed metallic chassis (signature Blush Pearl hardware finish or synced preset colors)
 * - Spinning grooved black vinyl platter with coral center label / album art & animated metallic tonearm
 * - Track Artist / Title + 4 raised 3D circular transport buttons (<<, Play/Pause, >>, Queue List)
 * - Inline mini queue picker toggled by the Queue List button
 * - Live "Duration: mm:ss / mm:ss" with interactive scrubbable groove track
 * - Curved right-end volume arc slider with glowing red active track & chrome speaker knob
 * - Corner drag-resize handle tucked cleanly at BottomEnd outside the pill arc
 */
@Composable
fun FloatingTurntablePlayerCard(
    currentSong: Song?,
    playlist: List<Song>,
    isPlaying: Boolean,
    isPreviewMode: Boolean,
    discAngle: Float,
    currentPosMs: Long,
    durationMs: Long,
    volumeFraction: Float,
    appearance: FloatingPlayerAppearance,
    buttonStyle: AppButtonStyleSettings,
    useClassicBlushPearl: Boolean,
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
    onSelectQueueSong: (Song) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onDragWindow: (Float, Float) -> Unit,
    onResizeDelta: (Float, Float) -> Unit = { _, _ -> },
    onResizeEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(percent = 50)
    val safeOpacity = windowOpacity.coerceIn(0.20f, 1.0f)

    // Signature Blush Pearl hardware palette vs Theme-Synced / Preset-tinted palette
    val chassisTop = if (useClassicBlushPearl) Color(0xFFF3EBEB) else Color(appearance.cardBgTopHex)
    val chassisMid = if (useClassicBlushPearl) Color(0xFFE0CECF) else Color(appearance.cardBgTopHex).copy(alpha = 0.94f)
    val chassisBottom = if (useClassicBlushPearl) Color(0xFFCBB4B6) else Color(appearance.cardBgBottomHex)
    val isLightChassis = useClassicBlushPearl || appearance.isLightSurface

    val primaryInk = if (useClassicBlushPearl) Color(0xFF1A1617) else Color(appearance.titleColorHex)
    val secondaryInk = if (useClassicBlushPearl) Color(0xFF403638) else Color(appearance.subtitleColorHex)
    val crimsonAccent = if (useClassicBlushPearl) Color(0xFFCB4A52) else Color(appearance.accentPrimaryHex)
    val crimsonDark = if (useClassicBlushPearl) Color(0xFFA6343C) else Color(appearance.accentSecondaryHex)
    val arcActiveColor = if (useClassicBlushPearl) Color(0xFFFF3B30) else Color(appearance.accentPrimaryHex)
    val arcTrackColor = if (isLightChassis) Color(0xFF1D1A1B) else Color.White.copy(alpha = 0.28f)
    val vinylLabelColor = if (useClassicBlushPearl) Color(0xFFE96873) else Color(appearance.accentPrimaryHex)

    val rainbowIntColors = remember {
        intArrayOf(
            0xFFFF0055.toInt(),
            0xFFFF7700.toInt(),
            0xFFFFEE00.toInt(),
            0xFF00FF66.toInt(),
            0xFF00E5FF.toInt(),
            0xFF0066FF.toInt(),
            0xFF9900FF.toInt(),
            0xFFFF0055.toInt()
        )
    }
    val rainbowPositions = remember { floatArrayOf(0f, 0.14f, 0.28f, 0.42f, 0.57f, 0.71f, 0.85f, 1f) }
    val rainbowMatrix = remember { Matrix() }
    var cachedCardSize by remember { mutableStateOf(Size.Zero) }
    var cachedRainbowShader by remember { mutableStateOf<SweepGradient?>(null) }
    var cachedRainbowBrush by remember { mutableStateOf<ShaderBrush?>(null) }

    var showQueueView by remember { mutableStateOf(false) }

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
            val baseW = 344f
            val baseH = 124f
            val s = minOf(maxWidth / baseW.dp, maxHeight / baseH.dp).coerceIn(0.65f, 1.45f)

            Box(
                modifier = Modifier
                    .size((baseW * s).dp, (baseH * s).dp)
                    .alpha(safeOpacity)
            ) {
                // Clipped Stadium Pill Chassis
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = (10f * s).dp,
                            shape = pillShape,
                            ambientColor = Color.Black.copy(alpha = 0.55f),
                            spotColor = Color.Black.copy(alpha = 0.65f)
                        )
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(chassisTop, chassisMid, chassisBottom)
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
                    // 1. Metallic specular bevel rim & optional dynamic Rainbow Edge Lighting
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (size.width <= 2f || size.height <= 2f) return@Canvas
                        val radiusPx = size.height / 2f

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isLightChassis) 0.78f else 0.28f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f)
                                )
                            ),
                            size = size,
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = (1.6f * s).dp.toPx())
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
                                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                                        style = Stroke(width = (borderSizeDp.coerceIn(1f, 12f) * s).dp.toPx())
                                    )
                                }
                            } catch (_: Throwable) {}
                        } else {
                            val rimColor = if (useClassicBlushPearl) {
                                Color.White.copy(alpha = 0.65f)
                            } else {
                                Color(appearance.borderColorHex).copy(alpha = appearance.borderAlpha.coerceIn(0.15f, 0.9f))
                            }
                            drawRoundRect(
                                color = rimColor,
                                size = size,
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = Stroke(width = (1.3f * s).dp.toPx())
                            )
                        }
                    }

                    // 2. Main 3-Zone Turntable Pill Row: [Vinyl Platter + Tonearm] | [Title + 4 Buttons + Duration] | [Curved Volume Arc]
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = (10f * s).dp,
                                end = (6f * s).dp,
                                top = (6f * s).dp,
                                bottom = (6f * s).dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT: Vinyl Turntable Platter + Animated Tonearm
                        VinylTurntablePlatter(
                            uiScale = s,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            discAngle = discAngle,
                            vinylLabelColor = vinylLabelColor,
                            isLightChassis = isLightChassis,
                            onClick = onOpenApp,
                            modifier = Modifier
                                .size((104f * s).dp)
                                .testTag("floating_player_disc_thumb")
                        )

                        Spacer(modifier = Modifier.width((6f * s).dp))

                        // CENTER: Title / 4 Raised Buttons (or Mini Queue) / Duration & Scrub Groove
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = (2f * s).dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top Row: "Artist / Song Title" + tiny discrete close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displayTitle = remember(currentSong?.id, currentSong?.title, currentSong?.artist) {
                                    if (currentSong == null) {
                                        "Queen / Hammer to Fall"
                                    } else {
                                        val cleanArtist = currentSong.artist.takeIf {
                                            it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                                        }
                                        if (cleanArtist != null) "$cleanArtist / ${currentSong.title}" else currentSong.title
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onOpenApp)
                                ) {
                                    AutoScrollText(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = (13.5f * s).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2f * s).sp
                                        ),
                                        color = primaryInk,
                                        enabled = isPlaying || isPreviewMode,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.width((4f * s).dp))

                                Box(
                                    modifier = Modifier
                                        .size((20f * s).dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isLightChassis) Color.Black.copy(alpha = 0.08f)
                                            else Color.White.copy(alpha = 0.12f)
                                        )
                                        .clickable(onClick = onDismiss)
                                        .testTag("floating_player_btn_dismiss"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Floating Player",
                                        tint = secondaryInk,
                                        modifier = Modifier.size((12f * s).dp)
                                    )
                                }
                            }

                            // Middle Zone: 4 Tactile 3D Round Buttons OR Mini Queue Switcher
                            AnimatedContent(
                                targetState = showQueueView,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
                                label = "floating_center_mode",
                                modifier = Modifier.fillMaxWidth()
                            ) { queueOpen ->
                                if (!queueOpen) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = (2f * s).dp),
                                        horizontalArrangement = Arrangement.spacedBy((6f * s).dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TurntableHardwareButton(
                                            uiScale = s,
                                            sizeDp = (34f * s).dp,
                                            isPrimary = false,
                                            isActive = false,
                                            useClassicBlushPearl = useClassicBlushPearl,
                                            primaryColor = crimsonAccent,
                                            secondaryColor = crimsonDark,
                                            isLightChassis = isLightChassis,
                                            buttonStyle = buttonStyle,
                                            testTag = "floating_btn_previous",
                                            onClick = onPrevious,
                                            onHoldStart = onStartRewind,
                                            onHoldEnd = onStopRewind
                                        ) { tint ->
                                            Icon(
                                                imageVector = Icons.Default.FastRewind,
                                                contentDescription = "Previous Track",
                                                tint = tint,
                                                modifier = Modifier.size((16f * s).dp)
                                            )
                                        }

                                        TurntableHardwareButton(
                                            uiScale = s,
                                            sizeDp = (35f * s).dp,
                                            isPrimary = true,
                                            isActive = true,
                                            useClassicBlushPearl = useClassicBlushPearl,
                                            primaryColor = crimsonAccent,
                                            secondaryColor = crimsonDark,
                                            isLightChassis = isLightChassis,
                                            buttonStyle = buttonStyle,
                                            testTag = "floating_btn_play_pause",
                                            onClick = onTogglePlayPause
                                        ) { tint ->
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = tint,
                                                modifier = Modifier.size((18f * s).dp)
                                            )
                                        }

                                        TurntableHardwareButton(
                                            uiScale = s,
                                            sizeDp = (34f * s).dp,
                                            isPrimary = false,
                                            isActive = false,
                                            useClassicBlushPearl = useClassicBlushPearl,
                                            primaryColor = crimsonAccent,
                                            secondaryColor = crimsonDark,
                                            isLightChassis = isLightChassis,
                                            buttonStyle = buttonStyle,
                                            testTag = "floating_btn_next",
                                            onClick = onNext,
                                            onHoldStart = onStartFastForward,
                                            onHoldEnd = onStopFastForward
                                        ) { tint ->
                                            Icon(
                                                imageVector = Icons.Default.FastForward,
                                                contentDescription = "Next Track",
                                                tint = tint,
                                                modifier = Modifier.size((16f * s).dp)
                                            )
                                        }

                                        TurntableHardwareButton(
                                            uiScale = s,
                                            sizeDp = (34f * s).dp,
                                            isPrimary = false,
                                            isActive = showQueueView,
                                            useClassicBlushPearl = useClassicBlushPearl,
                                            primaryColor = crimsonAccent,
                                            secondaryColor = crimsonDark,
                                            isLightChassis = isLightChassis,
                                            buttonStyle = buttonStyle,
                                            testTag = "floating_btn_queue",
                                            onClick = { showQueueView = true }
                                        ) { tint ->
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                                contentDescription = "Track Queue",
                                                tint = tint,
                                                modifier = Modifier.size((16f * s).dp)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((40f * s).dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (playlist.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onOpenApp() },
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = "Tap to open music library",
                                                    fontSize = (10.5f * s).sp,
                                                    color = secondaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .testTag("floating_inline_queue_list")
                                            ) {
                                                itemsIndexed(playlist.take(12)) { _, song ->
                                                    val isCurrent = currentSong?.id == song.id
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape((6f * s).dp))
                                                            .background(
                                                                if (isCurrent) crimsonAccent.copy(alpha = 0.16f)
                                                                else Color.Transparent
                                                            )
                                                            .clickable {
                                                                onSelectQueueSong(song)
                                                                showQueueView = false
                                                            }
                                                            .padding(horizontal = (5f * s).dp, vertical = (2f * s).dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isCurrent) "▶ ${song.title}" else song.title,
                                                            fontSize = (10.5f * s).sp,
                                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isCurrent) crimsonAccent else primaryInk,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width((6f * s).dp))
                                        TurntableHardwareButton(
                                            uiScale = s,
                                            sizeDp = (30f * s).dp,
                                            isPrimary = true,
                                            isActive = true,
                                            useClassicBlushPearl = useClassicBlushPearl,
                                            primaryColor = crimsonAccent,
                                            secondaryColor = crimsonDark,
                                            isLightChassis = isLightChassis,
                                            buttonStyle = buttonStyle,
                                            testTag = "floating_btn_queue_back",
                                            onClick = { showQueueView = false }
                                        ) { tint ->
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                                contentDescription = "Back to Turntable Controls",
                                                tint = tint,
                                                modifier = Modifier.size((14f * s).dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom Row: "Duration: 1:45 / 4:28" + subtle interactive scrub groove
                            var isScrubbing by remember { mutableStateOf(false) }
                            var scrubFraction by remember { mutableFloatStateOf(0f) }
                            val activeFraction = if (isScrubbing) {
                                scrubFraction
                            } else {
                                (currentPosMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                            }
                            val displayPosMs = if (isScrubbing) {
                                (scrubFraction * durationMs).toLong()
                            } else {
                                currentPosMs
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (currentSong == null && currentPosMs == 0L) {
                                        "Duration: 1:45 / 4:28"
                                    } else {
                                        "Duration: ${formatTurntableTime(displayPosMs)} / ${formatTurntableTime(durationMs)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primaryInk.copy(alpha = 0.88f),
                                    fontSize = (10.8f * s).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height((3f * s).dp))

                                val floatWavePath = remember { Path() }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((10f * s).dp)
                                        .pointerInput(durationMs) {
                                            detectTapGestures { offset ->
                                                if (size.width <= 0) return@detectTapGestures
                                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                onSeekTo((frac * durationMs).toLong())
                                            }
                                        }
                                        .pointerInput(durationMs) {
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
                                                    onSeekTo((scrubFraction * durationMs).toLong())
                                                },
                                                onDragEnd = {
                                                    onSeekTo((scrubFraction * durationMs).toLong())
                                                    isScrubbing = false
                                                },
                                                onDragCancel = { isScrubbing = false }
                                            )
                                        }
                                        .testTag("floating_player_seekbar")
                                ) {
                                    val yCenter = size.height / 2f
                                    val barWidth = size.width
                                    if (barWidth <= 2f) return@Canvas
                                    val trackStroke = (2.4f * s).dp.toPx()
                                    val activeW = (barWidth * activeFraction).coerceIn(0f, barWidth)

                                    drawLine(
                                        color = secondaryInk.copy(alpha = 0.24f),
                                        start = Offset(0f, yCenter),
                                        end = Offset(barWidth, yCenter),
                                        strokeWidth = trackStroke,
                                        cap = StrokeCap.Round
                                    )

                                    if (activeW > 1f) {
                                        val amp = (1.9f * s).dp.toPx() * waveScale
                                        if (seekBarWavy && amp > 0.2f && activeW > 6f) {
                                            val wl = (14f * s).dp.toPx()
                                            val step = (1.5f * s).dp.toPx().coerceAtLeast(1f)
                                            val twoPi = (2.0 * PI).toFloat()
                                            floatWavePath.reset()
                                            var x = 0f
                                            var first = true
                                            while (true) {
                                                val cx = x.coerceAtMost(activeW)
                                                val y = yCenter + amp * sin((cx / wl) * twoPi - wavePhase)
                                                if (first) {
                                                    floatWavePath.moveTo(cx, y)
                                                    first = false
                                                } else {
                                                    floatWavePath.lineTo(cx, y)
                                                }
                                                if (cx >= activeW) break
                                                x += step
                                            }
                                            drawPath(
                                                path = floatWavePath,
                                                brush = Brush.horizontalGradient(listOf(crimsonDark, crimsonAccent)),
                                                style = Stroke(width = trackStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        } else {
                                            drawLine(
                                                brush = Brush.horizontalGradient(listOf(crimsonDark, crimsonAccent)),
                                                start = Offset(0f, yCenter),
                                                end = Offset(activeW, yCenter),
                                                strokeWidth = trackStroke,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    val thumbR = (3.2f * s).dp.toPx()
                                    drawCircle(
                                        color = crimsonAccent,
                                        radius = thumbR,
                                        center = Offset(activeW.coerceIn(thumbR, barWidth - thumbR), yCenter)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width((2f * s).dp))

                        // RIGHT: Curved Arc Volume Slider with Circular Chrome Speaker Knob
                        CurvedArcVolumeSlider(
                            uiScale = s,
                            volumeFraction = volumeFraction,
                            activeArcColor = arcActiveColor,
                            trackArcColor = arcTrackColor,
                            isLightChassis = isLightChassis,
                            onVolumeChange = onVolumeChange,
                            modifier = Modifier
                                .width((48f * s).dp)
                                .fillMaxHeight()
                                .testTag("floating_player_volume_arc")
                        )
                    }
                }

                // Corner drag-resize grip tucked cleanly in the outer BottomEnd corner outside the pill curve
                FloatingResizeCornerHandle(
                    uiScale = s,
                    isLightSurface = isLightChassis,
                    accentColor = crimsonAccent,
                    onResizeDelta = onResizeDelta,
                    onResizeEnd = onResizeEnd,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = (1f * s).dp, bottom = (1f * s).dp)
                )
            }
        }
    }
}

@Composable
private fun VinylTurntablePlatter(
    uiScale: Float,
    currentSong: Song?,
    isPlaying: Boolean,
    discAngle: Float,
    vinylLabelColor: Color,
    isLightChassis: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tonearmSwing by animateFloatAsState(
        targetValue = if (isPlaying) 0f else -17f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "tonearm_swing"
    )

    Box(
        modifier = modifier.clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        // Spinning Vinyl Platter
        Box(
            modifier = Modifier
                .size((94f * uiScale).dp)
                .padding((2f * uiScale).dp)
                .shadow((4f * uiScale).dp, CircleShape)
                .clip(CircleShape)
                .background(if (isLightChassis) Color(0xFF42393B) else Color(0xFF282D38))
                .padding((2.5f * uiScale).dp)
                .clip(CircleShape)
                .background(Color(0xFF101012))
                .rotate(discAngle),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.minDimension <= 2f) return@Canvas
                val r = size.minDimension / 2f
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.12f to Color.White.copy(alpha = 0.13f),
                        0.24f to Color.Transparent,
                        0.60f to Color.Transparent,
                        0.72f to Color.White.copy(alpha = 0.10f),
                        0.84f to Color.Transparent
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true
                )
                for (i in 1..7) {
                    val frac = 0.43f + i * 0.072f
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFF2B2A2E) else Color(0xFF1D1C20),
                        radius = r * frac,
                        center = center,
                        style = Stroke(width = (0.9f * uiScale).dp.toPx())
                    )
                }
            }

            var artLoaded by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
            var artFailed by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
            val hasArt = currentSong?.albumArtUri != null && !artFailed

            Box(
                modifier = Modifier
                    .size((34f * uiScale).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(vinylLabelColor.copy(alpha = 0.96f), vinylLabelColor.copy(alpha = 0.78f))
                        )
                    )
                    .border((1.2f * uiScale).dp, Color.White.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (hasArt) {
                    val context = LocalContext.current
                    val loader = remember(context) { AppImageLoader.get(context) }
                    val request = remember(context, currentSong?.id, currentSong?.albumArtUri) {
                        ImageRequest.Builder(context)
                            .data(currentSong?.albumArtUri)
                            .size(96, 96)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        imageLoader = loader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding((2f * uiScale).dp)
                            .clip(CircleShape),
                        onSuccess = { res ->
                            if (res.result.drawable.intrinsicWidth > 4) artLoaded = true else artFailed = true
                        },
                        onError = {
                            artLoaded = false
                            artFailed = true
                        }
                    )
                }

                if (!artLoaded) {
                    Box(
                        modifier = Modifier
                            .size((20f * uiScale).dp)
                            .border((0.7f * uiScale).dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size((6f * uiScale).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171516))
                        .border((0.8f * uiScale).dp, Color.White.copy(alpha = 0.6f), CircleShape)
                )
            }
        }

        // Sleek Chrome Tonearm & Pivot Assembly overlaid at top-right of platter (100% proportional)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 2f) return@Canvas
            val w = size.width
            val h = size.height
            val pivot = Offset(w * 0.87f, h * 0.23f)

            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = w * 0.10f,
                center = pivot + Offset((1f * uiScale).dp.toPx(), (1.5f * uiScale).dp.toPx())
            )
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFF9EA4AA), Color(0xFF5D6268))
                ),
                radius = w * 0.09f,
                center = pivot
            )
            drawCircle(
                color = Color(0xFF2B2C30),
                radius = w * 0.062f,
                center = pivot,
                style = Stroke(width = (1.1f * uiScale).dp.toPx())
            )

            rotate(degrees = tonearmSwing, pivot = pivot) {
                val tailTip = Offset(pivot.x + w * 0.075f, pivot.y - h * 0.095f)
                val elbow = Offset(pivot.x - w * 0.095f, pivot.y + h * 0.32f)
                val needleTip = Offset(pivot.x - w * 0.26f, pivot.y + h * 0.415f)

                val shadowPath = Path().apply {
                    moveTo(tailTip.x + (1.5f * uiScale).dp.toPx(), tailTip.y + (2f * uiScale).dp.toPx())
                    lineTo(pivot.x + (1.5f * uiScale).dp.toPx(), pivot.y + (2f * uiScale).dp.toPx())
                    quadraticTo(
                        pivot.x - w * 0.02f,
                        pivot.y + h * 0.21f,
                        elbow.x + (1.5f * uiScale).dp.toPx(),
                        elbow.y + (2f * uiScale).dp.toPx()
                    )
                    lineTo(needleTip.x + (1.5f * uiScale).dp.toPx(), needleTip.y + (2f * uiScale).dp.toPx())
                }
                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = 0.26f),
                    style = Stroke(width = (3.2f * uiScale).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val armPath = Path().apply {
                    moveTo(tailTip.x, tailTip.y)
                    lineTo(pivot.x, pivot.y)
                    quadraticTo(
                        pivot.x - w * 0.038f,
                        pivot.y + h * 0.19f,
                        elbow.x,
                        elbow.y
                    )
                    lineTo(needleTip.x, needleTip.y)
                }
                drawPath(
                    path = armPath,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFF4F6F8), Color(0xFFB1B6BC), Color(0xFF6B7076))
                    ),
                    style = Stroke(width = (2.6f * uiScale).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                drawLine(
                    color = Color(0xFF3E4247),
                    start = elbow,
                    end = needleTip,
                    strokeWidth = (4.8f * uiScale).dp.toPx(),
                    cap = StrokeCap.Butt
                )
                drawCircle(
                    color = Color(0xFFE9EAEC),
                    radius = (1.8f * uiScale).dp.toPx(),
                    center = needleTip
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFF8C9197)),
                    center = pivot
                ),
                radius = w * 0.04f,
                center = pivot
            )
        }
    }
}

@Composable
private fun TurntableHardwareButton(
    uiScale: Float,
    sizeDp: Dp,
    isPrimary: Boolean,
    isActive: Boolean,
    useClassicBlushPearl: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    isLightChassis: Boolean,
    buttonStyle: AppButtonStyleSettings,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    content: @Composable (Color) -> Unit
) {
    val isSyncedStyle = !useClassicBlushPearl && buttonStyle.isEnabled
    val shape = if (isSyncedStyle) buttonStyle.resolveOrbShape() else CircleShape

    val fillBrush = when {
        isPrimary && isSyncedStyle -> buttonStyle.resolveBackgroundBrush(
            primaryFallback = primaryColor,
            secondaryFallback = secondaryColor,
            surfaceColor = primaryColor
        )
        isPrimary -> Brush.verticalGradient(
            listOf(primaryColor.copy(alpha = 0.98f), secondaryColor)
        )
        useClassicBlushPearl -> Brush.verticalGradient(
            listOf(Color(0xFFB4B9BF), Color(0xFF949AA1))
        )
        isActive -> Brush.verticalGradient(
            listOf(primaryColor.copy(alpha = 0.30f), secondaryColor.copy(alpha = 0.22f))
        )
        isLightChassis -> Brush.verticalGradient(
            listOf(Color(0xFFD6DCE5), Color(0xFFB7C0CD))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xFF323949), Color(0xFF202633))
        )
    }

    val iconTint = when {
        isPrimary -> Color.White
        useClassicBlushPearl -> if (isActive) primaryColor else Color(0xFF171517)
        isActive -> primaryColor
        isLightChassis -> Color(0xFF1A1E29)
        else -> Color(0xFFF3F6FC)
    }

    Box(
        modifier = Modifier
            .size(sizeDp)
            .shadow(
                elevation = ((if (isPrimary) 5f else 3f) * uiScale).dp,
                shape = shape,
                ambientColor = if (isPrimary) primaryColor.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color(0xFF6A6F76).copy(alpha = 0.55f)
                    )
                )
            )
            .padding((2f * uiScale).dp)
            .clip(shape)
            .background(fillBrush)
            .border(
                width = (0.8f * uiScale).dp,
                color = Color.White.copy(alpha = if (isPrimary) 0.55f else 0.72f),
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
        content(iconTint)
    }
}

@Composable
private fun CurvedArcVolumeSlider(
    uiScale: Float,
    volumeFraction: Float,
    activeArcColor: Color,
    trackArcColor: Color,
    isLightChassis: Boolean,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedVolume = volumeFraction.coerceIn(0f, 1f)
    val density = LocalDensity.current

    val bottomAngleDeg = 68f
    val topAngleDeg = -68f
    val totalSweepDeg = bottomAngleDeg - topAngleDeg
    val knobAngleDeg = bottomAngleDeg - clampedVolume * totalSweepDeg

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.height <= 4) return@detectTapGestures
                    val topPad = size.height * 0.14f
                    val botPad = size.height * 0.86f
                    val frac = 1f - ((offset.y - topPad) / (botPad - topPad)).coerceIn(0f, 1f)
                    onVolumeChange(frac)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    if (size.height <= 4) return@detectDragGestures
                    change.consume()
                    val topPad = size.height * 0.14f
                    val botPad = size.height * 0.86f
                    val frac = 1f - ((change.position.y - topPad) / (botPad - topPad)).coerceIn(0f, 1f)
                    onVolumeChange(frac)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        var boxW by remember { mutableFloatStateOf(0f) }
        var boxH by remember { mutableFloatStateOf(0f) }

        Canvas(modifier = Modifier.fillMaxSize()) {
            boxW = size.width
            boxH = size.height
            if (size.width <= 4f || size.height <= 4f) return@Canvas

            val arcRadius = (size.height * 0.43f).coerceAtLeast((14f * uiScale).dp.toPx())
            val arcCenter = Offset(x = size.width * 0.62f - arcRadius * 0.78f, y = size.height * 0.5f)
            val arcTopLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            val topSpan = (knobAngleDeg - topAngleDeg).coerceAtLeast(0f)
            if (topSpan > 0.5f) {
                drawArc(
                    color = trackArcColor,
                    startAngle = topAngleDeg,
                    sweepAngle = topSpan,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = (2.6f * uiScale).dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val bottomSpan = (bottomAngleDeg - knobAngleDeg).coerceAtLeast(0f)
            if (bottomSpan > 0.5f) {
                drawArc(
                    color = activeArcColor.copy(alpha = 0.34f),
                    startAngle = knobAngleDeg,
                    sweepAngle = bottomSpan,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = (5.8f * uiScale).dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = activeArcColor,
                    startAngle = knobAngleDeg,
                    sweepAngle = bottomSpan,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = (2.8f * uiScale).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (boxW > 4f && boxH > 4f) {
            val arcRadiusPx = (boxH * 0.43f).coerceAtLeast(with(density) { (14f * uiScale).dp.toPx() })
            val arcCenterX = boxW * 0.62f - arcRadiusPx * 0.78f
            val arcCenterY = boxH * 0.5f
            val rad = (knobAngleDeg * PI / 180.0)
            val knobSizeDp = (20f * uiScale).dp
            val knobHalfPx = with(density) { knobSizeDp.toPx() / 2f }
            val knobX = (arcCenterX + arcRadiusPx * cos(rad).toFloat() - knobHalfPx).roundToInt()
            val knobY = (arcCenterY + arcRadiusPx * sin(rad).toFloat() - knobHalfPx).roundToInt()

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(knobX, knobY) }
                    .size(knobSizeDp)
                    .shadow((3f * uiScale).dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (isLightChassis) listOf(Color(0xFFC2C6CC), Color(0xFF8C9299))
                            else listOf(Color(0xFF4B5565), Color(0xFF28303D))
                        )
                    )
                    .border((1f * uiScale).dp, Color.White.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (clampedVolume <= 0.02f) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = "Volume",
                    tint = if (isLightChassis) Color(0xFF171517) else Color.White,
                    modifier = Modifier.size((11.5f * uiScale).dp)
                )
            }
        }
    }
}

private fun formatTurntableTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

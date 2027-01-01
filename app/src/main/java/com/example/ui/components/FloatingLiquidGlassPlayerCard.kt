package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppButtonStyleSettings
import com.example.model.FloatingPlayerAppearance
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.util.AppImageLoader
import kotlin.math.PI
import kotlin.math.sin

/**
 * Liquid Glass Floating Player Card (Proportionally Resizable, Zero-Overlap).
 *
 * Sculpted translucent droplet-glass body with:
 * - Protruding top-centered rounded-square album art framed in iridescent crystal glass
 * - Left waveform / queue crystal orb & right favorite heart crystal orb flanking Song Title & Artist
 * - Cyan-to-magenta gradient seekbar with pearl glass thumb (or compact inline queue switcher)
 * - 5-orb 3D glass transport dock with glowing violet-magenta Play/Pause sphere nestled in the lower cradle
 * - Optional rotating Rainbow Edge Lighting following the sculpted droplet perimeter
 * - Corner drag-resize grip cleanly positioned along the lower-right glass rim
 */
@Composable
fun FloatingLiquidGlassPlayerCard(
    currentSong: Song?,
    playlist: List<Song>,
    isPlaying: Boolean,
    isPreviewMode: Boolean,
    currentPosMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    appearance: FloatingPlayerAppearance,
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
    onSelectQueueSong: (Song) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onDragWindow: (Float, Float) -> Unit,
    onResizeDelta: (Float, Float) -> Unit = { _, _ -> },
    onResizeEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeOpacity = windowOpacity.coerceIn(0.20f, 1.0f)

    // Signature Liquid Glass translucent iridescent colors
    val primaryInk = Color(0xFF10101C)
    val secondaryInk = Color(0xFF7751C8)
    val timestampInk = Color(0xFF4B4E6E)
    val iconDeepInk = Color(0xFF332D58)
    val cyanGlow = Color(0xFF3FD8FF)
    val violetGlow = Color(0xFF934CFF)
    val magentaGlow = Color(0xFFE74CD4)

    val rainbowIntColors = remember {
        intArrayOf(
            0xFF3FD8FF.toInt(),
            0xFF934CFF.toInt(),
            0xFFE74CD4.toInt(),
            0xFFFF5E9A.toInt(),
            0xFF64E8FF.toInt(),
            0xFF8B5CF6.toInt(),
            0xFF3FD8FF.toInt()
        )
    }
    val rainbowPositions = remember { floatArrayOf(0f, 0.16f, 0.34f, 0.50f, 0.68f, 0.84f, 1f) }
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
            val baseW = 352f
            val baseH = 234f
            val s = minOf(maxWidth / baseW.dp, maxHeight / baseH.dp).coerceIn(0.65f, 1.45f)

            Box(
                modifier = Modifier
                    .size((baseW * s).dp, (baseH * s).dp)
                    .alpha(safeOpacity)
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
                // 1. Sculpted Liquid Glass Droplet Cloud Body + Iridescent Refractions + Bubbles
                val liquidPath = remember { Path() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 8f || h <= 8f) return@Canvas

                    buildLiquidGlassPath(liquidPath, w, h)

                    for (layer in 1..3) {
                        drawPath(
                            path = liquidPath,
                            color = Color(0xFF422C78).copy(alpha = 0.08f / layer),
                            style = Stroke(width = (layer * 4.5f * s).dp.toPx(), join = StrokeJoin.Round)
                        )
                    }

                    clipPath(liquidPath) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color(0xFFF6F9FF).copy(alpha = 0.86f),
                                0.45f to Color(0xFFF0ECFD).copy(alpha = 0.82f),
                                1.0f to Color(0xFFE5EDF9).copy(alpha = 0.88f)
                            )
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF69ECFF).copy(alpha = 0.42f),
                                    Color(0xFF9C7DFF).copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.08f, h * 0.62f),
                                radius = w * 0.34f
                            ),
                            radius = w * 0.34f,
                            center = Offset(w * 0.08f, h * 0.62f)
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF27BFF).copy(alpha = 0.38f),
                                    Color(0xFF72DFFF).copy(alpha = 0.20f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.92f, h * 0.60f),
                                radius = w * 0.34f
                            ),
                            radius = w * 0.34f,
                            center = Offset(w * 0.92f, h * 0.60f)
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.24f, h * 0.34f),
                                radius = w * 0.28f
                            ),
                            radius = w * 0.28f,
                            center = Offset(w * 0.24f, h * 0.34f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF7CF4FF).copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.78f, h * 0.37f),
                                radius = w * 0.22f
                            ),
                            radius = w * 0.22f,
                            center = Offset(w * 0.78f, h * 0.37f)
                        )

                        drawGlassBubble(
                            uiScale = s,
                            center = Offset(w * 0.085f, h * 0.74f),
                            radius = (5.0f * s).dp.toPx()
                        )
                        drawGlassBubble(
                            uiScale = s,
                            center = Offset(w * 0.060f, h * 0.695f),
                            radius = (2.0f * s).dp.toPx()
                        )
                        drawGlassBubble(
                            uiScale = s,
                            center = Offset(w * 0.892f, h * 0.525f),
                            radius = (7.2f * s).dp.toPx()
                        )
                        drawGlassBubble(
                            uiScale = s,
                            center = Offset(w * 0.902f, h * 0.585f),
                            radius = (1.9f * s).dp.toPx()
                        )
                        drawGlassBubble(
                            uiScale = s,
                            center = Offset(w * 0.935f, h * 0.610f),
                            radius = (2.6f * s).dp.toPx()
                        )

                        drawPath(
                            path = liquidPath,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color.White.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.85f)
                                )
                            ),
                            style = Stroke(width = (3.2f * s).dp.toPx(), join = StrokeJoin.Round)
                        )
                    }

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
                                drawPath(
                                    path = liquidPath,
                                    brush = brush,
                                    style = Stroke(
                                        width = (borderSizeDp.coerceIn(1.5f, 8.0f) * s).dp.toPx() * 0.55f,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        } catch (_: Throwable) {}
                    } else {
                        drawPath(
                            path = liquidPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF7CE8FF).copy(alpha = 0.85f),
                                    Color(0xFFB388FF).copy(alpha = 0.78f),
                                    Color(0xFFF37FE0).copy(alpha = 0.82f),
                                    Color(0xFF83DBFF).copy(alpha = 0.85f)
                                ),
                                start = Offset.Zero,
                                end = Offset(w, h)
                            ),
                            style = Stroke(width = (1.8f * s).dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
                }

                // 2. Top Protruding Crystal-Framed Square Album Art
                LiquidGlassAlbumArt(
                    uiScale = s,
                    currentSong = currentSong,
                    onClick = onOpenApp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (4f * s).dp)
                        .size((78f * s).dp)
                        .testTag("floating_player_disc_thumb")
                )

                // 3. Minimize / Dismiss Button centered between Album Art and Heart orb
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = (70f * s).dp, y = (72f * s).dp)
                        .size((20f * s).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.78f))
                        .border((0.9f * s).dp, Color(0xFFB5A9E8).copy(alpha = 0.72f), CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("floating_player_btn_dismiss"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Minimize Floating Player",
                        tint = timestampInk,
                        modifier = Modifier.size((11f * s).dp)
                    )
                }

                // 4. Corner Drag-Resize Grip positioned along lower-right wing lip outside the 36dp dock
                FloatingResizeCornerHandle(
                    uiScale = s,
                    isLightSurface = true,
                    accentColor = violetGlow,
                    onResizeDelta = onResizeDelta,
                    onResizeEnd = onResizeEnd,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = (12f * s).dp, bottom = (6f * s).dp)
                )

                // 5. Main Foreground Stack safely inset inside the Liquid Cloud Body
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = (36f * s).dp,
                            end = (36f * s).dp,
                            top = (92f * s).dp,
                            bottom = (20f * s).dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Row A: Left Waveform Queue Orb | Song Title + Artist | Right Heart Orb
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (4f * s).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (34f * s).dp,
                            isActive = showQueueView,
                            accentColor = violetGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_queue",
                            onClick = { showQueueView = !showQueueView }
                        ) {
                            Canvas(modifier = Modifier.size((18f * s).dp)) {
                                val barW = (1.9f * s).dp.toPx()
                                val gap = (size.width - barW * 5f) / 4f
                                val heights = floatArrayOf(0.32f, 0.74f, 0.94f, 0.56f, 0.36f)
                                val waveBrush = Brush.verticalGradient(listOf(violetGlow, magentaGlow))
                                heights.forEachIndexed { idx, frac ->
                                    val bh = size.height * frac
                                    val x = idx * (barW + gap)
                                    val y = (size.height - bh) / 2f
                                    drawRoundRect(
                                        brush = waveBrush,
                                        topLeft = Offset(x, y),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = (8f * s).dp)
                                .clickable(onClick = onOpenApp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val displayTitle = remember(currentSong?.id, currentSong?.title) {
                                currentSong?.title?.takeIf { it.isNotBlank() } ?: "Aurora Whispers"
                            }
                            val displayArtist = remember(currentSong?.id, currentSong?.artist) {
                                currentSong?.artist?.takeIf {
                                    it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                                } ?: "Ethereal Sound"
                            }

                            AutoScrollText(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = (15f * s).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3f * s).sp
                                ),
                                color = primaryInk,
                                enabled = isPlaying || isPreviewMode,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height((1f * s).dp))
                            Text(
                                text = displayArtist,
                                fontSize = (11.5f * s).sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (34f * s).dp,
                            isActive = isFavorite,
                            accentColor = magentaGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_favorite",
                            onClick = onToggleFavorite
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove Favorite" else "Add Favorite",
                                tint = if (isFavorite) Color(0xFFA84BFF) else Color(0xFF9362E6),
                                modifier = Modifier.size((17f * s).dp)
                            )
                        }
                    }

                    // Row B: Gradient Seekbar with timestamps OR Inline Queue Switcher
                    AnimatedContent(
                        targetState = showQueueView,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
                        label = "liquid_glass_mid_mode",
                        modifier = Modifier.fillMaxWidth()
                    ) { queueOpen ->
                        if (!queueOpen) {
                            var isScrubbing by remember { mutableStateOf(false) }
                            var scrubFraction by remember { mutableFloatStateOf(0f) }
                            val activeFraction = if (isScrubbing) {
                                scrubFraction
                            } else if (currentSong == null && currentPosMs == 0L) {
                                0.41f
                            } else {
                                (currentPosMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                            }
                            val displayPosMs = if (isScrubbing) {
                                (scrubFraction * durationMs).toLong()
                            } else {
                                currentPosMs
                            }

                            val startTimeLabel = if (currentSong == null && currentPosMs == 0L) {
                                "2:14"
                            } else {
                                formatLiquidGlassTime(displayPosMs)
                            }
                            val totalTimeLabel = if (currentSong == null && durationMs <= 1L) {
                                "5:20"
                            } else {
                                formatLiquidGlassTime(durationMs)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = startTimeLabel,
                                    fontSize = (11f * s).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = timestampInk
                                )

                                Spacer(modifier = Modifier.width((8f * s).dp))

                                val wavePath = remember { Path() }
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((18f * s).dp)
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
                                    val barW = size.width
                                    if (barW <= 4f) return@Canvas
                                    val trackStroke = (4.6f * s).dp.toPx()
                                    val activeW = (barW * activeFraction).coerceIn(0f, barW)

                                    drawLine(
                                        color = Color.White.copy(alpha = 0.72f),
                                        start = Offset(0f, yCenter),
                                        end = Offset(barW, yCenter),
                                        strokeWidth = trackStroke,
                                        cap = StrokeCap.Round
                                    )

                                    if (activeW > 2f) {
                                        val progressBrush = Brush.horizontalGradient(
                                            colors = listOf(cyanGlow, violetGlow, magentaGlow),
                                            startX = 0f,
                                            endX = activeW.coerceAtLeast(24f)
                                        )
                                        val amp = (2.0f * s).dp.toPx() * waveScale
                                        if (seekBarWavy && amp > 0.2f && activeW > 8f) {
                                            val wl = (15f * s).dp.toPx()
                                            val step = (1.5f * s).dp.toPx().coerceAtLeast(1f)
                                            val twoPi = (2.0 * PI).toFloat()
                                            wavePath.reset()
                                            var x = 0f
                                            var first = true
                                            while (true) {
                                                val cx = x.coerceAtMost(activeW)
                                                val y = yCenter + amp * sin((cx / wl) * twoPi - wavePhase)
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
                                                brush = progressBrush,
                                                style = Stroke(width = trackStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        } else {
                                            drawLine(
                                                brush = progressBrush,
                                                start = Offset(0f, yCenter),
                                                end = Offset(activeW, yCenter),
                                                strokeWidth = trackStroke,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    val thumbRadius = (6.2f * s).dp.toPx()
                                    val thumbX = activeW.coerceIn(thumbRadius, barW - thumbRadius)
                                    drawCircle(
                                        color = magentaGlow.copy(alpha = 0.28f),
                                        radius = thumbRadius + (2.5f * s).dp.toPx(),
                                        center = Offset(thumbX, yCenter)
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color.White, Color(0xFFEBE4FF)),
                                            center = Offset(thumbX - (1.5f * s).dp.toPx(), yCenter - (1.5f * s).dp.toPx())
                                        ),
                                        radius = thumbRadius,
                                        center = Offset(thumbX, yCenter)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = thumbRadius,
                                        center = Offset(thumbX, yCenter),
                                        style = Stroke(width = (1f * s).dp.toPx())
                                    )
                                }

                                Spacer(modifier = Modifier.width((8f * s).dp))

                                Text(
                                    text = totalTimeLabel,
                                    fontSize = (11f * s).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = timestampInk
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((34f * s).dp),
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
                                            fontSize = (11f * s).sp,
                                            color = timestampInk,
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
                                                        if (isCurrent) violetGlow.copy(alpha = 0.16f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable {
                                                        onSelectQueueSong(song)
                                                        showQueueView = false
                                                    }
                                                    .padding(horizontal = (6f * s).dp, vertical = (2f * s).dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isCurrent) "▶ ${song.title}" else song.title,
                                                    fontSize = (10.5f * s).sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCurrent) secondaryInk else primaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width((6f * s).dp))

                                LiquidCrystalOrb(
                                    uiScale = s,
                                    sizeDp = (28f * s).dp,
                                    isActive = true,
                                    accentColor = violetGlow,
                                    buttonStyle = buttonStyle,
                                    testTag = "floating_btn_queue_back",
                                    onClick = { showQueueView = false }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = "Close Track Queue",
                                        tint = secondaryInk,
                                        modifier = Modifier.size((14f * s).dp)
                                    )
                                }
                            }
                        }
                    }

                    // Row C: Bottom 5-Orb 3D Crystal Transport Dock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (4f * s).dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (32f * s).dp,
                            isActive = shuffleEnabled,
                            accentColor = violetGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_shuffle",
                            onClick = onToggleShuffle
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) violetGlow else iconDeepInk,
                                modifier = Modifier.size((15f * s).dp)
                            )
                        }

                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (34f * s).dp,
                            isActive = false,
                            accentColor = violetGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_previous",
                            onClick = onPrevious,
                            onHoldStart = onStartRewind,
                            onHoldEnd = onStopRewind
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous Track",
                                tint = iconDeepInk,
                                modifier = Modifier.size((18f * s).dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .offset(y = (3f * s).dp)
                                .size((46f * s).dp)
                                .shadow(
                                    elevation = (8f * s).dp,
                                    shape = CircleShape,
                                    ambientColor = violetGlow.copy(alpha = 0.55f),
                                    spotColor = magentaGlow.copy(alpha = 0.65f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.92f),
                                            Color(0xFFD5E4FF).copy(alpha = 0.78f),
                                            Color(0xFFF3C6FF).copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .padding((2.6f * s).dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF7B61FF), Color(0xFFA74EFF), Color(0xFFE34FD8)),
                                        start = Offset(0f, 0f),
                                        end = Offset(100f * s, 100f * s)
                                    )
                                )
                                .border((1f * s).dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("floating_btn_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = (2f * s).dp)
                                    .width((24f * s).dp)
                                    .height((9f * s).dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                                        )
                                    )
                            )
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size((23f * s).dp)
                            )
                        }

                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (34f * s).dp,
                            isActive = false,
                            accentColor = violetGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_next",
                            onClick = onNext,
                            onHoldStart = onStartFastForward,
                            onHoldEnd = onStopFastForward
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = iconDeepInk,
                                modifier = Modifier.size((18f * s).dp)
                            )
                        }

                        LiquidCrystalOrb(
                            uiScale = s,
                            sizeDp = (32f * s).dp,
                            isActive = repeatMode != RepeatMode.OFF,
                            accentColor = violetGlow,
                            buttonStyle = buttonStyle,
                            testTag = "floating_btn_repeat",
                            onClick = onCycleRepeat
                        ) {
                            Icon(
                                imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Repeat Mode",
                                tint = if (repeatMode != RepeatMode.OFF) violetGlow else iconDeepInk,
                                modifier = Modifier.size((15f * s).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassAlbumArt(
    uiScale: Float,
    currentSong: Song?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frameShape = RoundedCornerShape((18f * uiScale).dp)
    val innerShape = RoundedCornerShape((15f * uiScale).dp)

    var artLoaded by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
    var artFailed by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
    val hasArt = currentSong?.albumArtUri != null && !artFailed

    Box(
        modifier = modifier
            .shadow(
                elevation = (8f * uiScale).dp,
                shape = frameShape,
                ambientColor = Color(0xFF4F3885).copy(alpha = 0.42f),
                spotColor = Color(0xFF281C4D).copy(alpha = 0.50f)
            )
            .clip(frameShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.94f),
                        Color(0xFFD5F4FF).copy(alpha = 0.88f),
                        Color(0xFFE7CEFF).copy(alpha = 0.90f),
                        Color(0xFFFFFFFF).copy(alpha = 0.92f)
                    )
                )
            )
            .border((1.2f * uiScale).dp, Color.White.copy(alpha = 0.85f), frameShape)
            .padding((2.8f * uiScale).dp)
            .clip(innerShape)
            .background(Color(0xFF1D1D48))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AuroraFallbackArtwork(modifier = Modifier.fillMaxSize())

        if (hasArt) {
            val context = LocalContext.current
            val loader = remember(context) { AppImageLoader.get(context) }
            val request = remember(context, currentSong?.id, currentSong?.albumArtUri) {
                ImageRequest.Builder(context)
                    .data(currentSong?.albumArtUri)
                    .size(220, 220)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                imageLoader = loader,
                contentDescription = "Album Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (artLoaded) 1f else 0f),
                onSuccess = { res ->
                    if (res.result.drawable.intrinsicWidth > 4) artLoaded = true else artFailed = true
                },
                onError = {
                    artLoaded = false
                    artFailed = true
                }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height((14f * uiScale).dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun AuroraFallbackArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF17184A),
                    Color(0xFF3E2978),
                    Color(0xFF83489D),
                    Color(0xFF2B1C58)
                )
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF42F5C8).copy(alpha = 0.45f), Color.Transparent),
                center = Offset(w * 0.75f, h * 0.28f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w * 0.75f, h * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD964FF).copy(alpha = 0.42f), Color.Transparent),
                center = Offset(w * 0.28f, h * 0.25f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.28f, h * 0.25f)
        )

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF9F63D8).copy(alpha = 0.45f),
                    Color(0xFF4F3494).copy(alpha = 0.75f),
                    Color(0xFF1E1A4B)
                )
            ),
            topLeft = Offset(0f, h * 0.66f),
            size = Size(w, h * 0.34f)
        )

        val moonCenter = Offset(w * 0.50f, h * 0.26f)
        val moonR = w * 0.11f
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = moonR * 1.65f,
            center = moonCenter
        )
        drawCircle(
            color = Color(0xFFF6F9FF),
            radius = moonR,
            center = moonCenter
        )
        drawCircle(
            color = Color(0xFF28205D),
            radius = moonR * 0.86f,
            center = Offset(moonCenter.x + moonR * 0.36f, moonCenter.y - moonR * 0.16f)
        )
    }
}

@Composable
private fun LiquidCrystalOrb(
    uiScale: Float,
    sizeDp: Dp,
    isActive: Boolean,
    accentColor: Color,
    buttonStyle: AppButtonStyleSettings,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = if (buttonStyle.isEnabled) buttonStyle.resolveOrbShape() else CircleShape
    Box(
        modifier = Modifier
            .size(sizeDp)
            .shadow(
                elevation = ((if (isActive) 4f else 2.5f) * uiScale).dp,
                shape = shape,
                ambientColor = if (isActive) accentColor.copy(alpha = 0.38f) else Color(0xFF6B5B95).copy(alpha = 0.25f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (isActive) {
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            accentColor.copy(alpha = 0.16f),
                            Color(0xFFE7EEFC).copy(alpha = 0.90f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.92f),
                            Color(0xFFEEF3FF).copy(alpha = 0.78f),
                            Color(0xFFDCD8F3).copy(alpha = 0.85f)
                        )
                    }
                )
            )
            .border(
                width = (1f * uiScale).dp,
                color = if (isActive) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.92f),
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

private fun buildLiquidGlassPath(path: Path, w: Float, h: Float) {
    path.reset()
    path.moveTo(w * 0.50f, h * 0.195f)
    path.cubicTo(
        w * 0.640f, h * 0.195f,
        w * 0.695f, h * 0.215f,
        w * 0.755f, h * 0.285f
    )
    path.cubicTo(
        w * 0.815f, h * 0.355f,
        w * 0.910f, h * 0.370f,
        w * 0.962f, h * 0.480f
    )
    path.cubicTo(
        w * 0.996f, h * 0.550f,
        w * 0.996f, h * 0.750f,
        w * 0.948f, h * 0.835f
    )
    path.cubicTo(
        w * 0.898f, h * 0.922f,
        w * 0.785f, h * 0.926f,
        w * 0.690f, h * 0.932f
    )
    path.cubicTo(
        w * 0.595f, h * 0.938f,
        w * 0.568f, h * 0.986f,
        w * 0.500f, h * 0.986f
    )
    path.cubicTo(
        w * 0.432f, h * 0.986f,
        w * 0.405f, h * 0.938f,
        w * 0.310f, h * 0.932f
    )
    path.cubicTo(
        w * 0.215f, h * 0.926f,
        w * 0.102f, h * 0.922f,
        w * 0.052f, h * 0.835f
    )
    path.cubicTo(
        w * 0.004f, h * 0.750f,
        w * 0.004f, h * 0.550f,
        w * 0.038f, h * 0.480f
    )
    path.cubicTo(
        w * 0.090f, h * 0.370f,
        w * 0.185f, h * 0.355f,
        w * 0.245f, h * 0.285f
    )
    path.cubicTo(
        w * 0.305f, h * 0.215f,
        w * 0.360f, h * 0.195f,
        w * 0.500f, h * 0.195f
    )
    path.close()
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlassBubble(
    uiScale: Float,
    center: Offset,
    radius: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.75f),
                Color(0xFF9DE7FF).copy(alpha = 0.28f),
                Color(0xFFD68BFF).copy(alpha = 0.32f)
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.1f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius,
        center = center,
        style = Stroke(width = (0.8f * uiScale).dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.95f),
        radius = radius * 0.25f,
        center = Offset(center.x - radius * 0.36f, center.y - radius * 0.36f)
    )
}

private fun formatLiquidGlassTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

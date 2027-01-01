package com.example.ui.glassmorf

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.Text
import com.example.ui.components.TextButton
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.rememberIsLifecycleActive
import com.example.ui.components.resolveAppMergedTextStyle
import com.example.ui.components.resolveOrbShape
import com.example.ui.components.springBounce
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun GlassmorfNowPlayingScreen(
    currentSong: Song?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    allSongs: List<Song> = emptyList(),
    volumeLevel: Float = 0.5f,
    onVolumeUp: () -> Unit = {},
    onVolumeDown: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSongSelect: (Song) -> Unit,
    onEnsureTrackLoaded: () -> Unit = {},
    onBack: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: () -> Unit = {},
    onStopFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopRewind: () -> Unit = {},
    isBottomBarVisible: Boolean = true,
    isSeekBarWavy: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(currentSong?.id) {
        if (currentSong == null && allSongs.isNotEmpty()) {
            onEnsureTrackLoaded()
        }
    }

    val satinFaceplateBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFE3E9F3),
                Color(0xFFCFD6E2),
                Color(0xFFB8C0CE),
                Color(0xFF9EA7B7)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 1800f)
        )
    }

    if (currentSong == null && allSongs.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(satinFaceplateBrush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.54f), Color.Transparent),
                            center = Offset(size.width * 0.16f, size.height * 0.12f),
                            radius = size.width * 0.80f
                        ),
                        radius = size.width * 0.80f,
                        center = Offset(size.width * 0.16f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF7D8798).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.88f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.92f, size.height * 0.88f)
                    )
                }
                .then(if (!isBottomBarVisible) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassmorfQuietCornerButton(
                    onClick = onOpenDrawer,
                    testTag = "top_bar_menu_button"
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open Menu",
                        tint = Color(0xFFA6B2C4),
                        modifier = Modifier.size(19.dp)
                    )
                }
                GlassmorfQuietCornerButton(
                    onClick = onOpenSettings,
                    testTag = "glassmorf_more_button"
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Settings",
                        tint = Color(0xFFA6B2C4),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ThemedMusicNoteIcon(
                    size = 72.dp,
                    tint = Color(0xFF282E3A),
                    contentDescription = "No tracks"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No tracks loaded",
                    color = GlassmorfColors.InkPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select a track from your library to begin",
                    color = GlassmorfColors.InkSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    var swipeDragX by remember { mutableFloatStateOf(0f) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val baseRatio = (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekRatio by remember { mutableFloatStateOf(baseRatio) }
    val displayRatio = if (isDraggingSeek) dragSeekRatio else baseRatio
    val displayPosMs = if (isDraggingSeek) (dragSeekRatio * effectiveDuration).toLong() else currentPositionMs
    val volumePct = (volumeLevel * 100f).roundToInt().coerceIn(0, 100)
    val density = LocalDensity.current

    val lifecycleActive = rememberIsLifecycleActive()
    var wavePhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, isSeekBarWavy, lifecycleActive) {
        if (!isPlaying || !isSeekBarWavy || !lifecycleActive) return@LaunchedEffect
        var lastClockNs = 0L
        var lastEmitNs = 0L
        val waveRadPerSec = 4.2f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastClockNs == 0L) {
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNs >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    val dtSec = ((frameNanos - lastClockNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    wavePhase = (wavePhase + waveRadPerSec * dtSec) % (2f * PI.toFloat())
                }
            }
        }
    }

    // Full-screen brushed frosted-silver hardware faceplate
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(satinFaceplateBrush)
            .drawBehind {
                // Subtle brushed aluminum sheen & diagonal frosted glass light falloff
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.54f), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.width * 0.80f
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.16f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7D8798).copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.88f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.92f, size.height * 0.88f)
                )
            }
            .then(if (!isBottomBarVisible) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val availW = maxWidth
            val availH = maxHeight
            val dialSize = if (isBottomBarVisible) {
                minOf(availW * 0.45f, availH * 0.265f).coerceIn(132.dp, 182.dp)
            } else {
                minOf(availW * 0.48f, availH * 0.275f).coerceIn(142.dp, 190.dp)
            }
            val topHeaderSlot = if (isBottomBarVisible) {
                (availH * 0.23f).coerceIn(106.dp, 138.dp)
            } else {
                (availH * 0.24f).coerceIn(106.dp, 150.dp)
            }
            val dialSectionHeight = (dialSize + 34.dp).coerceAtLeast(164.dp)
            val bottomDockHeight = if (isBottomBarVisible) 74.dp else 84.dp

            // Raised matte obsidian corner navigation controls (< back & ... menu) matching the faceplate hardware
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassmorfQuietCornerButton(
                    onClick = onOpenDrawer,
                    testTag = "top_bar_menu_button"
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open Menu",
                        tint = Color(0xFFA6B2C4),
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    GlassmorfQuietCornerButton(
                        onClick = { moreMenuExpanded = true },
                        testTag = "glassmorf_more_button"
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "More Options",
                            tint = Color(0xFFA6B2C4),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Music Library") },
                            leadingIcon = { Icon(Icons.Default.LibraryMusic, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                onBack()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Track Queue (${allSongs.size})") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                showQueueDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (shuffleEnabled) "Shuffle: On" else "Shuffle: Off") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Shuffle,
                                    contentDescription = null,
                                    tint = if (shuffleEnabled) GlassmorfColors.CrystalCyan else GlassmorfColors.InkPrimary
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onToggleShuffle()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) GlassmorfColors.AmethystViolet else GlassmorfColors.InkPrimary
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                currentSong?.id?.let { onToggleFavorite(it) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("360° Rotation") },
                            leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                onOpenEqualizer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Navigation Menu") },
                            leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                onOpenDrawer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }

            // Vertically locked reference faceplate hierarchy (Header -> Dial + Mini Orb -> Seekbar -> Repeat Trio -> Transport)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = if (isBottomBarVisible) 14.dp else 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Synced Bold Title + Artist with Larger Red Heart Button on Right (fixed height slot so text scale won't shift dial)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topHeaderSlot)
                        .padding(top = 36.dp, bottom = 6.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val displayTitle = currentSong?.title?.ifBlank { "Pathfinder" } ?: "Pathfinder"
                    val cleanArtist = currentSong?.artist?.takeIf {
                        it.isNotBlank() &&
                            !it.equals("<unknown>", ignoreCase = true) &&
                            !it.equals("Unknown Artist", ignoreCase = true)
                    } ?: "Dense"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassmorfSyncedTitleArtistBlock(
                            title = displayTitle,
                            artist = cleanArtist,
                            isPlaying = isPlaying,
                            modifier = Modifier.weight(1f)
                        )

                        GlassmorfObsidianOrb(
                            sizeDp = 42.dp,
                            shape = CircleShape,
                            shadowElevation = 7.dp,
                            haloAlpha = 0.78f,
                            glowColor = if (isFavorite) Color(0xFFFF2E55) else Color(0xFF282E3A),
                            hasVioletRim = false,
                            testTag = "glassmorf_favorite_button",
                            onClick = { currentSong?.id?.let { onToggleFavorite(it) } }
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove Favorite" else "Add to Favorites",
                                tint = if (isFavorite) Color(0xFFFF2E55) else Color(0xFFA6B2C4),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // 2. Center Matte Obsidian Tactile Dial + Glowing Violet Arc + Mini Side Orb & Tiny Glyph
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dialSectionHeight),
                    contentAlignment = Alignment.Center
                ) {
                    // Main Center Matte Obsidian Circular Knob
                    val dialShape = CircleShape
                    Box(
                        modifier = Modifier
                            .size(dialSize)
                            .drawBehind {
                                val r = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)

                                // Upper-left bright white-silver neumorphic backlight halo
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.88f),
                                            Color(0xFFE4ECF8).copy(alpha = 0.34f),
                                            Color.Transparent
                                        ),
                                        center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                                        radius = r * 1.48f
                                    ),
                                    radius = r * 1.48f,
                                    center = Offset(center.x - r * 0.28f, center.y - r * 0.28f)
                                )

                                // Bottom-right deep slate neumorphic cast shadow
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF1F2330).copy(alpha = 0.52f),
                                            Color(0xFF3E4558).copy(alpha = 0.22f),
                                            Color.Transparent
                                        ),
                                        center = Offset(center.x + r * 0.24f, center.y + r * 0.26f),
                                        radius = r * 1.38f
                                    ),
                                    radius = r * 1.38f,
                                    center = Offset(center.x + r * 0.24f, center.y + r * 0.26f)
                                )

                                // Outer luminous violet-indigo halo glow along upper-right bezel
                                val arcInset = 1.dp.toPx()
                                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                                val sweep = (64f + displayRatio * 68f).coerceIn(64f, 132f)
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        0.0f to Color.Transparent,
                                        0.72f to Color(0xFF6B5CFF).copy(alpha = 0.42f),
                                        0.86f to Color(0xFFA078FF).copy(alpha = 0.55f),
                                        1.0f to Color(0xFF8368FF).copy(alpha = 0.35f)
                                    ),
                                    startAngle = -88f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(arcInset - 3.dp.toPx(), arcInset - 3.dp.toPx()),
                                    size = Size(arcSize.width + 6.dp.toPx(), arcSize.height + 6.dp.toPx()),
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFFB498FF), Color(0xFF7D62FF), Color(0xFF5458F6))
                                    ),
                                    startAngle = -86f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(arcInset, arcInset),
                                    size = arcSize,
                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            .padding(3.dp)
                            .clip(dialShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF252A34),
                                        Color(0xFF171B22),
                                        Color(0xFF101318)
                                    )
                                )
                            )
                            .border(
                                width = 1.1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color(0xFF4B5364).copy(alpha = 0.72f),
                                        Color(0xFF1D222B),
                                        Color(0xFF6D58DF).copy(alpha = 0.48f)
                                    )
                                ),
                                shape = dialShape
                            )
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipeDragX = 0f },
                                    onDragEnd = {
                                        if (swipeDragX < -75f) onNext() else if (swipeDragX > 75f) onPrevious()
                                        swipeDragX = 0f
                                    },
                                    onDragCancel = { swipeDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount -> swipeDragX += dragAmount }
                                )
                            }
                            .clickable { showQueueDialog = true }
                            .testTag("now_playing_album_art_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Inner tactile rim & subtle - / + dial marks + signature cyan vertical waveform bars
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val cx = w / 2f
                            val cy = h / 2f

                            // Subtle cyan center ambient mist inside dial face
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF2ED3E6).copy(alpha = if (isPlaying) 0.16f else 0.08f),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = w * 0.36f
                                ),
                                radius = w * 0.36f,
                                center = Offset(cx, cy)
                            )

                            // Faint recessed inner ring
                            drawCircle(
                                color = Color.White.copy(alpha = 0.05f),
                                radius = w * 0.44f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )

                            // Left "-" dial mark
                            val markStroke = 1.4.dp.toPx()
                            val markColor = Color(0xFF566070)
                            val leftX = w * 0.115f
                            drawLine(
                                color = markColor,
                                start = Offset(leftX - 3.dp.toPx(), cy),
                                end = Offset(leftX + 3.dp.toPx(), cy),
                                strokeWidth = markStroke,
                                cap = StrokeCap.Round
                            )

                            // Right "+" dial mark
                            val rightX = w * 0.885f
                            drawLine(
                                color = markColor,
                                start = Offset(rightX - 3.dp.toPx(), cy),
                                end = Offset(rightX + 3.dp.toPx(), cy),
                                strokeWidth = markStroke,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = markColor,
                                start = Offset(rightX, cy - 3.dp.toPx()),
                                end = Offset(rightX, cy + 3.dp.toPx()),
                                strokeWidth = markStroke,
                                cap = StrokeCap.Round
                            )

                            // 9 Glowing Cyan Waveform Bars centered inside obsidian dial
                            val barCount = 9
                            val barW = 2.6.dp.toPx()
                            val barGap = 4.3.dp.toPx()
                            val totalWaveW = barCount * barW + (barCount - 1) * barGap
                            val startX = cx - totalWaveW / 2f
                            val heights = floatArrayOf(0.11f, 0.28f, 0.56f, 0.34f, 0.96f, 0.62f, 0.78f, 0.38f, 0.15f)
                            val maxBarH = h * 0.30f
                            val barBrush = Brush.verticalGradient(
                                listOf(Color(0xFF6CF1FC), Color(0xFF28C9DF), Color(0xFF1A9CB3))
                            )
                            heights.forEachIndexed { idx, frac ->
                                val bh = (maxBarH * frac).coerceAtLeast(3.dp.toPx())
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
                    }

                    // Mini Right Side Dark Orb (Live Volume %)
                    val sideOffsetX = dialSize / 2f + 26.dp
                    Box(
                        modifier = Modifier.offset(x = sideOffsetX),
                        contentAlignment = Alignment.Center
                    ) {
                        val pctLabel = "${volumePct}%"
                        GlassmorfObsidianOrb(
                            sizeDp = 30.dp,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            haloAlpha = 0.72f,
                            testTag = "glassmorf_side_percent_orb",
                            onClick = onOpenEqualizer
                        ) {
                            Text(
                                text = pctLabel,
                                color = Color(0xFFA0D5E8),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.9f))

                // 3. Minimalist Seekbar Row: "02:13"  ---[cyan wave/flat | obsidian]---  "05:31"
                val seekWaveAmplitude by animateFloatAsState(
                    targetValue = if (isSeekBarWavy) 1f else 0f,
                    animationSpec = tween(durationMillis = 320),
                    label = "glassmorf_seek_wave_amplitude"
                )
                val seekWavePath = remember { Path() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = formatGlassmorfTwoDigitDuration(displayPosMs),
                            color = GlassmorfColors.InkMuted,
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .padding(horizontal = 6.dp)
                            .pointerInput(effectiveDuration) {
                                detectTapGestures { offset ->
                                    if (size.width <= 0) return@detectTapGestures
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onSeekTo((frac * effectiveDuration).toLong())
                                }
                            }
                            .pointerInput(effectiveDuration) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        if (size.width <= 0) return@detectHorizontalDragGestures
                                        isDraggingSeek = true
                                        dragSeekRatio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        if (size.width <= 0) return@detectHorizontalDragGestures
                                        change.consume()
                                        dragSeekRatio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        onSeekTo((dragSeekRatio * effectiveDuration).toLong())
                                        isDraggingSeek = false
                                    },
                                    onDragCancel = { isDraggingSeek = false }
                                )
                            }
                            .testTag("now_playing_seekbar")
                    ) {
                        val cy = size.height / 2f
                        val w = size.width
                        if (w <= 4f) return@Canvas

                        val trackH = with(density) { 2.8.dp.toPx() }
                        val activeW = (w * displayRatio).coerceIn(0f, w)

                        // Dark obsidian unplayed bar
                        drawLine(
                            color = Color(0xFF15181F),
                            start = Offset(activeW, cy),
                            end = Offset(w, cy),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round
                        )

                        // Played cyan progress bar (live flowing wave when selected, clean flat when disabled)
                        if (activeW > 2f) {
                            val ampPx = with(density) { 3.3.dp.toPx() } * seekWaveAmplitude
                            val coreBrush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF2AAEC4), Color(0xFF3FD8EB)),
                                startX = 0f,
                                endX = activeW.coerceAtLeast(16f)
                            )
                            val glowBrush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF2AAEC4).copy(alpha = 0.28f),
                                    Color(0xFF3FD8EB).copy(alpha = 0.34f)
                                ),
                                startX = 0f,
                                endX = activeW.coerceAtLeast(16f)
                            )
                            if (ampPx > 0.25f && activeW > 8f) {
                                val wavelengthPx = with(density) { 20.dp.toPx() }.coerceAtLeast(10f)
                                val stepPx = with(density) { 1.8.dp.toPx() }.coerceAtLeast(1.4f)
                                val edgeFadePx = minOf(with(density) { 7.dp.toPx() }, activeW * 0.26f)
                                val twoPi = (2.0 * PI).toFloat()

                                seekWavePath.reset()
                                var x = 0f
                                var first = true
                                while (true) {
                                    val cx = x.coerceAtMost(activeW)
                                    val startEnv = if (cx < edgeFadePx && edgeFadePx > 0f) {
                                        sin((cx / edgeFadePx) * (PI / 2.0)).toFloat()
                                    } else 1f
                                    val endDist = activeW - cx
                                    val endEnv = if (endDist < edgeFadePx && edgeFadePx > 0f) {
                                        sin((endDist / edgeFadePx) * (PI / 2.0)).toFloat()
                                    } else 1f
                                    val env = minOf(startEnv, endEnv)
                                    val y = cy + ampPx * env * sin((cx / wavelengthPx) * twoPi - wavePhase)
                                    if (first) {
                                        seekWavePath.moveTo(cx, y)
                                        first = false
                                    } else {
                                        seekWavePath.lineTo(cx, y)
                                    }
                                    if (cx >= activeW) break
                                    x += stepPx
                                }
                                drawPath(
                                    path = seekWavePath,
                                    brush = glowBrush,
                                    style = Stroke(width = trackH * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = seekWavePath,
                                    brush = coreBrush,
                                    style = Stroke(width = trackH, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            } else {
                                drawLine(
                                    brush = coreBrush,
                                    start = Offset(0f, cy),
                                    end = Offset(activeW, cy),
                                    strokeWidth = trackH,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Tiny dark obsidian pill thumb matching reference horizontal indicator
                        val thumbW = with(density) { 8.dp.toPx() }
                        val thumbH = with(density) { 3.6.dp.toPx() }
                        val thumbX = activeW.coerceIn(thumbW / 2f, w - thumbW / 2f)
                        drawRoundRect(
                            color = Color(0xFF101319),
                            topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(thumbH / 2f, thumbH / 2f)
                        )
                    }

                    Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = formatGlassmorfTwoDigitDuration(effectiveDuration),
                            color = GlassmorfColors.InkMuted,
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Volume & Repeat Trio:  ( - )   ( 🔁 )   ( + )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassmorfObsidianOrb(
                        sizeDp = 30.dp,
                        shape = CircleShape,
                        shadowElevation = 5.dp,
                        haloAlpha = 0.65f,
                        glowColor = Color(0xFF282E3A),
                        testTag = "glassmorf_volume_down_button",
                        onClick = onVolumeDown
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Volume Down",
                            tint = Color(0xFFB7C4D6),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    val isRepeatActive = repeatMode != RepeatMode.OFF
                    GlassmorfObsidianOrb(
                        sizeDp = 38.dp,
                        shape = CircleShape,
                        shadowElevation = 7.dp,
                        haloAlpha = 0.76f,
                        glowColor = if (isRepeatActive) GlassmorfColors.CrystalCyan else Color(0xFF282E3A),
                        hasVioletRim = isRepeatActive,
                        testTag = "now_playing_repeat_button",
                        onClick = onCycleRepeat
                    ) {
                        GlassmorfRepeatLoopIcon(
                            repeatMode = repeatMode,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    GlassmorfObsidianOrb(
                        sizeDp = 30.dp,
                        shape = CircleShape,
                        shadowElevation = 5.dp,
                        haloAlpha = 0.65f,
                        glowColor = Color(0xFF282E3A),
                        testTag = "glassmorf_volume_up_button",
                        onClick = onVolumeUp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Volume Up",
                            tint = Color(0xFFB7C4D6),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.55f))

                // 5. Bottom Matte Obsidian Hardware Transport Trio: ( << )  ( || )  ( >> )
                val btnStyle = LocalAppButtonStyleSettings.current
                val customShape: Shape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val playGlow = if (btnStyle.isEnabled) {
                    btnStyle.resolveGlowColor(GlassmorfColors.CrystalCyan)
                } else {
                    GlassmorfColors.CrystalCyan
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomDockHeight)
                        .testTag("glassmorf_transport_dock"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassmorfObsidianOrb(
                            sizeDp = 54.dp,
                            shape = customShape,
                            shadowElevation = 11.dp,
                            haloAlpha = 0.90f,
                            glowColor = if (isRewinding) GlassmorfColors.CrystalCyan else Color(0xFF282E3A),
                            hasVioletRim = isRewinding,
                            testTag = "now_playing_prev_button",
                            onClick = onPrevious,
                            onHoldStart = onStartRewind,
                            onHoldEnd = onStopRewind
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastRewind,
                                contentDescription = "Previous",
                                tint = if (isRewinding) GlassmorfColors.CrystalCyan else Color(0xFF99A4B6),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        GlassmorfObsidianOrb(
                            sizeDp = 68.dp,
                            shape = customShape,
                            shadowElevation = 14.dp,
                            haloAlpha = 0.95f,
                            glowColor = playGlow,
                            hasVioletRim = true,
                            testTag = "now_playing_play_pause_button",
                            onClick = onTogglePlayPause
                        ) {
                            if (isPlaying) {
                                Canvas(modifier = Modifier.size(22.dp)) {
                                    val barW = 5.4.dp.toPx()
                                    val barH = size.height * 0.86f
                                    val gap = 4.6.dp.toPx()
                                    val leftX = size.width / 2f - barW - gap / 2f
                                    val rightX = size.width / 2f + gap / 2f
                                    val topY = (size.height - barH) / 2f
                                    val cyanBrush = Brush.verticalGradient(
                                        listOf(Color(0xFF6AF2FE), Color(0xFF2CCEE2), Color(0xFF1CA2BA))
                                    )
                                    drawRoundRect(
                                        brush = cyanBrush,
                                        topLeft = Offset(leftX, topY),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
                                    )
                                    drawRoundRect(
                                        brush = cyanBrush,
                                        topLeft = Offset(rightX, topY),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play",
                                    tint = Color(0xFF4BE8FA),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        GlassmorfObsidianOrb(
                            sizeDp = 54.dp,
                            shape = customShape,
                            shadowElevation = 11.dp,
                            haloAlpha = 0.90f,
                            glowColor = if (isFastForwarding) GlassmorfColors.CrystalCyan else Color(0xFF282E3A),
                            hasVioletRim = isFastForwarding,
                            testTag = "now_playing_next_button",
                            onClick = onNext,
                            onHoldStart = onStartFastForward,
                            onHoldEnd = onStopFastForward
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = "Next",
                                tint = if (isFastForwarding) GlassmorfColors.CrystalCyan else Color(0xFF99A4B6),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = GlassmorfColors.CharcoalGlassMid,
            titleContentColor = GlassmorfColors.InkPrimary,
            textContentColor = GlassmorfColors.InkSecondary,
            title = {
                Text(
                    text = "Up Next (${allSongs.size})",
                    fontWeight = FontWeight.Bold,
                    color = GlassmorfColors.InkPrimary
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allSongs, key = { it.id }) { song ->
                        val isCurrent = currentSong?.id == song.id
                        val queueShape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(queueShape)
                                .background(
                                    if (isCurrent) GlassmorfColors.FrostedSelectedBrush
                                    else GlassmorfColors.FrostedCardBrush
                                )
                                .drawBehind {
                                    drawGlassCardBubbles(seed = song.id.toInt(), isHighlighted = isCurrent)
                                }
                                .border(
                                    width = if (isCurrent) 1.2.dp else 0.9.dp,
                                    brush = if (isCurrent) GlassmorfColors.SpectrumHorizontal else GlassmorfColors.FrostedBorderBrush,
                                    shape = queueShape
                                )
                                .clickable {
                                    onSongSelect(song)
                                    showQueueDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    color = if (isCurrent) GlassmorfColors.AmethystViolet else GlassmorfColors.InkPrimary,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist.ifBlank { "Unknown Artist" },
                                    color = GlassmorfColors.InkSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatGlassmorfTwoDigitDuration(song.durationMs),
                                color = GlassmorfColors.InkMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) {
                    Text("Close", color = GlassmorfColors.AmethystViolet)
                }
            }
        )
    }
}

@Composable
private fun GlassmorfQuietCornerButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    GlassmorfObsidianOrb(
        sizeDp = 34.dp,
        shape = CircleShape,
        shadowElevation = 6.dp,
        haloAlpha = 0.68f,
        glowColor = Color(0xFF282E3A),
        hasVioletRim = false,
        testTag = testTag,
        onClick = onClick,
        content = content
    )
}

@Composable
private fun GlassmorfObsidianOrb(
    sizeDp: Dp,
    shape: Shape,
    shadowElevation: Dp,
    haloAlpha: Float,
    glowColor: Color = GlassmorfColors.AmethystViolet,
    hasVioletRim: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isCircle = shape == CircleShape
    Box(
        modifier = Modifier
            .size(sizeDp)
            .drawBehind {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                // Soft bright top-left neumorphic light halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = haloAlpha),
                            Color(0xFFEDF2FA).copy(alpha = haloAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
                        radius = r * 1.62f
                    ),
                    radius = r * 1.62f,
                    center = Offset(center.x - r * 0.32f, center.y - r * 0.32f)
                )
                // Bottom-right dark slate shadow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1A1E28).copy(alpha = 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(center.x + r * 0.28f, center.y + r * 0.30f),
                        radius = r * 1.48f
                    ),
                    radius = r * 1.48f,
                    center = Offset(center.x + r * 0.28f, center.y + r * 0.30f)
                )
            }
            .springBounce(
                enabled = enabled,
                isCircle = isCircle,
                shape = shape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = 0.14f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 6.dp
            )
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color(0xFF1F2430),
                spotColor = Color(0xFF101318)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF282D37),
                        Color(0xFF181C23),
                        Color(0xFF101318)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = if (hasVioletRim) {
                        listOf(
                            Color(0xFF4F5768).copy(alpha = 0.80f),
                            Color(0xFF222731),
                            Color(0xFF6B59C8).copy(alpha = 0.55f)
                        )
                    } else {
                        listOf(
                            Color(0xFF474E5E).copy(alpha = 0.72f),
                            Color(0xFF1D222B),
                            Color(0xFF0D0F14)
                        )
                    }
                ),
                shape = shape
            )
            .then(
                if (onHoldStart != null && onHoldEnd != null) {
                    Modifier.holdableTransportGesture(
                        enabled = enabled,
                        onClick = onClick,
                        onHoldStart = onHoldStart,
                        onHoldEnd = onHoldEnd
                    )
                } else {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GlassmorfRepeatLoopIcon(
    repeatMode: RepeatMode,
    modifier: Modifier = Modifier
) {
    val isActive = repeatMode != RepeatMode.OFF
    val arrowBrush = remember(repeatMode) {
        when (repeatMode) {
            RepeatMode.OFF -> Brush.linearGradient(
                listOf(Color(0xFF9FA7B5), Color(0xFF767F8F))
            )
            RepeatMode.ALL -> Brush.linearGradient(
                listOf(Color(0xFF8FF8FF), Color(0xFF2AD2E8))
            )
            RepeatMode.ONE -> Brush.linearGradient(
                listOf(Color(0xFF8FF8FF), Color(0xFFA082FF))
            )
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokeW = 1.65.dp.toPx()

            if (isActive) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF35D6EA).copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w / 2f, h / 2f)
                )
            }

            val left = w * 0.14f
            val right = w * 0.86f
            val top = h * 0.23f
            val bottom = h * 0.77f
            val radius = h * 0.19f
            val headLen = w * 0.15f
            val headHalfH = h * 0.145f

            // Top loop arrow pointing right ( 🔁 upper half )
            val topArrow = Path().apply {
                moveTo(left, h * 0.45f)
                lineTo(left, top + radius)
                quadraticTo(left, top, left + radius, top)
                lineTo(right - w * 0.06f, top)
                // Arrowhead ->
                moveTo(right - w * 0.06f - headLen, top - headHalfH)
                lineTo(right - w * 0.02f, top)
                lineTo(right - w * 0.06f - headLen, top + headHalfH)
            }
            drawPath(
                path = topArrow,
                brush = arrowBrush,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Bottom loop arrow pointing left ( 🔁 lower half )
            val bottomArrow = Path().apply {
                moveTo(right, h * 0.55f)
                lineTo(right, bottom - radius)
                quadraticTo(right, bottom, right - radius, bottom)
                lineTo(left + w * 0.06f, bottom)
                // Arrowhead <-
                moveTo(left + w * 0.06f + headLen, bottom - headHalfH)
                lineTo(left + w * 0.02f, bottom)
                lineTo(left + w * 0.06f + headLen, bottom + headHalfH)
            }
            drawPath(
                path = bottomArrow,
                brush = arrowBrush,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        if (repeatMode == RepeatMode.ONE) {
            Text(
                text = "1",
                color = Color(0xFF98F7FF),
                fontSize = 6.8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun GlassmorfSyncedTitleArtistBlock(
    title: String,
    artist: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textSettings = LocalAppTextEditSettings.current
    val textMeasurer = rememberTextMeasurer()
    val lifecycleActive = rememberIsLifecycleActive()

    val titleBaseStyle = remember {
        TextStyle(
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        )
    }
    val artistBaseStyle = remember {
        TextStyle(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    val measuredTitleText = if (textSettings.isEnabled && textSettings.isAllCaps) title.uppercase() else title
    val measuredArtistText = if (textSettings.isEnabled && textSettings.isAllCaps) artist.uppercase() else artist

    val resolvedTitleStyle = remember(titleBaseStyle, textSettings, density) {
        resolveAppMergedTextStyle(titleBaseStyle, textSettings, density)
    }
    val resolvedArtistStyle = remember(artistBaseStyle, textSettings, density) {
        resolveAppMergedTextStyle(artistBaseStyle, textSettings, density)
    }

    val titleWidthPx = remember(measuredTitleText, resolvedTitleStyle, density) {
        textMeasurer.measure(text = measuredTitleText, style = resolvedTitleStyle).size.width
    }
    val artistWidthPx = remember(measuredArtistText, resolvedArtistStyle, density) {
        textMeasurer.measure(text = measuredArtistText, style = resolvedArtistStyle).size.width
    }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    val titleOverflow = if (containerWidthPx > 0) (titleWidthPx - containerWidthPx).coerceAtLeast(0) else 0
    val artistOverflow = if (containerWidthPx > 0) (artistWidthPx - containerWidthPx).coerceAtLeast(0) else 0
    val maxOverflow = maxOf(titleOverflow, artistOverflow)

    val titleScrollState = rememberScrollState()
    val artistScrollState = rememberScrollState()

    LaunchedEffect(title, artist, titleOverflow, artistOverflow, lifecycleActive, isPlaying) {
        if (!isPlaying || maxOverflow <= 0 || !lifecycleActive) {
            titleScrollState.scrollTo(0)
            artistScrollState.scrollTo(0)
            return@LaunchedEffect
        }

        val speedPxPerSec = 38f
        while (isActive) {
            titleScrollState.scrollTo(0)
            artistScrollState.scrollTo(0)
            delay(3000L)
            if (!isActive) break

            val durationMs = ((maxOverflow / speedPxPerSec) * 1000f).toInt().coerceAtLeast(1000)
            var startNanos = 0L
            var lastEmitNanos = 0L
            var doneForward = false
            while (isActive && !doneForward) {
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) {
                        startNanos = frameNanos
                        lastEmitNanos = frameNanos
                        return@withFrameNanos
                    }
                    if (frameNanos - lastEmitNanos < AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) return@withFrameNanos
                    lastEmitNanos = frameNanos
                    val elapsedMs = (frameNanos - startNanos) / 1_000_000f
                    val fraction = (elapsedMs / durationMs.toFloat()).coerceIn(0f, 1f)
                    val targetTitle = (fraction * titleOverflow).toInt()
                    val targetArtist = (fraction * artistOverflow).toInt()
                    if (titleScrollState.value != targetTitle) {
                        titleScrollState.dispatchRawDelta((targetTitle - titleScrollState.value).toFloat())
                    }
                    if (artistScrollState.value != targetArtist) {
                        artistScrollState.dispatchRawDelta((targetArtist - artistScrollState.value).toFloat())
                    }
                    if (fraction >= 1f) doneForward = true
                }
            }

            if (!isActive) break
            delay(3000L)
            if (!isActive) break

            val returnDurationMs = 500f
            var returnStartNanos = 0L
            var returnLastEmit = 0L
            var doneReturn = false
            while (isActive && !doneReturn) {
                withFrameNanos { frameNanos ->
                    if (returnStartNanos == 0L) {
                        returnStartNanos = frameNanos
                        returnLastEmit = frameNanos
                        return@withFrameNanos
                    }
                    if (frameNanos - returnLastEmit < AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) return@withFrameNanos
                    returnLastEmit = frameNanos
                    val elapsedMs = (frameNanos - returnStartNanos) / 1_000_000f
                    val fraction = (elapsedMs / returnDurationMs).coerceIn(0f, 1f)
                    val inv = 1f - fraction
                    val targetTitle = (inv * titleOverflow).toInt()
                    val targetArtist = (inv * artistOverflow).toInt()
                    if (titleScrollState.value != targetTitle) {
                        titleScrollState.dispatchRawDelta((targetTitle - titleScrollState.value).toFloat())
                    }
                    if (artistScrollState.value != targetArtist) {
                        artistScrollState.dispatchRawDelta((targetArtist - artistScrollState.value).toFloat())
                    }
                    if (fraction >= 1f) doneReturn = true
                }
            }
        }
    }

    Column(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerWidthPx = it.width },
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (titleOverflow > 0) Modifier.horizontalScroll(titleScrollState, enabled = false) else Modifier)
                .testTag("glassmorf_now_playing_title")
        ) {
            Text(
                text = title,
                color = GlassmorfColors.InkPrimary,
                style = titleBaseStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (artistOverflow > 0) Modifier.horizontalScroll(artistScrollState, enabled = false) else Modifier)
                .testTag("glassmorf_now_playing_artist")
        ) {
            Text(
                text = artist,
                color = GlassmorfColors.InkSecondary,
                style = artistBaseStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

private fun formatGlassmorfTwoDigitDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

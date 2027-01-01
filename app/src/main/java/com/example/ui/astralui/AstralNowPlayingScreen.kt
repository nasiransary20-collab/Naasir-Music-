package com.example.ui.astralui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.AutoScrollText
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.Text
import com.example.ui.components.TextButton
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.rememberIsLifecycleActive
import com.example.ui.components.resolveOrbShape
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun AstralNowPlayingScreen(
    currentSong: Song?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    allSongs: List<Song> = emptyList(),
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

    if (currentSong == null && allSongs.isEmpty()) {
        AstralBackdrop(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AstralTactileSquareButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("top_bar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = AstralColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    AstralTactileSquareButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("astral_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Settings",
                            tint = AstralColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ThemedMusicNoteIcon(
                        size = 76.dp,
                        tint = AstralColors.NeonPink,
                        contentDescription = "No tracks"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No tracks loaded",
                        color = AstralColors.InkPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select a track from your library to begin",
                        color = AstralColors.InkSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = currentSong?.albumArtUri
    var artSucceeded by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }
    var showAlbumArtCenter by remember(currentSong?.id) { mutableStateOf(false) }
    var swipeDragX by remember { mutableFloatStateOf(0f) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val baseRatio = (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekRatio by remember { mutableFloatStateOf(baseRatio) }
    val displayRatio = if (isDraggingSeek) dragSeekRatio else baseRatio
    val displayPosMs = if (isDraggingSeek) (dragSeekRatio * effectiveDuration).toLong() else currentPositionMs

    // Lifecycle-aware vinyl spin + neon radial/harmonic visualizer phase (60 FPS capped)
    val lifecycleActive = rememberIsLifecycleActive()
    val isMotionActive = isPlaying && lifecycleActive
    var vinylAngle by remember { mutableFloatStateOf(0f) }
    var wavePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isMotionActive) {
        if (!isMotionActive) return@LaunchedEffect
        var lastClockNs = 0L
        var lastEmitNs = 0L
        val spinDegPerSec = 36f // smooth 10-second full LP rotation
        val waveRadPerSec = 3.8f
        while (coroutineContext.isActive) {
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
                    vinylAngle = (vinylAngle + spinDegPerSec * dtSec) % 360f
                    wavePhase = (wavePhase + waveRadPerSec * dtSec) % (2f * PI.toFloat())
                }
            }
        }
    }

    AstralBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            // 1. Minimal Top Bar: [≡] on left, [•••] on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 6.dp)
                    .height(46.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AstralTactileSquareButton(
                    onClick = onOpenDrawer,
                    size = 42.dp,
                    modifier = Modifier.testTag("top_bar_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open Navigation Menu",
                        tint = AstralColors.InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    AstralTactileSquareButton(
                        onClick = { moreMenuExpanded = true },
                        size = 42.dp,
                        modifier = Modifier.testTag("astral_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "More Options",
                            tint = AstralColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Track Queue (${allSongs.size})") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                showQueueDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) AstralColors.NeonPink else AstralColors.InkPrimary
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

            // 2. Main Responsive Stage: Vinyl Hero + Title/3D Badge + Seekbar + 5-Button Transport Dock
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val availH = maxHeight
                val availW = maxWidth
                val discSize = minOf(availW * 0.86f, availH * 0.44f).coerceIn(136.dp, 310.dp)
                val dockHeight = (availH * 0.145f).coerceIn(62.dp, 82.dp)

                // Fixed proportional vertical slots keep all major components locked in place
                // regardless of text size scaling, song title length, or artist presence.
                val titleBoxHeight = (availH * 0.074f).coerceIn(38.dp, 52.dp)
                val titleToBadgeGap = (availH * 0.008f).coerceIn(4.dp, 8.dp)
                val badgeBoxHeight = (availH * 0.048f).coerceIn(26.dp, 34.dp)
                val badgeToArtistGap = (availH * 0.004f).coerceIn(2.dp, 4.dp)
                val artistBoxHeight = (availH * 0.036f).coerceIn(19.dp, 26.dp)
                val titleBlockHeight = titleBoxHeight + titleToBadgeGap + badgeBoxHeight + badgeToArtistGap + artistBoxHeight

                val seekCanvasHeight = 32.dp
                val timestampBoxHeight = (availH * 0.038f).coerceIn(20.dp, 26.dp)
                val seekBlockHeight = seekCanvasHeight + timestampBoxHeight
                val bottomGap = if (!isBottomBarVisible) 6.dp else 0.dp

                val remainingH = (availH - discSize - titleBlockHeight - seekBlockHeight - dockHeight - bottomGap)
                    .coerceAtLeast(0.dp)
                val slotGap = remainingH / 5f

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Spacer(modifier = Modifier.height(slotGap))

                    // Hero Vinyl Disc with Pink-to-Purple Outer Ring, Radial Equalizer & Cosmic Wave Core
                    Box(
                        modifier = Modifier
                            .size(discSize)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipeDragX = 0f },
                                    onDragEnd = {
                                        if (swipeDragX < -90f) onNext() else if (swipeDragX > 90f) onPrevious()
                                        swipeDragX = 0f
                                    },
                                    onDragCancel = { swipeDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount -> swipeDragX += dragAmount }
                                )
                            }
                            .testTag("now_playing_album_art_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        AstralVinylDiscHero(
                            discSize = discSize,
                            vinylAngle = vinylAngle,
                            wavePhase = wavePhase,
                            isPlaying = isPlaying,
                            artUri = artUri,
                            artSucceeded = artSucceeded,
                            showAlbumArtCenter = showAlbumArtCenter,
                            onToggleCenterMode = {
                                if (artSucceeded) showAlbumArtCenter = !showAlbumArtCenter
                            }
                        )

                        // Preload album art cleanly so user can tap center to view cover art if present
                        if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
                            val artRequest = remember(context, currentSong?.id, artUri) {
                                ImageRequest.Builder(context)
                                    .data(artUri)
                                    .size(360, 360)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = artRequest,
                                imageLoader = imageLoader,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(discSize * 0.34f)
                                    .clip(CircleShape)
                                    .alpha(if (showAlbumArtCenter && artSucceeded) 0.96f else 0f),
                                onSuccess = { res ->
                                    val d = res.result.drawable
                                    if (d.intrinsicWidth > 4 && d.intrinsicHeight > 4) {
                                        artSucceeded = true
                                    } else {
                                        artFailed = true
                                    }
                                },
                                onError = {
                                    artSucceeded = false
                                    artFailed = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // Title + "3D SOUND" Pill Badge + subtle Artist Subtitle (locked slot height)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(titleBlockHeight)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        val displayTitle = (currentSong?.title?.ifBlank { "ASTRAL BEATS" } ?: "ASTRAL BEATS").uppercase()
                        AutoScrollText(
                            text = displayTitle,
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp,
                                textAlign = TextAlign.Center,
                                shadow = Shadow(
                                    color = AstralColors.NeonPink.copy(alpha = 0.28f),
                                    offset = Offset.Zero,
                                    blurRadius = 14f
                                )
                            ),
                            textAlign = TextAlign.Center,
                            color = AstralColors.InkPrimary,
                            enabled = isPlaying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(titleBoxHeight)
                                .testTag("astral_now_playing_title")
                        )

                        Spacer(modifier = Modifier.height(titleToBadgeGap))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(badgeBoxHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1A1A21),
                                border = BorderStroke(1.dp, Color(0xFF424250)),
                                modifier = Modifier
                                    .clickable(onClick = onOpenEqualizer)
                                    .testTag("astral_3d_sound_badge")
                            ) {
                                Text(
                                    text = "3D SOUND",
                                    color = Color(0xFF9C9CAA),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(badgeToArtistGap))

                        val cleanArtist = currentSong?.artist?.takeIf {
                            it.isNotBlank() &&
                                !it.equals("<unknown>", ignoreCase = true) &&
                                !it.equals("Unknown Artist", ignoreCase = true)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(artistBoxHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!cleanArtist.isNullOrBlank()) {
                                Text(
                                    text = cleanArtist,
                                    color = AstralColors.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // Seekbar with Purple-to-Pink gradient fill, dark-ringed Pink dot thumb & mm:ss timestamps
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(seekBlockHeight)
                            .padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.Top
                    ) {
                        val density = LocalDensity.current
                        val seekWaveAmplitude by animateFloatAsState(
                            targetValue = if (isSeekBarWavy && isPlaying) 1f else 0f,
                            animationSpec = tween(durationMillis = 320),
                            label = "astral_seek_wave_amplitude"
                        )
                        val seekWavePath = remember { Path() }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(seekCanvasHeight)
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

                            val trackHeight = with(density) { 4.5.dp.toPx() }
                            val activeW = (w * displayRatio).coerceIn(0f, w)

                            // Unplayed charcoal track
                            if (activeW < w - 1f) {
                                drawLine(
                                    color = Color(0xFF282831),
                                    start = Offset(activeW, cy),
                                    end = Offset(w, cy),
                                    strokeWidth = trackHeight,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Active purple-to-pink glowing track (Live Wavy when selected & playing, Clean Flat otherwise)
                            if (activeW > 1f) {
                                val ampPx = with(density) { 4.0.dp.toPx() } * seekWaveAmplitude
                                val glowBrush = Brush.horizontalGradient(
                                    listOf(
                                        AstralColors.ElectricViolet.copy(alpha = 0.28f),
                                        AstralColors.NeonPink.copy(alpha = 0.34f)
                                    ),
                                    startX = 0f,
                                    endX = activeW.coerceAtLeast(12f)
                                )
                                val coreBrush = Brush.horizontalGradient(
                                    listOf(AstralColors.ElectricViolet, AstralColors.HotMagenta, AstralColors.NeonPink),
                                    startX = 0f,
                                    endX = activeW.coerceAtLeast(12f)
                                )
                                if (ampPx > 0.25f && activeW > 8f) {
                                    val wavelengthPx = with(density) { 22.dp.toPx() }.coerceAtLeast(12f)
                                    val stepPx = with(density) { 1.8.dp.toPx() }.coerceAtLeast(1.4f)
                                    val edgeFadePx = minOf(with(density) { 8.dp.toPx() }, activeW * 0.28f)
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
                                        style = Stroke(width = trackHeight * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawPath(
                                        path = seekWavePath,
                                        brush = coreBrush,
                                        style = Stroke(width = trackHeight, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                } else {
                                    drawLine(
                                        brush = glowBrush,
                                        start = Offset(0f, cy),
                                        end = Offset(activeW, cy),
                                        strokeWidth = trackHeight * 2.2f,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        brush = coreBrush,
                                        start = Offset(0f, cy),
                                        end = Offset(activeW, cy),
                                        strokeWidth = trackHeight,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }

                            // Dark circular thumb rim with bright pink dot core
                            val thumbCenterX = activeW.coerceIn(with(density) { 10.dp.toPx() }, w - with(density) { 10.dp.toPx() })
                            val thumbCenter = Offset(thumbCenterX, cy)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(AstralColors.NeonPink.copy(alpha = 0.42f), Color.Transparent),
                                    center = thumbCenter,
                                    radius = with(density) { 15.dp.toPx() }
                                ),
                                radius = with(density) { 15.dp.toPx() },
                                center = thumbCenter
                            )
                            drawCircle(
                                color = Color(0xFF191920),
                                radius = with(density) { 9.dp.toPx() },
                                center = thumbCenter
                            )
                            drawCircle(
                                color = Color(0xFF393946),
                                radius = with(density) { 9.dp.toPx() },
                                center = thumbCenter,
                                style = Stroke(width = with(density) { 1.1.dp.toPx() })
                            )
                            drawCircle(
                                color = AstralColors.NeonPink,
                                radius = with(density) { 4.2.dp.toPx() },
                                center = thumbCenter
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(timestampBoxHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatAstralDuration(displayPosMs),
                                    color = AstralColors.InkSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = formatAstralDuration(effectiveDuration),
                                    color = AstralColors.InkSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // 3. Tactile 5-Button Transport Dock matching exact screenshot silhouette
                    val dockShape = RoundedCornerShape(26.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dockHeight)
                            .shadow(
                                elevation = 14.dp,
                                shape = dockShape,
                                ambientColor = Color.Black.copy(alpha = 0.78f),
                                spotColor = Color.Black.copy(alpha = 0.85f)
                            )
                            .clip(dockShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF202028), Color(0xFF17171D))
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.4f))
                                ),
                                shape = dockShape
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("astral_transport_dock"),
                        contentAlignment = Alignment.Center
                    ) {
                        val btnStyle = LocalAppButtonStyleSettings.current
                        val customShape: Shape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Shuffle (Electric Purple accent)
                            AstralDockSmallButton(
                                icon = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                iconTint = if (shuffleEnabled) AstralColors.ElectricViolet else Color(0xFF8C5FD4),
                                isActive = shuffleEnabled,
                                glowColor = AstralColors.ElectricViolet,
                                shape = customShape,
                                testTag = "now_playing_shuffle_button",
                                onClick = onToggleShuffle
                            )

                            // 2. Previous (tap = Prev, long press = 2x Rewind)
                            AstralDockSmallButton(
                                icon = Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                iconTint = if (isRewinding) AstralColors.ElectricViolet else Color(0xFFDCDCE6),
                                isActive = isRewinding,
                                glowColor = AstralColors.ElectricViolet,
                                shape = customShape,
                                size = 46.dp,
                                iconSize = 23.dp,
                                testTag = "now_playing_prev_button",
                                onClick = onPrevious,
                                onHoldStart = onStartRewind,
                                onHoldEnd = onStopRewind
                            )

                            // 3. Center Glowing Pink-to-Purple Neon Ring Play / Pause Button
                            val isCircleOrb = customShape == CircleShape
                            val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(AstralColors.NeonPink) else AstralColors.NeonPink
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .springBounce(
                                        isCircle = isCircleOrb,
                                        shape = customShape,
                                        shadowColor = playGlow,
                                        pressedScale = 0.88f,
                                        restingGlowAlpha = 0.34f,
                                        pressedGlowAlpha = 0.72f,
                                        glowSpreadDp = 8.dp
                                    )
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = customShape,
                                        ambientColor = AstralColors.NeonPink.copy(alpha = 0.55f),
                                        spotColor = AstralColors.ElectricViolet.copy(alpha = 0.55f)
                                    )
                                    .clip(customShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF231B29), Color(0xFF16141C))
                                        )
                                    )
                                    .border(
                                        width = 2.6.dp,
                                        brush = Brush.linearGradient(
                                            listOf(AstralColors.NeonPink, AstralColors.HotMagenta, AstralColors.ElectricViolet)
                                        ),
                                        shape = customShape
                                    )
                                    .clickable(onClick = onTogglePlayPause)
                                    .testTag("now_playing_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = AstralColors.NeonPink,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            // 4. Next (tap = Next, long press = 2x Fast-Forward)
                            AstralDockSmallButton(
                                icon = Icons.Default.SkipNext,
                                contentDescription = "Next",
                                iconTint = if (isFastForwarding) AstralColors.NeonPink else Color(0xFFDCDCE6),
                                isActive = isFastForwarding,
                                glowColor = AstralColors.NeonPink,
                                shape = customShape,
                                size = 46.dp,
                                iconSize = 23.dp,
                                testTag = "now_playing_next_button",
                                onClick = onNext,
                                onHoldStart = onStartFastForward,
                                onHoldEnd = onStopFastForward
                            )

                            // 5. Repeat (Hot Pink accent)
                            val repeatIcon = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                            val repeatActive = repeatMode != RepeatMode.OFF
                            AstralDockSmallButton(
                                icon = repeatIcon,
                                contentDescription = "Repeat",
                                iconTint = if (repeatActive) AstralColors.NeonPink else Color(0xFFC95180),
                                isActive = repeatActive,
                                glowColor = AstralColors.NeonPink,
                                shape = customShape,
                                testTag = "now_playing_repeat_button",
                                onClick = onCycleRepeat
                            )
                        }
                    }

                    if (!isBottomBarVisible) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = AstralColors.CharcoalMid,
            titleContentColor = AstralColors.InkPrimary,
            textContentColor = AstralColors.InkSecondary,
            title = {
                Text(
                    text = "Up Next (${allSongs.size})",
                    fontWeight = FontWeight.Bold,
                    color = AstralColors.InkPrimary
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrent) AstralColors.NeonPink.copy(alpha = 0.16f)
                                    else Color(0xFF1F1F27)
                                )
                                .border(
                                    width = if (isCurrent) 1.dp else 0.5.dp,
                                    color = if (isCurrent) AstralColors.NeonPink.copy(alpha = 0.65f) else AstralColors.SubtleOutline,
                                    shape = RoundedCornerShape(12.dp)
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
                                    color = if (isCurrent) AstralColors.NeonPink else AstralColors.InkPrimary,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist.ifBlank { "Unknown Artist" },
                                    color = AstralColors.InkSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatAstralDuration(song.durationMs),
                                color = AstralColors.InkMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) {
                    Text("Close", color = AstralColors.NeonPink)
                }
            }
        )
    }
}

@Composable
private fun AstralVinylDiscHero(
    discSize: Dp,
    vinylAngle: Float,
    wavePhase: Float,
    isPlaying: Boolean,
    artUri: Uri?,
    artSucceeded: Boolean,
    showAlbumArtCenter: Boolean,
    onToggleCenterMode: () -> Unit
) {
    val stars = remember {
        listOf(
            Offset(-0.62f, -0.45f) to 1.4f,
            Offset(-0.35f, -0.68f) to 1.1f,
            Offset(0.18f, -0.72f) to 1.5f,
            Offset(0.55f, -0.40f) to 1.2f,
            Offset(0.68f, 0.15f) to 1.0f,
            Offset(0.45f, 0.58f) to 1.4f,
            Offset(-0.18f, 0.70f) to 1.1f,
            Offset(-0.58f, 0.44f) to 1.5f,
            Offset(-0.74f, 0.05f) to 1.0f,
            Offset(0.05f, -0.48f) to 1.2f,
            Offset(0.32f, 0.36f) to 1.1f,
            Offset(-0.36f, 0.25f) to 1.3f
        )
    }
    val wavePath = remember { Path() }

    Box(
        modifier = Modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        // Rotating Black Vinyl Platter + Grooves + Diagonal Sheen (spins smoothly when playing)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .rotate(vinylAngle)
        ) {
            if (size.minDimension <= 4f) return@Canvas
            val r = size.minDimension / 2f

            // Matte deep vinyl platter base
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF17171D), Color(0xFF0A0A0D), Color(0xFF050507)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )

            // Glossy diagonal light reflection cones
            drawArc(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.09f to Color.White.copy(alpha = 0.14f),
                    0.18f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.59f to Color.White.copy(alpha = 0.12f),
                    0.68f to Color.Transparent
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = true
            )

            // Concentric vinyl micro-grooves
            for (i in 1..10) {
                val frac = 0.40f + i * 0.054f
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFF282832) else Color(0xFF191920),
                    radius = r * frac,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
        }

        // Fixed Neon Outer Pink->Purple Ring + Radial Circular Frequency Visualizer + Inner Cosmic Wave Core
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(artSucceeded) {
                    detectTapGestures { onToggleCenterMode() }
                }
        ) {
            if (size.minDimension <= 4f) return@Canvas
            val r = size.minDimension / 2f
            val outerRingR = r * 0.91f

            // 1. Subtle recessed dark circular cradle shadow outside the neon ring
            drawCircle(
                color = Color(0xFF0B0B0F),
                radius = r * 0.97f,
                center = center,
                style = Stroke(width = 10.dp.toPx())
            )

            // 2. Glowing Neon Pink-to-Purple Outer Ring (multi-pass bloom + crisp core)
            val neonRingBrush = Brush.linearGradient(
                colors = listOf(
                    AstralColors.NeonPink,
                    Color(0xFFFF3E9D),
                    AstralColors.HotMagenta,
                    AstralColors.ElectricViolet
                ),
                start = Offset(center.x - outerRingR, center.y - outerRingR * 0.35f),
                end = Offset(center.x + outerRingR, center.y + outerRingR * 0.55f)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        AstralColors.NeonPink.copy(alpha = 0.24f),
                        AstralColors.ElectricViolet.copy(alpha = 0.24f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                radius = outerRingR,
                center = center,
                style = Stroke(width = 12.dp.toPx())
            )
            drawCircle(
                brush = neonRingBrush,
                radius = outerRingR,
                center = center,
                style = Stroke(width = 3.2.dp.toPx())
            )

            // 3. Radial Circular Frequency Bar Visualizer around the vinyl grooves
            val barCount = 84
            val baseCircleR = r * 0.625f
            val maxBarAmp = r * 0.145f
            for (i in 0 until barCount) {
                val deg = (i * (360f / barCount)) - 90f
                val rad = deg * (PI.toFloat() / 180f)
                val cosA = cos(rad)
                val sinA = sin(rad)

                // Color seamlessly blends Coral-Pink on left side -> Electric Purple on right side
                val colorT = ((cosA + 1f) * 0.5f).coerceIn(0f, 1f)
                val barColor = lerp(AstralColors.NeonPink, AstralColors.ElectricViolet, colorT)

                // Symmetric organic burst peaks matching the astral radial spectrum
                val phaseShift = if (isPlaying) wavePhase else 0.45f
                val harmonic = abs(sin(rad * 4f + phaseShift)) * 0.55f +
                    abs(cos(rad * 7f - phaseShift * 1.4f)) * 0.45f
                val ampScale = if (isPlaying) (0.28f + 0.72f * harmonic) else (0.18f + 0.52f * harmonic)
                val barHalf = (maxBarAmp * ampScale).coerceAtLeast(1.8.dp.toPx())

                val innerPoint = Offset(
                    x = center.x + (baseCircleR - barHalf * 0.42f) * cosA,
                    y = center.y + (baseCircleR - barHalf * 0.42f) * sinA
                )
                val outerPoint = Offset(
                    x = center.x + (baseCircleR + barHalf * 0.85f) * cosA,
                    y = center.y + (baseCircleR + barHalf * 0.85f) * sinA
                )
                drawLine(
                    color = barColor.copy(alpha = 0.90f),
                    start = innerPoint,
                    end = outerPoint,
                    strokeWidth = 2.0.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 4. Inner Cosmic Circle Backdrop + Glowing Ring + Harmonic Sine-Wave Emblem
            val innerR = r * 0.365f
            if (!showAlbumArtCenter || !artSucceeded) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1130), Color(0xFF0C0918), Color(0xFF07070B)),
                        center = center,
                        radius = innerR
                    ),
                    radius = innerR,
                    center = center
                )

                // Subtle starry cosmos inside center circle
                stars.forEach { (normPos, dotSize) ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.50f),
                        radius = dotSize.dp.toPx() * 0.65f,
                        center = Offset(
                            x = center.x + normPos.x * innerR * 0.84f,
                            y = center.y + normPos.y * innerR * 0.84f
                        )
                    )
                }

                // 6 Layered Horizontal Oscilloscope Harmonic Waves (tapered at ends, pink->purple)
                val waveSpanX = innerR * 0.90f
                val waveMaxY = innerR * 0.54f
                val layers = 6
                for (layer in 0 until layers) {
                    val layerFrac = layer / (layers - 1f)
                    val ampScale = 0.40f + 0.60f * (1f - abs(layerFrac * 2f - 1f) * 0.55f)
                    val freq = 2.4f + layer * 0.35f
                    val layerColor = lerp(AstralColors.NeonPink, AstralColors.ElectricViolet, layerFrac)
                    val strokeW = if (layer == 2 || layer == 3) 1.8.dp.toPx() else 1.15.dp.toPx()
                    val alpha = if (layer == 2 || layer == 3) 0.96f else 0.62f

                    wavePath.reset()
                    val steps = 56
                    for (s in 0..steps) {
                        val t = s / steps.toFloat() // 0..1 across circle diameter
                        val x = center.x - waveSpanX + t * (waveSpanX * 2f)
                        val xNorm = (t * 2f - 1f) // -1..1
                        val envelope = (1f - xNorm * xNorm).coerceAtLeast(0f).pow(1.45f)
                        val phaseOffset = (if (isPlaying) wavePhase else 0.7f) + layer * 0.65f
                        val y = center.y + sin(xNorm * PI.toFloat() * freq + phaseOffset) * waveMaxY * ampScale * envelope
                        if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(AstralColors.NeonPink.copy(alpha = alpha), layerColor.copy(alpha = alpha), AstralColors.ElectricViolet.copy(alpha = alpha)),
                            startX = center.x - waveSpanX,
                            endX = center.x + waveSpanX
                        ),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Tiny dark matte center vinyl spindle cutout
                drawCircle(
                    color = Color(0xFF09090D),
                    radius = innerR * 0.14f,
                    center = center
                )
            }

            // Inner glowing neon ring frame
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(AstralColors.NeonPink.copy(alpha = 0.30f), AstralColors.ElectricViolet.copy(alpha = 0.30f)),
                    start = Offset(center.x - innerR, center.y - innerR),
                    end = Offset(center.x + innerR, center.y + innerR)
                ),
                radius = innerR,
                center = center,
                style = Stroke(width = 7.dp.toPx())
            )
            drawCircle(
                brush = neonRingBrush,
                radius = innerR,
                center = center,
                style = Stroke(width = 2.4.dp.toPx())
            )
        }
    }
}

@Composable
private fun AstralDockSmallButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    isActive: Boolean,
    glowColor: Color,
    shape: Shape,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null
) {
    val isCircle = shape == CircleShape
    Box(
        modifier = Modifier
            .size(size)
            .springBounce(
                enabled = enabled,
                isCircle = isCircle,
                shape = shape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = if (isActive) 0.28f else 0.06f,
                pressedGlowAlpha = 0.52f,
                glowSpreadDp = 5.dp
            )
            .shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.65f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF26262F), Color(0xFF191920))
                )
            )
            .border(
                width = if (isActive) 1.4.dp else 0.9.dp,
                color = if (isActive) glowColor.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.09f),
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
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

private fun formatAstralDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

package com.example.ui.cassate

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as floatLerp
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.AutoScrollText
import com.example.ui.components.IconButton
import com.example.ui.components.Text
import com.example.ui.components.TextButton
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.rememberIsLifecycleActive
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CassateNowPlayingScreen(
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
    onLoadSongPreservingPlayState: (Song) -> Unit = onSongSelect,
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

    LaunchedEffect(currentSong?.id) {
        if (currentSong == null && allSongs.isNotEmpty()) {
            onEnsureTrackLoaded()
        }
    }

    if (currentSong == null && allSongs.isEmpty()) {
        CassateBackdrop(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("top_bar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = CassateColors.InkPrimary
                        )
                    }
                    Text(
                        text = "NOW PLAYING",
                        color = CassateColors.InkSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("cassate_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Settings",
                            tint = CassateColors.InkPrimary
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
                        size = 72.dp,
                        tint = CassateColors.AmberGlow,
                        contentDescription = "No tracks"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "NO CASSETTE LOADED",
                        color = CassateColors.InkPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select a track from your library to insert tape",
                        color = CassateColors.InkSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    var swipeDragX by remember { mutableFloatStateOf(0f) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var isCassetteDrawerOpen by remember { mutableStateOf(false) }
    var draggedSong by remember { mutableStateOf<Song?>(null) }
    var dragStartInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var drawerWidthPx by remember { mutableFloatStateOf(0f) }
    var deckBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    val haptic = LocalHapticFeedback.current
    val minDragDistancePx = with(LocalDensity.current) { 32.dp.toPx() }
    fun isDropTargetAt(pointerInRoot: Offset): Boolean {
        val dist = (pointerInRoot - dragStartInRoot).getDistance()
        if (dist < minDragDistancePx) return false
        val outsideDrawer = drawerWidthPx > 0f && (pointerInRoot.x - rootOriginInRoot.x) > drawerWidthPx * 0.86f
        val overDeck = deckBoundsInRoot != Rect.Zero && deckBoundsInRoot.inflate(24f).contains(pointerInRoot)
        return outsideDrawer || overDeck
    }
    val isHoveringDropTarget = draggedSong != null && isDropTargetAt(dragPointerInRoot)

    BackHandler {
        when {
            draggedSong != null -> draggedSong = null
            isCassetteDrawerOpen -> isCassetteDrawerOpen = false
            else -> onBack()
        }
    }

    val drawerChevronRotation by animateFloatAsState(
        targetValue = if (isCassetteDrawerOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "cassate_drawer_chevron_rotation"
    )

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val baseRatio = (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekRatio by remember { mutableFloatStateOf(baseRatio) }
    val displayRatio = if (isDraggingSeek) dragSeekRatio else baseRatio
    val displayPosMs = if (isDraggingSeek) (dragSeekRatio * effectiveDuration).toLong() else currentPositionMs

    // Lifecycle-aware reel spin, independent small wheel spin & wavy seek phase
    val lifecycleActive = rememberIsLifecycleActive()
    val isMotionActive = (isPlaying || isFastForwarding || isRewinding) && lifecycleActive
    var reelAngle by remember { mutableFloatStateOf(0f) }
    var smallGuideAngle by remember { mutableFloatStateOf(0f) }
    var pinchRollerAngle by remember { mutableFloatStateOf(0f) }
    var wavePhase by remember { mutableFloatStateOf(0f) }

    // Mechanical Magnetic Tape Head engagement:
    // 1f when Play is active (head lifts up firmly touching the magnetic tape ribbon & reel path)
    // 0f when Paused (head retracts cleanly away from the tape ribbon with a visible gap)
    val headEngagement by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cassateMagneticHeadEngagement"
    )

    // Forward Side-A playback unwinds from Left supply spool down around the left guide, across
    // the center head left-to-right, and up onto the Right take-up spool -> counter-clockwise (-deg).
    val reelDirectionSpeed = when {
        isFastForwarding -> -184f
        isRewinding -> 184f
        else -> -92f
    }

    LaunchedEffect(isMotionActive, reelDirectionSpeed) {
        if (!isMotionActive) return@LaunchedEffect
        var lastClockNs = 0L
        var lastEmitNs = 0L
        val waveRadPerSec = 3.6f
        val smallGuideSpeed = reelDirectionSpeed * 1.85f
        val pinchRollerSpeed = reelDirectionSpeed * 2.45f
        val emitThresholdNs = (AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS - 1_500_000L).coerceAtLeast(1_000_000L)
        while (coroutineContext.isActive) {
            withFrameNanos { frameNanos ->
                if (lastClockNs == 0L) {
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNs >= emitThresholdNs) {
                    val dtSec = ((frameNanos - lastClockNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    reelAngle = ((reelAngle + reelDirectionSpeed * dtSec) % 360f + 360f) % 360f
                    smallGuideAngle = ((smallGuideAngle + smallGuideSpeed * dtSec) % 360f + 360f) % 360f
                    pinchRollerAngle = ((pinchRollerAngle + pinchRollerSpeed * dtSec) % 360f + 360f) % 360f
                    wavePhase = (wavePhase + waveRadPerSec * dtSec) % (2f * PI.toFloat())
                }
            }
        }
    }

    CassateBackdrop(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    rootOriginInRoot = coords.positionInRoot()
                }
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            // 1. Minimal Metallic Top Bar: left dropdown opens hamburger Cassette Song Drawer, "NOW PLAYING" center, More/Menu right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isCassetteDrawerOpen = !isCassetteDrawerOpen },
                    modifier = Modifier.testTag("cassate_song_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isCassetteDrawerOpen) "Close Cassette Song Drawer" else "Open Cassette Song Drawer",
                        tint = if (isCassetteDrawerOpen) CassateColors.AmberGlow else CassateColors.SteelLight,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer { rotationZ = drawerChevronRotation }
                    )
                }

                Text(
                    text = "NOW PLAYING",
                    color = CassateColors.InkSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    maxLines = 1
                )

                Box {
                    IconButton(
                        onClick = { moreMenuExpanded = true },
                        modifier = Modifier.testTag("cassate_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "More Options",
                            tint = CassateColors.SteelLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Cassette Song List") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                isCassetteDrawerOpen = true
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
                            text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) Color(0xFFEF4444) else CassateColors.InkPrimary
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
                        DropdownMenuItem(
                            text = { Text("Minimize to Library") },
                            leadingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
                            onClick = {
                                moreMenuExpanded = false
                                onBack()
                            }
                        )
                    }
                }
            }

            // 2. Main Responsive Stage: Track Header + Steel Cassette Bay + Seek Bar + 5 Push Keys
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val availH = maxHeight
                val availW = maxWidth

                val titleBoxHeight = (availH * 0.068f).coerceIn(34.dp, 46.dp)
                val artistBoxHeight = (availH * 0.042f).coerceIn(20.dp, 28.dp)
                val headerBlockHeight = titleBoxHeight + 2.dp + artistBoxHeight

                // Maintain reference 1.56 : 1 cassette bay aspect ratio capped smoothly inside screen height
                val bayWidth = availW.coerceIn(240.dp, 420.dp)
                val idealBayHeight = (bayWidth / 1.50f)
                val maxBayHeight = (availH * 0.44f).coerceIn(170.dp, 280.dp)
                val bayHeight = minOf(idealBayHeight, maxBayHeight)

                val seekCanvasHeight = 28.dp
                val timestampHeight = 18.dp
                val seekBlockHeight = seekCanvasHeight + timestampHeight

                val playKeySize = (availH * 0.135f).coerceIn(60.dp, 76.dp)
                val sideKeySize = (playKeySize * 0.78f).coerceIn(48.dp, 60.dp)
                val dockRowHeight = playKeySize + 8.dp
                val bottomGap = if (!isBottomBarVisible) 6.dp else 0.dp

                val remainingH = (availH - headerBlockHeight - bayHeight - seekBlockHeight - dockRowHeight - bottomGap)
                    .coerceAtLeast(0.dp)
                val slotGap = remainingH / 4f

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Spacer(modifier = Modifier.height(slotGap * 0.55f))

                    // Title + Right Heart (symmetric 48dp balance so title remains centered) + Artist
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerBlockHeight),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val displayTitle = (currentSong?.title?.ifBlank { "NIGHT DRIVE" } ?: "NIGHT DRIVE").uppercase()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(titleBoxHeight),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.width(48.dp))
                            AutoScrollText(
                                text = displayTitle,
                                style = TextStyle(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    textAlign = TextAlign.Center
                                ),
                                textAlign = TextAlign.Center,
                                color = CassateColors.InkPrimary,
                                enabled = isPlaying,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cassate_now_playing_title")
                            )
                            IconButton(
                                onClick = { currentSong?.id?.let { onToggleFavorite(it) } },
                                modifier = Modifier.testTag("now_playing_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Remove Favorite" else "Add to Favorites",
                                    tint = if (isFavorite) Color(0xFFEF4444) else CassateColors.InkMuted,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val displayArtist = (
                            currentSong?.artist?.takeIf {
                                it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                            } ?: "UNKNOWN ARTIST"
                        ).uppercase()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(artistBoxHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayArtist,
                                color = CassateColors.InkSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.2.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // Center Brushed Steel Cassette Bay with Rotating Spools & Animated Magnetic Read Head
                    val deckLabel = (
                        currentSong?.album?.takeIf {
                            it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) && !it.equals("Music", ignoreCase = true)
                        } ?: currentSong?.title ?: "SYNTHWAVE DREAMS"
                    ).uppercase()

                    Box(
                        modifier = Modifier
                            .width(bayWidth)
                            .height(bayHeight)
                            .onGloballyPositioned { coords ->
                                deckBoundsInRoot = coords.boundsInRoot()
                            }
                            .testTag("cassate_deck_drop_target")
                    ) {
                        CassateDeckBay(
                            labelTitle = deckLabel,
                            reelAngle = reelAngle,
                            smallGuideAngle = smallGuideAngle,
                            pinchRollerAngle = pinchRollerAngle,
                            playbackRatio = displayRatio,
                            effectiveDurationMs = effectiveDuration,
                            headEngagement = headEngagement,
                            isPlaying = isPlaying,
                            modifier = Modifier
                                .fillMaxSize()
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
                                .testTag("now_playing_album_art_card")
                        )

                        if (draggedSong != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (isHoveringDropTarget) CassateColors.AmberGlow.copy(alpha = 0.22f)
                                        else Color.Black.copy(alpha = 0.14f)
                                    )
                                    .border(
                                        width = if (isHoveringDropTarget) 2.5.dp else 1.5.dp,
                                        color = if (isHoveringDropTarget) CassateColors.AmberBright else CassateColors.AmberGlow.copy(alpha = 0.70f),
                                        shape = RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isHoveringDropTarget) CassateColors.CopperAmber else Color(0xCC17181B),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isHoveringDropTarget) CassateColors.AmberBright else CassateColors.AmberGlow.copy(alpha = 0.65f)
                                    ),
                                    shadowElevation = 8.dp
                                ) {
                                    Text(
                                        text = when {
                                            isHoveringDropTarget && isPlaying -> "RELEASE TO PLAY TAPE"
                                            isHoveringDropTarget && !isPlaying -> "RELEASE TO LOAD PAUSED"
                                            else -> "DROP CASSETTE HERE"
                                        },
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // Brushed Metallic & Amber Seek Bar + Timestamps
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
                            label = "cassate_seek_wave_amplitude"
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

                            val trackHeight = with(density) { 4.dp.toPx() }
                            val activeW = (w * displayRatio).coerceIn(0f, w)

                            if (activeW < w - 1f) {
                                drawLine(
                                    color = Color(0xFF2B2E33),
                                    start = Offset(activeW, cy),
                                    end = Offset(w, cy),
                                    strokeWidth = trackHeight,
                                    cap = StrokeCap.Round
                                )
                            }

                            if (activeW > 1f) {
                                val ampPx = with(density) { 3.6.dp.toPx() } * seekWaveAmplitude
                                val coreBrush = Brush.horizontalGradient(
                                    listOf(CassateColors.CopperAmber, CassateColors.AmberGlow, CassateColors.SteelLight),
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
                                        color = CassateColors.AmberGlow.copy(alpha = 0.28f),
                                        style = Stroke(width = trackHeight * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawPath(
                                        path = seekWavePath,
                                        brush = coreBrush,
                                        style = Stroke(width = trackHeight, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                } else {
                                    drawLine(
                                        color = CassateColors.AmberGlow.copy(alpha = 0.25f),
                                        start = Offset(0f, cy),
                                        end = Offset(activeW, cy),
                                        strokeWidth = trackHeight * 2.1f,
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

                            // Metallic thumb rivet with warm amber core
                            val thumbX = activeW.coerceIn(with(density) { 8.dp.toPx() }, w - with(density) { 8.dp.toPx() })
                            val thumbCenter = Offset(thumbX, cy)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFCFD4DB), Color(0xFF6A7079), Color(0xFF2C2F35)),
                                    center = Offset(thumbX - 2f, cy - 2f),
                                    radius = with(density) { 9.dp.toPx() }
                                ),
                                radius = with(density) { 7.5.dp.toPx() },
                                center = thumbCenter
                            )
                            drawCircle(
                                color = CassateColors.AmberGlow,
                                radius = with(density) { 2.8.dp.toPx() },
                                center = thumbCenter
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(timestampHeight)
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatCassateDuration(displayPosMs),
                                color = CassateColors.InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                            Text(
                                text = formatCassateDuration(effectiveDuration),
                                color = CassateColors.InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap))

                    // 5-Key Brushed Aluminum Mechanical Push-Button Transport Deck matching photo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dockRowHeight)
                            .testTag("cassate_transport_dock"),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val repeatIcon = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                        val repeatActive = repeatMode != RepeatMode.OFF
                        CassateMechanicalPushButton(
                            onClick = onCycleRepeat,
                            socketSize = sideKeySize,
                            cornerRadius = 10.dp,
                            isLatched = repeatActive,
                            accentWhenLatched = true,
                            testTag = "now_playing_repeat_button"
                        ) { tint ->
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = "Repeat",
                                tint = tint,
                                modifier = Modifier.size(sideKeySize * 0.44f)
                            )
                        }

                        CassateMechanicalPushButton(
                            onClick = onPrevious,
                            socketSize = sideKeySize,
                            cornerRadius = 10.dp,
                            isLatched = isRewinding,
                            accentWhenLatched = isRewinding,
                            onHoldStart = onStartRewind,
                            onHoldEnd = onStopRewind,
                            testTag = "now_playing_prev_button"
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = tint,
                                modifier = Modifier.size(sideKeySize * 0.48f)
                            )
                        }

                        // Large Center Play/Pause Key: pushes down & engages the tape head onto reel tape when playing!
                        CassateMechanicalPushButton(
                            onClick = onTogglePlayPause,
                            socketSize = playKeySize,
                            cornerRadius = 12.dp,
                            isLatched = isPlaying,
                            accentWhenLatched = isPlaying,
                            testTag = "now_playing_play_pause_button"
                        ) { tint ->
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = tint,
                                modifier = Modifier.size(playKeySize * 0.48f)
                            )
                        }

                        CassateMechanicalPushButton(
                            onClick = onNext,
                            socketSize = sideKeySize,
                            cornerRadius = 10.dp,
                            isLatched = isFastForwarding,
                            accentWhenLatched = isFastForwarding,
                            onHoldStart = onStartFastForward,
                            onHoldEnd = onStopFastForward,
                            testTag = "now_playing_next_button"
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = tint,
                                modifier = Modifier.size(sideKeySize * 0.48f)
                            )
                        }

                        CassateMechanicalPushButton(
                            onClick = onToggleShuffle,
                            socketSize = sideKeySize,
                            cornerRadius = 10.dp,
                            isLatched = shuffleEnabled,
                            accentWhenLatched = true,
                            testTag = "now_playing_shuffle_button"
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = tint,
                                modifier = Modifier.size(sideKeySize * 0.44f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(slotGap * 0.65f + bottomGap))
                }
            }
        }

            // Hamburger-style slide-out Cassette Song List Drawer
            CassateHamburgerDrawerOverlay(
                visible = isCassetteDrawerOpen,
                songs = allSongs,
                currentSongId = currentSong?.id,
                isPlaying = isPlaying,
                draggedSong = draggedSong,
                isDropZoneActive = isHoveringDropTarget,
                onDrawerWidthMeasured = { drawerWidthPx = it },
                onDismiss = { isCassetteDrawerOpen = false },
                onSongTap = { selected ->
                    onSongSelect(selected)
                    isCassetteDrawerOpen = false
                },
                onDragStart = { song, rootPos ->
                    draggedSong = song
                    dragStartInRoot = rootPos
                    dragPointerInRoot = rootPos
                },
                onDragMove = { rootPos ->
                    dragPointerInRoot = rootPos
                },
                onDragEnd = {
                    val dropping = draggedSong
                    if (dropping != null && isDropTargetAt(dragPointerInRoot)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLoadSongPreservingPlayState(dropping)
                        isCassetteDrawerOpen = false
                    }
                    draggedSong = null
                },
                onDragCancel = {
                    draggedSong = null
                }
            )

            // Floating mini cassette card following finger during drag
            draggedSong?.let { activeDragged ->
                CassateFloatingDraggedTapeCard(
                    song = activeDragged,
                    pointerInRoot = dragPointerInRoot,
                    containerOriginInRoot = rootOriginInRoot,
                    isPlaying = isPlaying,
                    isOverDropTarget = isHoveringDropTarget
                )
            }
        }
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = CassateColors.BrushedCharcoalMid,
            titleContentColor = CassateColors.InkPrimary,
            textContentColor = CassateColors.InkSecondary,
            title = {
                Text(
                    text = "TAPE QUEUE (${allSongs.size})",
                    fontWeight = FontWeight.Bold,
                    color = CassateColors.InkPrimary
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isCurrent) CassateColors.AmberGlow.copy(alpha = 0.16f)
                                    else CassateColors.CardDarkTop
                                )
                                .border(
                                    width = if (isCurrent) 1.dp else 0.6.dp,
                                    color = if (isCurrent) CassateColors.AmberGlow.copy(alpha = 0.65f) else CassateColors.SubtleOutline,
                                    shape = RoundedCornerShape(10.dp)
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
                                    color = if (isCurrent) CassateColors.AmberGlow else CassateColors.InkPrimary,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist.ifBlank { "Unknown Artist" },
                                    color = CassateColors.InkSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatCassateDuration(song.durationMs),
                                color = CassateColors.InkMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) {
                    Text("Close", color = CassateColors.AmberGlow)
                }
            }
        )
    }
}

/**
 * Heavy brushed-steel cassette bay with:
 * - Outer beveled aluminum housing + recessed bay well + 4 corner Phillips screws
 * - Ivory/silver top label plate ("<ALBUM/TRACK>" + "SIDE A")
 * - Smoked translucent window with dual rotating toothed tape spools (tape fills/unwinds dynamically)
 * - Bottom tape path & animated brushed-steel Magnetic Read Head that slides UP to touch the reel tape
 *   when Play is pushed (`headEngagement -> 1f`), and retracts DOWN leaving a clear air gap when paused (`0f`).
 */
@Composable
private fun CassateDeckBay(
    labelTitle: String,
    reelAngle: Float,
    smallGuideAngle: Float,
    pinchRollerAngle: Float,
    playbackRatio: Float,
    effectiveDurationMs: Long,
    headEngagement: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedProgress = playbackRatio.coerceIn(0f, 1f)
    val leaderStartRatio = if (effectiveDurationMs > 0L) {
        (1f - (12_000f / effectiveDurationMs.toFloat())).coerceIn(0.88f, 0.95f)
    } else {
        0.90f
    }
    val whiteLeaderProgress = ((clampedProgress - leaderStartRatio) / (1f - leaderStartRatio).coerceAtLeast(0.01f))
        .coerceIn(0f, 1f)
    val frameShape = RoundedCornerShape(18.dp)
    val density = LocalDensity.current
    val engagedFactor = headEngagement.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .shadow(16.dp, frameShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(frameShape)
            .background(CassateColors.SteelFrameBrush)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color(0xFF2B2E33))
                ),
                shape = frameShape
            )
            .padding(9.dp)
    ) {
        // Dark Recessed Cassette Well
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(CassateColors.SocketWell)
                .border(1.5.dp, Color(0xFF23262B), RoundedCornerShape(12.dp))
                .padding(5.dp)
        ) {
            // Cassette Body Shell
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF26282C), Color(0xFF181A1D), Color(0xFF101114))
                        )
                    )
                    .border(1.dp, Color(0xFF3E4249), RoundedCornerShape(9.dp))
            ) {
                val shellHeightPx = with(density) { maxHeight.toPx() }
                val headBoxHeightDp = (maxHeight * 0.175f).coerceIn(28.dp, 40.dp)
                val headBoxHeightPx = with(density) { headBoxHeightDp.toPx() }
                val retractTravelPx = with(density) { (headBoxHeightDp * 0.25f).coerceIn(6.5.dp, 10.dp).toPx() }

                // Exact vertical Y ratio in shell where tape passes across the center magnetic read head
                val engagedTapeContactRatio = 0.818f
                val headTopFractionInBox = 0.08f
                val idealEngagedBoxTopPx =
                    (shellHeightPx * engagedTapeContactRatio) -
                        (headBoxHeightPx * headTopFractionInBox) +
                        with(density) { 0.4.dp.toPx() }
                val engagedBoxTopPx = idealEngagedBoxTopPx.coerceIn(0f, (shellHeightPx - headBoxHeightPx * 0.82f).coerceAtLeast(0f))
                val pausedBoxTopPx = (engagedBoxTopPx + retractTravelPx).coerceAtMost((shellHeightPx - headBoxHeightPx * 0.65f).coerceAtLeast(engagedBoxTopPx))
                val currentHeadTopPx = floatLerp(pausedBoxTopPx, engagedBoxTopPx, engagedFactor)

                // Static + rotating cassette body, main spools, spinning small wheels & tape ribbon Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 10f || h <= 10f) return@Canvas

                    // 4 Corner Phillips Screws
                    val screwOffsetX = 11.dp.toPx()
                    val screwOffsetY = 10.dp.toPx()
                    drawCassetteScrew(Offset(screwOffsetX, screwOffsetY), 4.2.dp.toPx())
                    drawCassetteScrew(Offset(w - screwOffsetX, screwOffsetY), 4.2.dp.toPx())
                    drawCassetteScrew(Offset(screwOffsetX, h - screwOffsetY), 4.2.dp.toPx())
                    drawCassetteScrew(Offset(w - screwOffsetX, h - screwOffsetY), 4.2.dp.toPx())

                    // Matte Ivory-Silver Label Plate
                    val labelLeft = w * 0.08f
                    val labelRight = w * 0.92f
                    val labelTop = h * 0.075f
                    val labelHeight = h * 0.61f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFE4E6E8), Color(0xFFC8CACF), Color(0xFFB5B8BE)),
                            startY = labelTop,
                            endY = labelTop + labelHeight
                        ),
                        topLeft = Offset(labelLeft, labelTop),
                        size = Size(labelRight - labelLeft, labelHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF34373D),
                        topLeft = Offset(labelLeft, labelTop),
                        size = Size(labelRight - labelLeft, labelHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Top ruled accent line separating title band and reel window
                    val bandLineY = labelTop + labelHeight * 0.34f
                    drawLine(
                        color = Color(0xFF4C5057),
                        start = Offset(labelLeft + 6.dp.toPx(), bandLineY),
                        end = Offset(labelRight - 6.dp.toPx(), bandLineY),
                        strokeWidth = 1.1.dp.toPx()
                    )

                    // Center Translucent Smoked Reel Window
                    val winLeft = w * 0.145f
                    val winWidth = w * 0.63f
                    val winTop = labelTop + labelHeight * 0.40f
                    val winHeight = labelHeight * 0.50f
                    val winRadius = winHeight / 2f

                    // Window dark frame + inner recess
                    drawRoundRect(
                        color = Color(0xFF2B2E33),
                        topLeft = Offset(winLeft - 3.dp.toPx(), winTop - 3.dp.toPx()),
                        size = Size(winWidth + 6.dp.toPx(), winHeight + 6.dp.toPx()),
                        cornerRadius = CornerRadius(winRadius + 3.dp.toPx(), winRadius + 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF0A0B0D),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winWidth, winHeight),
                        cornerRadius = CornerRadius(winRadius, winRadius)
                    )

                    val leftHubCenter = Offset(winLeft + winRadius * 1.12f, winTop + winHeight / 2f)
                    val rightHubCenter = Offset(winLeft + winWidth - winRadius * 1.12f, winTop + winHeight / 2f)
                    val hubR = (winHeight * 0.36f).coerceAtLeast(8.dp.toPx())

                    // Dynamic 1:1 song-duration-synced tape pancake radii:
                    // Left supply spool unwinds linearly across 0%..100% of song duration down to empty hub;
                    // Right take-up spool fills symmetrically from empty hub up to full cassette capacity.
                    val minTapeR = hubR * 1.02f
                    val maxTapeR = (winHeight * 0.488f).coerceAtLeast(hubR * 1.32f)
                    val leftTapeR = floatLerp(maxTapeR, minTapeR, clampedProgress)
                    val rightTapeR = floatLerp(minTapeR, maxTapeR, clampedProgress)

                    // White cassette leader collar on left spool as song approaches end duration
                    if (whiteLeaderProgress > 0f) {
                        val whiteCollarR = (hubR * 1.24f).coerceAtMost(winHeight * 0.48f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFDCE1E7), Color(0xFFF6F8FA), Color(0xFFD6DBE2)),
                                center = leftHubCenter,
                                radius = whiteCollarR
                            ),
                            radius = whiteCollarR,
                            center = leftHubCenter,
                            alpha = (0.45f + 0.55f * whiteLeaderProgress).coerceIn(0f, 1f)
                        )
                    }

                    // Brown magnetic tape pancakes inside cassette label window
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1F1612), Color(0xFF473025), Color(0xFF2B1C15)),
                            center = leftHubCenter,
                            radius = leftTapeR
                        ),
                        radius = leftTapeR,
                        center = leftHubCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1F1612), Color(0xFF473025), Color(0xFF2B1C15)),
                            center = rightHubCenter,
                            radius = rightTapeR
                        ),
                        radius = rightTapeR,
                        center = rightHubCenter
                    )

                    // White leader ribbon trailing out of left hub as remaining magnetic tape finishes
                    if (whiteLeaderProgress > 0.12f) {
                        val hubLeadEndY = (winTop + winHeight).coerceAtMost(h * 0.72f)
                        drawLine(
                            color = Color(0xFFF4F6F9).copy(alpha = ((whiteLeaderProgress - 0.12f) / 0.35f).coerceIn(0f, 0.95f)),
                            start = Offset(leftHubCenter.x - hubR * 0.92f, leftHubCenter.y + hubR * 0.35f),
                            end = Offset(w * 0.145f - ((h * 0.072f).coerceAtLeast(7.dp.toPx()) * 0.86f), hubLeadEndY),
                            strokeWidth = 2.0.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Smoked window center bridge + vertical gauge tick marks
                    val bridgeW = winWidth * 0.24f
                    val bridgeLeft = winLeft + (winWidth - bridgeW) / 2f
                    drawRect(
                        color = Color(0xFF14161A).copy(alpha = 0.85f),
                        topLeft = Offset(bridgeLeft, winTop + 2.dp.toPx()),
                        size = Size(bridgeW, winHeight - 4.dp.toPx())
                    )
                    for (t in 0..4) {
                        val tx = bridgeLeft + (bridgeW * (0.18f + t * 0.16f))
                        drawLine(
                            color = Color(0xFF6B7078),
                            start = Offset(tx, winTop + winHeight * 0.34f),
                            end = Offset(tx, winTop + winHeight * 0.66f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Dual Spinning Toothed Steel Cassette Hubs
                    drawToothedReelHub(center = leftHubCenter, radius = hubR, angleDeg = reelAngle)
                    drawToothedReelHub(center = rightHubCenter, radius = hubR, angleDeg = reelAngle)

                    // Window beveled rim
                    drawRoundRect(
                        color = Color(0xFF565B63),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winWidth, winHeight),
                        cornerRadius = CornerRadius(winRadius, winRadius),
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    // Bottom Lower Bridge, Guide Rollers (small rotating wheels) & Tape Ribbon Path
                    val bridgeTopY = h * 0.72f
                    val leftGuide = Offset(w * 0.145f, h * 0.848f)
                    val rightGuide = Offset(w * 0.855f, h * 0.848f)
                    val guideR = (h * 0.072f).coerceAtLeast(7.dp.toPx())

                    // Lower inner pinch rollers (also rotating cleanly)
                    val leftPinch = Offset(w * 0.31f, h * 0.872f)
                    val rightPinch = Offset(w * 0.69f, h * 0.872f)
                    val pinchR = (h * 0.055f).coerceAtLeast(5.5.dp.toPx())
                    drawPinchRoller(leftPinch, pinchR, angleDeg = pinchRollerAngle)
                    drawPinchRoller(rightPinch, pinchR, angleDeg = pinchRollerAngle)

                    // Tape Y coordinate routed over the pinch rollers and flush across the center head crown when playing
                    val pinchCrownY = leftPinch.y - pinchR * 0.84f
                    val centerHeadContactY = h * engagedTapeContactRatio
                    val tapePassY = floatLerp(
                        h * 0.834f, // Relaxed tape line while head is retracted
                        centerHeadContactY, // Pulled taut flush against the engaged magnetic read head
                        engagedFactor
                    )

                    val headCenterPoint = Offset(w * 0.50f, tapePassY - (0.6.dp.toPx() * engagedFactor))
                    val tapePath = Path().apply {
                        moveTo(leftGuide.x - guideR * 0.86f, bridgeTopY)
                        lineTo(leftGuide.x - guideR * 0.78f, leftGuide.y + guideR * 0.25f)
                        lineTo(leftPinch.x, pinchCrownY)
                        lineTo(w * 0.415f, floatLerp(h * 0.834f, centerHeadContactY + 0.6.dp.toPx(), engagedFactor))
                        lineTo(headCenterPoint.x, headCenterPoint.y)
                        lineTo(w * 0.585f, floatLerp(h * 0.834f, centerHeadContactY + 0.6.dp.toPx(), engagedFactor))
                        lineTo(rightPinch.x, pinchCrownY)
                        lineTo(rightGuide.x + guideR * 0.78f, rightGuide.y + guideR * 0.25f)
                        lineTo(rightGuide.x + guideR * 0.86f, bridgeTopY)
                    }
                    drawPath(
                        path = tapePath,
                        color = Color(0xFF5D4031),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = tapePath,
                        color = Color(0xFFA87B62).copy(alpha = 0.62f + 0.28f * engagedFactor),
                        style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // White leader tape unwinding from left roller toward and touching the center Magnetic Read Head
                    if (whiteLeaderProgress > 0f) {
                        val leftToHeadPath = Path().apply {
                            moveTo(leftGuide.x - guideR * 0.86f, bridgeTopY)
                            lineTo(leftGuide.x - guideR * 0.78f, leftGuide.y + guideR * 0.25f)
                            lineTo(leftPinch.x, pinchCrownY)
                            lineTo(w * 0.415f, floatLerp(h * 0.834f, centerHeadContactY + 0.6.dp.toPx(), engagedFactor))
                            // Reach directly across the head crown at song end (touching head)
                            lineTo(w * 0.515f, headCenterPoint.y)
                        }
                        val leaderMeasure = PathMeasure().apply { setPath(leftToHeadPath, false) }
                        val leaderLen = leaderMeasure.length * whiteLeaderProgress
                        if (leaderLen > 1f) {
                            val activeLeaderSegment = Path()
                            leaderMeasure.getSegment(0f, leaderLen, activeLeaderSegment, true)
                            drawPath(
                                path = activeLeaderSegment,
                                color = Color(0xFFEAEEF3),
                                style = Stroke(width = 2.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = activeLeaderSegment,
                                color = Color.White.copy(alpha = 0.92f),
                                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            // Visible splice band where white leader meets brown magnetic tape
                            val splicePos = leaderMeasure.getPosition(leaderLen)
                            drawCircle(
                                color = Color(0xFFD9DEE5),
                                radius = 2.2.dp.toPx(),
                                center = splicePos
                            )
                        }
                    }

                    // Draw spinning small brushed-silver guide wheels with brass collar & radial lug holes
                    drawSilverGuideRoller(leftGuide, guideR, angleDeg = smallGuideAngle)
                    drawSilverGuideRoller(rightGuide, guideR, angleDeg = smallGuideAngle)
                }

                // Top Label Text Row & "SIDE A" inside exact label region
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.fillMaxHeight(0.085f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .fillMaxHeight(0.20f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelTitle,
                            color = Color(0xFF1A1C1F),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // SIDE A text aligned on right of translucent reel window
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .fillMaxHeight(0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "SIDE",
                                color = Color(0xFF25282D),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "A",
                                color = Color(0xFF17191C),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Animated Brushed Steel Magnetic Read Head Carriage at bottom center:
                // Positioned in shell coordinates so when Playing (`headEngagement = 1f`), its silver
                // head crown presses directly flush against the tape ribbon (`engagedTapeContactRatio`)
                // with zero gap, and when Paused (`headEngagement = 0f`), it drops down ~9.5dp cleanly.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, currentHeadTopPx.roundToInt()) }
                        .width(128.dp)
                        .height(headBoxHeightDp)
                        .semantics {
                            stateDescription = buildString {
                                append(
                                    if (isPlaying) {
                                        "Magnetic head engaged touching reel tape"
                                    } else {
                                        "Magnetic head retracted paused"
                                    }
                                )
                                if (whiteLeaderProgress >= 0.90f) {
                                    append(", white leader touching head")
                                } else if (whiteLeaderProgress > 0f) {
                                    append(", white leader active")
                                }
                            }
                        }
                        .testTag("cassate_tape_head")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (w <= 4f || h <= 4f) return@Canvas

                        // Side mounting steel bracket wings + rivets
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF7B8089), Color(0xFF474B52))
                            ),
                            topLeft = Offset(w * 0.08f, h * 0.30f),
                            size = Size(w * 0.84f, h * 0.56f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawCircle(Color(0xFF202226), radius = 2.6.dp.toPx(), center = Offset(w * 0.14f, h * 0.58f))
                        drawCircle(Color(0xFF202226), radius = 2.6.dp.toPx(), center = Offset(w * 0.24f, h * 0.48f))
                        drawCircle(Color(0xFF202226), radius = 2.6.dp.toPx(), center = Offset(w * 0.76f, h * 0.48f))
                        drawCircle(Color(0xFF202226), radius = 2.6.dp.toPx(), center = Offset(w * 0.86f, h * 0.58f))

                        // Central curved polished magnetic read/write head core
                        val headW = w * 0.32f
                        val headLeft = (w - headW) / 2f
                        val headTop = h * headTopFractionInBox
                        val headHeight = h * 0.82f
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF6A6F78),
                                    Color(0xFFEAEEF3),
                                    Color(0xFFA7ADB6),
                                    Color(0xFFE0E5EB),
                                    Color(0xFF545860)
                                ),
                                startX = headLeft,
                                endX = headLeft + headW
                            ),
                            topLeft = Offset(headLeft, headTop),
                            size = Size(headW, headHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF2A2D32),
                            topLeft = Offset(headLeft, headTop),
                            size = Size(headW, headHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Machined tape contact groove & warm active tape-contact line when engaged
                        val grooveY = headTop + headHeight * 0.46f
                        drawLine(
                            color = Color(0xFF25282D),
                            start = Offset(headLeft + 2.dp.toPx(), grooveY),
                            end = Offset(headLeft + headW - 2.dp.toPx(), grooveY),
                            strokeWidth = 1.6.dp.toPx()
                        )
                        val whiteHeadTouch = (whiteLeaderProgress - 0.78f).coerceIn(0f, 0.22f) / 0.22f
                        if (engagedFactor > 0.1f || whiteHeadTouch > 0.1f) {
                            val contactAlpha = maxOf(engagedFactor, whiteHeadTouch)
                            val contactColor = if (whiteHeadTouch > 0.2f) Color(0xFFF6F8FA) else Color(0xFF7B543D)
                            drawLine(
                                color = contactColor.copy(alpha = 0.90f * contactAlpha),
                                start = Offset(headLeft + 2.dp.toPx(), headTop + 0.8.dp.toPx()),
                                end = Offset(headLeft + headW - 2.dp.toPx(), headTop + 0.8.dp.toPx()),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = if (whiteHeadTouch > 0.2f) Color.White.copy(alpha = 0.85f * whiteHeadTouch)
                                else CassateColors.AmberGlow.copy(alpha = 0.55f * engagedFactor),
                                start = Offset(headLeft + 4.dp.toPx(), headTop + 2.4.dp.toPx()),
                                end = Offset(headLeft + headW - 4.dp.toPx(), headTop + 2.4.dp.toPx()),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCassetteScrew(center: Offset, radius: Float) {
    drawCircle(color = Color(0xFF0B0C0E), radius = radius + 1.dp.toPx(), center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF646971), Color(0xFF292B30)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    val slot = radius * 0.56f
    drawLine(Color(0xFF101114), Offset(center.x - slot, center.y), Offset(center.x + slot, center.y), strokeWidth = 1.dp.toPx())
    drawLine(Color(0xFF101114), Offset(center.x, center.y - slot), Offset(center.x, center.y + slot), strokeWidth = 1.dp.toPx())
}

private fun DrawScope.drawToothedReelHub(center: Offset, radius: Float, angleDeg: Float) {
    rotate(degrees = angleDeg, pivot = center) {
        // Outer white-silver flange
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF1F3F5), Color(0xFFA8AEB7), Color(0xFF6A7078)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        // Dark toothed inner cutout ring
        val innerHoleR = radius * 0.66f
        drawCircle(color = Color(0xFF111316), radius = innerHoleR, center = center)
        // 6 inner drive teeth
        val teeth = 6
        for (i in 0 until teeth) {
            val a = (i * (360f / teeth)) * (PI.toFloat() / 180f)
            val startR = innerHoleR * 0.56f
            val endR = innerHoleR * 1.02f
            drawLine(
                color = Color(0xFFD5D9DF),
                start = Offset(center.x + cos(a) * startR, center.y + sin(a) * startR),
                end = Offset(center.x + cos(a) * endR, center.y + sin(a) * endR),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Butt
            )
        }
        // Center axle pin
        drawCircle(
            color = Color(0xFF6D737C),
            radius = radius * 0.34f,
            center = center,
            style = Stroke(width = 1.3.dp.toPx())
        )
        drawCircle(color = Color(0xFF0A0B0D), radius = radius * 0.22f, center = center)
    }
}

private fun DrawScope.drawSilverGuideRoller(center: Offset, radius: Float, angleDeg: Float) {
    drawCircle(color = Color.Black, radius = radius + 1.5.dp.toPx(), center = center)
    // Stationary metallic highlight disc (avoids directional light strobing during rotation)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE7EAEE), Color(0xFF9399A2), Color(0xFF454950)),
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF282B30),
        radius = radius * 0.78f,
        center = center,
        style = Stroke(width = 0.9.dp.toPx())
    )
    // Only the 6 machined lug holes & spoke marks rotate
    rotate(degrees = angleDeg, pivot = center) {
        val holeCount = 6
        val holeOrbitR = radius * 0.58f
        val holeR = (radius * 0.13f).coerceAtLeast(1.3.dp.toPx())
        for (i in 0 until holeCount) {
            val a = (i * (360f / holeCount)) * (PI.toFloat() / 180f)
            val holeCenter = Offset(center.x + cos(a) * holeOrbitR, center.y + sin(a) * holeOrbitR)
            drawCircle(color = Color(0xFF1A1C20), radius = holeR, center = holeCenter)
            drawLine(
                color = Color(0xFFCFD4DB).copy(alpha = 0.55f),
                start = Offset(center.x + cos(a) * (radius * 0.36f), center.y + sin(a) * (radius * 0.36f)),
                end = Offset(center.x + cos(a) * (radius * 0.88f), center.y + sin(a) * (radius * 0.88f)),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    }
    // Warm brass inner bushing collar & central dark axle pin
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFD6B97E), Color(0xFF8C7448)),
            center = center,
            radius = radius * 0.42f
        ),
        radius = radius * 0.38f,
        center = center
    )
    drawCircle(color = Color(0xFF191B1E), radius = radius * 0.19f, center = center)
}

private fun DrawScope.drawPinchRoller(center: Offset, radius: Float, angleDeg: Float) {
    drawCircle(color = Color.Black, radius = radius + 1.5.dp.toPx(), center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4A4E56), Color(0xFF1B1D21)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(color = Color(0xFF777C85), radius = radius * 0.40f, center = center)
    rotate(degrees = angleDeg, pivot = center) {
        for (i in 0 until 4) {
            val a = (i * 90f) * (PI.toFloat() / 180f)
            drawLine(
                color = Color(0xFF282B30),
                start = Offset(center.x + cos(a) * (radius * 0.18f), center.y + sin(a) * (radius * 0.18f)),
                end = Offset(center.x + cos(a) * (radius * 0.42f), center.y + sin(a) * (radius * 0.42f)),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
    drawCircle(color = Color(0xFF111214), radius = radius * 0.2f, center = center)
}

internal fun formatCassateDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

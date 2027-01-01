package com.example.ui.dualplayer

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.audio.DualDeckState
import com.example.audio.DualDelayTarget
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AutoScrollText
import com.example.ui.components.IconButton
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.springBounce
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DualPlayerNowPlayingScreen(
    allSongs: List<Song>,
    // Deck A (Main AudioPlayerManager)
    deckASong: Song?,
    deckAIsPlaying: Boolean,
    deckAPositionMs: Long,
    deckADurationMs: Long,
    deckAShuffleEnabled: Boolean,
    deckARepeatMode: RepeatMode,
    deckAIsFastForwarding: Boolean,
    deckAIsRewinding: Boolean,
    // Deck B + Sync & ms Delay State
    dualState: DualDeckState,
    // Callbacks
    onToggleSyncSameSong: (Boolean) -> Unit,
    onSetDeckADelayMs: (Long) -> Unit,
    onSetDeckBDelayMs: (Long) -> Unit,
    onSetBothDecksDelayMs: (Long) -> Unit,
    onTestDelayedPlay: () -> Unit,
    onDeckATogglePlayPause: () -> Unit,
    onDeckASeekTo: (Long) -> Unit,
    onDeckANext: () -> Unit,
    onDeckAPrevious: () -> Unit,
    onDeckAToggleShuffle: () -> Unit,
    onDeckACycleRepeat: () -> Unit,
    onDeckASelectSong: (Song) -> Unit,
    onDeckAStartFastForward: () -> Unit,
    onDeckAStopFastForward: () -> Unit,
    onDeckAStartRewind: () -> Unit,
    onDeckAStopRewind: () -> Unit,
    onDeckBTogglePlayPause: () -> Unit,
    onDeckBSeekTo: (Long) -> Unit,
    onDeckBNext: () -> Unit,
    onDeckBPrevious: () -> Unit,
    onDeckBToggleShuffle: () -> Unit,
    onDeckBCycleRepeat: () -> Unit,
    onDeckBSelectSong: (Song) -> Unit,
    onDeckBStartFastForward: () -> Unit,
    onDeckBStopFastForward: () -> Unit,
    onDeckBStartRewind: () -> Unit,
    onDeckBStopRewind: () -> Unit,
    onEnsureTrackLoaded: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(deckASong?.id, allSongs.size) {
        if (deckASong == null && allSongs.isNotEmpty()) {
            onEnsureTrackLoaded()
        }
    }

    var delayDialogTarget by remember { mutableStateOf<DualDelayTarget?>(null) }
    var songPickerDeck by remember { mutableStateOf<String?>(null) } // "A" or "B"

    DualPlayerBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Header Bar matching reference screenshot: [≡] [Logo] Naasir Music   [⚙]
            DualPlayerNowPlayingTopBar(
                onOpenDrawer = onOpenDrawer,
                onOpenSettings = onOpenSettings
            )

            // 2. Sub-header strip: DUAL PLAYER MODE   [🔗 SYNC SAME SONG (toggle)]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C1620))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "DUAL PLAYER MODE",
                    color = DualPlayerColors.InkSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1
                )

                SyncSameSongPillToggle(
                    enabled = dualState.syncSameSong,
                    onToggle = { onToggleSyncSameSong(!dualState.syncSameSong) }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(DualPlayerColors.DividerLine)
            )

            // 3. Main Dual Deck Stage (Deck A + Deck B stacked cleanly with adaptive sizing)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val useScroll = maxHeight < 520.dp
                val deckCardMinHeight = if (useScroll) 265.dp else 0.dp
                val stageModifier = if (useScroll) {
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                }

                Column(
                    modifier = stageModifier,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // DECK A (Neon Lime / Olive Green)
                    DualDeckCard(
                        deckLabel = "DECK A",
                        statusBadge = if (dualState.syncSameSong) "SYNCED • MAIN" else "INDEPENDENT",
                        subtitleLabel = if (dualState.syncSameSong) "Synchronized Track" else "Tap to choose track",
                        song = deckASong,
                        isPlaying = deckAIsPlaying,
                        positionMs = deckAPositionMs,
                        durationMs = deckADurationMs.coerceAtLeast(deckASong?.durationMs ?: 0L),
                        shuffleEnabled = deckAShuffleEnabled,
                        repeatMode = deckARepeatMode,
                        isFastForwarding = deckAIsFastForwarding,
                        isRewinding = deckAIsRewinding,
                        delayMs = dualState.deckADelayMs,
                        remainingDelayMs = dualState.deckARemainingDelayMs,
                        isDelayScheduled = dualState.deckAScheduledPlay,
                        accentColor = DualPlayerColors.DeckAGreen,
                        accentBright = DualPlayerColors.DeckAGreenBright,
                        pillBg = DualPlayerColors.DeckAGreenPillBg,
                        cardBrush = DualPlayerColors.DeckACardBrush,
                        syncEnabled = dualState.syncSameSong,
                        tagPrefix = "deck_a",
                        onPickSong = { songPickerDeck = "A" },
                        onTogglePlayPause = onDeckATogglePlayPause,
                        onSeekTo = onDeckASeekTo,
                        onNext = onDeckANext,
                        onPrevious = onDeckAPrevious,
                        onToggleShuffle = onDeckAToggleShuffle,
                        onCycleRepeat = onDeckACycleRepeat,
                        onStartFastForward = onDeckAStartFastForward,
                        onStopFastForward = onDeckAStopFastForward,
                        onStartRewind = onDeckAStartRewind,
                        onStopRewind = onDeckAStopRewind,
                        onOpenDelayDialog = { delayDialogTarget = DualDelayTarget.DECK_A },
                        modifier = if (useScroll) {
                            Modifier
                                .fillMaxWidth()
                                .height(deckCardMinHeight)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        }
                    )

                    // DECK B (Warm Amber / Gold)
                    val deckBDisplaySong = if (dualState.syncSameSong) (deckASong ?: dualState.deckBSong) else dualState.deckBSong
                    val deckBDisplayDuration = dualState.deckBDurationMs
                        .coerceAtLeast(deckBDisplaySong?.durationMs ?: 0L)
                    DualDeckCard(
                        deckLabel = "DECK B",
                        statusBadge = if (dualState.syncSameSong) "SYNCED • SAME SONG" else "INDEPENDENT",
                        subtitleLabel = if (dualState.syncSameSong) "Synchronized Track" else "Tap to choose track",
                        song = deckBDisplaySong,
                        isPlaying = dualState.deckBIsPlaying,
                        positionMs = dualState.deckBPositionMs,
                        durationMs = deckBDisplayDuration,
                        shuffleEnabled = if (dualState.syncSameSong) deckAShuffleEnabled else dualState.deckBShuffleEnabled,
                        repeatMode = if (dualState.syncSameSong) deckARepeatMode else dualState.deckBRepeatMode,
                        isFastForwarding = if (dualState.syncSameSong) deckAIsFastForwarding else dualState.deckBIsFastForwarding,
                        isRewinding = if (dualState.syncSameSong) deckAIsRewinding else dualState.deckBIsRewinding,
                        delayMs = dualState.deckBDelayMs,
                        remainingDelayMs = dualState.deckBRemainingDelayMs,
                        isDelayScheduled = dualState.deckBScheduledPlay,
                        accentColor = DualPlayerColors.DeckBAmber,
                        accentBright = DualPlayerColors.DeckBAmberBright,
                        pillBg = DualPlayerColors.DeckBAmberPillBg,
                        cardBrush = DualPlayerColors.DeckBCardBrush,
                        syncEnabled = dualState.syncSameSong,
                        tagPrefix = "deck_b",
                        onPickSong = { songPickerDeck = "B" },
                        onTogglePlayPause = onDeckBTogglePlayPause,
                        onSeekTo = onDeckBSeekTo,
                        onNext = onDeckBNext,
                        onPrevious = onDeckBPrevious,
                        onToggleShuffle = onDeckBToggleShuffle,
                        onCycleRepeat = onDeckBCycleRepeat,
                        onStartFastForward = onDeckBStartFastForward,
                        onStopFastForward = onDeckBStopFastForward,
                        onStartRewind = onDeckBStartRewind,
                        onStopRewind = onDeckBStopRewind,
                        onOpenDelayDialog = { delayDialogTarget = DualDelayTarget.DECK_B },
                        modifier = if (useScroll) {
                            Modifier
                                .fillMaxWidth()
                                .height(deckCardMinHeight)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        }
                    )
                }
            }
        }
    }

    // Millisecond Delay Modal Dialog (Deck A, Deck B, or Both A+B)
    delayDialogTarget?.let { target ->
        DualPlayerDelayDialog(
            initialTarget = target,
            deckADelayMs = dualState.deckADelayMs,
            deckBDelayMs = dualState.deckBDelayMs,
            syncSameSong = dualState.syncSameSong,
            onSetDeckADelayMs = onSetDeckADelayMs,
            onSetDeckBDelayMs = onSetDeckBDelayMs,
            onSetBothDecksDelayMs = onSetBothDecksDelayMs,
            onTestDelayedPlay = onTestDelayedPlay,
            onDismiss = { delayDialogTarget = null }
        )
    }

    // Song Picker Dialog for Deck A or Deck B
    songPickerDeck?.let { deck ->
        val isA = deck == "A"
        DualPlayerSongPickerDialog(
            deckLabel = if (isA) "Deck A" else "Deck B",
            accent = if (isA) DualPlayerColors.DeckAGreen else DualPlayerColors.DeckBAmber,
            songs = allSongs,
            currentSongId = if (isA) deckASong?.id else dualState.deckBSong?.id,
            onSelectSong = { chosen ->
                if (isA) onDeckASelectSong(chosen) else onDeckBSelectSong(chosen)
            },
            onDismiss = { songPickerDeck = null }
        )
    }
}

@Composable
private fun DualPlayerNowPlayingTopBar(
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DualPlayerColors.NavyTop.copy(alpha = 0.96f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("top_bar_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open Navigation Menu",
                        tint = DualPlayerColors.InkPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                NaasirMusicLogo(
                    size = 30.dp,
                    animatedWavePulse = true,
                    glowIntensity = 0.55f
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Naasir Music",
                    color = DualPlayerColors.InkPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("top_bar_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = DualPlayerColors.InkSecondary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun SyncSameSongPillToggle(
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val borderColor = if (enabled) DualPlayerColors.DeckAGreen else DualPlayerColors.SubtleOutline
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(
            listOf(Color(0xFF1F381C), Color(0xFF3A3519))
        )
    } else {
        Brush.horizontalGradient(
            listOf(DualPlayerColors.CardNavyTop, DualPlayerColors.CardNavyBottom)
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, borderColor.copy(alpha = if (enabled) 0.85f else 0.7f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onToggle)
            .testTag("dual_sync_same_song_toggle")
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush)
                .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = "Sync Same Song",
                tint = if (enabled) DualPlayerColors.DeckAGreenBright else DualPlayerColors.InkMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "SYNC SAME SONG",
                color = if (enabled) DualPlayerColors.DeckBAmberBright else DualPlayerColors.InkSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Crisp compact toggle track
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (enabled) DualPlayerColors.DeckAGreen.copy(alpha = 0.52f)
                        else Color(0xFF283745)
                    )
                    .border(
                        width = 1.dp,
                        color = if (enabled) DualPlayerColors.DeckAGreenBright else DualPlayerColors.SubtleOutline,
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (enabled) DualPlayerColors.DeckAGreenBright else DualPlayerColors.InkSecondary)
                )
            }
        }
    }
}

@Composable
private fun DualDeckCard(
    deckLabel: String,
    statusBadge: String,
    subtitleLabel: String,
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFastForwarding: Boolean,
    isRewinding: Boolean,
    delayMs: Long,
    remainingDelayMs: Long,
    isDelayScheduled: Boolean,
    accentColor: Color,
    accentBright: Color,
    pillBg: Color,
    cardBrush: Brush,
    syncEnabled: Boolean,
    tagPrefix: String,
    onPickSong: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onStartFastForward: () -> Unit,
    onStopFastForward: () -> Unit,
    onStartRewind: () -> Unit,
    onStopRewind: () -> Unit,
    onOpenDelayDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = rememberAppImageLoader(context)
    val shape = RoundedCornerShape(18.dp)
    val safeDuration = durationMs.coerceAtLeast(1L)
    val ratio = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .drawBehind {
                // Soft outer neon rim glow matching reference image
                drawRoundRect(
                    color = accentColor.copy(alpha = if (isPlaying || isDelayScheduled) 0.19f else 0.10f),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(width = 7.dp.toPx())
                )
            }
            .clip(shape)
            .background(cardBrush)
            .border(
                width = 1.4.dp,
                color = accentColor.copy(alpha = if (isPlaying) 0.78f else 0.56f),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("${tagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Header row: DECK A | [SYNCED • MAIN]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = deckLabel,
                    color = accentBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = pillBg,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f))
                ) {
                    Text(
                        text = statusBadge,
                        color = accentBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 2. Track info row (tappable to change track!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onPickSong)
                    .padding(vertical = 2.dp)
                    .testTag("${tagPrefix}_track_picker"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF0E1720))
                        .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val artUri = song?.albumArtUri
                    if (artUri != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(artUri)
                                .size(128, 128)
                                .crossfade(false)
                                .build(),
                            imageLoader = imageLoader,
                            contentDescription = song?.title ?: "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ThemedMusicNoteIcon(
                            size = 24.dp,
                            tint = accentBright,
                            contentDescription = null
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AutoScrollText(
                        text = song?.title ?: "Tap to select a track",
                        color = DualPlayerColors.InkPrimary,
                        style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = song?.artist ?: "No track loaded",
                        color = DualPlayerColors.InkSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (syncEnabled) Icons.Default.Link else Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = accentColor.copy(alpha = 0.88f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = subtitleLabel,
                            color = accentColor.copy(alpha = 0.90f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Center Glowing Circular Waveform Ring Visualizer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center
            ) {
                DualDeckCircularWaveform(
                    isPlaying = isPlaying,
                    accentColor = accentColor,
                    accentBright = accentBright,
                    sizeDp = 74.dp
                )
            }

            // 4. Glowing Seek Bar + Timestamps
            Column(modifier = Modifier.fillMaxWidth()) {
                DualDeckSeekBar(
                    progressRatio = ratio,
                    durationMs = safeDuration,
                    accentColor = accentColor,
                    accentBright = accentBright,
                    onSeekTo = onSeekTo,
                    tag = "${tagPrefix}_seek_bar"
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDualMs(positionMs),
                        color = DualPlayerColors.InkSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.testTag("${tagPrefix}_position_text")
                    )
                    Text(
                        text = formatDualMs(durationMs),
                        color = DualPlayerColors.InkSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.testTag("${tagPrefix}_duration_text")
                    )
                }
            }

            // 5. Transport Row: Shuffle | Prev | Play/Pause Circle | Next | Repeat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("${tagPrefix}_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "$deckLabel Shuffle",
                        tint = if (shuffleEnabled) accentBright else DualPlayerColors.InkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .holdableTransportGesture(
                            onClick = onPrevious,
                            onHoldStart = onStartRewind,
                            onHoldEnd = onStopRewind
                        )
                        .testTag("${tagPrefix}_prev_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "$deckLabel Previous",
                        tint = if (isRewinding) accentBright else accentColor,
                        modifier = Modifier.size(27.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .springBounce(
                            shadowColor = accentColor,
                            pressedScale = 0.88f,
                            restingGlowAlpha = if (isPlaying) 0.30f else 0.14f,
                            pressedGlowAlpha = 0.62f,
                            glowSpreadDp = 8.dp,
                            isCircle = true
                        )
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isPlaying) 0.22f else 0.12f))
                        .border(2.2.dp, accentBright, CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("${tagPrefix}_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "$deckLabel Pause" else "$deckLabel Play",
                        tint = accentBright,
                        modifier = Modifier.size(29.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .holdableTransportGesture(
                            onClick = onNext,
                            onHoldStart = onStartFastForward,
                            onHoldEnd = onStopFastForward
                        )
                        .testTag("${tagPrefix}_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "$deckLabel Next",
                        tint = if (isFastForwarding) accentBright else accentColor,
                        modifier = Modifier.size(27.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("${tagPrefix}_repeat_button")
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "$deckLabel Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) accentBright else DualPlayerColors.InkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // 6. Centered DELAY pill button (opens exact ms control for Deck A, Deck B, or Both)
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isDelayScheduled || delayMs > 0L) accentColor.copy(alpha = 0.20f) else pillBg,
                border = BorderStroke(
                    width = if (isDelayScheduled) 1.4.dp else 1.dp,
                    color = accentColor.copy(alpha = if (isDelayScheduled || delayMs > 0L) 0.90f else 0.50f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .clickable(onClick = onOpenDelayDialog)
                    .testTag("${tagPrefix}_delay_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "$deckLabel Delay",
                        tint = accentBright,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isDelayScheduled) {
                            "DELAYING: ${remainingDelayMs}ms"
                        } else {
                            "DELAY: ${delayMs}ms"
                        },
                        color = accentBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DualDeckCircularWaveform(
    isPlaying: Boolean,
    accentColor: Color,
    accentBright: Color,
    sizeDp: Dp
) {
    val transition = rememberInfiniteTransition(label = "dual_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "dual_wave_phase"
    )
    val activePhase = if (isPlaying) phase else 0.4f
    val barWeights = remember {
        listOf(
            0.18f, 0.30f, 0.52f, 0.78f, 0.56f, 0.34f, 0.22f,
            0.36f, 0.26f, 0.48f, 0.88f, 0.62f, 0.40f, 0.24f, 0.16f
        )
    }

    Canvas(modifier = Modifier.size(sizeDp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = size.minDimension * 0.40f

        // Soft ambient radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isPlaying) 0.20f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.54f
            ),
            radius = size.minDimension * 0.54f,
            center = Offset(cx, cy)
        )

        // Outer subtle undulating wave ring
        val outerPath = Path()
        val points = 72
        for (i in 0..points) {
            val theta = (i.toFloat() / points.toFloat()) * 2f * PI.toFloat()
            val wobble = if (isPlaying) {
                (sin(theta * 5f + activePhase * 2f) * 2.4f + cos(theta * 3f - activePhase) * 1.4f).dp.toPx()
            } else {
                (sin(theta * 5f) * 1.1f).dp.toPx()
            }
            val r = baseRadius + 4.dp.toPx() + wobble
            val x = cx + cos(theta) * r
            val y = cy + sin(theta) * r
            if (i == 0) outerPath.moveTo(x, y) else outerPath.lineTo(x, y)
        }
        outerPath.close()
        drawPath(
            path = outerPath,
            color = accentColor.copy(alpha = if (isPlaying) 0.48f else 0.26f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Crisp inner circle ring
        drawCircle(
            color = accentBright.copy(alpha = if (isPlaying) 0.92f else 0.72f),
            radius = baseRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Mirrored vertical audio equalizer bars inside the circle
        val barCount = barWeights.size
        val usableWidth = baseRadius * 1.62f
        val step = usableWidth / barCount.toFloat()
        val startX = cx - usableWidth / 2f + step / 2f
        val maxHalfHeight = baseRadius * 0.52f
        val barWidth = (step * 0.46f).coerceAtLeast(1.5.dp.toPx())

        barWeights.forEachIndexed { idx, baseWeight ->
            val dynamicMod = if (isPlaying) {
                0.55f + 0.45f * sin(activePhase * 2.2f + idx * 0.65f)
            } else {
                0.85f
            }
            val halfH = (maxHalfHeight * baseWeight * dynamicMod).coerceAtLeast(1.5.dp.toPx())
            val x = startX + idx * step
            drawLine(
                color = accentBright.copy(alpha = if (isPlaying) 0.95f else 0.78f),
                start = Offset(x, cy - halfH),
                end = Offset(x, cy + halfH),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DualDeckSeekBar(
    progressRatio: Float,
    durationMs: Long,
    accentColor: Color,
    accentBright: Color,
    onSeekTo: (Long) -> Unit,
    tag: String
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(progressRatio) }
    val displayRatio = if (isDragging) dragRatio else progressRatio

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    if (size.width <= 0) return@detectTapGestures
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekTo((frac * durationMs).toLong())
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        isDragging = true
                        dragRatio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeekTo((dragRatio * durationMs).toLong())
                        isDragging = false
                    },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        dragRatio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    }
                )
            }
            .testTag(tag)
    ) {
        val cy = size.height / 2f
        val trackH = 5.5.dp.toPx()
        val thumbR = 6.5.dp.toPx()
        val trackW = size.width
        val fillX = (displayRatio * trackW).coerceIn(0f, trackW)

        // Inactive track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(trackW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
        )

        // Active filled track with soft glow
        if (fillX > 0f) {
            drawRoundRect(
                color = accentColor.copy(alpha = 0.28f),
                topLeft = Offset(0f, cy - trackH),
                size = Size(fillX, trackH * 2f),
                cornerRadius = CornerRadius(trackH, trackH)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(accentColor, accentBright)),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(fillX, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
        }

        // Glowing circular thumb
        drawCircle(
            color = accentColor.copy(alpha = 0.35f),
            radius = thumbR + 4.dp.toPx(),
            center = Offset(fillX, cy)
        )
        drawCircle(
            color = accentBright,
            radius = thumbR,
            center = Offset(fillX, cy)
        )
    }
}

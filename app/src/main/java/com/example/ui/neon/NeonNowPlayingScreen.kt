package com.example.ui.neon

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import com.example.ui.components.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RepeatMode
import com.example.model.Song
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeonNowPlayingScreen(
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
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: () -> Unit = {},
    onStopFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopRewind: () -> Unit = {},
    onBack: () -> Unit = {},
    isPartyGuest: Boolean = false,
    partyBadgeText: String = "",
    onOpenPartyControls: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(currentSong?.id) {
        if (currentSong == null && allSongs.isNotEmpty()) {
            onEnsureTrackLoaded()
        }
    }

    var localSearchQuery by remember { mutableStateOf("") }

    if (currentSong == null && allSongs.isEmpty()) {
        NeonFrostedBackdrop(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = NeonUiColors.PurpleNeon,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No songs found",
                    color = NeonUiColors.InkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open library to scan and play songs",
                    color = NeonUiColors.InkSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val progressRatio = (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    val progressPercent = (progressRatio * 100f).roundToInt().coerceIn(0, 100)
    val formatLabel = remember(currentSong?.uri, currentSong?.title) {
        detectAudioFormatLabel(currentSong)
    }

    val searchMatches = remember(localSearchQuery, allSongs) {
        if (localSearchQuery.isBlank()) {
            emptyList()
        } else {
            allSongs.filter {
                it.title.contains(localSearchQuery, ignoreCase = true) ||
                    it.artist.contains(localSearchQuery, ignoreCase = true) ||
                    it.album.contains(localSearchQuery, ignoreCase = true)
            }.take(8)
        }
    }

    var swipeDragX by remember { mutableFloatStateOf(0f) }

    NeonFrostedBackdrop(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeonGlowingSearchBar(
                        query = localSearchQuery,
                        placeholder = "Search tracks...",
                        onQueryChange = { localSearchQuery = it },
                        testTag = "neon_now_playing_search_bar"
                    )

                    if (isPartyGuest) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NeonUiColors.PurpleNeon.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clickable { onOpenPartyControls() }
                                .testTag("party_guest_host_control_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Party Mode",
                                    tint = NeonUiColors.PurpleNeon,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = partyBadgeText.ifBlank { "Listen Together • Host Control" },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonUiColors.VioletDeep
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Centered Album / Playlist label + Track Title + Artist + Right Heart
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentSong?.album?.takeIf { it.isNotBlank() }?.let { "Album: $it" }
                                    ?: "Now Playing",
                                color = NeonUiColors.InkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentSong?.title ?: "Audio Track",
                                color = NeonUiColors.InkPrimary,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee()
                                    .testTag("now_playing_title_box")
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentSong?.artist?.ifBlank { "Unknown Artist" } ?: "Naasir Music",
                                color = NeonUiColors.InkSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee()
                                    .testTag("now_playing_subtitle_box")
                            )
                        }

                        IconButton(
                            onClick = { currentSong?.id?.let { onToggleFavorite(it) } },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(44.dp)
                                .testTag("now_playing_heart_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                                tint = if (isFavorite) NeonUiColors.PurpleNeon else NeonUiColors.PurpleNeon.copy(alpha = 0.72f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Cosmic Neon Disc + Right-Side % Dial Pod (matches Screenshot 2 centerpiece)
                NeonCosmicTurntableCenterpiece(
                    isPlaying = isPlaying,
                    progressRatio = progressRatio,
                    progressPercent = progressPercent,
                    formatLabel = formatLabel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isPartyGuest) {
                            if (isPartyGuest) return@pointerInput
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

                Spacer(modifier = Modifier.height(10.dp))

                // Acoustic ruler ticks + Cyan/Purple Capsule Seek Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeonAcousticRulerTicks(progressRatio = progressRatio)
                    Spacer(modifier = Modifier.height(6.dp))
                    NeonCapsuleSeekBar(
                        currentPositionMs = currentPositionMs,
                        durationMs = effectiveDuration,
                        onSeekTo = { if (!isPartyGuest) onSeekTo(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_progress_slider")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2-Row Neon Circular Transport Controls (matches Screenshot 2)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Row 1: Shuffle & Repeat orbs
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeonOrbControlButton(
                            size = 52.dp,
                            glowColor = NeonUiColors.MagentaNeon,
                            isHighlighted = shuffleEnabled,
                            enabled = !isPartyGuest,
                            onClick = onToggleShuffle,
                            testTag = "shuffle_button"
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) Color.White else Color(0xFFCBD5E1),
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        NeonOrbControlButton(
                            size = 52.dp,
                            glowColor = NeonUiColors.PurpleNeon,
                            isHighlighted = repeatMode != RepeatMode.OFF,
                            enabled = !isPartyGuest,
                            onClick = onCycleRepeat,
                            testTag = "repeat_button"
                        ) {
                            Icon(
                                imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Repeat: ${repeatMode.name}",
                                tint = if (repeatMode != RepeatMode.OFF) Color.White else Color(0xFFCBD5E1),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 2: Previous (<<) + Center Play/Pause Orb + Next (>>)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeonHoldableOrbButton(
                            size = 58.dp,
                            glowColor = if (isRewinding) NeonUiColors.CyanBright else Color(0xFF94A3B8),
                            isActiveGlow = isRewinding,
                            enabled = !isPartyGuest,
                            onClick = onPrevious,
                            onHoldStart = onStartRewind,
                            onHoldEnd = onStopRewind,
                            testTag = "previous_button"
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastRewind,
                                contentDescription = "Previous Track",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        // Large Center Cosmic Play/Pause Orb
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                NeonUiColors.PurpleNeon.copy(alpha = 0.55f),
                                                NeonUiColors.MagentaNeon.copy(alpha = 0.25f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.minDimension * 0.68f
                                    )
                                }
                                .shadow(
                                    elevation = 14.dp,
                                    shape = CircleShape,
                                    ambientColor = NeonUiColors.PurpleNeon,
                                    spotColor = NeonUiColors.MagentaNeon
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFF281E4B), Color(0xFF15192B))
                                    )
                                )
                                .border(
                                    width = 3.dp,
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            NeonUiColors.PurpleNeon,
                                            NeonUiColors.CyanBright,
                                            NeonUiColors.MagentaNeon,
                                            NeonUiColors.PurpleNeon
                                        )
                                    ),
                                    shape = CircleShape
                                )
                                .clickable(enabled = !isPartyGuest) { onTogglePlayPause() }
                                .testTag("play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = NeonUiColors.CyanBright,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        NeonHoldableOrbButton(
                            size = 58.dp,
                            glowColor = if (isFastForwarding) NeonUiColors.CyanBright else Color(0xFF94A3B8),
                            isActiveGlow = isFastForwarding,
                            enabled = !isPartyGuest,
                            onClick = onNext,
                            onHoldStart = onStartFastForward,
                            onHoldEnd = onStopFastForward,
                            testTag = "next_button"
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = "Next Track",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // Inline frosted search results overlay when user types in "Search tracks..."
            if (localSearchQuery.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFEAEFF6).copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, NeonUiColors.SearchBorderBrush),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 60.dp)
                ) {
                    if (searchMatches.isEmpty()) {
                        Box(
                            modifier = Modifier.padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching tracks",
                                color = NeonUiColors.InkSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.height((searchMatches.size.coerceAtMost(5) * 56).dp)
                        ) {
                            items(searchMatches, key = { it.id }) { song ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            localSearchQuery = ""
                                            onSongSelect(song)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = NeonUiColors.PurpleNeon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            color = NeonUiColors.InkPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = song.artist.ifBlank { "Unknown Artist" },
                                            color = NeonUiColors.InkSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun NeonCosmicTurntableCenterpiece(
    isPlaying: Boolean,
    progressRatio: Float,
    progressPercent: Int,
    formatLabel: String,
    modifier: Modifier = Modifier
) {
    val lifecycleActive = com.example.ui.components.rememberIsLifecycleActive()
    val phase by com.example.ui.components.rememberCappedAnimationPhase(
        isActive = isPlaying && lifecycleActive,
        cycleDurationMs = 1600,
        targetValue = (2f * PI).toFloat(),
        targetFps = com.example.ui.components.AnimationFramePacer.TARGET_MAX_FPS
    )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val discSize = (maxWidth * 0.62f).coerceIn(195.dp, 240.dp)
        val podSize = (discSize * 0.30f).coerceIn(58.dp, 74.dp)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Left Spacer to keep main disc visually centered while pod sits on the right
            Spacer(modifier = Modifier.width(podSize * 0.45f))

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.width(discSize + podSize * 0.62f)
            ) {
                // Main Cosmic Disc + Cyan Glowing Waveform
                Box(
                    modifier = Modifier.size(discSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        // Soft outer purple/magenta aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NeonUiColors.PurpleNeon.copy(alpha = 0.48f),
                                    NeonUiColors.MagentaNeon.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = r * 1.18f
                            ),
                            radius = r * 1.18f,
                            center = center
                        )

                        // Cosmic nebula ring background
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF4C1D95),
                                    Color(0xFF06B6D4),
                                    Color(0xFF9333EA),
                                    Color(0xFFD946EF),
                                    Color(0xFF3B0764),
                                    Color(0xFF4C1D95)
                                ),
                                center = center
                            ),
                            radius = r * 0.96f,
                            center = center
                        )

                        // Frosted white-lavender outer rim bevel
                        drawCircle(
                            color = Color(0xFFE9D5FF),
                            radius = r * 0.96f,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Tiny star specks in the cosmic outer ring
                        val starAngles = listOf(18f, 44f, 82f, 128f, 165f, 210f, 248f, 295f, 330f)
                        starAngles.forEachIndexed { idx, deg ->
                            val rad = Math.toRadians(deg.toDouble())
                            val dist = r * (0.85f + (idx % 3) * 0.03f)
                            val sx = center.x + (dist * cos(rad)).toFloat()
                            val sy = center.y + (dist * sin(rad)).toFloat()
                            drawCircle(
                                color = if (idx % 2 == 0) Color.White.copy(alpha = 0.85f) else NeonUiColors.CyanBright,
                                radius = if (idx % 3 == 0) 1.8.dp.toPx() else 1.2.dp.toPx(),
                                center = Offset(sx, sy)
                            )
                        }

                        // Inner brushed dark gunmetal disc
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF2B3144), Color(0xFF191D2B), Color(0xFF131623)),
                                center = center,
                                radius = r * 0.80f
                            ),
                            radius = r * 0.80f,
                            center = center
                        )

                        // Thin glowing inner rim
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(NeonUiColors.CyanBright, NeonUiColors.MagentaNeon, NeonUiColors.CyanBright)
                            ),
                            radius = r * 0.80f,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )

                        // Engraved concentric & orbital decorative grooves
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = r * 0.62f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawOval(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = Offset(center.x - r * 0.56f, center.y - r * 0.24f),
                            size = Size(r * 1.12f, r * 0.48f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawOval(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = Offset(center.x - r * 0.24f, center.y - r * 0.56f),
                            size = Size(r * 0.48f, r * 1.12f),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Center Glowing Cyan Audio Waveform Bars (11 bars matching Screenshot 2)
                        val barHeights = listOf(0.14f, 0.24f, 0.44f, 0.28f, 0.56f, 0.68f, 0.48f, 0.34f, 0.42f, 0.22f, 0.14f)
                        val barCount = barHeights.size
                        val waveWidth = r * 0.96f
                        val spacing = waveWidth / barCount
                        val startX = center.x - waveWidth / 2f + spacing / 2f

                        barHeights.forEachIndexed { idx, baseFrac ->
                            val animScale = if (isPlaying) {
                                0.72f + 0.34f * sin(phase + idx * 0.65f)
                            } else 1f
                            val barH = (r * 0.68f * baseFrac * animScale).coerceAtLeast(6.dp.toPx())
                            val x = startX + idx * spacing
                            // Subtle cyan glow
                            drawLine(
                                color = NeonUiColors.CyanBright.copy(alpha = 0.35f),
                                start = Offset(x, center.y - barH / 2f),
                                end = Offset(x, center.y + barH / 2f),
                                strokeWidth = 5.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            // Bright cyan core bar
                            drawLine(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFFA5F3FC), NeonUiColors.CyanNeon, Color(0xFF06B6D4))
                                ),
                                start = Offset(x, center.y - barH / 2f),
                                end = Offset(x, center.y + barH / 2f),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Protruding Right-Side Percentage Dial Pod + Format Label ("96 KHz / FLAC")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(y = 18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(podSize)
                            .shadow(10.dp, CircleShape, ambientColor = NeonUiColors.PurpleNeon)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF1C2338), Color(0xFF0E1322))
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFE9D5FF), NeonUiColors.CyanBright, NeonUiColors.PurpleNeon)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            val totalTicks = 28
                            val filledTicks = (progressRatio * totalTicks).roundToInt().coerceIn(0, totalTicks)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension / 2f
                            val innerR = outerR * 0.72f

                            for (i in 0 until totalTicks) {
                                val deg = -90f + (360f / totalTicks) * i
                                val rad = Math.toRadians(deg.toDouble())
                                val start = Offset(cx + (innerR * cos(rad)).toFloat(), cy + (innerR * sin(rad)).toFloat())
                                val end = Offset(cx + (outerR * cos(rad)).toFloat(), cy + (outerR * sin(rad)).toFloat())
                                drawLine(
                                    color = if (i < filledTicks) NeonUiColors.CyanNeon else Color.White.copy(alpha = 0.22f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Text(
                            text = "$progressPercent%",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "96 KHz\n$formatLabel",
                        color = NeonUiColors.InkPrimary,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonAcousticRulerTicks(progressRatio: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.68f)
            .height(22.dp)
    ) {
        val count = 29
        val spacing = size.width / (count - 1)
        val centerIdx = count / 2f
        for (i in 0 until count) {
            val distFromCenter = kotlin.math.abs(i - centerIdx) / centerIdx
            val frac = (1f - distFromCenter).coerceIn(0.15f, 1f)
            val tickH = size.height * (0.22f + 0.78f * frac * frac)
            val x = i * spacing
            val isActive = (i.toFloat() / (count - 1)) <= progressRatio
            drawLine(
                color = if (isActive) NeonUiColors.InkSecondary.copy(alpha = 0.55f) else NeonUiColors.InkMuted.copy(alpha = 0.30f),
                start = Offset(x, size.height),
                end = Offset(x, size.height - tickH),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun NeonCapsuleSeekBar(
    currentPositionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val baseRatio = (currentPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(baseRatio) }
    val displayRatio = if (isDragging) dragRatio else baseRatio

    BoxWithConstraints(
        modifier = modifier
            .height(34.dp)
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekTo((ratio * safeDuration).toLong())
                }
            }
            .pointerInput(safeDuration) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragRatio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragRatio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeekTo((dragRatio * safeDuration).toLong())
                        isDragging = false
                    },
                    onDragCancel = { isDragging = false }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val capsuleShape = RoundedCornerShape(50)
        val knobSize = 28.dp
        val maxKnobOffsetPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxWidth - knobSize).toPx().coerceAtLeast(0f)
        }

        // Capsule track + cyan-to-teal progress fill + embedded timestamps
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .shadow(4.dp, capsuleShape)
                .clip(capsuleShape)
                .background(Color(0xFF3E3B5A))
                .border(1.2.dp, Color.White.copy(alpha = 0.72f), capsuleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayRatio.coerceAtLeast(0.03f))
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0F766E),
                                Color(0xFF06B6D4),
                                Color(0xFF38BDF8)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatMs(if (isDragging) (dragRatio * safeDuration).toLong() else currentPositionMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("current_playback_timestamp")
                )
                Text(
                    text = formatMs(safeDuration),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("total_duration_timestamp")
                )
            }
        }

        // 3D Glowing Cyan Circular Knob
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((displayRatio * maxKnobOffsetPx).roundToInt(), 0) }
                .size(knobSize)
                .shadow(8.dp, CircleShape, ambientColor = NeonUiColors.CyanBright, spotColor = NeonUiColors.CyanBright)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFA5F3FC), NeonUiColors.CyanBright, Color(0xFF0E7490))
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
        )
    }
}

@Composable
private fun NeonOrbControlButton(
    size: Dp,
    glowColor: Color,
    isHighlighted: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val auraAlpha = if (isHighlighted) 0.55f else 0.30f
    Box(
        modifier = Modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = auraAlpha), Color.Transparent)
                    ),
                    radius = this.size.minDimension * 0.72f
                )
            }
            .shadow(8.dp, CircleShape, ambientColor = glowColor, spotColor = glowColor)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF26203E), Color(0xFF171828))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        glowColor.copy(alpha = if (isHighlighted) 1f else 0.7f),
                        NeonUiColors.PurpleNeon.copy(alpha = if (isHighlighted) 1f else 0.65f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun NeonHoldableOrbButton(
    size: Dp,
    glowColor: Color,
    isActiveGlow: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(8.dp, CircleShape, ambientColor = if (isActiveGlow) glowColor else Color(0xFF94A3B8))
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF242738), Color(0xFF171A27))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (isActiveGlow) NeonUiColors.CyanBright else Color.White.copy(alpha = 0.75f),
                        if (isActiveGlow) NeonUiColors.PurpleNeon else Color(0xFF94A3B8).copy(alpha = 0.55f)
                    )
                ),
                shape = CircleShape
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onHoldStart() },
                    onPress = {
                        tryAwaitRelease()
                        onHoldEnd()
                    }
                )
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun detectAudioFormatLabel(song: Song?): String {
    val raw = ((song?.uri?.toString() ?: "") + " " + (song?.title ?: "")).lowercase()
    return when {
        raw.contains(".flac") -> "FLAC"
        raw.contains(".wav") -> "WAV"
        raw.contains(".alac") -> "ALAC"
        raw.contains(".aac") -> "AAC"
        raw.contains(".m4a") -> "M4A"
        raw.contains(".ogg") -> "OGG"
        raw.contains(".opus") -> "OPUS"
        raw.contains(".mp3") -> "MP3"
        else -> "FLAC"
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

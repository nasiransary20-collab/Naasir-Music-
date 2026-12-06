package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.springBounce
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppThemePalette
import com.example.model.CustomThemeSettings
import com.example.model.DEFAULT_PALETTE
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AutoScrollText
import com.example.ui.components.HoldableIconButton
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.ThemedMusicNoteArtworkCard
import com.example.ui.components.TouchableProgressBar
import com.example.ui.components.resolveOrbShape
import com.example.util.AppImageLoader
import kotlin.math.cos
import kotlin.math.sin

/**
 * Now Playing Screen:
 * Intentionally contains NO delete button (deletion is exposed inside the song list's 3-dots menu).
 */
@Composable
fun NowPlayingScreen(
    currentSong: Song?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    autoRotateActive: Boolean,
    isFavorite: Boolean,
    allSongs: List<Song> = emptyList(),
    customThemeSettings: CustomThemeSettings = CustomThemeSettings(),
    themePalette: AppThemePalette = DEFAULT_PALETTE,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkipBackward10: () -> Unit = {},
    onSkipForward10: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onToggleFavorite: (Long) -> Unit = {},
    onSongSelect: (Song) -> Unit = {},
    onEnsureTrackLoaded: () -> Unit = {},
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    albumArtStyle: String = "Classic Cover",
    spinningVinyl: Boolean = false,
    onStartFastForward: () -> Unit = {},
    onStopFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopRewind: () -> Unit = {},
    onBack: () -> Unit = {},
    onMinimize: () -> Unit = {},
    isPartyGuest: Boolean = false,
    partyBadgeText: String = "",
    onOpenPartyControls: () -> Unit = {},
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
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(themePalette.ambientBackdropBrush)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No songs found",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Open library to scan and play songs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val effectiveAccent = if (customThemeSettings.isEnabled) {
        customThemeSettings.colorMap.playPauseButtonColor
    } else {
        themePalette.primaryAccent
    }
    val secondaryAccent = if (customThemeSettings.isEnabled) {
        customThemeSettings.colorMap.skipRewindButtonColor
    } else {
        themePalette.secondaryAccent
    }
    val seekColor = if (customThemeSettings.isEnabled) {
        customThemeSettings.colorMap.seekBarColor
    } else {
        themePalette.seekBarActiveTrack
    }

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val trackIndex = if (currentSong != null) allSongs.indexOfFirst { it.id == currentSong.id } else -1

    val lifecycleActive = com.example.ui.components.rememberIsLifecycleActive()
    val blinkAlpha by com.example.ui.components.rememberCappedOscillation(
        isActive = !isPlaying && lifecycleActive,
        minValue = 0.35f,
        maxValue = 1.0f,
        halfCycleMs = 700,
        targetFps = 30,
        pausedValue = 1.0f
    )

    var swipeDragX by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(themePalette.ambientBackdropBrush)
    ) {
        val adaptiveArtSize = minOf(maxWidth * 0.84f, maxHeight * 0.43f, 340.dp).coerceAtLeast(180.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
        if (isPartyGuest) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF10B981).copy(alpha = 0.16f),
                modifier = Modifier
                    .clickable { onOpenPartyControls() }
                    .testTag("party_guest_host_control_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Party Mode",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = partyBadgeText.ifBlank { "Listen Together • Host Control" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Album Art / Walkman / Neo Light + Orbital Ring Presentation
        Box(
            modifier = Modifier
                .size(adaptiveArtSize)
                .aspectRatio(1f)
                .pointerInput(isPartyGuest) {
                    if (isPartyGuest) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { swipeDragX = 0f },
                        onDragEnd = {
                            if (swipeDragX < -90f) {
                                onNext()
                            } else if (swipeDragX > 90f) {
                                onPrevious()
                            }
                            swipeDragX = 0f
                        },
                        onDragCancel = { swipeDragX = 0f },
                        onHorizontalDrag = { _, dragAmount -> swipeDragX += dragAmount }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (autoRotateActive) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("orbital_ring_canvas")
                ) {
                    drawCircle(
                        color = effectiveAccent.copy(alpha = 0.25f),
                        radius = size.minDimension / 2f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = secondaryAccent.copy(alpha = 0.45f),
                        radius = size.minDimension * 0.47f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            AlbumArtPresentation(
                songTitle = currentSong?.title ?: "Audio Track",
                songArtist = currentSong?.artist ?: "Naasir Music",
                artUri = currentSong?.albumArtUri,
                albumArtStyle = albumArtStyle,
                isPlaying = isPlaying,
                spinningVinyl = spinningVinyl,
                accentColor = effectiveAccent,
                secondaryColor = secondaryAccent,
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .testTag("now_playing_album_art_card")
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = isFastForwarding || isRewinding || autoRotateActive,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.testTag("playback_gesture_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SurroundSound,
                            contentDescription = null,
                            tint = effectiveAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isFastForwarding -> ">> 2x Speed"
                                isRewinding -> "<< Rewind"
                                else -> "360° 3D Orbit"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = effectiveAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Centered Title & Subtitle + Right-Aligned Heart below subtitle (matches screenshot layout)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_title_box"),
                contentAlignment = Alignment.Center
            ) {
                AutoScrollText(
                    text = currentSong?.title ?: "Audio Track",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        textAlign = TextAlign.Center
                    ),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_subtitle_box"),
                contentAlignment = Alignment.Center
            ) {
                AutoScrollText(
                    text = if (currentSong != null) {
                        "${currentSong.artist} • ${currentSong.album}"
                    } else {
                        "Music"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    ),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { currentSong?.id?.let { onToggleFavorite(it) } },
                    modifier = Modifier
                        .size(48.dp)
                        .springBounce(
                            shadowColor = if (isFavorite) Color(0xFFEF4444) else effectiveAccent,
                            pressedScale = 0.86f,
                            restingGlowAlpha = if (isFavorite) 0.24f else 0.10f,
                            pressedGlowAlpha = 0.56f,
                            glowSpreadDp = 8.dp,
                            isCircle = true
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), CircleShape)
                        .testTag("now_playing_heart_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                        tint = if (isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        // Interactive Seek Bar + Timestamps with centered plain blue track counter
        Column(modifier = Modifier.fillMaxWidth()) {
            TouchableProgressBar(
                currentPositionMs = currentPositionMs,
                durationMs = effectiveDuration,
                onSeekTo = if (isPartyGuest) { _ -> } else onSeekTo,
                isPlaying = isPlaying,
                wavy = isSeekBarWavy,
                activeColor = seekColor,
                tag = "track_progress_slider",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatMs(currentPositionMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .alpha(if (isPlaying) 1f else blinkAlpha)
                        .testTag("current_playback_timestamp")
                )

                val isNeoLightStyle = albumArtStyle == "Neo Light" || albumArtStyle == "Cassette Tape"
                Text(
                    text = if (trackIndex >= 0 && allSongs.isNotEmpty()) {
                        if (isNeoLightStyle) "${trackIndex + 1} / ${allSongs.size}" else "${trackIndex + 1}  /  ${allSongs.size}"
                    } else {
                        if (isNeoLightStyle) "1 / 1" else "1  /  1"
                    },
                    style = if (isNeoLightStyle) {
                        MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                    } else {
                        MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                    },
                    fontSize = if (isNeoLightStyle) 8.5.sp else 13.sp,
                    fontWeight = if (isNeoLightStyle) FontWeight.Medium else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("standard_track_counter_badge")
                )

                Text(
                    text = formatMs(effectiveDuration),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("total_duration_timestamp")
                )
            }
        }

        // Staggered Transport Controls: Shuffle & Repeat above left/right, Previous / Play / Next centered below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val btnStyle = LocalAppButtonStyleSettings.current
            val hostSurface = MaterialTheme.colorScheme.surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shuffleShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val shuffleBg = if (btnStyle.isEnabled) {
                    btnStyle.resolveBackgroundBrush(
                        primaryFallback = effectiveAccent,
                        secondaryFallback = secondaryAccent,
                        isOutlinedVariant = !shuffleEnabled,
                        surfaceColor = hostSurface
                    )
                } else {
                    androidx.compose.ui.graphics.SolidColor(
                        if (shuffleEnabled) effectiveAccent.copy(alpha = 0.22f) else Color.Transparent
                    )
                }
                val shuffleBorder = if (btnStyle.isEnabled) {
                    btnStyle.resolveBorderStroke(
                        primaryFallback = effectiveAccent,
                        isOutlinedVariant = !shuffleEnabled,
                        surfaceColor = hostSurface
                    )
                } else {
                    BorderStroke(
                        width = if (shuffleEnabled) 1.5.dp else 1.dp,
                        color = if (shuffleEnabled) effectiveAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                }
                val shuffleTint = if (btnStyle.isEnabled) {
                    btnStyle.resolveContentColor(
                        primaryFallback = effectiveAccent,
                        textFallback = Color.White,
                        isOutlinedVariant = !shuffleEnabled,
                        surfaceColor = hostSurface
                    )
                } else {
                    if (shuffleEnabled) effectiveAccent else MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .springBounce(
                            enabled = !isPartyGuest,
                            shadowColor = effectiveAccent,
                            pressedScale = 0.86f,
                            restingGlowAlpha = if (shuffleEnabled) 0.22f else 0.06f,
                            pressedGlowAlpha = 0.52f,
                            glowSpreadDp = 8.dp,
                            isCircle = shuffleShape == CircleShape,
                            shape = shuffleShape
                        )
                        .clip(shuffleShape)
                        .background(shuffleBg)
                        .then(if (shuffleBorder != null) Modifier.border(shuffleBorder, shuffleShape) else Modifier)
                        .clickable(enabled = !isPartyGuest, onClick = onToggleShuffle)
                        .testTag("shuffle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = shuffleTint,
                        modifier = Modifier.size(23.dp)
                    )
                }

                val repeatActive = repeatMode != RepeatMode.OFF
                val repeatShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val repeatBg = if (btnStyle.isEnabled) {
                    btnStyle.resolveBackgroundBrush(
                        primaryFallback = effectiveAccent,
                        secondaryFallback = secondaryAccent,
                        isOutlinedVariant = !repeatActive,
                        surfaceColor = hostSurface
                    )
                } else {
                    androidx.compose.ui.graphics.SolidColor(
                        if (repeatActive) effectiveAccent.copy(alpha = 0.22f) else Color.Transparent
                    )
                }
                val repeatBorder = if (btnStyle.isEnabled) {
                    btnStyle.resolveBorderStroke(
                        primaryFallback = effectiveAccent,
                        isOutlinedVariant = !repeatActive,
                        surfaceColor = hostSurface
                    )
                } else {
                    BorderStroke(
                        width = if (repeatActive) 1.5.dp else 1.dp,
                        color = if (repeatActive) effectiveAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                }
                val repeatIcon = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                val repeatTint = if (btnStyle.isEnabled) {
                    btnStyle.resolveContentColor(
                        primaryFallback = effectiveAccent,
                        textFallback = Color.White,
                        isOutlinedVariant = !repeatActive,
                        surfaceColor = hostSurface
                    )
                } else {
                    if (repeatActive) effectiveAccent else MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .springBounce(
                            enabled = !isPartyGuest,
                            shadowColor = effectiveAccent,
                            pressedScale = 0.86f,
                            restingGlowAlpha = if (repeatActive) 0.22f else 0.06f,
                            pressedGlowAlpha = 0.52f,
                            glowSpreadDp = 8.dp,
                            isCircle = repeatShape == CircleShape,
                            shape = repeatShape
                        )
                        .clip(repeatShape)
                        .background(repeatBg)
                        .then(if (repeatBorder != null) Modifier.border(repeatBorder, repeatShape) else Modifier)
                        .clickable(enabled = !isPartyGuest, onClick = onCycleRepeat)
                        .testTag("repeat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat: ${repeatMode.name}",
                        tint = repeatTint,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HoldableIconButton(
                    onClick = { if (!isPartyGuest) onPrevious() },
                    onHoldStart = { if (!isPartyGuest) onStartRewind() },
                    onHoldEnd = { onStopRewind() },
                    size = 52.dp,
                    isHolding = isRewinding,
                    activeGlowColor = secondaryAccent,
                    modifier = Modifier.testTag("previous_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(34.dp)
                    )
                }

                val btnStyle = LocalAppButtonStyleSettings.current
                val hostSurface = MaterialTheme.colorScheme.surface
                val playShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val playBgBrush = if (btnStyle.isEnabled) {
                    btnStyle.resolveBackgroundBrush(
                        primaryFallback = effectiveAccent,
                        secondaryFallback = secondaryAccent,
                        surfaceColor = hostSurface
                    )
                } else {
                    Brush.linearGradient(listOf(secondaryAccent, effectiveAccent))
                }
                val playBorder = if (btnStyle.isEnabled) {
                    btnStyle.resolveBorderStroke(
                        primaryFallback = effectiveAccent,
                        surfaceColor = hostSurface
                    )
                } else null
                val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(effectiveAccent) else effectiveAccent
                val playIconTint = if (btnStyle.isEnabled) {
                    btnStyle.resolveContentColor(
                        primaryFallback = effectiveAccent,
                        textFallback = Color.White,
                        surfaceColor = hostSurface
                    )
                } else {
                    Color.White
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .springBounce(
                            enabled = !isPartyGuest,
                            shadowColor = playGlow,
                            pressedScale = 0.88f,
                            restingGlowAlpha = if (btnStyle.isEnabled && btnStyle.glowEnabled) (0.18f + btnStyle.glowIntensity * 0.24f) else 0.26f,
                            pressedGlowAlpha = 0.58f,
                            glowSpreadDp = 12.dp,
                            isCircle = playShape == CircleShape,
                            shape = playShape
                        )
                        .shadow(8.dp, playShape, ambientColor = playGlow, spotColor = secondaryAccent)
                        .clip(playShape)
                        .background(playBgBrush)
                        .then(if (playBorder != null) Modifier.border(playBorder, playShape) else Modifier)
                        .clickable(enabled = !isPartyGuest) { onTogglePlayPause() }
                        .testTag("play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = playIconTint,
                        modifier = Modifier.size(36.dp)
                    )
                }

                HoldableIconButton(
                    onClick = { if (!isPartyGuest) onNext() },
                    onHoldStart = { if (!isPartyGuest) onStartFastForward() },
                    onHoldEnd = { onStopFastForward() },
                    size = 52.dp,
                    isHolding = isFastForwarding,
                    activeGlowColor = secondaryAccent,
                    modifier = Modifier.testTag("next_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AlbumArtPresentation(
    songTitle: String,
    songArtist: String,
    artUri: Uri?,
    albumArtStyle: String,
    isPlaying: Boolean,
    spinningVinyl: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val lifecycleActive = com.example.ui.components.rememberIsLifecycleActive()
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, albumArtStyle, spinningVinyl, lifecycleActive) {
        val shouldSpin = lifecycleActive && isPlaying && (albumArtStyle == "Walkman" || albumArtStyle == "Neo Light" || albumArtStyle == "Cassette Tape" || spinningVinyl)
        if (!shouldSpin) return@LaunchedEffect
        var lastClockNs = 0L
        var lastEmitNs = 0L
        val degPerNano = 360f / 7_000_000_000f
        while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
            androidx.compose.runtime.withFrameNanos { frameNanos ->
                if (lastClockNs == 0L) {
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNs >= com.example.ui.components.AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    val dtNs = (frameNanos - lastClockNs).coerceIn(0L, 100_000_000L)
                    lastClockNs = frameNanos
                    lastEmitNs = frameNanos
                    rotationDeg = (rotationDeg + dtNs * degPerNano) % 360f
                }
            }
        }
    }

    when (albumArtStyle) {
        "Walkman" -> {
            WalkmanPlayerCard(
                songTitle = songTitle,
                songArtist = songArtist,
                artUri = artUri,
                isPlaying = isPlaying,
                reelAngle = rotationDeg,
                accentColor = accentColor,
                secondaryColor = secondaryColor,
                modifier = modifier
            )
        }
        "Neo Light", "Cassette Tape" -> {
            CassetteTapePlayerCard(
                songTitle = songTitle,
                songArtist = songArtist,
                artUri = artUri,
                isPlaying = isPlaying,
                spoolAngle = rotationDeg,
                accentColor = accentColor,
                modifier = modifier
            )
        }
        else -> {
            ClassicCoverArtwork(
                songTitle = songTitle,
                songArtist = songArtist,
                artUri = artUri,
                spinningVinyl = spinningVinyl,
                rotationDegrees = rotationDeg,
                accentColor = accentColor,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ClassicCoverArtwork(
    songTitle: String,
    songArtist: String,
    artUri: Uri?,
    spinningVinyl: Boolean,
    rotationDegrees: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    var artSucceeded by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }

    val shape = if (spinningVinyl) CircleShape else RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .then(
                if (artSucceeded) {
                    Modifier
                        .shadow(if (spinningVinyl) 10.dp else 4.dp, shape)
                        .clip(shape)
                        .rotate(if (spinningVinyl) rotationDegrees else 0f)
                        .then(
                            if (spinningVinyl) {
                                Modifier.border(2.dp, accentColor.copy(alpha = 0.45f), shape)
                            } else Modifier
                        )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!artSucceeded) {
            ThemedMusicNoteArtworkCard(
                songTitle = songTitle,
                songArtist = songArtist,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
            val coverRequest = remember(context, artUri) {
                ImageRequest.Builder(context)
                    .data(artUri)
                    .size(720, 720)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = coverRequest,
                imageLoader = imageLoader,
                contentDescription = "Album Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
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
        if (artSucceeded && spinningVinyl) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(2.dp, accentColor, CircleShape)
            )
        }
    }
}

@Composable
private fun WalkmanPlayerCard(
    songTitle: String,
    songArtist: String,
    artUri: Uri?,
    isPlaying: Boolean,
    reelAngle: Float,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val lifecycleActive = com.example.ui.components.rememberIsLifecycleActive()
    val ledAlpha by com.example.ui.components.rememberCappedOscillation(
        isActive = isPlaying && lifecycleActive,
        minValue = 0.45f,
        maxValue = 1.0f,
        halfCycleMs = 650,
        targetFps = 30,
        pausedValue = 0.72f
    )

    val cardBg = if (isLight) Color.White else Color(0xFF0E1525)
    val cardBorder = if (isLight) Color(0xFFE2E8F0) else accentColor.copy(alpha = 0.4f)
    val bayBg = if (isLight) Color(0xFFF1F5F9) else Color(0xFF070B14)
    val bayBorder = if (isLight) Color(0xFFCBD5E1) else Color(0xFF334155)
    val labelMuted = if (isLight) Color(0xFF64748B) else Color(0xFF94A3B8)
    val labelStrong = if (isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val footerMuted = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(0.92f)
                .shadow(12.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "STEREO",
                            color = labelMuted,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "WALKMAN",
                            color = labelStrong,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            fontSize = 12.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    (if (isPlaying) Color(0xFF86EFAC) else Color(0xFFFCD34D))
                                        .copy(alpha = ledAlpha)
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) "PLAY" else "PAUSE",
                            color = if (isPlaying) Color(0xFF22C55E) else Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bayBg)
                        .border(1.5.dp, bayBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleTapeSpoolWheel(
                            angle = reelAngle,
                            isLight = isLight,
                            accentColor = accentColor,
                            sizeDp = 52
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "◄ AUTO REVERSE ►",
                                color = footerMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF451A03))
                            )
                        }
                        SparkleTapeSpoolWheel(
                            angle = reelAngle,
                            isLight = isLight,
                            accentColor = accentColor,
                            sizeDp = 52
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VOLUME MIN ◄► MAX",
                        color = footerMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "DOLBY NR • ON",
                        color = if (isLight) Color(0xFF334155) else accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CassetteTapePlayerCard(
    songTitle: String,
    songArtist: String,
    artUri: Uri?,
    isPlaying: Boolean,
    spoolAngle: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val cardBg = if (isLight) Color.White else Color(0xFF0E1525)
    val cardBorder = if (isLight) Color(0xFF94A3B8) else Color(0xFF334155)
    val stripBg = if (isLight) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val stripBorder = if (isLight) Color(0xFFCBD5E1) else Color(0xFF334155)
    val windowBg = if (isLight) Color(0xFFEFF3F8) else Color(0xFF070B14)
    val labelMuted = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)
    val titleColor = if (isLight) Color(0xFF1E293B) else Color(0xFFF8FAFC)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.42f)
                .shadow(10.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.5.dp, cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(stripBg)
                        .border(1.dp, stripBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIDE A",
                            color = labelMuted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = songTitle,
                            color = titleColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HI-FI 90",
                            color = labelMuted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .weight(1f)
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(windowBg),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleTapeSpoolWheel(
                            angle = spoolAngle,
                            isLight = isLight,
                            accentColor = accentColor,
                            sizeDp = 50
                        )
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF451A03))
                        )
                        SparkleTapeSpoolWheel(
                            angle = spoolAngle,
                            isLight = isLight,
                            accentColor = accentColor,
                            sizeDp = 50
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("•", color = Color(0xFF64748B), fontSize = 12.sp)
                    Text(
                        text = "NEO LIGHT AUDIO",
                        color = labelMuted,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        fontSize = 10.sp
                    )
                    Text("•", color = Color(0xFF64748B), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SparkleTapeSpoolWheel(
    angle: Float,
    isLight: Boolean,
    accentColor: Color,
    sizeDp: Int
) {
    val discBg = if (isLight) Color(0xFFE5EAF2) else Color(0xFF1E293B)
    val discRing = if (isLight) Color(0xFFCBD5E1) else Color(0xFF475569)
    val starTint = if (isLight) Color(0xFF0F172A) else accentColor

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(discBg)
            .border(1.5.dp, discRing, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = starTint,
            modifier = Modifier
                .size((sizeDp * 0.52f).dp)
                .rotate(angle)
        )
    }
}

fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

package com.example.ui.dualplayer

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.AppThemePalette
import com.example.model.Song
import com.example.ui.components.IconButton
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.viewmodel.AppTab

val LocalIsDualPlayerUi = staticCompositionLocalOf { false }

object DualPlayerColors {
    // Deep slate/navy studio backdrop matching the reference design
    val DeepNavyBg = Color(0xFF0A131C)
    val NavyMid = Color(0xFF0F1B26)
    val NavyTop = Color(0xFF132230)
    val SurfaceBar = Color(0xFF0E1924)
    val CardNavyTop = Color(0xFF162432)
    val CardNavyBottom = Color(0xFF0E1822)

    // Deck A — Neon Lime / Olive Green Deck
    val DeckAGreen = Color(0xFF8CE65B)
    val DeckAGreenBright = Color(0xFFA8F77C)
    val DeckAGreenSoft = Color(0xFF63A840)
    val DeckAGreenBgTop = Color(0xFF21311D)
    val DeckAGreenBgBottom = Color(0xFF131E12)
    val DeckAGreenPillBg = Color(0xFF25381E)

    // Deck B — Warm Amber / Gold Deck
    val DeckBAmber = Color(0xFFF0B24C)
    val DeckBAmberBright = Color(0xFFFFCA6F)
    val DeckBAmberSoft = Color(0xFFB8842E)
    val DeckBAmberBgTop = Color(0xFF332815)
    val DeckBAmberBgBottom = Color(0xFF1B150B)
    val DeckBAmberPillBg = Color(0xFF3A2C16)

    // Text & Outlines
    val InkPrimary = Color(0xFFF4F7FA)
    val InkSecondary = Color(0xFF9FB0BF)
    val InkMuted = Color(0xFF6A7E91)
    val SubtleOutline = Color(0xFF253747)
    val DividerLine = Color(0xFF1F3040)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(NavyTop, NavyMid, DeepNavyBg)
    )

    val DeckACardBrush: Brush = Brush.verticalGradient(
        colors = listOf(DeckAGreenBgTop, Color(0xFF1A2818), DeckAGreenBgBottom)
    )

    val DeckBCardBrush: Brush = Brush.verticalGradient(
        colors = listOf(DeckBAmberBgTop, Color(0xFF282011), DeckBAmberBgBottom)
    )
}

val DualPlayerUiColorScheme: ColorScheme = darkColorScheme(
    primary = DualPlayerColors.DeckAGreen,
    onPrimary = Color(0xFF0A140A),
    primaryContainer = DualPlayerColors.DeckAGreenPillBg,
    onPrimaryContainer = DualPlayerColors.DeckAGreenBright,
    secondary = DualPlayerColors.DeckBAmber,
    onSecondary = Color(0xFF1A1205),
    secondaryContainer = DualPlayerColors.DeckBAmberPillBg,
    onSecondaryContainer = DualPlayerColors.DeckBAmberBright,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF07131B),
    tertiaryContainer = Color(0xFF132D3E),
    onTertiaryContainer = Color(0xFFBFE9FF),
    background = DualPlayerColors.DeepNavyBg,
    onBackground = DualPlayerColors.InkPrimary,
    surface = DualPlayerColors.NavyMid,
    onSurface = DualPlayerColors.InkPrimary,
    surfaceVariant = DualPlayerColors.CardNavyTop,
    onSurfaceVariant = DualPlayerColors.InkSecondary,
    surfaceContainerLowest = Color(0xFF070E14),
    surfaceContainerLow = DualPlayerColors.CardNavyBottom,
    surfaceContainer = DualPlayerColors.NavyMid,
    surfaceContainerHigh = DualPlayerColors.CardNavyTop,
    surfaceContainerHighest = Color(0xFF1D2E3F),
    outline = DualPlayerColors.SubtleOutline,
    outlineVariant = DualPlayerColors.DividerLine,
    error = Color(0xFFEF4444),
    onError = Color.White
)

val DualPlayerAppPalette = AppThemePalette(
    id = "dual_player_ui",
    name = "Dual player UI",
    subtitle = "Dual decks (A & B) with sync toggle and millisecond delay control",
    c1Primary = DualPlayerColors.DeckAGreen,
    c2Secondary = DualPlayerColors.DeckBAmber,
    c3Tertiary = Color(0xFF38BDF8),
    c4Accent = DualPlayerColors.DeckAGreenBright,
    c5VinylRing = DualPlayerColors.DeckBAmber,
    c6SurfaceGlow = Color(0xFF1B2E22),
    surface = DualPlayerColors.NavyMid,
    background = DualPlayerColors.DeepNavyBg
)

@Composable
fun DualPlayerBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DualPlayerColors.BackdropBrush)
            .drawBehind {
                // Soft ambient green glow behind upper Deck A region
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DualPlayerColors.DeckAGreen.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.30f),
                        radius = size.width * 0.85f
                    )
                )
                // Soft ambient amber glow behind lower Deck B region
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DualPlayerColors.DeckBAmber.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.72f),
                        radius = size.width * 0.85f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun DualPlayerControlBox(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    accentColor: Color = DualPlayerColors.DeckAGreen,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isHighlighted) 1.2.dp else 1.dp,
            color = if (isHighlighted) accentColor.copy(alpha = 0.60f) else DualPlayerColors.SubtleOutline
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        if (isHighlighted) {
                            listOf(accentColor.copy(alpha = 0.14f), DualPlayerColors.CardNavyBottom)
                        } else {
                            listOf(DualPlayerColors.CardNavyTop, DualPlayerColors.CardNavyBottom)
                        }
                    )
                )
        ) {
            content()
        }
    }
}

@Composable
fun DualPlayerTopHeader(
    title: String,
    showRightShortcuts: Boolean = true,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DualPlayerColors.NavyTop.copy(alpha = 0.94f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (title != "NOW PLAYING") {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DualPlayerColors.CardNavyTop,
                        border = BorderStroke(1.dp, DualPlayerColors.DeckAGreen.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = title.uppercase(),
                            color = DualPlayerColors.DeckAGreenBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (showRightShortcuts) {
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DualPlayerColors.DividerLine)
        )
    }
}

@Composable
fun DualPlayerBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val navItems = listOf(
        Triple(AppTab.ALL_SONGS, "LIBRARY", Icons.Default.LibraryMusic),
        Triple(AppTab.NOW_PLAYING, "NOW PLAYING", Icons.Default.MusicNote),
        Triple(AppTab.SPATIAL_3D, "3D EFFECTS", Icons.Default.ViewInAr),
        Triple(AppTab.SETTINGS, "SETTINGS", Icons.Default.Settings)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = DualPlayerColors.SurfaceBar,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DualPlayerColors.DividerLine,
                                DualPlayerColors.DeckAGreen.copy(alpha = 0.25f),
                                DualPlayerColors.DeckBAmber.copy(alpha = 0.25f),
                                DualPlayerColors.DividerLine
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                navItems.forEach { (tab, label, icon) ->
                    val isSelected = selectedTab == tab || (tab == AppTab.SPATIAL_3D && selectedTab == AppTab.EQUALIZER)
                    val activeTint = when (tab) {
                        AppTab.NOW_PLAYING -> DualPlayerColors.InkPrimary
                        AppTab.SPATIAL_3D -> DualPlayerColors.DeckAGreenBright
                        else -> DualPlayerColors.DeckAGreen
                    }
                    val tint = if (isSelected) activeTint else DualPlayerColors.InkMuted
                    val tag = when (tab) {
                        AppTab.ALL_SONGS -> "nav_tab_library"
                        AppTab.NOW_PLAYING -> "nav_tab_now_playing"
                        AppTab.SPATIAL_3D -> "nav_tab_spatial"
                        else -> "nav_tab_settings"
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (tab == AppTab.SPATIAL_3D && hasActiveAudioFx) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(DualPlayerColors.DeckAGreen)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = label,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DualPlayerHierarchyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean = false,
    accentColor: Color = DualPlayerColors.DeckAGreen,
    badgeSize: Dp = 42.dp,
    onClick: () -> Unit,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = accentColor,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.16f else 0.04f,
                pressedGlowAlpha = 0.35f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 16.dp
            )
            .clip(shape)
            .clickable(onClick = onClick)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isSelected) 1.2.dp else 1.dp,
            color = if (isSelected) accentColor.copy(alpha = 0.65f) else DualPlayerColors.SubtleOutline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isSelected) {
                        Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.18f), DualPlayerColors.CardNavyBottom))
                    } else {
                        Brush.horizontalGradient(listOf(DualPlayerColors.CardNavyTop, DualPlayerColors.CardNavyBottom))
                    }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) accentColor.copy(alpha = 0.20f) else Color(0xFF101B26))
                    .border(1.dp, if (isSelected) accentColor.copy(alpha = 0.55f) else DualPlayerColors.SubtleOutline, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isSelected) accentColor else DualPlayerColors.InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = DualPlayerColors.InkPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = DualPlayerColors.InkSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isSelected) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isSelected) accentColor else DualPlayerColors.InkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DualPlayerMiniPlayer(
    currentSong: Song,
    isPlaying: Boolean,
    deckBIsPlaying: Boolean = false,
    progressMs: Long,
    durationMs: Long,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpandClick: () -> Unit,
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: () -> Unit = {},
    onStopFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopRewind: () -> Unit = {},
    isSeekBarWavy: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = rememberAppImageLoader(context)
    val artUri = currentSong.albumArtUri
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .testTag("mini_player_container"),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    DualPlayerColors.DeckAGreen.copy(alpha = 0.55f),
                    DualPlayerColors.DeckBAmber.copy(alpha = 0.55f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(DualPlayerColors.DeckAGreenBgTop.copy(alpha = 0.92f), DualPlayerColors.DeckBAmberBgTop.copy(alpha = 0.92f))
                    )
                )
                .clickable(onClick = onExpandClick)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0E1720))
                        .border(1.dp, DualPlayerColors.DeckAGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (artUri != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(artUri)
                                .size(96, 96)
                                .crossfade(false)
                                .build(),
                            imageLoader = imageLoader,
                            contentDescription = currentSong.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ThemedMusicNoteIcon(
                            size = 22.dp,
                            tint = DualPlayerColors.DeckAGreen,
                            contentDescription = null
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                ) {
                    Text(
                        text = currentSong.title,
                        color = DualPlayerColors.InkPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (deckBIsPlaying) "DECK A + B • " else "DUAL DECK • ",
                            color = if (deckBIsPlaying) DualPlayerColors.DeckBAmberBright else DualPlayerColors.DeckAGreenBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentSong.artist,
                            color = DualPlayerColors.InkSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .holdableTransportGesture(
                                onClick = onPreviousClick,
                                onHoldStart = onStartRewind,
                                onHoldEnd = onStopRewind
                            )
                            .testTag("mini_prev_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = if (isRewinding) DualPlayerColors.DeckBAmber else DualPlayerColors.InkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DualPlayerColors.DeckAGreen.copy(alpha = 0.22f))
                            .border(1.5.dp, DualPlayerColors.DeckAGreen, CircleShape)
                            .clickable(onClick = onPlayPauseClick)
                            .testTag("mini_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = DualPlayerColors.DeckAGreenBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .holdableTransportGesture(
                                onClick = onNextClick,
                                onHoldStart = onStartFastForward,
                                onHoldEnd = onStopFastForward
                            )
                            .testTag("mini_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = if (isFastForwarding) DualPlayerColors.DeckBAmber else DualPlayerColors.InkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            val miniProgress = if (durationMs > 0L) (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            MiniPlayerProgressTrack(
                progress = miniProgress,
                isPlaying = isPlaying,
                isWavy = isSeekBarWavy,
                trackBgColor = DualPlayerColors.InkMuted.copy(alpha = 0.25f),
                gradientColors = listOf(DualPlayerColors.DeckAGreen, DualPlayerColors.DeckBAmber)
            )
        }
    }
}

@Composable
internal fun rememberAppImageLoader(context: android.content.Context) =
    androidx.compose.runtime.remember(context) { AppImageLoader.get(context) }

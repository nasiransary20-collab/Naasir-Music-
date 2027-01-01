package com.example.ui.greenhive

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.components.IconButton
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.holdableTransportGesture
import androidx.compose.material3.Surface
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.Text
import com.example.ui.components.resolveAppMergedTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import com.example.ui.components.resolveOrbShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppThemePalette
import com.example.model.Song
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.viewmodel.AppTab

val LocalIsGreenHive = staticCompositionLocalOf { false }

object GreenHiveColors {
    val DeepOliveBg = Color(0xFF131806)
    val OliveCanvasMid = Color(0xFF1D260A)
    val OliveMossGlow = Color(0xFF4E6418)
    val OliveMossBright = Color(0xFF678321)

    val CardOliveTop = Color(0xFF28340F)
    val CardOliveBottom = Color(0xFF192108)
    val CardSelectedTop = Color(0xFF334313)
    val CardSelectedBottom = Color(0xFF212B0B)

    val AcidLime = Color(0xFFBEF228)
    val ChartreuseBright = Color(0xFFC8F736)
    val OliveGold = Color(0xFF84CC16)
    val SageBorder = Color(0x4D9EC622)
    val SubtleGlassRim = Color(0x38FFFFFF)

    val InkPrimary = Color(0xFFF9FBE7)
    val InkSecondary = Color(0xFFB5C29B)
    val InkMuted = Color(0xFF86946D)
    val DarkOliveInk = Color(0xFF121804)
    val SurfaceBar = Color(0xFF171E07)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF1B2309), DeepOliveBg, Color(0xFF182008), Color(0xFF101505))
    )

    val CardGradientBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardOliveTop, CardOliveBottom)
    )

    val SelectedCardBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardSelectedTop, CardSelectedBottom)
    )

    val LimeRimBrush: Brush = Brush.linearGradient(
        colors = listOf(AcidLime, OliveGold, Color(0xFFD9F99D))
    )
}

val GreenHiveColorScheme: ColorScheme = darkColorScheme(
    primary = GreenHiveColors.AcidLime,
    onPrimary = GreenHiveColors.DarkOliveInk,
    primaryContainer = Color(0xFF2B3810),
    onPrimaryContainer = GreenHiveColors.AcidLime,
    secondary = GreenHiveColors.OliveGold,
    onSecondary = GreenHiveColors.DarkOliveInk,
    secondaryContainer = Color(0xFF24300D),
    onSecondaryContainer = GreenHiveColors.InkPrimary,
    tertiary = Color(0xFFD9F99D),
    onTertiary = GreenHiveColors.DarkOliveInk,
    tertiaryContainer = Color(0xFF2E3C12),
    onTertiaryContainer = GreenHiveColors.InkPrimary,
    background = GreenHiveColors.DeepOliveBg,
    onBackground = GreenHiveColors.InkPrimary,
    surface = GreenHiveColors.OliveCanvasMid,
    onSurface = GreenHiveColors.InkPrimary,
    surfaceVariant = GreenHiveColors.CardOliveTop,
    onSurfaceVariant = GreenHiveColors.InkSecondary,
    surfaceContainerLowest = Color(0xFF0E1204),
    surfaceContainerLow = Color(0xFF171E08),
    surfaceContainer = GreenHiveColors.OliveCanvasMid,
    surfaceContainerHigh = GreenHiveColors.CardOliveTop,
    surfaceContainerHighest = GreenHiveColors.CardSelectedTop,
    outline = Color(0xFF4B5E22),
    outlineVariant = Color(0xFF334115),
    error = Color(0xFFEF4444),
    onError = Color.White
)

val GreenHiveAppPalette = AppThemePalette(
    id = "green_hive",
    name = "Green Hive",
    subtitle = "Olive moss curved arc UI with acid-lime orbital glow",
    c1Primary = GreenHiveColors.AcidLime,
    c2Secondary = GreenHiveColors.OliveGold,
    c3Tertiary = Color(0xFFD9F99D),
    c4Accent = GreenHiveColors.ChartreuseBright,
    c5VinylRing = GreenHiveColors.OliveMossBright,
    c6SurfaceGlow = GreenHiveColors.OliveMossGlow,
    surface = GreenHiveColors.OliveCanvasMid,
    background = GreenHiveColors.DeepOliveBg
)

@Composable
fun GreenHiveBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GreenHiveColors.BackdropBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GreenHiveColors.OliveMossGlow.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.90f
                    ),
                    radius = size.width * 0.90f,
                    center = Offset(size.width * 0.5f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GreenHiveColors.AcidLime.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.88f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.88f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun GreenHiveGlassCircleButton(
    onClick: () -> Unit,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .springBounce(
                isCircle = true,
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.86f,
                restingGlowAlpha = 0.14f,
                pressedGlowAlpha = 0.54f,
                glowSpreadDp = 7.dp
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GreenHiveTopHeader(
    title: String,
    showRightShortcuts: Boolean = false,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Always display clean borderless Hamburger + Music Player Logo + Name on Top-Left
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(40.dp)
                    .springBounce(
                        isCircle = true,
                        shadowColor = GreenHiveColors.AcidLime,
                        pressedScale = 0.86f,
                        restingGlowAlpha = 0.14f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 7.dp
                    )
                    .testTag("top_bar_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Navigation Menu",
                    tint = GreenHiveColors.AcidLime,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            NaasirMusicLogo(
                size = 30.dp,
                animatedWavePulse = true,
                glowIntensity = 0.45f
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Naasir Music",
                color = GreenHiveColors.InkPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GreenHiveColors.CardOliveTop.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.35f))
            ) {
                Text(
                    text = title.uppercase(),
                    color = GreenHiveColors.AcidLime,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (showRightShortcuts) {
                GreenHiveGlassCircleButton(
                    onClick = onOpenSettings,
                    size = 38.dp,
                    modifier = Modifier.testTag("top_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = GreenHiveColors.AcidLime,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GreenHiveSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "search_bar_input"
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    listOf(GreenHiveColors.CardOliveTop, GreenHiveColors.OliveCanvasMid)
                )
            )
            .border(1.2.dp, GreenHiveColors.AcidLime.copy(alpha = 0.40f), pillShape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = GreenHiveColors.AcidLime,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = GreenHiveColors.InkMuted,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val appTextEdit = LocalAppTextEditSettings.current
                val fieldDensity = LocalDensity.current
                val fieldColor = if (appTextEdit.isEnabled && appTextEdit.useCustomTextColor) {
                    Color(appTextEdit.textColorHex).copy(alpha = appTextEdit.opacity.coerceIn(0.22f, 1f))
                } else {
                    GreenHiveColors.InkPrimary
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = resolveAppMergedTextStyle(
                        TextStyle(
                            color = fieldColor,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        appTextEdit,
                        fieldDensity
                    ),
                    cursorBrush = SolidColor(GreenHiveColors.AcidLime),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = GreenHiveColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GreenHiveBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = GreenHiveColors.SurfaceBar.copy(alpha = 0.96f),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                GreenHiveColors.AcidLime.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
            val greenHiveNavTabs = remember {
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS)
            }
            val selectedTabIndex = when (selectedTab) {
                AppTab.ALL_SONGS -> 0
                AppTab.NOW_PLAYING -> 1
                AppTab.SPATIAL_3D, AppTab.EQUALIZER -> 2
                AppTab.SETTINGS -> 3
                else -> -1
            }
            DraggableNavGlowPillContainer(
                tabs = greenHiveNavTabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                pillGlowColor = GreenHiveColors.AcidLime,
                pillSecondaryGlowColor = GreenHiveColors.ChartreuseBright,
                pillFillColor = GreenHiveColors.AcidLime.copy(alpha = 0.18f),
                pillBorderColor = GreenHiveColors.AcidLime.copy(alpha = 0.72f),
                horizontalPadding = 8.dp
            ) { dragHoverIndex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLibrary = selectedTab == AppTab.ALL_SONGS || dragHoverIndex == 0
                    val isNowPlaying = selectedTab == AppTab.NOW_PLAYING || dragHoverIndex == 1
                    val isSpatial = selectedTab == AppTab.SPATIAL_3D || selectedTab == AppTab.EQUALIZER || dragHoverIndex == 2
                    val isSettings = selectedTab == AppTab.SETTINGS || dragHoverIndex == 3

                    GreenHiveNavTabItem(
                        label = "Library",
                        icon = Icons.Default.LibraryMusic,
                        selected = isLibrary,
                        tag = "nav_tab_library",
                        onClick = { onSelectTab(AppTab.ALL_SONGS) },
                        modifier = Modifier.weight(1f)
                    )

                    GreenHiveNavTabItem(
                        label = "Now Playing",
                        icon = Icons.Default.PlayCircle,
                        selected = isNowPlaying,
                        tag = "nav_tab_now_playing",
                        onClick = { onSelectTab(AppTab.NOW_PLAYING) },
                        modifier = Modifier.weight(1f)
                    )

                    GreenHiveNavTabItem(
                        label = "3D Effects",
                        icon = Icons.Default.SurroundSound,
                        selected = isSpatial,
                        showDot = hasActiveAudioFx,
                        tag = "nav_tab_spatial_3d",
                        onClick = { onSelectTab(AppTab.SPATIAL_3D) },
                        modifier = Modifier.weight(1f)
                    )

                    GreenHiveNavTabItem(
                        label = "Settings",
                        icon = Icons.Default.Settings,
                        selected = isSettings,
                        tag = "nav_tab_settings",
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GreenHiveNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(64.dp)
            .springBounce(
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.88f,
                restingGlowAlpha = if (selected) 0.16f else 0.0f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 16.dp
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .drawBehind {
                    if (selected) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GreenHiveColors.AcidLime.copy(alpha = 0.28f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.70f
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) GreenHiveColors.AcidLime else GreenHiveColors.InkMuted,
                modifier = Modifier.size(23.dp)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(GreenHiveColors.AcidLime)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) GreenHiveColors.AcidLime else GreenHiveColors.InkSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun GreenHiveMiniPlayer(
    currentSong: Song,
    isPlaying: Boolean,
    progressMs: Long,
    durationMs: Long,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpandClick: () -> Unit,
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: (() -> Unit)? = null,
    onStopFastForward: (() -> Unit)? = null,
    onStartRewind: (() -> Unit)? = null,
    onStopRewind: (() -> Unit)? = null,
    isSeekBarWavy: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = currentSong.albumArtUri
    var artSucceeded by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }

    val progress = if (durationMs > 0L) (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .springBounce(
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.14f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 20.dp
            )
            .shadow(10.dp, cardShape, ambientColor = GreenHiveColors.AcidLime.copy(alpha = 0.22f))
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    listOf(GreenHiveColors.CardOliveTop, GreenHiveColors.OliveCanvasMid, GreenHiveColors.CardOliveBottom)
                )
            )
            .border(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.35f), cardShape)
            .clickable(onClick = onExpandClick)
            .testTag("mini_player_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Plain music note with NO white background patch when no album art exists
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .then(
                            if (artSucceeded) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(1.5.dp, GreenHiveColors.AcidLime.copy(alpha = 0.7f), CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artSucceeded) {
                        ThemedMusicNoteIcon(
                            size = 24.dp,
                            tint = GreenHiveColors.AcidLime,
                            contentDescription = currentSong.title
                        )
                    }
                    if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
                        val miniRequest = remember(context, currentSong.id, artUri) {
                            ImageRequest.Builder(context)
                                .data(artUri)
                                .size(128, 128)
                                .crossfade(false)
                                .memoryCacheKey("art_thumb_${currentSong.id}_$artUri")
                                .diskCacheKey("art_disk_${currentSong.id}_$artUri")
                                .build()
                        }
                        AsyncImage(
                            model = miniRequest,
                            imageLoader = imageLoader,
                            contentDescription = currentSong.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            onSuccess = { res ->
                                val d = res.result.drawable
                                if (d.intrinsicWidth > 4 && d.intrinsicHeight > 4) artSucceeded = true else artFailed = true
                            },
                            onError = {
                                artSucceeded = false
                                artFailed = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                ) {
                    Text(
                        text = currentSong.title,
                        color = GreenHiveColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist.ifBlank { "Unknown Artist" },
                        color = GreenHiveColors.InkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val btnStyle = com.example.ui.components.LocalAppButtonStyleSettings.current
                val controlShape: Shape = if (btnStyle.isEnabled) {
                    btnStyle.resolveOrbShape()
                } else CircleShape
                val isCircleControl = controlShape == CircleShape

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GreenHiveMiniControlButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        buttonShape = controlShape,
                        isCircle = isCircleControl,
                        btnStyle = btnStyle,
                        isHolding = isRewinding,
                        testTag = "mini_player_prev",
                        onClick = onPreviousClick,
                        onHoldStart = onStartRewind,
                        onHoldEnd = onStopRewind
                    )

                    // Play/Pause orb matching Green Hive Now Playing disc (or synced AppButtonStyle)
                    val hiveMiniSurface = GreenHiveColors.CardOliveTop
                    val playBgBrush = if (btnStyle.isEnabled) {
                        btnStyle.resolveBackgroundBrush(
                            primaryFallback = GreenHiveColors.AcidLime,
                            secondaryFallback = GreenHiveColors.OliveMossBright,
                            surfaceColor = hiveMiniSurface
                        )
                    } else {
                        SolidColor(Color.White)
                    }
                    val playBorder = if (btnStyle.isEnabled) {
                        btnStyle.resolveBorderStroke(
                            primaryFallback = GreenHiveColors.AcidLime,
                            surfaceColor = hiveMiniSurface
                        )
                    } else {
                        BorderStroke(1.5.dp, GreenHiveColors.AcidLime)
                    }
                    val playTint = if (btnStyle.isEnabled) {
                        btnStyle.resolveContentColor(
                            primaryFallback = GreenHiveColors.AcidLime,
                            textFallback = GreenHiveColors.DarkOliveInk,
                            surfaceColor = hiveMiniSurface
                        )
                    } else {
                        GreenHiveColors.DarkOliveInk
                    }
                    val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(GreenHiveColors.AcidLime) else GreenHiveColors.AcidLime
                    val playInteraction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .springBounce(
                                isCircle = isCircleControl,
                                shape = controlShape,
                                shadowColor = playGlow,
                                pressedScale = 0.88f,
                                restingGlowAlpha = 0.22f,
                                pressedGlowAlpha = 0.52f,
                                glowSpreadDp = 5.dp
                            )
                            .shadow(5.dp, controlShape, ambientColor = playGlow)
                            .clip(controlShape)
                            .background(playBgBrush)
                            .then(if (playBorder != null) Modifier.border(playBorder, controlShape) else Modifier)
                            .clickable(
                                role = Role.Button,
                                interactionSource = playInteraction,
                                indication = ripple(bounded = true, color = playTint),
                                onClick = onPlayPauseClick
                            )
                            .testTag("mini_player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = playTint,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    GreenHiveMiniControlButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        buttonShape = controlShape,
                        isCircle = isCircleControl,
                        btnStyle = btnStyle,
                        isHolding = isFastForwarding,
                        testTag = "mini_player_next",
                        onClick = onNextClick,
                        onHoldStart = onStartFastForward,
                        onHoldEnd = onStopFastForward
                    )
                }
            }

            MiniPlayerProgressTrack(
                progress = progress,
                isPlaying = isPlaying,
                isWavy = isSeekBarWavy,
                trackBgColor = Color.White.copy(alpha = 0.12f),
                gradientColors = listOf(GreenHiveColors.AcidLime, Color.White)
            )
        }
    }
}

@Composable
private fun GreenHiveMiniControlButton(
    icon: ImageVector,
    contentDescription: String,
    buttonShape: Shape,
    isCircle: Boolean,
    btnStyle: com.example.model.AppButtonStyleSettings,
    isHolding: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val primaryColor = if (btnStyle.isEnabled) btnStyle.resolvePrimaryColor(GreenHiveColors.AcidLime) else GreenHiveColors.AcidLime
    val glowColor = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(GreenHiveColors.AcidLime) else GreenHiveColors.AcidLime
    val iconTint = when {
        isHolding -> GreenHiveColors.AcidLime
        btnStyle.isEnabled && btnStyle.useCustomTextColor -> Color(btnStyle.textColorHex)
        btnStyle.isEnabled && btnStyle.useCustomButtonColor -> primaryColor
        else -> GreenHiveColors.InkPrimary
    }
    val borderStroke = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(primaryFallback = GreenHiveColors.AcidLime, isOutlinedVariant = false)
    } else null

    Box(
        modifier = Modifier
            .size(36.dp)
            .springBounce(
                isCircle = isCircle,
                shape = buttonShape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = if (isHolding) 0.34f else 0.08f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 4.dp
            )
            .clip(buttonShape)
            .then(
                when {
                    isHolding -> Modifier.background(GreenHiveColors.AcidLime.copy(alpha = 0.22f), buttonShape)
                    btnStyle.isEnabled -> Modifier.background(primaryColor.copy(alpha = 0.14f), buttonShape)
                    else -> Modifier
                }
            )
            .then(
                if (borderStroke != null) {
                    Modifier.border(
                        width = (borderStroke.width * 0.65f).coerceIn(0.6.dp, 1.6.dp),
                        brush = borderStroke.brush,
                        shape = buttonShape
                    )
                } else Modifier
            )
            .then(
                if (onHoldStart != null && onHoldEnd != null) {
                    Modifier
                        .indication(interactionSource, ripple(bounded = true, color = iconTint))
                        .holdableTransportGesture(
                            onClick = onClick,
                            onHoldStart = onHoldStart,
                            onHoldEnd = onHoldEnd
                        )
                } else {
                    Modifier.clickable(
                        role = Role.Button,
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = iconTint),
                        onClick = onClick
                    )
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun GreenHiveSquareIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    size: Dp = 50.dp,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GreenHiveColors.AcidLime.copy(alpha = if (isHighlighted) 0.34f else 0.16f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.72f
                )
            }
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    listOf(GreenHiveColors.CardSelectedTop, GreenHiveColors.CardOliveBottom)
                )
            )
            .border(
                width = if (isHighlighted) 1.6.dp else 1.1.dp,
                color = if (isHighlighted) GreenHiveColors.AcidLime else GreenHiveColors.AcidLime.copy(alpha = 0.42f),
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = GreenHiveColors.AcidLime,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun GreenHiveHierarchyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    badgeLabel: String? = null,
    showCheckWhenSelected: Boolean = false,
    badgeSize: Dp = 50.dp,
    testTag: String = ""
) {
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.20f else 0.09f,
                pressedGlowAlpha = 0.46f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(
                elevation = if (isSelected) 10.dp else 4.dp,
                shape = cardShape,
                ambientColor = GreenHiveColors.AcidLime.copy(alpha = 0.28f)
            )
            .clip(cardShape)
            .background(
                if (isSelected) GreenHiveColors.SelectedCardBrush else GreenHiveColors.CardGradientBrush
            )
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                brush = if (isSelected) GreenHiveColors.LimeRimBrush else Brush.linearGradient(
                    listOf(GreenHiveColors.SageBorder, GreenHiveColors.SubtleGlassRim)
                ),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GreenHiveSquareIconBadge(
                icon = icon,
                contentDescription = title,
                size = badgeSize,
                isHighlighted = isSelected
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GreenHiveColors.AcidLime.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenHiveColors.AcidLime,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = GreenHiveColors.InkSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (showCheckWhenSelected && isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = GreenHiveColors.AcidLime,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = GreenHiveColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun GreenHiveControlBox(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val boxShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.springBounce(
                        shadowColor = GreenHiveColors.AcidLime,
                        pressedScale = 0.97f,
                        restingGlowAlpha = if (isHighlighted) 0.18f else 0.08f,
                        pressedGlowAlpha = 0.44f,
                        glowSpreadDp = 7.dp,
                        cornerRadiusDp = 20.dp
                    )
                } else Modifier
            )
            .shadow(
                elevation = if (isHighlighted) 8.dp else 4.dp,
                shape = boxShape,
                ambientColor = GreenHiveColors.AcidLime.copy(alpha = 0.25f)
            )
            .clip(boxShape)
            .background(if (isHighlighted) GreenHiveColors.SelectedCardBrush else GreenHiveColors.CardGradientBrush)
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                brush = if (isHighlighted) GreenHiveColors.LimeRimBrush else Brush.linearGradient(
                    listOf(GreenHiveColors.SageBorder, GreenHiveColors.SubtleGlassRim)
                ),
                shape = boxShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

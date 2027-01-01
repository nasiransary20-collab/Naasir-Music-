package com.example.ui.astralui

import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppThemePalette
import com.example.model.Song
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.components.IconButton
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalBypassAppTextOverride
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.resolveAppMergedTextStyle
import com.example.ui.components.resolveOrbShape
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.viewmodel.AppTab
import androidx.compose.ui.util.lerp as floatLerp

val LocalIsAstralUi = staticCompositionLocalOf { false }

object AstralColors {
    val DeepObsidianBg = Color(0xFF131317)
    val CharcoalMid = Color(0xFF19191F)
    val CharcoalElevated = Color(0xFF212129)
    val CardDarkTop = Color(0xFF22222A)
    val CardDarkBottom = Color(0xFF17171D)
    val CardSelectedTop = Color(0xFF2B2334)
    val CardSelectedBottom = Color(0xFF1D1824)
    val TactileWell = Color(0xFF1B1B22)
    val SurfaceBar = Color(0xFF16161B)

    val NeonPink = Color(0xFFFF4D8D)
    val HotMagenta = Color(0xFFE040FB)
    val ElectricViolet = Color(0xFFA855F7)
    val DeepPurple = Color(0xFF8B5CF6)

    val InkPrimary = Color(0xFFF6F6FB)
    val InkSecondary = Color(0xFF9C9CA9)
    val InkMuted = Color(0xFF72727F)

    val BevelHighlight = Color(0x30FFFFFF)
    val SubtleOutline = Color(0xFF2E2E39)
    val NeonOutline = Color(0x66FF4D8D)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF1A1A20), Color(0xFF15151A), DeepObsidianBg)
    )

    val CardGradientBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardDarkTop, CardDarkBottom)
    )

    val SelectedCardBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardSelectedTop, CardSelectedBottom)
    )

    val NeonSpectrumBrush: Brush = Brush.linearGradient(
        colors = listOf(NeonPink, HotMagenta, ElectricViolet)
    )

    val NeonSpectrumHorizontal: Brush = Brush.horizontalGradient(
        colors = listOf(ElectricViolet, HotMagenta, NeonPink)
    )
}

val AstralUiColorScheme: ColorScheme = darkColorScheme(
    primary = AstralColors.NeonPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF331D32),
    onPrimaryContainer = AstralColors.NeonPink,
    secondary = AstralColors.ElectricViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF271F39),
    onSecondaryContainer = AstralColors.InkPrimary,
    tertiary = AstralColors.HotMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2E1E38),
    onTertiaryContainer = AstralColors.InkPrimary,
    background = AstralColors.DeepObsidianBg,
    onBackground = AstralColors.InkPrimary,
    surface = AstralColors.CharcoalMid,
    onSurface = AstralColors.InkPrimary,
    surfaceVariant = AstralColors.CharcoalElevated,
    onSurfaceVariant = AstralColors.InkSecondary,
    surfaceContainerLowest = Color(0xFF101014),
    surfaceContainerLow = Color(0xFF17171D),
    surfaceContainer = AstralColors.CharcoalMid,
    surfaceContainerHigh = AstralColors.CharcoalElevated,
    surfaceContainerHighest = Color(0xFF2A2A34),
    outline = AstralColors.SubtleOutline,
    outlineVariant = Color(0xFF24242D),
    error = Color(0xFFEF4444),
    onError = Color.White
)

val AstralUiAppPalette = AppThemePalette(
    id = "astral_ui",
    name = "Astral UI",
    subtitle = "Obsidian vinyl disc with neon pink-to-violet wave & 3D dock",
    c1Primary = AstralColors.NeonPink,
    c2Secondary = AstralColors.ElectricViolet,
    c3Tertiary = AstralColors.HotMagenta,
    c4Accent = AstralColors.NeonPink,
    c5VinylRing = AstralColors.ElectricViolet,
    c6SurfaceGlow = Color(0xFF2C1E35),
    surface = AstralColors.CharcoalMid,
    background = AstralColors.DeepObsidianBg
)

@Composable
fun AstralBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AstralColors.BackdropBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AstralColors.ElectricViolet.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.65f, size.height * 0.25f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.65f, size.height * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AstralColors.NeonPink.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.35f, size.height * 0.36f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.35f, size.height * 0.36f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun AstralTactileSquareButton(
    onClick: () -> Unit,
    size: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .springBounce(
                shape = shape,
                shadowColor = AstralColors.NeonPink,
                pressedScale = 0.88f,
                restingGlowAlpha = 0.08f,
                pressedGlowAlpha = 0.45f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = cornerRadius
            )
            .shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.7f), spotColor = Color.Black.copy(alpha = 0.75f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF24242C), Color(0xFF18181E))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.35f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun AstralTopHeader(
    title: String,
    showRightShortcuts: Boolean = false,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AstralTactileSquareButton(
                onClick = onOpenDrawer,
                size = 40.dp,
                modifier = Modifier.testTag("top_bar_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Navigation Menu",
                    tint = AstralColors.InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            NaasirMusicLogo(
                size = 28.dp,
                animatedWavePulse = true,
                glowIntensity = 0.50f
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Naasir Music",
                color = AstralColors.InkPrimary,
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
                color = AstralColors.CharcoalElevated.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, AstralColors.NeonPink.copy(alpha = 0.42f))
            ) {
                Text(
                    text = title.uppercase(),
                    color = AstralColors.NeonPink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (showRightShortcuts) {
                AstralTactileSquareButton(
                    onClick = onOpenSettings,
                    size = 38.dp,
                    modifier = Modifier.testTag("top_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = AstralColors.InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AstralSearchBar(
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
                    listOf(AstralColors.CardDarkTop, AstralColors.CharcoalMid)
                )
            )
            .border(1.1.dp, AstralColors.NeonSpectrumHorizontal, pillShape)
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
                tint = AstralColors.NeonPink,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = AstralColors.InkMuted,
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
                    AstralColors.InkPrimary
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
                    cursorBrush = SolidColor(AstralColors.NeonPink),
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
                        tint = AstralColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AstralBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = AstralColors.SurfaceBar.copy(alpha = 0.98f),
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF282832),
                                AstralColors.NeonPink.copy(alpha = 0.35f),
                                AstralColors.ElectricViolet.copy(alpha = 0.35f),
                                Color(0xFF282832)
                            )
                        )
                    )
            )
            val astralNavTabs = remember {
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
                tabs = astralNavTabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                pillGlowColor = AstralColors.NeonPink,
                pillSecondaryGlowColor = AstralColors.ElectricViolet,
                pillFillColor = AstralColors.NeonPink.copy(alpha = 0.16f),
                pillBorderColor = AstralColors.NeonPink.copy(alpha = 0.72f),
                horizontalPadding = 8.dp
            ) { dragHoverIndex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLibrary = selectedTab == AppTab.ALL_SONGS || dragHoverIndex == 0
                    val isNowPlaying = selectedTab == AppTab.NOW_PLAYING || dragHoverIndex == 1
                    val isSpatial = selectedTab == AppTab.SPATIAL_3D || selectedTab == AppTab.EQUALIZER || dragHoverIndex == 2
                    val isSettings = selectedTab == AppTab.SETTINGS || dragHoverIndex == 3

                    AstralNavTabItem(
                        label = "Library",
                        icon = Icons.Default.LibraryMusic,
                        selected = isLibrary,
                        tag = "nav_tab_library",
                        onClick = { onSelectTab(AppTab.ALL_SONGS) },
                        modifier = Modifier.weight(1f)
                    )

                    AstralNavTabItem(
                        label = "Now Playing",
                        icon = Icons.Default.MusicNote,
                        selected = isNowPlaying,
                        tag = "nav_tab_now_playing",
                        onClick = { onSelectTab(AppTab.NOW_PLAYING) },
                        modifier = Modifier.weight(1f)
                    )

                    AstralNavTabItem(
                        label = "3D Effects",
                        icon = Icons.Default.SurroundSound,
                        selected = isSpatial,
                        showDot = hasActiveAudioFx,
                        tag = "nav_tab_spatial_3d",
                        onClick = { onSelectTab(AppTab.SPATIAL_3D) },
                        modifier = Modifier.weight(1f)
                    )

                    AstralNavTabItem(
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
private fun AstralNavTabItem(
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
            .height(72.dp)
            .springBounce(
                shadowColor = AstralColors.NeonPink,
                pressedScale = 0.88f,
                restingGlowAlpha = if (selected) 0.12f else 0.0f,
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
        verticalArrangement = Arrangement.Top
    ) {
        // Signature Astral glowing top indicator bar above the active tab
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(
                    if (selected) AstralColors.NeonSpectrumHorizontal
                    else SolidColor(Color.Transparent)
                )
        )

        Spacer(modifier = Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .size(30.dp)
                .drawBehind {
                    if (selected) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AstralColors.NeonPink.copy(alpha = 0.36f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.88f
                        )
                    }
                }
                .then(
                    if (selected) {
                        Modifier
                            .clip(CircleShape)
                            .background(AstralColors.NeonSpectrumBrush)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else AstralColors.InkMuted,
                modifier = Modifier.size(if (selected) 18.dp else 22.dp)
            )
            if (showDot && !selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AstralColors.NeonPink)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AstralColors.NeonPink else AstralColors.InkMuted,
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Tiny glowing indicator dot beneath the active tab label matching screenshot
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) AstralColors.NeonPink else Color.Transparent)
        )
    }
}

@Composable
fun AstralMiniPlayer(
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
    val cardShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .springBounce(
                shadowColor = AstralColors.NeonPink,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.14f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(10.dp, cardShape, ambientColor = AstralColors.NeonPink.copy(alpha = 0.24f))
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    listOf(AstralColors.CardDarkTop, AstralColors.CharcoalMid, AstralColors.CardDarkBottom)
                )
            )
            .border(1.dp, AstralColors.NeonSpectrumHorizontal, cardShape)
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
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .then(
                            if (artSucceeded) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(1.5.dp, AstralColors.NeonSpectrumBrush, CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artSucceeded) {
                        ThemedMusicNoteIcon(
                            size = 24.dp,
                            tint = AstralColors.NeonPink,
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
                        color = AstralColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist.ifBlank { "Unknown Artist" },
                        color = AstralColors.InkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val btnStyle = LocalAppButtonStyleSettings.current
                val controlShape: Shape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val isCircleControl = controlShape == CircleShape

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AstralMiniControlButton(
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

                    val surfaceRef = AstralColors.CardDarkTop
                    val playBgBrush = if (btnStyle.isEnabled) {
                        btnStyle.resolveBackgroundBrush(
                            primaryFallback = AstralColors.NeonPink,
                            secondaryFallback = AstralColors.ElectricViolet,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF23232C), Color(0xFF17171D)))
                    }
                    val playBorder = if (btnStyle.isEnabled) {
                        btnStyle.resolveBorderStroke(
                            primaryFallback = AstralColors.NeonPink,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        BorderStroke(1.8.dp, AstralColors.NeonSpectrumBrush)
                    }
                    val playTint = if (btnStyle.isEnabled) {
                        btnStyle.resolveContentColor(
                            primaryFallback = AstralColors.NeonPink,
                            textFallback = Color.White,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        AstralColors.NeonPink
                    }
                    val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(AstralColors.NeonPink) else AstralColors.NeonPink
                    val playInteraction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .springBounce(
                                isCircle = isCircleControl,
                                shape = controlShape,
                                shadowColor = playGlow,
                                pressedScale = 0.88f,
                                restingGlowAlpha = 0.24f,
                                pressedGlowAlpha = 0.56f,
                                glowSpreadDp = 6.dp
                            )
                            .shadow(6.dp, controlShape, ambientColor = playGlow)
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
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    AstralMiniControlButton(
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
                trackBgColor = Color.White.copy(alpha = 0.10f),
                gradientColors = listOf(AstralColors.ElectricViolet, AstralColors.HotMagenta, AstralColors.NeonPink)
            )
        }
    }
}

@Composable
private fun AstralMiniControlButton(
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
    val primaryColor = if (btnStyle.isEnabled) btnStyle.resolvePrimaryColor(AstralColors.NeonPink) else AstralColors.NeonPink
    val glowColor = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(AstralColors.NeonPink) else AstralColors.NeonPink
    val iconTint = when {
        isHolding -> AstralColors.NeonPink
        btnStyle.isEnabled && btnStyle.useCustomTextColor -> Color(btnStyle.textColorHex)
        btnStyle.isEnabled && btnStyle.useCustomButtonColor -> primaryColor
        else -> AstralColors.InkPrimary
    }
    val borderStroke = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(primaryFallback = AstralColors.NeonPink, isOutlinedVariant = false)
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
                    isHolding -> Modifier.background(AstralColors.NeonPink.copy(alpha = 0.22f), buttonShape)
                    btnStyle.isEnabled -> Modifier.background(primaryColor.copy(alpha = 0.14f), buttonShape)
                    else -> Modifier.background(Color(0xFF202028), buttonShape)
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
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun AstralSquareIconBadge(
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
                            AstralColors.NeonPink.copy(alpha = if (isHighlighted) 0.32f else 0.14f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.72f
                )
            }
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    listOf(AstralColors.CharcoalElevated, AstralColors.CardDarkBottom)
                )
            )
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                brush = if (isHighlighted) AstralColors.NeonSpectrumBrush else SolidColor(AstralColors.SubtleOutline),
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isHighlighted) AstralColors.NeonPink else AstralColors.ElectricViolet,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun AstralHierarchyCard(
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
                shadowColor = AstralColors.NeonPink,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.20f else 0.08f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(
                elevation = if (isSelected) 10.dp else 4.dp,
                shape = cardShape,
                ambientColor = AstralColors.NeonPink.copy(alpha = 0.26f)
            )
            .clip(cardShape)
            .background(if (isSelected) AstralColors.SelectedCardBrush else AstralColors.CardGradientBrush)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                brush = if (isSelected) AstralColors.NeonSpectrumBrush else Brush.linearGradient(
                    listOf(AstralColors.SubtleOutline, AstralColors.BevelHighlight)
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
            AstralSquareIconBadge(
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
                        color = AstralColors.InkPrimary,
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
                            color = AstralColors.NeonPink.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AstralColors.NeonPink.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AstralColors.NeonPink,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = AstralColors.InkSecondary,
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
                    tint = AstralColors.NeonPink,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = AstralColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun AstralControlBox(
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
                        shadowColor = AstralColors.NeonPink,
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
                ambientColor = AstralColors.NeonPink.copy(alpha = 0.24f)
            )
            .clip(boxShape)
            .background(if (isHighlighted) AstralColors.SelectedCardBrush else AstralColors.CardGradientBrush)
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                brush = if (isHighlighted) AstralColors.NeonSpectrumBrush else Brush.linearGradient(
                    listOf(AstralColors.SubtleOutline, AstralColors.BevelHighlight)
                ),
                shape = boxShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

@Composable
fun AstralToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    // 0f = OFF (shutter thumb on left exposing unlit matte grey "OFF" on right with zero light)
    // 1f = ON (shutter thumb on right exposing glowing purple/magenta "ON" on left)
    val slideProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "astralToggleSlide"
    )

    val interactionSource = remember { MutableInteractionSource() }

    val trackGradStart = lerp(Color(0xFF4A4D57), Color(0xFF932AF7), slideProgress)
    val trackGradMid = lerp(Color(0xFF3E404A), Color(0xFFD632C2), slideProgress)
    val trackGradEnd = lerp(Color(0xFF34363F), Color(0xFFE04C9D), slideProgress)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange
            )
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center
    ) {
        // Outer metallic dark bezel capsule
        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 35.dp)
                .shadow(
                    elevation = 5.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.75f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF2D2D34), Color(0xFF1E1E24))
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.55f))
                    ),
                    shape = CircleShape
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            // Recessed capsule track well (matte neutral grey when OFF, glowing violet-magenta when ON)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(trackGradStart, trackGradMid, trackGradEnd)
                        )
                    )
            ) {
                // Inner top/bottom recessed shadow & rim inside the track
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.36f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.24f)
                        )
                    )
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.42f),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Track labels ("ON" on left, "OFF" on right) revealed as shutter slides away
                CompositionLocalProvider(LocalBypassAppTextOverride provides true) {
                    val onAlpha = ((slideProgress * 1.45f) - 0.15f).coerceIn(0f, 1f)
                    val offAlpha = (((1f - slideProgress) * 1.45f) - 0.15f).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(0.43f)
                            .alpha(onAlpha),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            text = "ON",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.48f),
                                    offset = Offset(0f, 1.4f),
                                    blurRadius = 4f
                                )
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(0.43f)
                            .alpha(offAlpha),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            text = "OFF",
                            color = Color(0xFFD0D4DE),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.42f),
                                    offset = Offset(0f, 1.2f),
                                    blurRadius = 3f
                                )
                            )
                        )
                    }
                }

                // Sliding dark charcoal mechanical shutter thumb with LED dot, 3 grip ridges, and metallic rivet
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val innerW = size.width
                    val innerH = size.height
                    if (innerW <= 4f || innerH <= 4f) return@Canvas

                    val thumbW = innerW * 0.585f
                    val travel = (innerW - thumbW).coerceAtLeast(0f)
                    val thumbX = travel * slideProgress
                    val thumbCenterY = innerH / 2f
                    val thumbCenterX = thumbX + thumbW / 2f
                    val thumbCorner = CornerRadius(innerH / 2f, innerH / 2f)

                    // Soft shadow cast onto the track
                    val shadowDirX = floatLerp(2.2.dp.toPx(), -2.2.dp.toPx(), slideProgress)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.56f),
                        topLeft = Offset(thumbX + shadowDirX, 0.8.dp.toPx()),
                        size = Size(thumbW, innerH),
                        cornerRadius = thumbCorner
                    )

                    // Matte dark charcoal capsule body
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF28282E), Color(0xFF19191E), Color(0xFF121216)),
                            startY = 0f,
                            endY = innerH
                        ),
                        topLeft = Offset(thumbX, 0f),
                        size = Size(thumbW, innerH),
                        cornerRadius = thumbCorner
                    )

                    // Subtle machined bevel outline on the thumb
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.55f)),
                            startY = 0f,
                            endY = innerH
                        ),
                        topLeft = Offset(thumbX, 0f),
                        size = Size(thumbW, innerH),
                        cornerRadius = thumbCorner,
                        style = Stroke(width = 0.85.dp.toPx())
                    )

                    // 1. LED indicator dot (unlit matte dark grey when OFF on left, glowing magenta when ON on right)
                    val dotX = floatLerp(
                        thumbX + innerH * 0.43f,
                        thumbX + thumbW - innerH * 0.43f,
                        slideProgress
                    )
                    val onFraction = slideProgress.coerceIn(0f, 1f)
                    val dotColor = lerp(Color(0xFF454852), Color(0xFFD946EF), onFraction)
                    val dotCenter = Offset(dotX, thumbCenterY)
                    if (onFraction > 0.02f) {
                        val bloomR = 6.8.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(dotColor.copy(alpha = 0.56f * onFraction), Color.Transparent),
                                center = dotCenter,
                                radius = bloomR
                            ),
                            radius = bloomR,
                            center = dotCenter
                        )
                    }
                    drawCircle(
                        color = dotColor,
                        radius = 2.9.dp.toPx(),
                        center = dotCenter
                    )
                    if (onFraction > 0.02f) {
                        drawCircle(
                            color = Color(0xFFFFC8EC).copy(alpha = 0.55f * onFraction),
                            radius = 1.2.dp.toPx(),
                            center = Offset(dotX - 0.5.dp.toPx(), thumbCenterY - 0.5.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f),
                            radius = 2.9.dp.toPx(),
                            center = dotCenter,
                            style = Stroke(width = 0.6.dp.toPx())
                        )
                    }

                    // 2. Three vertical tactile grip grooves (|||)
                    val gripCenterX = floatLerp(
                        thumbCenterX - thumbW * 0.03f,
                        thumbCenterX + thumbW * 0.03f,
                        slideProgress
                    )
                    val barW = 2.0.dp.toPx()
                    val barH = innerH * 0.44f
                    val barTop = thumbCenterY - barH / 2f
                    val barSpacing = 3.8.dp.toPx()
                    val barCorner = CornerRadius(barW / 2f, barW / 2f)
                    for (idx in -1..1) {
                        val bx = gripCenterX + idx * barSpacing - barW / 2f
                        drawRoundRect(
                            color = Color(0xFF0A0A0D),
                            topLeft = Offset(bx, barTop),
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.11f),
                            topLeft = Offset(bx + 0.5.dp.toPx(), barTop + 0.5.dp.toPx()),
                            size = Size((barW - 0.5.dp.toPx()).coerceAtLeast(0.5f), barH - 1.dp.toPx()),
                            cornerRadius = barCorner,
                            style = Stroke(width = 0.5.dp.toPx())
                        )
                    }

                    // 3. 3D Metallic Dark-Chrome Spherical Stud/Rivet (inner side of thumb)
                    val rivetX = floatLerp(
                        thumbX + thumbW - innerH * 0.36f,
                        thumbX + innerH * 0.36f,
                        slideProgress
                    )
                    val rivetCenter = Offset(rivetX, thumbCenterY)
                    val rivetR = 2.9.dp.toPx()
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.72f),
                        radius = rivetR + 0.8.dp.toPx(),
                        center = rivetCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE4E6F0), Color(0xFF565965), Color(0xFF141419)),
                            center = Offset(rivetX - rivetR * 0.35f, thumbCenterY - rivetR * 0.35f),
                            radius = rivetR * 1.45f
                        ),
                        radius = rivetR,
                        center = rivetCenter
                    )
                }
            }
        }
    }
}


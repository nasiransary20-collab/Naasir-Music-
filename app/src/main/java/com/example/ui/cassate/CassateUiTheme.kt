package com.example.ui.cassate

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
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.resolveAppMergedTextStyle
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.viewmodel.AppTab

val LocalIsCassateUi = staticCompositionLocalOf { false }

object CassateColors {
    val DeepMetalBg = Color(0xFF0F1012)
    val BrushedCharcoalTop = Color(0xFF1D1E21)
    val BrushedCharcoalMid = Color(0xFF161719)
    val CardDarkTop = Color(0xFF232529)
    val CardDarkBottom = Color(0xFF17181B)
    val CardSelectedTop = Color(0xFF2B241E)
    val CardSelectedBottom = Color(0xFF1B1714)
    val SocketWell = Color(0xFF0A0B0D)
    val SurfaceBar = Color(0xFF141517)

    // Warm Amber Deck Backlight + Brushed Stainless Steel
    val AmberGlow = Color(0xFFFF9F43)
    val AmberBright = Color(0xFFFFBA6B)
    val CopperAmber = Color(0xFFD97724)
    val SteelLight = Color(0xFFCFD4DB)
    val SteelMid = Color(0xFF8C929B)
    val SteelDark = Color(0xFF4B5058)
    val CassetteLabelPaper = Color(0xFFDADCDF)
    val CassetteTapeBrown = Color(0xFF4A3327)

    val InkPrimary = Color(0xFFF3F4F6)
    val InkSecondary = Color(0xFFA0A5AE)
    val InkMuted = Color(0xFF6F747D)

    val BevelHighlight = Color(0x36FFFFFF)
    val SubtleOutline = Color(0xFF31343A)
    val SteelOutline = Color(0xFF565B63)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(BrushedCharcoalTop, BrushedCharcoalMid, DeepMetalBg)
    )

    val CardGradientBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardDarkTop, CardDarkBottom)
    )

    val SelectedCardBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardSelectedTop, CardSelectedBottom)
    )

    val SteelFrameBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF8C929B),
            Color(0xFFD2D7DF),
            Color(0xFF5E636C),
            Color(0xFFB3B9C2),
            Color(0xFF43474E)
        )
    )

    val AmberSteelHorizontalBrush: Brush = Brush.horizontalGradient(
        colors = listOf(CopperAmber, AmberGlow, AmberBright)
    )
}

val CassateUiColorScheme: ColorScheme = darkColorScheme(
    primary = CassateColors.AmberGlow,
    onPrimary = Color(0xFF16120E),
    primaryContainer = Color(0xFF36281C),
    onPrimaryContainer = CassateColors.AmberBright,
    secondary = CassateColors.SteelLight,
    onSecondary = Color(0xFF141619),
    secondaryContainer = Color(0xFF25282E),
    onSecondaryContainer = CassateColors.InkPrimary,
    tertiary = CassateColors.CopperAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2A211A),
    onTertiaryContainer = CassateColors.InkPrimary,
    background = CassateColors.DeepMetalBg,
    onBackground = CassateColors.InkPrimary,
    surface = CassateColors.BrushedCharcoalMid,
    onSurface = CassateColors.InkPrimary,
    surfaceVariant = CassateColors.CardDarkTop,
    onSurfaceVariant = CassateColors.InkSecondary,
    surfaceContainerLowest = CassateColors.SocketWell,
    surfaceContainerLow = CassateColors.CardDarkBottom,
    surfaceContainer = CassateColors.BrushedCharcoalMid,
    surfaceContainerHigh = CassateColors.CardDarkTop,
    surfaceContainerHighest = Color(0xFF2C2F35),
    outline = CassateColors.SubtleOutline,
    outlineVariant = Color(0xFF23252A),
    error = Color(0xFFEF4444),
    onError = Color.White
)

val CassateAppPalette = AppThemePalette(
    id = "cassate_ui",
    name = "Cassate UI",
    subtitle = "Brushed gunmetal steel cassette deck with mechanical push keys",
    c1Primary = CassateColors.AmberGlow,
    c2Secondary = CassateColors.SteelLight,
    c3Tertiary = CassateColors.CopperAmber,
    c4Accent = CassateColors.AmberBright,
    c5VinylRing = CassateColors.SteelMid,
    c6SurfaceGlow = Color(0xFF2B2219),
    surface = CassateColors.BrushedCharcoalMid,
    background = CassateColors.DeepMetalBg
)

@Composable
fun CassateBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CassateColors.BackdropBrush)
            .drawBehind {
                // Fine horizontal brushed gunmetal streaks matching dark machined aluminum texture
                val step = 4.dp.toPx().coerceAtLeast(2f)
                var y = 0f
                var idx = 0
                while (y < size.height) {
                    val alpha = if (idx % 3 == 0) 0.025f else 0.012f
                    drawLine(
                        color = if (idx % 2 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 1.4f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                    idx++
                }
                // Subtle center-upper metallic spotlight behind cassette bay
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.045f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.34f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.5f, size.height * 0.34f)
                )
            }
    ) {
        content()
    }
}

/**
 * Tactile brushed-aluminum rounded-square push button recessed inside a dark deck socket.
 * Physically depresses inward with spring physics when pressed (and latches slightly when active).
 */
@Composable
fun CassateMechanicalPushButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    socketSize: Dp = 56.dp,
    cornerRadius: Dp = 11.dp,
    isLatched: Boolean = false,
    accentWhenLatched: Boolean = false,
    enabled: Boolean = true,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    testTag: String = "",
    content: @Composable (iconTint: Color) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isTouchHeld by remember { mutableStateOf(false) }
    val effectivePressed = isPressed || isTouchHeld

    val depression by animateFloatAsState(
        targetValue = when {
            effectivePressed -> 1f
            isLatched -> 0.34f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cassateKeyDepression"
    )

    val socketShape = RoundedCornerShape(cornerRadius + 2.dp)
    val keyShape = RoundedCornerShape(cornerRadius)
    val travelPx = with(LocalDensity.current) { 3.6.dp.toPx() }
    val keyTop = lerp(Color(0xFFC5CBD3), Color(0xFF9EA4AD), depression * 0.75f)
    val keyMid = lerp(Color(0xFF878D96), Color(0xFF6B717A), depression * 0.75f)
    val keyBottom = lerp(Color(0xFF535861), Color(0xFF3E424A), depression * 0.75f)
    val iconColor = when {
        accentWhenLatched && isLatched -> Color(0xFF1A140F)
        effectivePressed -> Color(0xFF111214)
        else -> Color(0xFF1B1D20)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(socketSize)
            .clip(socketShape)
            .background(CassateColors.SocketWell)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1B1D20), Color(0xFF3D4148))
                ),
                shape = socketShape
            )
            .then(
                if (onHoldStart != null && onHoldEnd != null) {
                    Modifier
                        .indication(interactionSource, ripple(bounded = true, color = CassateColors.AmberGlow))
                        .holdableTransportGesture(
                            enabled = enabled,
                            onClick = onClick,
                            onHoldStart = onHoldStart,
                            onHoldEnd = onHoldEnd,
                            onPressedChange = { isTouchHeld = it }
                        )
                } else {
                    Modifier.clickable(
                        enabled = enabled,
                        role = Role.Button,
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = CassateColors.AmberGlow),
                        onClick = onClick
                    )
                }
            )
            .padding((3.2 + 1.2 * depression).dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        // 3D Brushed Steel Keycap
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = travelPx * depression
                    val s = 1f - 0.055f * depression
                    scaleX = s
                    scaleY = s
                }
                .shadow(
                    elevation = (6f * (1f - depression * 0.75f)).dp,
                    shape = keyShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(keyShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(keyTop, keyMid, keyBottom, keyMid),
                        start = Offset.Zero,
                        end = Offset(140f, 140f)
                    )
                )
                .drawBehind {
                    // Subtle radial brushed metal sheen on keycap face
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f * (1f - depression * 0.4f)), Color.Transparent),
                            center = Offset(size.width * 0.35f, size.height * 0.32f),
                            radius = size.minDimension * 0.75f
                        )
                    )
                    // Top metallic highlight line + bottom depth lip
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f * (1f - depression * 0.5f)),
                        start = Offset(2f, 1.5f),
                        end = Offset(size.width - 2f, 1.5f),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f),
                        start = Offset(2f, size.height - 1.5f),
                        end = Offset(size.width - 2f, size.height - 1.5f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.46f * (1f - depression * 0.35f)),
                            Color(0xFF2B2E33)
                        )
                    ),
                    shape = keyShape
                ),
            contentAlignment = Alignment.Center
        ) {
            content(iconColor)

            // Warm subtle amber LED indicator hairline at bottom of latched/active toggle keys
            if (accentWhenLatched && isLatched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .width(14.dp)
                        .height(2.4.dp)
                        .clip(CircleShape)
                        .background(CassateColors.AmberGlow)
                )
            }
        }
    }
}

@Composable
fun CassateTactileSquareButton(
    onClick: () -> Unit,
    size: Dp = 44.dp,
    cornerRadius: Dp = 11.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "cassateSmallPush"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val shiftPx = with(LocalDensity.current) { 2.4.dp.toPx() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                translationY = shiftPx * pressProgress
                val scale = 1f - 0.07f * pressProgress
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (isPressed) 2.dp else 5.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2C2F35), Color(0xFF191B1F))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.55f))
                ),
                shape = shape
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = CassateColors.AmberGlow),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun CassateTopHeader(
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
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            CassateTactileSquareButton(
                onClick = onOpenDrawer,
                size = 42.dp,
                modifier = Modifier.testTag("top_bar_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Navigation Menu",
                    tint = CassateColors.InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            NaasirMusicLogo(
                size = 28.dp,
                animatedWavePulse = true,
                glowIntensity = 0.45f
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Naasir Music",
                color = CassateColors.InkPrimary,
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
                shape = RoundedCornerShape(6.dp),
                color = CassateColors.CardDarkTop,
                border = BorderStroke(1.dp, CassateColors.AmberGlow.copy(alpha = 0.48f))
            ) {
                Text(
                    text = title.uppercase(),
                    color = CassateColors.AmberGlow,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (showRightShortcuts) {
                CassateTactileSquareButton(
                    onClick = onOpenSettings,
                    size = 40.dp,
                    modifier = Modifier.testTag("top_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = CassateColors.InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CassateSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "search_bar_input"
) {
    val barShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(
                Brush.verticalGradient(
                    listOf(CassateColors.SocketWell, Color(0xFF17191C))
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.horizontalGradient(
                    listOf(CassateColors.SteelOutline, CassateColors.AmberGlow.copy(alpha = 0.55f), CassateColors.SteelOutline)
                ),
                shape = barShape
            )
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
                tint = CassateColors.AmberGlow,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = CassateColors.InkMuted,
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
                    CassateColors.InkPrimary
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
                    cursorBrush = SolidColor(CassateColors.AmberGlow),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = CassateColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CassateBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = CassateColors.SurfaceBar,
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Machined metallic hairline separating deck and navigation dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF282A2F),
                                CassateColors.SteelOutline,
                                Color(0xFF282A2F)
                            )
                        )
                    )
            )
            val cassateTabs = remember {
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS)
            }
            val selectedTabIndex = when (selectedTab) {
                AppTab.ALL_SONGS -> 0
                AppTab.NOW_PLAYING -> 1
                AppTab.SPATIAL_3D, AppTab.EQUALIZER -> 2
                AppTab.SETTINGS -> 3
            }
            DraggableNavGlowPillContainer(
                tabs = cassateTabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                pillGlowColor = CassateColors.AmberGlow,
                pillSecondaryGlowColor = CassateColors.CopperAmber,
                pillFillColor = CassateColors.AmberGlow.copy(alpha = 0.14f),
                pillBorderColor = CassateColors.AmberGlow.copy(alpha = 0.65f),
                horizontalPadding = 6.dp
            ) { dragHoverIndex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLibrary = selectedTab == AppTab.ALL_SONGS || dragHoverIndex == 0
                    val isNowPlaying = selectedTab == AppTab.NOW_PLAYING || dragHoverIndex == 1
                    val isSpatial = selectedTab == AppTab.SPATIAL_3D || selectedTab == AppTab.EQUALIZER || dragHoverIndex == 2
                    val isSettings = selectedTab == AppTab.SETTINGS || dragHoverIndex == 3

                    CassateNavTabItem(
                        label = "LIBRARY",
                        icon = Icons.Default.LibraryMusic,
                        selected = isLibrary,
                        tag = "nav_tab_library",
                        onClick = { onSelectTab(AppTab.ALL_SONGS) },
                        modifier = Modifier.weight(1f)
                    )
                    CassateNavTabItem(
                        label = "NOW PLAYING",
                        icon = Icons.Default.GraphicEq,
                        selected = isNowPlaying,
                        tag = "nav_tab_now_playing",
                        onClick = { onSelectTab(AppTab.NOW_PLAYING) },
                        modifier = Modifier.weight(1f)
                    )
                    CassateNavTabItem(
                        label = "3D EFFECTS",
                        icon = Icons.Default.SurroundSound,
                        selected = isSpatial,
                        showDot = hasActiveAudioFx,
                        tag = "nav_tab_spatial_3d",
                        onClick = { onSelectTab(AppTab.SPATIAL_3D) },
                        modifier = Modifier.weight(1f)
                    )
                    CassateNavTabItem(
                        label = "SETTINGS",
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
private fun CassateNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "cassateTabPress"
    )

    Column(
        modifier = modifier
            .height(72.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind {
                if (selected) {
                    // Warm backlit top spill matching screenshot
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                CassateColors.AmberGlow.copy(alpha = 0.24f),
                                CassateColors.AmberGlow.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = CassateColors.AmberGlow),
                onClick = onClick
            )
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // Warm amber top indicator bar
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(2.5.dp)
                .background(
                    if (selected) Brush.horizontalGradient(
                        listOf(Color.Transparent, CassateColors.AmberBright, Color.Transparent)
                    ) else SolidColor(Color.Transparent)
                )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) CassateColors.AmberGlow else CassateColors.InkSecondary,
                modifier = Modifier.size(23.dp)
            )
            if (showDot && !selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CassateColors.AmberGlow)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = if (selected) CassateColors.AmberGlow else CassateColors.InkSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CassateMiniPlayer(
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
    val cardShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .springBounce(
                shadowColor = CassateColors.AmberGlow,
                pressedScale = 0.98f,
                restingGlowAlpha = 0.12f,
                pressedGlowAlpha = 0.35f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 16.dp
            )
            .shadow(10.dp, cardShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(cardShape)
            .background(CassateColors.CardGradientBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(CassateColors.SteelMid.copy(alpha = 0.7f), CassateColors.SteelDark)
                ),
                shape = cardShape
            )
            .clickable(onClick = onExpandClick)
            .testTag("mini_player_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CassateColors.SocketWell)
                        .border(1.dp, CassateColors.SteelOutline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artSucceeded) {
                        ThemedMusicNoteIcon(
                            size = 22.dp,
                            tint = CassateColors.AmberGlow,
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

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                ) {
                    Text(
                        text = currentSong.title.uppercase(),
                        color = CassateColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist.ifBlank { "Unknown Artist" }.uppercase(),
                        color = CassateColors.InkSecondary,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CassateMechanicalPushButton(
                        onClick = onPreviousClick,
                        socketSize = 40.dp,
                        cornerRadius = 8.dp,
                        isLatched = isRewinding,
                        accentWhenLatched = isRewinding,
                        onHoldStart = onStartRewind,
                        onHoldEnd = onStopRewind,
                        testTag = "mini_player_prev"
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    CassateMechanicalPushButton(
                        onClick = onPlayPauseClick,
                        socketSize = 46.dp,
                        cornerRadius = 9.dp,
                        isLatched = isPlaying,
                        accentWhenLatched = isPlaying,
                        testTag = "mini_player_play_pause"
                    ) { tint ->
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    CassateMechanicalPushButton(
                        onClick = onNextClick,
                        socketSize = 40.dp,
                        cornerRadius = 8.dp,
                        isLatched = isFastForwarding,
                        accentWhenLatched = isFastForwarding,
                        onHoldStart = onStartFastForward,
                        onHoldEnd = onStopFastForward,
                        testTag = "mini_player_next"
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            MiniPlayerProgressTrack(
                progress = progress,
                isPlaying = isPlaying,
                isWavy = isSeekBarWavy,
                trackBgColor = Color.White.copy(alpha = 0.10f),
                gradientColors = listOf(CassateColors.CopperAmber, CassateColors.AmberGlow, CassateColors.SteelLight)
            )
        }
    }
}

@Composable
fun CassateSquareIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    size: Dp = 50.dp,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    if (isHighlighted) {
                        listOf(Color(0xFF3A2D22), Color(0xFF1F1A16))
                    } else {
                        listOf(Color(0xFF2B2E34), Color(0xFF181A1E))
                    }
                )
            )
            .border(
                width = if (isHighlighted) 1.4.dp else 1.dp,
                color = if (isHighlighted) CassateColors.AmberGlow.copy(alpha = 0.72f) else CassateColors.SteelOutline,
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isHighlighted) CassateColors.AmberGlow else CassateColors.SteelLight,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun CassateHierarchyCard(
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
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = CassateColors.AmberGlow,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.18f else 0.06f,
                pressedGlowAlpha = 0.36f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 18.dp
            )
            .shadow(
                elevation = if (isSelected) 8.dp else 4.dp,
                shape = cardShape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(cardShape)
            .background(if (isSelected) CassateColors.SelectedCardBrush else CassateColors.CardGradientBrush)
            .border(
                width = if (isSelected) 1.4.dp else 1.dp,
                brush = if (isSelected) CassateColors.AmberSteelHorizontalBrush else Brush.linearGradient(
                    listOf(CassateColors.SteelOutline.copy(alpha = 0.7f), CassateColors.SubtleOutline)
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
            CassateSquareIconBadge(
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
                        color = CassateColors.InkPrimary,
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
                            color = CassateColors.AmberGlow.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CassateColors.AmberGlow.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = CassateColors.AmberGlow,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = CassateColors.InkSecondary,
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
                    tint = CassateColors.AmberGlow,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = CassateColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CassateControlBox(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val boxShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.springBounce(
                        shadowColor = CassateColors.AmberGlow,
                        pressedScale = 0.97f,
                        restingGlowAlpha = if (isHighlighted) 0.16f else 0.06f,
                        pressedGlowAlpha = 0.35f,
                        glowSpreadDp = 6.dp,
                        cornerRadiusDp = 18.dp
                    )
                } else Modifier
            )
            .shadow(
                elevation = if (isHighlighted) 8.dp else 4.dp,
                shape = boxShape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(boxShape)
            .background(if (isHighlighted) CassateColors.SelectedCardBrush else CassateColors.CardGradientBrush)
            .border(
                width = if (isHighlighted) 1.4.dp else 1.dp,
                brush = if (isHighlighted) CassateColors.AmberSteelHorizontalBrush else Brush.linearGradient(
                    listOf(CassateColors.SteelOutline.copy(alpha = 0.65f), CassateColors.SubtleOutline)
                ),
                shape = boxShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

package com.example.ui.neon

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.components.IconButton
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.holdableTransportGesture
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

object NeonUiColors {
    val BackdropTop = Color(0xFFEDF1F7)
    val BackdropMid = Color(0xFFDFE5EE)
    val BackdropBottom = Color(0xFFCFD8E4)

    val CardTop = Color(0xFFEAEEF5)
    val CardMid = Color(0xFFDFE6F0)
    val CardBottom = Color(0xFFD2DAE6)

    val CardHighlightBorder = Color(0xCCFFFFFF)
    val CardSubtleBorder = Color(0x337C3AED)

    val InkPrimary = Color(0xFF141A29)
    val InkSecondary = Color(0xFF3E4A61)
    val InkMuted = Color(0xFF64748B)
    val SurfaceBar = Color(0xFFE3E9F2)
    val BadgeInkHighlight = Color(0xFF5B21B6)

    val CyanBright = Color(0xFF22D3EE)
    val CyanNeon = Color(0xFF00E5FF)
    val TealTrack = Color(0xFF0D9488)
    val PurpleNeon = Color(0xFF8B5CF6)
    val VioletDeep = Color(0xFF5B21B6)
    val MagentaNeon = Color(0xFFA855F7)
    val PinkNeon = Color(0xFFD946EF)

    val SearchStart = Color(0xFF42286D)
    val SearchMid = Color(0xFF312A5F)
    val SearchEnd = Color(0xFF283467)
    val SearchBorderStart = Color(0xFFA78BFA)
    val SearchBorderEnd = Color(0xFF93C5FD)

    val BadgeDarkTop = Color(0xFF1B1F30)
    val BadgeDarkBottom = Color(0xFF291E3E)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(BackdropTop, BackdropMid, BackdropBottom)
    )

    val CardGradientBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardTop, CardMid, CardBottom)
    )

    val NeonRimBrush: Brush = Brush.linearGradient(
        colors = listOf(CyanBright, Color(0xFF818CF8), MagentaNeon, PinkNeon)
    )

    val SearchFillBrush: Brush = Brush.horizontalGradient(
        colors = listOf(SearchStart, SearchMid, SearchEnd)
    )

    val SearchBorderBrush: Brush = Brush.horizontalGradient(
        colors = listOf(SearchBorderStart, Color(0xFFC4B5FD), SearchBorderEnd)
    )

    val IconGradientBrush: Brush = Brush.linearGradient(
        colors = listOf(CyanBright, PurpleNeon, PinkNeon)
    )
}

val NeonUiColorScheme: ColorScheme = lightColorScheme(
    primary = NeonUiColors.PurpleNeon,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3EF),
    onPrimaryContainer = Color(0xFF3B1D7A),
    secondary = Color(0xFF06B6D4),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E3F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = NeonUiColors.MagentaNeon,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3DCF2),
    onTertiaryContainer = Color(0xFF3B0764),
    background = NeonUiColors.BackdropMid,
    onBackground = NeonUiColors.InkPrimary,
    surface = NeonUiColors.CardTop,
    onSurface = NeonUiColors.InkPrimary,
    surfaceVariant = Color(0xFFD5DDE9),
    onSurfaceVariant = NeonUiColors.InkSecondary,
    surfaceContainerLowest = Color(0xFFF3F6FA),
    surfaceContainerLow = Color(0xFFEAEEF5),
    surfaceContainer = Color(0xFFE2E8F1),
    surfaceContainerHigh = Color(0xFFD8E0EC),
    surfaceContainerHighest = Color(0xFFCFD8E5),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0x557C3AED),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val NeonUiAppPalette = AppThemePalette(
    id = "neon_ui",
    name = "Neon Ui",
    subtitle = "Frosted silver metallic with cosmic cyan & purple neon",
    c1Primary = NeonUiColors.PurpleNeon,
    c2Secondary = NeonUiColors.CyanBright,
    c3Tertiary = NeonUiColors.MagentaNeon,
    c4Accent = NeonUiColors.CyanNeon,
    c5VinylRing = NeonUiColors.VioletDeep,
    c6SurfaceGlow = NeonUiColors.PinkNeon,
    surface = NeonUiColors.CardTop,
    background = NeonUiColors.BackdropMid
)

@Composable
fun NeonFrostedBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NeonUiColors.BackdropBrush)
            .drawBehind {
                // Soft top ambient lavender-cyan glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonUiColors.PurpleNeon.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.2f, size.height * 0.10f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.2f, size.height * 0.10f)
                )
                // Soft bottom ambient lilac glow behind nav bar
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonUiColors.MagentaNeon.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.6f, size.height * 0.96f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.6f, size.height * 0.96f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun NeonGlowingSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "neon_search_bar"
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            NeonUiColors.PurpleNeon.copy(alpha = 0.40f),
                            NeonUiColors.MagentaNeon.copy(alpha = 0.30f),
                            NeonUiColors.CyanBright.copy(alpha = 0.28f)
                        )
                    ),
                    topLeft = Offset(-3.dp.toPx(), -1.dp.toPx()),
                    size = Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
            .shadow(10.dp, pillShape, ambientColor = NeonUiColors.PurpleNeon, spotColor = NeonUiColors.PurpleNeon)
            .clip(pillShape)
            .background(NeonUiColors.SearchFillBrush)
            .border(1.5.dp, NeonUiColors.SearchBorderBrush, pillShape)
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
                tint = Color(0xFF9EA6C4),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color(0xFFB5BDD6),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val appTextEdit = LocalAppTextEditSettings.current
                val fieldDensity = androidx.compose.ui.platform.LocalDensity.current
                val fieldColor = if (appTextEdit.isEnabled && appTextEdit.useCustomTextColor) {
                    Color(appTextEdit.textColorHex).copy(alpha = appTextEdit.opacity.coerceIn(0.22f, 1f))
                } else {
                    Color.White
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = resolveAppMergedTextStyle(
                        TextStyle(
                            color = fieldColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        appTextEdit,
                        fieldDensity
                    ),
                    cursorBrush = SolidColor(NeonUiColors.CyanBright),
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
                        tint = Color(0xFFD1D5EB),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NeonTopHeader(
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
        // Left: Gradient Neon Hamburger Icon + Logo + "Naasir Music" right next to hamburger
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
                        shadowColor = NeonUiColors.CyanBright,
                        pressedScale = 0.86f,
                        restingGlowAlpha = 0.14f,
                        pressedGlowAlpha = 0.55f,
                        glowSpreadDp = 7.dp
                    )
                    .testTag("top_bar_menu_button")
            ) {
                Canvas(modifier = Modifier.size(21.dp)) {
                    val stroke = 2.4.dp.toPx()
                    val ys = listOf(size.height * 0.22f, size.height * 0.5f, size.height * 0.78f)
                    ys.forEachIndexed { idx, y ->
                        val brush = Brush.horizontalGradient(
                            colors = when (idx) {
                                0 -> listOf(NeonUiColors.CyanBright, NeonUiColors.PurpleNeon)
                                1 -> listOf(Color(0xFF38BDF8), NeonUiColors.MagentaNeon)
                                else -> listOf(NeonUiColors.PurpleNeon, NeonUiColors.PinkNeon)
                            }
                        )
                        drawLine(
                            brush = brush,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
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
                color = NeonUiColors.InkPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right: Section pill + optional Settings gear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = NeonUiColors.CardTop.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, NeonUiColors.PurpleNeon.copy(alpha = 0.38f))
            ) {
                Text(
                    text = title.uppercase(),
                    color = NeonUiColors.BadgeInkHighlight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (showRightShortcuts) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(38.dp)
                        .springBounce(
                            isCircle = true,
                            shadowColor = NeonUiColors.PurpleNeon,
                            pressedScale = 0.86f,
                            restingGlowAlpha = 0.16f,
                            pressedGlowAlpha = 0.55f,
                            glowSpreadDp = 7.dp
                        )
                        .testTag("top_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = NeonUiColors.PurpleNeon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NeonBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = NeonUiColors.SurfaceBar.copy(alpha = 0.94f),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(NeonUiColors.CardHighlightBorder.copy(alpha = 0.7f))
            )
            val neonNavTabs = remember {
                listOf(AppTab.ALL_SONGS, AppTab.EQUALIZER, AppTab.SPATIAL_3D, AppTab.SETTINGS)
            }
            val selectedTabIndex = when (selectedTab) {
                AppTab.ALL_SONGS -> 0
                AppTab.EQUALIZER -> 1
                AppTab.SPATIAL_3D -> 2
                AppTab.SETTINGS -> 3
                else -> -1
            }
            DraggableNavGlowPillContainer(
                tabs = neonNavTabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                pillGlowColor = NeonUiColors.PurpleNeon,
                pillSecondaryGlowColor = NeonUiColors.CyanBright,
                pillFillColor = NeonUiColors.PurpleNeon.copy(alpha = 0.22f),
                pillBorderColor = NeonUiColors.MagentaNeon.copy(alpha = 0.72f),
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
                    val isEq = selectedTab == AppTab.EQUALIZER || dragHoverIndex == 1
                    val isSpatial = selectedTab == AppTab.SPATIAL_3D || dragHoverIndex == 2
                    val isSettings = selectedTab == AppTab.SETTINGS || dragHoverIndex == 3

                    NeonNavTabItem(
                        label = "Library",
                        selected = isLibrary,
                        tag = "nav_tab_library",
                        onClick = { onSelectTab(AppTab.ALL_SONGS) },
                        modifier = Modifier.weight(1f)
                    ) { active ->
                        NeonNavLibraryGlyph(active = active)
                    }

                    NeonNavTabItem(
                        label = "Equalizer",
                        selected = isEq,
                        tag = "nav_tab_equalizer",
                        onClick = { onSelectTab(AppTab.EQUALIZER) },
                        modifier = Modifier.weight(1f)
                    ) { active ->
                        NeonNavEqualizerGlyph(active = active)
                    }

                    NeonNavTabItem(
                        label = "3D Effects",
                        selected = isSpatial,
                        tag = "nav_tab_spatial_3d",
                        showDot = hasActiveAudioFx,
                        onClick = { onSelectTab(AppTab.SPATIAL_3D) },
                        modifier = Modifier.weight(1f)
                    ) { active ->
                        NeonNav3dCubeGlyph(active = active)
                    }

                    NeonNavTabItem(
                        label = "Settings",
                        selected = isSettings,
                        tag = "nav_tab_settings",
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    ) { active ->
                        Icon(
                            imageVector = if (active) Icons.Default.Settings else Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = if (active) NeonUiColors.PurpleNeon else Color(0xFF7B6C8D),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonNavTabItem(
    label: String,
    selected: Boolean,
    tag: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Boolean) -> Unit
) {
    Column(
        modifier = modifier
            .height(64.dp)
            .springBounce(
                shadowColor = if (selected) NeonUiColors.PurpleNeon else NeonUiColors.CyanBright,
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
                                    NeonUiColors.MagentaNeon.copy(alpha = 0.34f),
                                    NeonUiColors.CyanBright.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.72f
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            iconContent(selected)
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NeonUiColors.CyanBright)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) NeonUiColors.InkPrimary else NeonUiColors.InkSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun NeonNavLibraryGlyph(active: Boolean) {
    val c1 = if (active) NeonUiColors.CyanBright else Color(0xFF75708E)
    val c2 = if (active) NeonUiColors.MagentaNeon else Color(0xFF8C6B98)
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val brush = Brush.linearGradient(listOf(c1, c2))
        // Two upright books + one leaned book (matches screenshot Library icon)
        drawRoundRect(brush, Offset(w * 0.10f, h * 0.18f), Size(w * 0.20f, h * 0.68f), CornerRadius(3f, 3f), style = stroke)
        drawRoundRect(brush, Offset(w * 0.36f, h * 0.14f), Size(w * 0.20f, h * 0.72f), CornerRadius(3f, 3f), style = stroke)
        val leaned = Path().apply {
            moveTo(w * 0.62f, h * 0.22f)
            lineTo(w * 0.80f, h * 0.18f)
            lineTo(w * 0.92f, h * 0.82f)
            lineTo(w * 0.74f, h * 0.86f)
            close()
        }
        drawPath(leaned, brush = brush, style = stroke)
    }
}

@Composable
private fun NeonNavEqualizerGlyph(active: Boolean) {
    val c1 = if (active) NeonUiColors.CyanBright else Color(0xFF7B6F92)
    val c2 = if (active) NeonUiColors.PinkNeon else Color(0xFF936A96)
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val brush = Brush.verticalGradient(listOf(c1, c2))
        val xs = listOf(w * 0.22f, w * 0.50f, w * 0.78f)
        val knobYs = listOf(h * 0.64f, h * 0.34f, h * 0.54f)
        xs.forEachIndexed { i, x ->
            drawLine(brush, Offset(x, h * 0.14f), Offset(x, h * 0.86f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(brush, radius = 2.8.dp.toPx(), center = Offset(x, knobYs[i]))
        }
    }
}

@Composable
private fun NeonNav3dCubeGlyph(active: Boolean) {
    val c1 = if (active) NeonUiColors.PurpleNeon else Color(0xFF7A6D91)
    val c2 = if (active) NeonUiColors.PinkNeon else Color(0xFF946C9A)
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(listOf(c1, c2))
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Orbit oval at base
        drawOval(
            brush = brush,
            topLeft = Offset(w * 0.08f, h * 0.56f),
            size = Size(w * 0.84f, h * 0.32f),
            style = Stroke(width = 1.4.dp.toPx())
        )
        // Isometric cube floating on orbit
        val cube = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.78f, h * 0.26f)
            lineTo(w * 0.78f, h * 0.58f)
            lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.22f, h * 0.58f)
            lineTo(w * 0.22f, h * 0.26f)
            close()
        }
        drawPath(cube, brush = brush, style = stroke)
        drawLine(brush, Offset(w * 0.22f, h * 0.26f), Offset(w * 0.50f, h * 0.40f), strokeWidth = 1.4.dp.toPx())
        drawLine(brush, Offset(w * 0.78f, h * 0.26f), Offset(w * 0.50f, h * 0.40f), strokeWidth = 1.4.dp.toPx())
        drawLine(brush, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.72f), strokeWidth = 1.4.dp.toPx())
    }
}

enum class NeonCategoryGlyphType {
    PLAYLISTS, ARTISTS, ALBUMS, FAVORITES, DOWNLOADS, GENRES, SONGS, FOLDERS, MOST_PLAYED
}

@Composable
fun NeonCategoryIconBadge(
    glyphType: NeonCategoryGlyphType,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NeonUiColors.CyanBright.copy(alpha = 0.30f),
                            NeonUiColors.PurpleNeon.copy(alpha = 0.36f),
                            NeonUiColors.PinkNeon.copy(alpha = 0.30f)
                        )
                    ),
                    topLeft = Offset(-2.dp.toPx(), -1.dp.toPx()),
                    size = Size(this.size.width + 4.dp.toPx(), this.size.height + 4.dp.toPx()),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
            }
            .shadow(6.dp, badgeShape, ambientColor = NeonUiColors.PurpleNeon, spotColor = NeonUiColors.CyanBright)
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NeonUiColors.BadgeDarkTop, NeonUiColors.BadgeDarkBottom)
                )
            )
            .border(1.8.dp, NeonUiColors.NeonRimBrush, badgeShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.54f)) {
            val w = this.size.width
            val h = this.size.height
            val grad = Brush.linearGradient(
                colors = listOf(NeonUiColors.CyanBright, NeonUiColors.PurpleNeon, NeonUiColors.PinkNeon)
            )
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (glyphType) {
                NeonCategoryGlyphType.PLAYLISTS, NeonCategoryGlyphType.FOLDERS -> {
                    val folder = Path().apply {
                        moveTo(w * 0.08f, h * 0.22f)
                        lineTo(w * 0.40f, h * 0.22f)
                        lineTo(w * 0.48f, h * 0.32f)
                        lineTo(w * 0.92f, h * 0.32f)
                        lineTo(w * 0.92f, h * 0.82f)
                        lineTo(w * 0.08f, h * 0.82f)
                        close()
                    }
                    drawPath(folder, brush = grad, style = stroke)
                    val wave = Path().apply {
                        moveTo(w * 0.20f, h * 0.58f)
                        lineTo(w * 0.34f, h * 0.58f)
                        lineTo(w * 0.41f, h * 0.43f)
                        lineTo(w * 0.50f, h * 0.72f)
                        lineTo(w * 0.59f, h * 0.46f)
                        lineTo(w * 0.66f, h * 0.58f)
                        lineTo(w * 0.80f, h * 0.58f)
                    }
                    drawPath(wave, color = NeonUiColors.CyanNeon, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                NeonCategoryGlyphType.ARTISTS -> {
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(Color(0xFF93C5FD), NeonUiColors.PurpleNeon)),
                        radius = w * 0.18f,
                        center = Offset(w * 0.46f, h * 0.28f)
                    )
                    val shoulders = Path().apply {
                        moveTo(w * 0.16f, h * 0.84f)
                        quadraticTo(w * 0.18f, h * 0.52f, w * 0.46f, h * 0.52f)
                        quadraticTo(w * 0.74f, h * 0.52f, w * 0.76f, h * 0.84f)
                        close()
                    }
                    drawPath(shoulders, brush = Brush.linearGradient(listOf(NeonUiColors.CyanBright, NeonUiColors.PurpleNeon)))
                    drawLine(NeonUiColors.PinkNeon, Offset(w * 0.66f, h * 0.76f), Offset(w * 0.84f, h * 0.54f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                }
                NeonCategoryGlyphType.ALBUMS -> {
                    drawRoundRect(grad, Offset(w * 0.26f, h * 0.14f), Size(w * 0.58f, h * 0.58f), CornerRadius(8f, 8f), style = stroke)
                    drawRoundRect(grad, Offset(w * 0.12f, h * 0.26f), Size(w * 0.60f, h * 0.60f), CornerRadius(8f, 8f), style = stroke)
                    drawCircle(grad, radius = w * 0.16f, center = Offset(w * 0.42f, h * 0.56f), style = stroke)
                    drawCircle(NeonUiColors.CyanBright, radius = w * 0.05f, center = Offset(w * 0.42f, h * 0.56f))
                }
                NeonCategoryGlyphType.FAVORITES -> {
                    val heart = Path().apply {
                        moveTo(w * 0.50f, h * 0.84f)
                        cubicTo(w * 0.14f, h * 0.62f, w * 0.08f, h * 0.34f, w * 0.24f, h * 0.22f)
                        cubicTo(w * 0.36f, h * 0.14f, w * 0.48f, h * 0.24f, w * 0.50f, h * 0.32f)
                        cubicTo(w * 0.52f, h * 0.24f, w * 0.64f, h * 0.14f, w * 0.76f, h * 0.22f)
                        cubicTo(w * 0.92f, h * 0.34f, w * 0.86f, h * 0.62f, w * 0.50f, h * 0.84f)
                        close()
                    }
                    drawPath(
                        heart,
                        brush = Brush.verticalGradient(listOf(NeonUiColors.PurpleNeon, NeonUiColors.VioletDeep))
                    )
                    drawPath(heart, brush = grad, style = Stroke(width = 1.4.dp.toPx()))
                }
                NeonCategoryGlyphType.DOWNLOADS, NeonCategoryGlyphType.SONGS -> {
                    drawLine(grad, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.62f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    val arrow = Path().apply {
                        moveTo(w * 0.32f, h * 0.46f)
                        lineTo(w * 0.50f, h * 0.64f)
                        lineTo(w * 0.68f, h * 0.46f)
                    }
                    drawPath(arrow, brush = grad, style = stroke)
                    val tray = Path().apply {
                        moveTo(w * 0.16f, h * 0.66f)
                        lineTo(w * 0.16f, h * 0.82f)
                        lineTo(w * 0.84f, h * 0.82f)
                        lineTo(w * 0.84f, h * 0.66f)
                    }
                    drawPath(tray, brush = grad, style = stroke)
                }
                NeonCategoryGlyphType.GENRES, NeonCategoryGlyphType.MOST_PLAYED -> {
                    val nodes = listOf(
                        Triple(0.32f, 0.30f, 0.12f),
                        Triple(0.68f, 0.28f, 0.11f),
                        Triple(0.50f, 0.50f, 0.14f),
                        Triple(0.28f, 0.70f, 0.11f),
                        Triple(0.70f, 0.70f, 0.12f)
                    )
                    nodes.forEachIndexed { idx, (nx, ny, nr) ->
                        val color = if (idx % 2 == 0) NeonUiColors.CyanBright else NeonUiColors.MagentaNeon
                        drawCircle(color.copy(alpha = 0.25f), radius = w * nr, center = Offset(w * nx, h * ny))
                        drawCircle(color, radius = w * nr, center = Offset(w * nx, h * ny), style = Stroke(1.5.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
fun NeonMiniPlayer(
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
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .springBounce(
                shadowColor = NeonUiColors.PurpleNeon,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.16f,
                pressedGlowAlpha = 0.46f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 18.dp
            )
            .shadow(8.dp, cardShape, ambientColor = NeonUiColors.PurpleNeon.copy(alpha = 0.45f))
            .clip(cardShape)
            .background(NeonUiColors.CardGradientBrush)
            .border(1.dp, NeonUiColors.CardHighlightBorder, cardShape)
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
                // Art thumbnail or plain music note when no album art exists
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .then(
                            if (artSucceeded) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(1.5.dp, NeonUiColors.NeonRimBrush, CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artSucceeded) {
                        ThemedMusicNoteIcon(
                            size = 24.dp,
                            tint = NeonUiColors.PurpleNeon,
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
                        color = NeonUiColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist.ifBlank { "Unknown Artist" },
                        color = NeonUiColors.InkSecondary,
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
                    NeonMiniControlButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        glowColor = if (isRewinding) NeonUiColors.CyanBright else if (btnStyle.isEnabled) btnStyle.resolveGlowColor(NeonUiColors.CyanBright) else NeonUiColors.CyanBright,
                        buttonShape = controlShape,
                        isCircle = isCircleControl,
                        btnStyle = btnStyle,
                        isHolding = isRewinding,
                        testTag = "mini_player_prev",
                        onClick = onPreviousClick,
                        onHoldStart = onStartRewind,
                        onHoldEnd = onStopRewind
                    )

                    val neonMiniSurface = NeonUiColors.CardTop
                    val playBgBrush = if (btnStyle.isEnabled) {
                        btnStyle.resolveBackgroundBrush(
                            primaryFallback = NeonUiColors.PurpleNeon,
                            secondaryFallback = NeonUiColors.CyanBright,
                            surfaceColor = neonMiniSurface
                        )
                    } else {
                        Brush.linearGradient(listOf(Color(0xFF1F1B3A), Color(0xFF332158)))
                    }
                    val playBorder = if (btnStyle.isEnabled) {
                        btnStyle.resolveBorderStroke(
                            primaryFallback = NeonUiColors.PurpleNeon,
                            surfaceColor = neonMiniSurface
                        )
                    } else {
                        BorderStroke(1.5.dp, NeonUiColors.NeonRimBrush)
                    }
                    val playTint = if (btnStyle.isEnabled) {
                        btnStyle.resolveContentColor(
                            primaryFallback = NeonUiColors.PurpleNeon,
                            textFallback = Color.White,
                            surfaceColor = neonMiniSurface
                        )
                    } else {
                        NeonUiColors.CyanBright
                    }
                    val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(NeonUiColors.PurpleNeon) else NeonUiColors.PurpleNeon
                    val playInteraction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .springBounce(
                                isCircle = isCircleControl,
                                shape = controlShape,
                                shadowColor = playGlow,
                                pressedScale = 0.88f,
                                restingGlowAlpha = if (btnStyle.isEnabled && !btnStyle.glowEnabled) 0f else 0.20f,
                                pressedGlowAlpha = 0.50f,
                                glowSpreadDp = 5.dp,
                                cornerRadiusDp = if (btnStyle.isEnabled) btnStyle.resolveCornerDp() else 21.dp
                            )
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

                    NeonMiniControlButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        glowColor = if (isFastForwarding) NeonUiColors.CyanBright else if (btnStyle.isEnabled) btnStyle.resolveGlowColor(NeonUiColors.MagentaNeon) else NeonUiColors.MagentaNeon,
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
                trackBgColor = Color(0xFF3B3858).copy(alpha = 0.25f),
                gradientColors = listOf(NeonUiColors.CyanBright, NeonUiColors.PurpleNeon, NeonUiColors.PinkNeon)
            )
        }
    }
}

@Composable
private fun NeonMiniControlButton(
    icon: ImageVector,
    contentDescription: String,
    glowColor: Color,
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
    val primaryColor = if (btnStyle.isEnabled) btnStyle.resolvePrimaryColor(NeonUiColors.PurpleNeon) else NeonUiColors.PurpleNeon
    val iconTint = if (isHolding) {
        NeonUiColors.CyanBright
    } else if (btnStyle.isEnabled) {
        btnStyle.resolveContentColor(
            primaryFallback = NeonUiColors.PurpleNeon,
            textFallback = NeonUiColors.InkPrimary,
            isOutlinedVariant = true,
            surfaceColor = NeonUiColors.CardTop
        )
    } else {
        NeonUiColors.InkPrimary
    }
    val borderStroke = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(
            primaryFallback = NeonUiColors.PurpleNeon,
            isOutlinedVariant = false,
            surfaceColor = NeonUiColors.CardTop
        )
    } else null

    Box(
        modifier = Modifier
            .size(36.dp)
            .springBounce(
                isCircle = isCircle,
                shape = buttonShape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = if (isHolding) 0.34f else if (btnStyle.isEnabled && !btnStyle.glowEnabled) 0f else 0.08f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 4.dp,
                cornerRadiusDp = if (btnStyle.isEnabled) btnStyle.resolveCornerDp() else 18.dp
            )
            .clip(buttonShape)
            .then(
                when {
                    isHolding -> Modifier.background(NeonUiColors.CyanBright.copy(alpha = 0.22f), buttonShape)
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

val LocalIsNeonUi = staticCompositionLocalOf { false }

@Composable
fun NeonGradientSquareIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    size: Dp = 54.dp,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NeonUiColors.CyanBright.copy(alpha = if (isHighlighted) 0.45f else 0.28f),
                            NeonUiColors.PurpleNeon.copy(alpha = if (isHighlighted) 0.52f else 0.34f),
                            NeonUiColors.PinkNeon.copy(alpha = if (isHighlighted) 0.45f else 0.28f)
                        )
                    ),
                    topLeft = Offset(-2.dp.toPx(), -1.dp.toPx()),
                    size = Size(this.size.width + 4.dp.toPx(), this.size.height + 4.dp.toPx()),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
            }
            .shadow(6.dp, badgeShape, ambientColor = NeonUiColors.PurpleNeon, spotColor = NeonUiColors.CyanBright)
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NeonUiColors.BadgeDarkTop, NeonUiColors.BadgeDarkBottom)
                )
            )
            .border(if (isHighlighted) 2.2.dp else 1.8.dp, NeonUiColors.NeonRimBrush, badgeShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(size * 0.48f)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = NeonUiColors.IconGradientBrush,
                        blendMode = BlendMode.SrcAtop
                    )
                }
        )
    }
}

@Composable
fun NeonFrostedHierarchyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    badgeLabel: String? = null,
    showCheckWhenSelected: Boolean = false,
    badgeSize: Dp = 52.dp,
    testTag: String = ""
) {
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = NeonUiColors.PurpleNeon,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.22f else 0.10f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(
                elevation = if (isSelected) 10.dp else 6.dp,
                shape = cardShape,
                ambientColor = NeonUiColors.PurpleNeon.copy(alpha = if (isSelected) 0.45f else 0.25f),
                spotColor = Color(0xFF64748B).copy(alpha = 0.35f)
            )
            .clip(cardShape)
            .background(NeonUiColors.CardGradientBrush)
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                brush = if (isSelected) NeonUiColors.NeonRimBrush else Brush.linearGradient(
                    listOf(NeonUiColors.CardHighlightBorder, NeonUiColors.CardHighlightBorder)
                ),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonGradientSquareIconBadge(
                icon = icon,
                contentDescription = title,
                size = badgeSize,
                isHighlighted = isSelected
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title.uppercase(),
                        color = NeonUiColors.InkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NeonUiColors.PurpleNeon.copy(alpha = 0.20f), NeonUiColors.CyanBright.copy(alpha = 0.20f))
                                    )
                                )
                                .border(1.dp, NeonUiColors.PurpleNeon.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonUiColors.BadgeInkHighlight
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = NeonUiColors.InkSecondary,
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
                    tint = NeonUiColors.PurpleNeon,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = NeonUiColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun NeonFrostedControlBox(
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
                        shadowColor = NeonUiColors.PurpleNeon,
                        pressedScale = 0.97f,
                        restingGlowAlpha = if (isHighlighted) 0.18f else 0.08f,
                        pressedGlowAlpha = 0.44f,
                        glowSpreadDp = 7.dp,
                        cornerRadiusDp = 20.dp
                    )
                } else Modifier
            )
            .shadow(
                elevation = if (isHighlighted) 8.dp else 5.dp,
                shape = boxShape,
                ambientColor = NeonUiColors.PurpleNeon.copy(alpha = 0.25f)
            )
            .clip(boxShape)
            .background(NeonUiColors.CardGradientBrush)
            .border(
                width = if (isHighlighted) 1.6.dp else 1.dp,
                brush = if (isHighlighted) NeonUiColors.NeonRimBrush else Brush.linearGradient(
                    listOf(NeonUiColors.CardHighlightBorder, NeonUiColors.CardHighlightBorder)
                ),
                shape = boxShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}


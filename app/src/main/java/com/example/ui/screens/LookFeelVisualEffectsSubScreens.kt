package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NavPillSettings
import com.example.model.NavPillSpringStyle
import com.example.model.OrbitalWaveColor
import com.example.model.OrbitalWaveSettings
import com.example.model.OrbitalWaveStyle
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.NeoLightSquareIconBadge
import com.example.ui.components.Text
import com.example.ui.components.springBounce
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralControlBox
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateColors
import com.example.ui.cassate.CassateControlBox
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveControlBox
import com.example.ui.greenhive.GreenHiveOrbitalPlayWaveCanvas
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonFrostedControlBox
import com.example.ui.neon.NeonUiColors
import com.example.viewmodel.AppTab

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayOrbitalWaveSubScreen(
    settings: OrbitalWaveSettings,
    onUpdateSettings: (OrbitalWaveSettings) -> Unit
) {
    val isNeon = LocalIsNeonUi.current
    val isAstral = LocalIsAstralUi.current
    val isCassate = LocalIsCassateUi.current
    val isGlassmorf = LocalIsGlassmorfUi.current
    val isHive = LocalIsGreenHive.current
    val isNeoLight = LocalIsNeoLight.current
    val labelColor = when {
        isGlassmorf -> GlassmorfColors.InkSecondary
        isCassate -> CassateColors.InkSecondary
        isAstral -> AstralColors.InkSecondary
        isNeon -> NeonUiColors.InkSecondary
        isHive -> GreenHiveColors.InkSecondary
        isNeoLight -> NeoLightColors.InkSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val activeAccent = Color(settings.color.primaryHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lookandfeel_play_orbital_wave_subscreen")
    ) {
        // Live interactive preview pedestal of the Green Hive Play Button & Orbital Wave
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(GreenHiveColors.CardOliveTop, GreenHiveColors.DeepOliveBg)
                    )
                )
                .border(1.dp, activeAccent.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GreenHiveOrbitalPlayWaveCanvas(
                        settings = settings,
                        isPlaying = true,
                        modifier = Modifier.size(124.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .shadow(10.dp, CircleShape, ambientColor = activeAccent, spotColor = activeAccent)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Orbital Wave Preview",
                            tint = GreenHiveColors.DarkOliveInk,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (settings.enabled) {
                        "${settings.style.title} • ${settings.color.title}"
                    } else {
                        "Orbital Wave Off"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenHiveColors.InkPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingToggleCard(
            title = "Play Orbital Wave",
            subtitle = if (settings.enabled) {
                "On • 5 Wave Colors & 5 Wave Styles around Green Hive Play disc"
            } else {
                "Off • Turn on to show glowing orbital wave & customize colors/styles"
            },
            checked = settings.enabled,
            onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
            testTag = "switch_orbital_wave_enabled"
        )

        AnimatedVisibility(
            visible = settings.enabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .testTag("orbital_wave_options_container")
            ) {
                Text(
                    text = "WAVE COLORS (${OrbitalWaveColor.entries.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = labelColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrbitalWaveColor.entries.forEach { waveColor ->
                        val isSelected = settings.color == waveColor
                        val pCol = Color(waveColor.primaryHex)
                        val sCol = Color(waveColor.secondaryHex)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isGlassmorf -> if (isSelected) pCol.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
                                isAstral -> if (isSelected) pCol.copy(alpha = 0.22f) else AstralColors.CardDarkTop
                                isHive -> if (isSelected) pCol.copy(alpha = 0.18f) else GreenHiveColors.CardOliveTop
                                isNeon -> if (isSelected) pCol.copy(alpha = 0.18f) else NeonUiColors.CardTop
                                isNeoLight -> if (isSelected) pCol.copy(alpha = 0.14f) else NeoLightColors.CardTop
                                else -> if (isSelected) pCol.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) pCol else pCol.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .springBounce(
                                    shadowColor = pCol,
                                    pressedScale = 0.92f,
                                    restingGlowAlpha = if (isSelected) 0.22f else 0.06f,
                                    pressedGlowAlpha = 0.55f,
                                    glowSpreadDp = 6.dp,
                                    cornerRadiusDp = 16.dp
                                )
                                .clickable { onUpdateSettings(settings.copy(color = waveColor)) }
                                .testTag("orbital_wave_color_${waveColor.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(pCol, sCol)))
                                        .border(1.2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected ${waveColor.title}",
                                            tint = Color(0xFF0A0F03),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = waveColor.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isGlassmorf -> GlassmorfColors.InkPrimary
                                        isAstral -> AstralColors.InkPrimary
                                        isNeon -> NeonUiColors.InkPrimary
                                        isHive -> GreenHiveColors.InkPrimary
                                        isNeoLight -> NeoLightColors.InkPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "WAVE STYLES (${OrbitalWaveStyle.entries.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = labelColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                OrbitalWaveStyle.entries.forEach { waveStyle ->
                    val isSelected = settings.style == waveStyle
                    val icon = when (waveStyle) {
                        OrbitalWaveStyle.ORBITAL_VORTEX -> Icons.Default.SurroundSound
                        OrbitalWaveStyle.SONIC_RIPPLE -> Icons.Default.Waves
                        OrbitalWaveStyle.RADIAL_EQ_HALO -> Icons.Default.Equalizer
                        OrbitalWaveStyle.DOUBLE_HELIX -> Icons.Default.GraphicEq
                        OrbitalWaveStyle.SOLAR_CORONA -> Icons.Default.WbSunny
                    }
                    VisualEffectStyleOptionCard(
                        title = waveStyle.title,
                        subtitle = waveStyle.subtitle,
                        badge = null,
                        icon = icon,
                        accentColor = activeAccent,
                        selected = isSelected,
                        testTag = "orbital_wave_style_${waveStyle.id}",
                        onClick = { onUpdateSettings(settings.copy(style = waveStyle)) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun BarsNavigationNavPillSection(
    settings: NavPillSettings,
    onUpdateSettings: (NavPillSettings) -> Unit
) {
    val isNeon = LocalIsNeonUi.current
    val isAstral = LocalIsAstralUi.current
    val isCassate = LocalIsCassateUi.current
    val isGlassmorf = LocalIsGlassmorfUi.current
    val isHive = LocalIsGreenHive.current
    val isNeoLight = LocalIsNeoLight.current
    val labelColor = when {
        isGlassmorf -> GlassmorfColors.InkSecondary
        isCassate -> CassateColors.InkSecondary
        isAstral -> AstralColors.InkSecondary
        isNeon -> NeonUiColors.InkSecondary
        isHive -> GreenHiveColors.InkSecondary
        isNeoLight -> NeoLightColors.InkSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SettingToggleCard(
        title = "Nav Pill Spring Physics",
        subtitle = if (settings.enabled) {
            "On • ${settings.style.title} (${NavPillSpringStyle.entries.size} styles across 4 tabs)"
        } else {
            "Off • Turn on to enable & show ${NavPillSpringStyle.entries.size} spring physics styles"
        },
        checked = settings.enabled,
        onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
        testTag = "switch_nav_pill_enabled"
    )

    AnimatedVisibility(
        visible = settings.enabled,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("nav_pill_spring_styles_container")
        ) {
            var previewTab by remember { mutableStateOf(AppTab.ALL_SONGS) }
            val previewTabs = remember {
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS)
            }
            val previewGlow = when {
                isGlassmorf -> GlassmorfColors.LuminousLilac
                isAstral -> AstralColors.NeonPink
                isHive -> GreenHiveColors.AcidLime
                isNeon -> NeonUiColors.PurpleNeon
                isNeoLight -> NeoLightColors.AccentBlue
                else -> MaterialTheme.colorScheme.primary
            }
            val previewSecondary = when {
                isGlassmorf -> GlassmorfColors.MagentaPink
                isAstral -> AstralColors.ElectricViolet
                isHive -> GreenHiveColors.ChartreuseBright
                isNeon -> NeonUiColors.CyanBright
                isNeoLight -> NeoLightColors.LightBlueOutlineActive
                else -> MaterialTheme.colorScheme.secondary
            }

            // Live mini draggable bar preview right inside settings
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    isGlassmorf -> GlassmorfColors.SurfaceBar
                    isAstral -> AstralColors.SurfaceBar
                    isHive -> GreenHiveColors.SurfaceBar
                    isNeon -> NeonUiColors.SurfaceBar
                    isNeoLight -> NeoLightColors.CardTop
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                },
                border = BorderStroke(1.dp, previewGlow.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                DraggableNavGlowPillContainer(
                    tabs = previewTabs,
                    selectedIndex = previewTabs.indexOf(previewTab).coerceAtLeast(0),
                    onSelectTab = { previewTab = it },
                    pillGlowColor = previewGlow,
                    pillSecondaryGlowColor = previewSecondary,
                    pillFillColor = previewGlow.copy(alpha = 0.20f),
                    pillBorderColor = previewGlow.copy(alpha = 0.78f),
                    horizontalPadding = 8.dp,
                    overrideNavPillSettings = settings
                ) { dragHover ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val icons = listOf(
                            Icons.Default.LibraryMusic to "Library",
                            Icons.Default.PlayCircle to "Playing",
                            Icons.Default.SurroundSound to "3D",
                            Icons.Default.Settings to "Settings"
                        )
                        previewTabs.forEachIndexed { idx, tab ->
                            val isActive = previewTab == tab || dragHover == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clickable { previewTab = tab },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icons[idx].first,
                                    contentDescription = icons[idx].second,
                                    tint = if (isActive) previewGlow else labelColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "SPRING PHYSICS PILL STYLES (${NavPillSpringStyle.entries.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = labelColor,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            NavPillSpringStyle.entries.forEach { style ->
                val isSelected = settings.style == style
                val (icon, accentColor) = when (style) {
                    NavPillSpringStyle.GLOWING_PILL -> Icons.Default.AutoAwesome to Color(0xFF84CC16)
                    NavPillSpringStyle.LIQUID_JELLY -> Icons.Default.Waves to Color(0xFF06B6D4)
                    NavPillSpringStyle.MAGNETIC_PLASMA -> Icons.Default.Bolt to Color(0xFFA855F7)
                    NavPillSpringStyle.AURORA_SHIMMER -> Icons.Default.GraphicEq to Color(0xFFEC4899)
                    NavPillSpringStyle.CYBER_PULSE_RING -> Icons.Default.TouchApp to Color(0xFFF59E0B)
                }
                VisualEffectStyleOptionCard(
                    title = style.title,
                    subtitle = style.subtitle,
                    badge = style.badge,
                    icon = icon,
                    accentColor = accentColor,
                    selected = isSelected,
                    testTag = "nav_pill_style_${style.id}",
                    onClick = { onUpdateSettings(settings.copy(style = style)) }
                )
            }
        }
    }
}

@Composable
private fun VisualEffectStyleOptionCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val isNeon = LocalIsNeonUi.current
    val isAstral = LocalIsAstralUi.current
    val isCassate = LocalIsCassateUi.current
    val isGlassmorf = LocalIsGlassmorfUi.current
    val isHive = LocalIsGreenHive.current
    val isNeoLight = LocalIsNeoLight.current

    @Composable
    fun RowContent(titleColor: Color, subtitleColor: Color, badgeCheckBg: Color) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isNeoLight) {
                NeoLightSquareIconBadge(
                    icon = icon,
                    contentDescription = title,
                    size = 44.dp,
                    isHighlighted = selected
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = if (selected) 0.22f else 0.14f))
                        .border(1.dp, accentColor.copy(alpha = if (selected) 0.55f else 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = titleColor
                    )
                    if (!badge.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    color = subtitleColor,
                    lineHeight = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(badgeCheckBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = if (isHive) GreenHiveColors.DarkOliveInk else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(1.5.dp, subtitleColor.copy(alpha = 0.45f), CircleShape)
                )
            }
        }
    }

    when {
        isNeon -> {
            NeonFrostedControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 20.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = NeonUiColors.InkPrimary,
                    subtitleColor = NeonUiColors.InkSecondary,
                    badgeCheckBg = NeonUiColors.PurpleNeon
                )
            }
        }
        isGlassmorf -> {
            GlassmorfControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 20.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = GlassmorfColors.InkPrimary,
                    subtitleColor = GlassmorfColors.InkSecondary,
                    badgeCheckBg = Color(0xFF181C23)
                )
            }
        }
        isAstral -> {
            AstralControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 20.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = AstralColors.InkPrimary,
                    subtitleColor = AstralColors.InkSecondary,
                    badgeCheckBg = AstralColors.NeonPink
                )
            }
        }
        isCassate -> {
            CassateControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.18f else 0.06f,
                        pressedGlowAlpha = 0.44f,
                        glowSpreadDp = 7.dp,
                        cornerRadiusDp = 18.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = CassateColors.InkPrimary,
                    subtitleColor = CassateColors.InkSecondary,
                    badgeCheckBg = CassateColors.AmberGlow
                )
            }
        }
        isHive -> {
            GreenHiveControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 20.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = GreenHiveColors.InkPrimary,
                    subtitleColor = GreenHiveColors.InkSecondary,
                    badgeCheckBg = GreenHiveColors.AcidLime
                )
            }
        }
        isNeoLight -> {
            NeoLightControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.54f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 20.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = NeoLightColors.InkPrimary,
                    subtitleColor = NeoLightColors.InkSecondary,
                    badgeCheckBg = NeoLightColors.AccentBlue
                )
            }
        }
        else -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.18f else 0.06f,
                        pressedGlowAlpha = 0.48f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 18.dp
                    )
                    .clickable(onClick = onClick)
                    .testTag(testTag),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        accentColor.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                ),
                border = if (selected) {
                    BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f))
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                }
            ) {
                RowContent(
                    titleColor = MaterialTheme.colorScheme.onSurface,
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    badgeCheckBg = accentColor
                )
            }
        }
    }
}

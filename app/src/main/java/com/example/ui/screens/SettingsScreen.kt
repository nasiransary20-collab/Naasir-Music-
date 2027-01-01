package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import com.example.ui.components.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.AppThemedFilterChip
import com.example.ui.components.AppThemedSwitch
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlayerState
import com.example.ui.components.ClickAnimationStyle
import com.example.ui.components.LocalClickAnimationStyle
import com.example.ui.components.LocalSpringBounceEnabled
import com.example.ui.components.springBounce
import com.example.model.AppButtonStyleSettings
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.AppTextFontStyle
import com.example.model.AppThemeMode
import com.example.model.AppThemePalette
import com.example.model.ButtonStylePreset
import com.example.model.CustomThemeSettings
import com.example.model.EdgeLightingSettings
import com.example.model.EdgeLightingShape
import com.example.model.EdgeLightingStyle
import com.example.model.NavPillSettings
import com.example.model.OrbitalWaveSettings
import com.example.model.ProgressBarAnimation
import com.example.model.ProgressBarColorPreset
import com.example.model.VisualizerCatalog
import com.example.model.VisualizerCategory
import com.example.model.VolumeGaugePosition
import com.example.model.VolumeGaugeSettings
import com.example.model.VolumeGaugeTheme
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.NeoLightHierarchyCard
import com.example.ui.components.NeoLightSquareIconBadge
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralControlBox
import com.example.ui.astralui.AstralHierarchyCard
import com.example.ui.astralui.AstralSquareIconBadge
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateColors
import com.example.ui.cassate.CassateControlBox
import com.example.ui.cassate.CassateHierarchyCard
import com.example.ui.cassate.CassateSquareIconBadge
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.dualplayer.DualPlayerColors
import com.example.ui.dualplayer.DualPlayerControlBox
import com.example.ui.dualplayer.DualPlayerHierarchyCard
import com.example.ui.dualplayer.LocalIsDualPlayerUi
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveControlBox
import com.example.ui.greenhive.GreenHiveHierarchyCard
import com.example.ui.greenhive.GreenHiveSquareIconBadge
import com.example.ui.greenhive.GreenHiveVisualizationStyle
import com.example.ui.greenhive.GreenHiveVisualizationStyleMiniPreview
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.GlassmorfHierarchyCard
import com.example.ui.glassmorf.GlassmorfSquareIconBadge
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonFrostedControlBox
import com.example.ui.neon.NeonFrostedHierarchyCard
import com.example.ui.neon.NeonGradientSquareIconBadge
import com.example.ui.neon.NeonUiColors
import kotlin.math.roundToInt

enum class SettingsSubCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    PLAYER("Player", "Player interface, album art animation, and playback controls", Icons.Default.PhoneAndroid, Color(0xFF1D4ED8)),
    AUDIO_ENGINE("Audio Engine", "Crossfade, gapless playback, volume normalization, and audio output", Icons.Default.GraphicEq, Color(0xFF9333EA)),
    LOOK_AND_FEEL("Look & Feel", "Player UI designs, dynamic edge lighting borders, and audio visualizer", Icons.Default.Palette, Color(0xFF10B981)),
    ABOUT("About", "Version, build details, licenses, and developer info", Icons.Default.Info, Color(0xFF0284C7))
}

enum class LookHierarchy {
    PLAYER_UI_DESIGNS,
    ALBUM_ART_STYLE,
    FOUR_COLOR_THEMES,
    DYNAMIC_EDGE_LIGHTING,
    AUDIO_VISUALIZER,
    VISUALIZATION,
    EDIT_TEXT,
    DIGITAL_VOLUME_SLIDER,
    FLOATING_PLAYER,
    BARS_NAVIGATION,
    SLIDER_ANIMATION,
    CLICK_ANIMATION,
    BUTTON_STYLE,
    PLAY_BUTTON_WAVE
}

data class UiDesignOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String
)

val ALL_UI_DESIGNS: List<UiDesignOption> = listOf(
    UiDesignOption("Neo Light", "Neo Light", "Hi-Fi analog dual-spool Neo Light deck UI", Icons.Default.Radio, "Neo Light"),
    UiDesignOption("Neon Ui", "Neon Ui", "Frosted silver neon UI with cosmic disc & cyan-purple glow", Icons.Default.AutoAwesome, "Neon"),
    UiDesignOption("Green Hive", "Green Hive", "Olive moss curved arc UI with rotating track wheel & lime vortex", Icons.Default.GraphicEq, "Hive"),
    UiDesignOption("Astral UI", "Astral UI", "Obsidian vinyl disc with neon pink-to-violet wave & 3D dock", Icons.Default.AutoAwesome, "Astral"),
    UiDesignOption("Slate UI", "Slate UI", "Brushed silver faceplate, obsidian dial & cyan-violet glow", Icons.Default.AutoAwesome, "Slate"),
    UiDesignOption("Cassate UI", "Cassate UI", "Brushed dark steel cassette deck with mechanical push keys", Icons.Default.Album, "Cassate"),
    UiDesignOption("Dual player UI", "Dual player UI", "Two synced or independent decks (A & B) with millisecond delay control", Icons.AutoMirrored.Filled.QueueMusic, "Dual")
)

val ALBUM_ART_STYLES: List<UiDesignOption> = listOf(
    UiDesignOption("Classic Cover", "Classic Cover", "High-res full album artwork cover", Icons.Default.Album, "Default"),
    UiDesignOption("Walkman", "Walkman", "Retro portable stereo player with LED", Icons.Default.Headphones, "Vintage")
)

private val VISUALIZER_ACCENT_COLORS = listOf(
    "Cyan" to 0xFF00E5FFL,
    "Pink" to 0xFFFF007FL,
    "Green" to 0xFF10B981L,
    "Gold" to 0xFFFFD700L,
    "Purple" to 0xFFA855F7L
)

@Composable
fun SettingsScreen(
    playerState: PlayerState,
    totalSongsCount: Int,
    simpleSongsCount: Int,
    selectedTheme: AppNaturalTheme,
    appThemeMode: AppThemeMode,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    customThemeSettings: CustomThemeSettings,
    edgeLightingSettings: EdgeLightingSettings,
    edgeLightingShape: EdgeLightingShape,
    isVisualizerEnabled: Boolean,
    selectedVisualizerEffectId: Int,
    onSelectTheme: (AppNaturalTheme) -> Unit,
    onUpdateCustomThemeSettings: (CustomThemeSettings) -> Unit,
    onShuffleTheme: () -> Unit,
    onResetCustomTheme: () -> Unit,
    onToggleCustomTheme: (Boolean) -> Unit,
    onSetEdgeLightingEnabled: (Boolean) -> Unit,
    onSetNotificationEdgeLightingEnabled: (Boolean) -> Unit,
    onSetEdgeLightingStyle: (EdgeLightingStyle) -> Unit,
    onSetEdgeLightingShape: (EdgeLightingShape) -> Unit,
    onSetEdgeLightingSpeed: (Float) -> Unit,
    onSetEdgeLightingStrokeWidth: (Float) -> Unit,
    onSetEdgeLightingCornerRadius: (Float) -> Unit,
    onSetEdgeLightingMusicReactive: (Boolean) -> Unit,
    onToggleVisualizer: () -> Unit,
    onSelectVisualizerEffect: (Int) -> Unit,
    onNavigateToSpatial: () -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onSetAutoRotateSpeed: (Float) -> Unit,
    onRescanLibrary: () -> Unit,
    onResetAudioSettings: () -> Unit,
    onClearAllFavorites: () -> Unit,
    customVisualizerText: String,
    onSaveCustomVisualizerText: (String) -> Unit,
    onResetCustomVisualizerText: () -> Unit,
    showVisualizerText: Boolean,
    onToggleShowVisualizerText: (Boolean) -> Unit,
    visualizerTextColorHex: Long,
    onSelectVisualizerTextColor: (Long) -> Unit,
    gaplessPlayback: Boolean,
    onToggleGaplessPlayback: (Boolean) -> Unit,
    crossfadeSec: Int,
    onSetCrossfadeSec: (Int) -> Unit,
    autoplayHeadset: Boolean,
    onToggleAutoplayHeadset: (Boolean) -> Unit,
    notificationControls: Boolean,
    onToggleNotificationControls: (Boolean) -> Unit,
    useSystemMediaNotification: Boolean,
    onToggleUseSystemMediaNotification: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    shakeToSkip: Boolean,
    onToggleShakeToSkip: (Boolean) -> Unit,
    playbackSpeed: Float,
    onSetPlaybackSpeed: (Float) -> Unit,
    playbackPitch: Float,
    onSetPlaybackPitch: (Float) -> Unit,
    albumArtStyle: String,
    onSetAlbumArtStyle: (String) -> Unit,
    spinningVinyl: Boolean,
    onSetSpinningVinyl: (Boolean) -> Unit,
    volumeGaugeSettings: VolumeGaugeSettings,
    onUpdateVolumeGaugeSettings: (VolumeGaugeSettings) -> Unit,
    showTopBar: Boolean,
    onToggleTopBar: (Boolean) -> Unit,
    showBottomBar: Boolean,
    onToggleBottomBar: (Boolean) -> Unit,
    isSeekBarWavy: Boolean,
    onSetSeekBarWavy: (Boolean) -> Unit,
    greenHiveVisualizationEnabled: Boolean = false,
    greenHiveVisualizationStyle: Int = 0,
    onSetGreenHiveVisualizationEnabled: (Boolean) -> Unit = {},
    onSetGreenHiveVisualizationStyle: (Int) -> Unit = {},
    appTextEditSettings: AppTextEditSettings = AppTextEditSettings(),
    onUpdateAppTextEditSettings: (AppTextEditSettings) -> Unit = {},
    onResetAppTextEditSettings: () -> Unit = {},
    smartShuffleEnabled: Boolean = true,
    onToggleSmartShuffle: (Boolean) -> Unit = {},
    springBounceEnabled: Boolean = true,
    onToggleSpringBounce: (Boolean) -> Unit = {},
    clickAnimationStyle: ClickAnimationStyle = ClickAnimationStyle.SPRING_BOUNCE,
    onSelectClickAnimationStyle: (ClickAnimationStyle) -> Unit = {},
    appButtonStyleSettings: AppButtonStyleSettings = AppButtonStyleSettings(),
    onUpdateAppButtonStyleSettings: (AppButtonStyleSettings) -> Unit = {},
    onApplyButtonStylePreset: (ButtonStylePreset) -> Unit = {},
    onResetAppButtonStyleSettings: () -> Unit = {},
    orbitalWaveSettings: OrbitalWaveSettings = OrbitalWaveSettings(),
    onUpdateOrbitalWaveSettings: (OrbitalWaveSettings) -> Unit = {},
    navPillSettings: NavPillSettings = NavPillSettings(),
    onUpdateNavPillSettings: (NavPillSettings) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<SettingsSubCategory?>(null) }
    var activeLookHierarchy by remember { mutableStateOf<LookHierarchy?>(null) }
    val context = LocalContext.current
    val prefsManager = remember(context) { SettingsPreferencesManager(context) }

    if (activeLookHierarchy != null) {
        BackHandler { activeLookHierarchy = null }
    } else if (selectedCategory != null) {
        BackHandler { selectedCategory = null }
    }

    val isNeoLight = LocalIsNeoLight.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
            .testTag("settings_screen")
    ) {
        when {
            activeLookHierarchy == LookHierarchy.FLOATING_PLAYER -> {
                FloatingPlayerSettingsScreen(
                    prefsManager = prefsManager,
                    onBack = { activeLookHierarchy = null }
                )
            }
            activeLookHierarchy != null -> {
                val look = activeLookHierarchy ?: return@Box
                val activeCat = SettingsSubCategory.LOOK_AND_FEEL
                SubScreenContainer(
                    category = activeCat,
                    title = when (look) {
                        LookHierarchy.PLAYER_UI_DESIGNS -> "Player Ui Designs"
                        LookHierarchy.ALBUM_ART_STYLE -> "Album Art Style"
                        LookHierarchy.FOUR_COLOR_THEMES -> "Themes"
                        LookHierarchy.DYNAMIC_EDGE_LIGHTING -> "Dynamic Edge Lighting"
                        LookHierarchy.AUDIO_VISUALIZER -> "Audio Visualizer"
                        LookHierarchy.VISUALIZATION -> "Visualization"
                        LookHierarchy.EDIT_TEXT -> "Edit Text"
                        LookHierarchy.DIGITAL_VOLUME_SLIDER -> "Digital volume slider"
                        LookHierarchy.BARS_NAVIGATION -> "Bars & Navigation"
                        LookHierarchy.SLIDER_ANIMATION -> "Slider Animation"
                        LookHierarchy.CLICK_ANIMATION -> "Click Animation"
                        LookHierarchy.BUTTON_STYLE -> "Button Style"
                        LookHierarchy.PLAY_BUTTON_WAVE -> "Play Orbital Wave"
                        LookHierarchy.FLOATING_PLAYER -> "Floating Player"
                    },
                    onBack = { activeLookHierarchy = null },
                    onOpenEqualizer = onNavigateToSpatial
                ) {
                    when (look) {
                        LookHierarchy.PLAYER_UI_DESIGNS -> {
                            PlayerUiDesignsSubScreen(
                                albumArtStyle = albumArtStyle,
                                onSetAlbumArtStyle = onSetAlbumArtStyle
                            )
                        }
                        LookHierarchy.ALBUM_ART_STYLE -> {
                            AlbumArtStyleSubScreen(
                                albumArtStyle = albumArtStyle,
                                spinningVinyl = spinningVinyl,
                                onSetAlbumArtStyle = onSetAlbumArtStyle,
                                onSetSpinningVinyl = onSetSpinningVinyl
                            )
                        }
                        LookHierarchy.FOUR_COLOR_THEMES -> {
                            FourColorThemesSubScreen(
                                appThemeMode = appThemeMode,
                                selectedTheme = selectedTheme,
                                customThemeSettings = customThemeSettings,
                                onSetAppThemeMode = onSetAppThemeMode,
                                onSelectTheme = onSelectTheme,
                                onToggleCustomTheme = onToggleCustomTheme,
                                onShuffleTheme = onShuffleTheme,
                                onResetCustomTheme = onResetCustomTheme,
                                onUpdateCustomThemeSettings = onUpdateCustomThemeSettings
                            )
                        }
                        LookHierarchy.DYNAMIC_EDGE_LIGHTING -> {
                            DynamicEdgeLightingSubScreen(
                                settings = edgeLightingSettings,
                                selectedShape = edgeLightingShape,
                                onSetEnabled = onSetEdgeLightingEnabled,
                                onSetNotificationBorder = onSetNotificationEdgeLightingEnabled,
                                onSetStyle = onSetEdgeLightingStyle,
                                onSetShape = onSetEdgeLightingShape,
                                onSetSpeed = onSetEdgeLightingSpeed,
                                onSetStrokeWidth = onSetEdgeLightingStrokeWidth,
                                onSetCornerRadius = onSetEdgeLightingCornerRadius,
                                onSetMusicReactive = onSetEdgeLightingMusicReactive
                            )
                        }
                        LookHierarchy.AUDIO_VISUALIZER -> {
                            AudioVisualizerSubScreen(
                                isVisualizerEnabled = isVisualizerEnabled,
                                selectedVisualizerEffectId = selectedVisualizerEffectId,
                                customVisualizerText = customVisualizerText,
                                showVisualizerText = showVisualizerText,
                                visualizerTextColorHex = visualizerTextColorHex,
                                onToggleVisualizer = onToggleVisualizer,
                                onSelectVisualizerEffect = onSelectVisualizerEffect,
                                onSaveCustomVisualizerText = onSaveCustomVisualizerText,
                                onResetCustomVisualizerText = onResetCustomVisualizerText,
                                onToggleShowVisualizerText = onToggleShowVisualizerText,
                                onSelectVisualizerTextColor = onSelectVisualizerTextColor
                            )
                        }
                        LookHierarchy.VISUALIZATION -> {
                            GreenHiveVisualizationSubScreen(
                                isEnabled = greenHiveVisualizationEnabled,
                                selectedStyleIndex = greenHiveVisualizationStyle,
                                onSetEnabled = onSetGreenHiveVisualizationEnabled,
                                onSelectStyle = onSetGreenHiveVisualizationStyle
                            )
                        }
                        LookHierarchy.EDIT_TEXT -> {
                            EditTextSubScreen(
                                settings = appTextEditSettings,
                                onUpdateSettings = onUpdateAppTextEditSettings,
                                onResetSettings = onResetAppTextEditSettings
                            )
                        }
                        LookHierarchy.DIGITAL_VOLUME_SLIDER -> {
                            DigitalVolumeSliderSubScreen(
                                settings = volumeGaugeSettings,
                                onUpdateSettings = onUpdateVolumeGaugeSettings
                            )
                        }
                        LookHierarchy.BARS_NAVIGATION -> {
                            BarsNavigationSubScreen(
                                showTopBar = showTopBar,
                                showBottomBar = showBottomBar,
                                onToggleTopBar = onToggleTopBar,
                                onToggleBottomBar = onToggleBottomBar,
                                navPillSettings = navPillSettings,
                                onUpdateNavPillSettings = onUpdateNavPillSettings
                            )
                        }
                        LookHierarchy.SLIDER_ANIMATION -> {
                            SliderAnimationSubScreen(
                                isWavy = isSeekBarWavy,
                                onSetWavy = onSetSeekBarWavy
                            )
                        }
                        LookHierarchy.CLICK_ANIMATION -> {
                            ClickAnimationSubScreen(
                                enabled = springBounceEnabled,
                                selectedStyle = clickAnimationStyle,
                                onToggleEnabled = onToggleSpringBounce,
                                onSelectStyle = onSelectClickAnimationStyle
                            )
                        }
                        LookHierarchy.BUTTON_STYLE -> {
                            ButtonStyleSubScreen(
                                settings = appButtonStyleSettings,
                                clickAnimationStyle = clickAnimationStyle,
                                onUpdateSettings = onUpdateAppButtonStyleSettings,
                                onApplyPreset = onApplyButtonStylePreset,
                                onSelectClickAnimationStyle = onSelectClickAnimationStyle,
                                onResetSettings = onResetAppButtonStyleSettings
                            )
                        }
                        LookHierarchy.PLAY_BUTTON_WAVE -> {
                            PlayOrbitalWaveSubScreen(
                                settings = orbitalWaveSettings,
                                onUpdateSettings = onUpdateOrbitalWaveSettings
                            )
                        }
                        LookHierarchy.FLOATING_PLAYER -> Unit
                    }
                }
            }
            selectedCategory == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Customize player, audio engine, look & feel, and about",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 13.sp,
                                color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onNavigateToSpatial,
                            modifier = Modifier.testTag("settings_header_equalizer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Open 360° Rotation",
                                tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingsSubCategory.entries.forEach { cat ->
                        SettingsCategoryCard(
                            category = cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }
            else -> {
                val activeCat = selectedCategory ?: return@Box
                SubScreenContainer(
                    category = activeCat,
                    title = activeCat.title,
                    onBack = { selectedCategory = null },
                    onOpenEqualizer = onNavigateToSpatial
                ) {
                    when (activeCat) {
                        SettingsSubCategory.LOOK_AND_FEEL -> {
                            LookTile(
                                title = "Click Animation",
                                subtitle = if (springBounceEnabled) {
                                    "On • ${clickAnimationStyle.title} • ${ClickAnimationStyle.entries.size} effects"
                                } else {
                                    "Off • Tap to enable & choose from ${ClickAnimationStyle.entries.size} animations"
                                },
                                icon = Icons.Default.TouchApp,
                                accentColor = Color(0xFF06B6D4),
                                testTag = "lookandfeel_click_animation_tile"
                            ) { activeLookHierarchy = LookHierarchy.CLICK_ANIMATION }

                            LookTile(
                                title = "Button Style",
                                subtitle = if (appButtonStyleSettings.isEnabled) {
                                    "On • ${ButtonStylePreset.fromId(appButtonStyleSettings.presetId).title} • ${appButtonStyleSettings.surfaceStyle.title} • ${appButtonStyleSettings.shapeStyle.title}"
                                } else {
                                    "Off • 12 Presets, shapes, button & text colours, glow & motion (All UIs)"
                                },
                                icon = Icons.Default.SmartButton,
                                accentColor = Color(0xFF8B5CF6),
                                testTag = "lookandfeel_button_style_tile"
                            ) { activeLookHierarchy = LookHierarchy.BUTTON_STYLE }

                            LookTile(
                                title = "Themes",
                                subtitle = "Active: ${selectedTheme.title} • Light & Dark Studio",
                                icon = Icons.Default.Palette,
                                accentColor = Color(0xFF1D4ED8),
                                testTag = "lookandfeel_four_color_themes_tile"
                            ) { activeLookHierarchy = LookHierarchy.FOUR_COLOR_THEMES }

                            LookTile(
                                title = "Bars & Navigation",
                                subtitle = buildString {
                                    append(if (showBottomBar) "Bottom nav visible" else "Bottom nav hidden")
                                    append(
                                        if (navPillSettings.enabled) {
                                            " • Spring Pill: ${navPillSettings.style.title}"
                                        } else {
                                            " • Spring Pill: Off"
                                        }
                                    )
                                },
                                icon = Icons.Default.PhoneAndroid,
                                accentColor = Color(0xFF1D4ED8),
                                testTag = "lookandfeel_bars_navigation_tile"
                            ) { activeLookHierarchy = LookHierarchy.BARS_NAVIGATION }

                            LookTile(
                                title = "Player Ui Designs",
                                subtitle = if (ALL_UI_DESIGNS.any { it.id == albumArtStyle }) {
                                    "Active: $albumArtStyle • ${ALL_UI_DESIGNS.size} Designs available"
                                } else {
                                    "Album Art: $albumArtStyle • ${ALL_UI_DESIGNS.size} Designs available"
                                },
                                icon = Icons.Default.Style,
                                accentColor = Color(0xFF1D4ED8),
                                testTag = "lookandfeel_player_ui_designs_tile"
                            ) { activeLookHierarchy = LookHierarchy.PLAYER_UI_DESIGNS }

                            LookTile(
                                title = "Album Art Style",
                                subtitle = if (ALBUM_ART_STYLES.any { it.id == albumArtStyle }) {
                                    "Active: $albumArtStyle • ${ALBUM_ART_STYLES.size} Styles available"
                                } else {
                                    "Classic Cover & Walkman • ${ALBUM_ART_STYLES.size} Styles available"
                                },
                                icon = Icons.Default.Album,
                                accentColor = Color(0xFF0EA5E9),
                                testTag = "lookandfeel_album_art_style_tile"
                            ) { activeLookHierarchy = LookHierarchy.ALBUM_ART_STYLE }

                            LookTile(
                                title = "Digital volume slider",
                                subtitle = "Speedometer HUD, Match App Theme, step size & haptics",
                                icon = Icons.Default.Tune,
                                accentColor = Color(0xFF1D4ED8),
                                testTag = "lookandfeel_digital_volume_slider_tile"
                            ) { activeLookHierarchy = LookHierarchy.DIGITAL_VOLUME_SLIDER }

                            LookTile(
                                title = "Slider Animation",
                                subtitle = if (isSeekBarWavy) "Active: Wave • Live flowing song seek bar" else "Active: Flat • Clean linear seek bar",
                                icon = Icons.Default.Waves,
                                accentColor = Color(0xFF1D4ED8),
                                testTag = "lookandfeel_slider_animation_tile"
                            ) { activeLookHierarchy = LookHierarchy.SLIDER_ANIMATION }

                            LookTile(
                                title = "Dynamic Edge Lighting",
                                subtitle = if (edgeLightingSettings.isEnabled) "Enabled • ${edgeLightingSettings.style.title}" else "Disabled • Screen edge glow effects",
                                icon = Icons.Default.Bolt,
                                accentColor = Color(0xFFD97706),
                                testTag = "lookandfeel_dynamic_edge_lighting_tile"
                            ) { activeLookHierarchy = LookHierarchy.DYNAMIC_EDGE_LIGHTING }

                            LookTile(
                                title = "Play Orbital Wave",
                                subtitle = if (orbitalWaveSettings.enabled) {
                                    "On • ${orbitalWaveSettings.style.title} • ${orbitalWaveSettings.color.title} (5 Colors, 5 Styles)"
                                } else {
                                    "Off • 5 Colors & 5 Wave Styles around Green Hive Play button"
                                },
                                icon = Icons.Default.SurroundSound,
                                accentColor = Color(orbitalWaveSettings.color.primaryHex),
                                testTag = "lookandfeel_play_orbital_wave_tile"
                            ) { activeLookHierarchy = LookHierarchy.PLAY_BUTTON_WAVE }

                            LookTile(
                                title = "Visualization",
                                subtitle = if (greenHiveVisualizationEnabled) {
                                    "On • ${GreenHiveVisualizationStyle.fromIndex(greenHiveVisualizationStyle).title} (Green Hive)"
                                } else {
                                    "Off • Replace album art with live visualization (Green Hive)"
                                },
                                icon = Icons.Default.Equalizer,
                                accentColor = Color(0xFF84CC16),
                                testTag = "lookandfeel_visualization_tile"
                            ) { activeLookHierarchy = LookHierarchy.VISUALIZATION }

                            LookTile(
                                title = "Edit Text",
                                subtitle = if (appTextEditSettings.isEnabled) {
                                    "On • ${AppTextFontStyle.fromIndex(appTextEditSettings.fontStyleIndex).displayName} • ${(appTextEditSettings.textSizeScale * 100).roundToInt()}% (All UIs)"
                                } else {
                                    "Off • 20 font styles, 20+ colours, size, outline & shadow (All UIs)"
                                },
                                icon = Icons.Default.TextFields,
                                accentColor = Color(0xFFEC4899),
                                testTag = "lookandfeel_edit_text_tile"
                            ) { activeLookHierarchy = LookHierarchy.EDIT_TEXT }

                            LookTile(
                                title = "Audio Visualizer",
                                subtitle = if (isVisualizerEnabled) "Enabled • Real-time frequency waveform" else "Disabled • Real-time frequency waveform",
                                icon = Icons.Default.GraphicEq,
                                accentColor = Color(0xFF9333EA),
                                testTag = "lookandfeel_audio_visualizer_tile"
                            ) { activeLookHierarchy = LookHierarchy.AUDIO_VISUALIZER }

                            val floatingEnabled = prefsManager.loadFloatingPlayerEnabled()
                            val floatingTurntableClassic = prefsManager.loadFloatingTurntableClassic()
                            val floatingSyncUi = prefsManager.loadFloatingSyncWithAppUi()
                            val floatingPresetTitle = prefsManager.loadFloatingUiPreset().title
                            LookTile(
                                title = "Floating Player",
                                subtitle = if (floatingEnabled) {
                                    val modeLabel = when {
                                        floatingTurntableClassic -> "Turntable Pill"
                                        floatingSyncUi -> "Auto-Sync App UI"
                                        else -> floatingPresetTitle
                                    }
                                    "Enabled • $modeLabel • 10 Presets"
                                } else {
                                    "Disabled • 10 Floating UI Presets"
                                },
                                icon = Icons.Default.PictureInPictureAlt,
                                accentColor = Color(0xFF0284C7),
                                testTag = "lookandfeel_floating_player_tile"
                            ) { activeLookHierarchy = LookHierarchy.FLOATING_PLAYER }
                        }

                        SettingsSubCategory.PLAYER -> {
                            PlayerSubScreen(
                                playerState = playerState,
                                smartShuffleEnabled = smartShuffleEnabled,
                                onToggleSmartShuffle = onToggleSmartShuffle,
                                springBounceEnabled = springBounceEnabled,
                                clickAnimationStyle = clickAnimationStyle,
                                onToggleSpringBounce = onToggleSpringBounce,
                                spinningVinyl = spinningVinyl,
                                notificationControls = notificationControls,
                                useSystemMediaNotification = useSystemMediaNotification,
                                keepScreenOn = keepScreenOn,
                                shakeToSkip = shakeToSkip,
                                onSetSpinningVinyl = onSetSpinningVinyl,
                                onToggleNotificationControls = onToggleNotificationControls,
                                onToggleUseSystemMediaNotification = onToggleUseSystemMediaNotification,
                                onToggleKeepScreenOn = onToggleKeepScreenOn,
                                onToggleShakeToSkip = onToggleShakeToSkip,
                                onToggleAutoRotate = onToggleAutoRotate,
                                onSetAutoRotateSpeed = onSetAutoRotateSpeed,
                                onNavigateToSpatial = onNavigateToSpatial
                            )
                        }

                        SettingsSubCategory.AUDIO_ENGINE -> {
                            AudioEngineSubScreen(
                                playerState = playerState,
                                totalSongsCount = totalSongsCount,
                                gaplessPlayback = gaplessPlayback,
                                crossfadeSec = crossfadeSec,
                                autoplayHeadset = autoplayHeadset,
                                playbackSpeed = playbackSpeed,
                                playbackPitch = playbackPitch,
                                onToggleGaplessPlayback = onToggleGaplessPlayback,
                                onSetCrossfadeSec = onSetCrossfadeSec,
                                onToggleAutoplayHeadset = onToggleAutoplayHeadset,
                                onSetPlaybackSpeed = onSetPlaybackSpeed,
                                onSetPlaybackPitch = onSetPlaybackPitch,
                                onRescanLibrary = onRescanLibrary,
                                onResetAudioSettings = onResetAudioSettings
                            )
                        }

                        SettingsSubCategory.ABOUT -> {
                            AboutSubScreen(
                                totalSongsCount = totalSongsCount,
                                simpleSongsCount = simpleSongsCount,
                                onClearAllFavorites = onClearAllFavorites
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    category: SettingsSubCategory,
    onClick: () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsAstralUi.current) {
        AstralHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsCassateUi.current) {
        CassateHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsDualPlayerUi.current) {
        DualPlayerHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightHierarchyCard(
            title = category.title,
            subtitle = category.subtitle,
            icon = category.icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = "settings_card_${category.name.lowercase()}"
        )
        return
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .springBounce(
                shadowColor = category.accentColor,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.10f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 18.dp
            )
            .testTag("settings_card_${category.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(category.accentColor.copy(alpha = 0.14f))
                    .border(1.dp, category.accentColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.title,
                    tint = category.accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open ${category.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SubScreenContainer(
    category: SettingsSubCategory,
    title: String,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    content: @Composable () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
            .testTag("settings_subscreen_${category.name.lowercase()}")
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_subscreen_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.primary
                    )
                }
                if (LocalIsNeonUi.current) {
                    NeonGradientSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp
                    )
                } else if (LocalIsAstralUi.current) {
                    AstralSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp,
                        isHighlighted = true
                    )
                } else if (LocalIsCassateUi.current) {
                    CassateSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp,
                        isHighlighted = true
                    )
                } else if (LocalIsGlassmorfUi.current) {
                    GlassmorfSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp,
                        isHighlighted = true
                    )
                } else if (LocalIsGreenHive.current) {
                    GreenHiveSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp,
                        isHighlighted = true
                    )
                } else if (isNeoLight) {
                    NeoLightSquareIconBadge(
                        icon = category.icon,
                        contentDescription = title,
                        size = 42.dp,
                        isHighlighted = true
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(category.accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(category.icon, contentDescription = null, tint = category.accentColor, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Preferences & Controls",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 12.sp,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier.testTag("subscreen_top_equalizer_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "360° Rotation",
                    tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun PlayerUiDesignsSubScreen(
    albumArtStyle: String,
    onSetAlbumArtStyle: (String) -> Unit
) {
    ALL_UI_DESIGNS.forEach { opt ->
        val selected = albumArtStyle == opt.id
        UiDesignOptionCard(
            opt = opt,
            selected = selected,
            testTag = "player_ui_design_${opt.id.lowercase().replace(" ", "_")}",
            onClick = { onSetAlbumArtStyle(opt.id) }
        )
    }
}

@Composable
private fun AlbumArtStyleSubScreen(
    albumArtStyle: String,
    spinningVinyl: Boolean,
    onSetAlbumArtStyle: (String) -> Unit,
    onSetSpinningVinyl: (Boolean) -> Unit
) {
    Column(modifier = Modifier.testTag("lookandfeel_album_art_style_subscreen")) {
        ALBUM_ART_STYLES.forEach { opt ->
            val selected = albumArtStyle == opt.id
            UiDesignOptionCard(
                opt = opt,
                selected = selected,
                testTag = "album_art_style_${opt.id.lowercase().replace(" ", "_")}",
                onClick = { onSetAlbumArtStyle(opt.id) }
            )
        }

        if (albumArtStyle == "Classic Cover") {
            Spacer(modifier = Modifier.height(10.dp))
            SettingToggleCard(
                title = "Spinning Disc Artwork",
                subtitle = "Turn classic cover into a rotating circular vinyl disc during playback",
                checked = spinningVinyl,
                onCheckedChange = onSetSpinningVinyl,
                testTag = "switch_album_art_spinning_vinyl"
            )
        }
    }
}

@Composable
private fun UiDesignOptionCard(
    opt: UiDesignOption,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsAstralUi.current) {
        AstralHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsCassateUi.current) {
        CassateHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsDualPlayerUi.current) {
        DualPlayerHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            accentColor = if (opt.id == "Dual player UI") DualPlayerColors.DeckBAmber else DualPlayerColors.DeckAGreen,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsGlassmorfUi.current) {
        GlassmorfHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsGreenHive.current) {
        GreenHiveHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else if (LocalIsNeoLight.current) {
        NeoLightHierarchyCard(
            title = opt.title,
            subtitle = opt.subtitle,
            icon = opt.icon,
            isSelected = selected,
            badgeLabel = opt.badge,
            showCheckWhenSelected = true,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 5.dp),
            testTag = testTag
        )
    } else {
        Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .springBounce(
                    pressedScale = 0.97f,
                    restingGlowAlpha = if (selected) 0.16f else 0.06f,
                    pressedGlowAlpha = 0.44f,
                    glowSpreadDp = 7.dp,
                    cornerRadiusDp = 16.dp
                )
                .testTag(testTag),
            colors = CardDefaults.cardColors(
                containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
            ),
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.22f else 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = opt.icon,
                        contentDescription = opt.title,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(opt.title, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = opt.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(opt.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun FourColorThemesSubScreen(
    appThemeMode: AppThemeMode,
    selectedTheme: AppNaturalTheme,
    customThemeSettings: CustomThemeSettings,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onSelectTheme: (AppNaturalTheme) -> Unit,
    onToggleCustomTheme: (Boolean) -> Unit,
    onShuffleTheme: () -> Unit,
    onResetCustomTheme: () -> Unit,
    onUpdateCustomThemeSettings: (CustomThemeSettings) -> Unit
) {
    val isDarkActive = selectedTheme.isDark
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeoLight = LocalIsNeoLight.current
    val primaryColor = when {
        isGlassmorfUi -> GlassmorfColors.AmethystViolet
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.testTag("four_color_themes_subscreen")) {
        // Segmented Light Mode / Dark Mode Switch Pill
        val lightDarkSwitchRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val lightSelected = !isDarkActive
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (lightSelected) primaryColor else Color.Transparent)
                        .clickable {
                            onSetAppThemeMode(AppThemeMode.LIGHT_WHITE)
                            onSelectTheme(AppNaturalTheme.WHITE)
                        }
                        .padding(vertical = 12.dp)
                        .testTag("theme_mode_light_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = "Light Mode",
                        tint = when {
                            lightSelected -> Color.White
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Light Mode",
                        fontSize = 14.sp,
                        fontWeight = if (lightSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = when {
                            lightSelected -> Color.White
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                val darkSelected = isDarkActive
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (darkSelected) primaryColor else Color.Transparent)
                        .clickable {
                            onSetAppThemeMode(AppThemeMode.DARK_OLED)
                            onSelectTheme(AppNaturalTheme.DARK)
                        }
                        .padding(vertical = 12.dp)
                        .testTag("theme_mode_dark_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = "Dark Mode",
                        tint = when {
                            darkSelected -> Color.White
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Dark Mode",
                        fontSize = 14.sp,
                        fontWeight = if (darkSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = when {
                            darkSelected -> Color.White
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(bubbleSeed = 41) { lightDarkSwitchRow() }
        } else {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isNeoLight) 1.25.dp else 1.dp,
                    color = if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                ),
                shadowElevation = if (isNeoLight) 4.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                lightDarkSwitchRow()
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "APPEARANCE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (!isDarkActive) "White Studio Active" else "Dark Studio Active",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ThemePreviewDeviceCard(
                theme = AppNaturalTheme.WHITE,
                subtitle = "Porcelain Light",
                isSelected = !isDarkActive,
                onClick = {
                    onSetAppThemeMode(AppThemeMode.LIGHT_WHITE)
                    onSelectTheme(AppNaturalTheme.WHITE)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_card_white")
            )
            ThemePreviewDeviceCard(
                theme = AppNaturalTheme.DARK,
                subtitle = "AMOLED Cyan",
                isSelected = isDarkActive,
                onClick = {
                    onSetAppThemeMode(AppThemeMode.DARK_OLED)
                    onSelectTheme(AppNaturalTheme.DARK)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_card_dark")
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Studio Palette Card
        val activeStudioTheme = if (isDarkActive) AppNaturalTheme.DARK else AppNaturalTheme.WHITE
        val swatches = if (!isDarkActive) {
            listOf(
                Triple("Canvas", Color(0xFFF4F6FA), "#F4F6FA"),
                Triple("Surface", Color(0xFFFFFFFF), "#FFFFFF"),
                Triple("Accent", Color(0xFF1D4ED8), "#1D4ED8"),
                Triple("Ink", Color(0xFF0F172A), "#0F172A")
            )
        } else {
            listOf(
                Triple("Canvas", Color(0xFF000000), "#000000"),
                Triple("Surface", Color(0xFF0B101B), "#0B101B"),
                Triple("Accent", Color(0xFF00E5FF), "#00E5FF"),
                Triple("Ink", Color(0xFFF8FAFC), "#F8FAFC")
            )
        }

        val studioPaletteContent: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (!isDarkActive) "White Studio Palette" else "Dark Studio Palette",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.InkPrimary
                                isNeoLight -> NeoLightColors.InkPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            isGlassmorfUi -> Color(0xFF181C23)
                            isNeoLight -> NeoLightColors.IconBoxSelectedBackground
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isGlassmorfUi) BorderStroke(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.55f)) else null
                    ) {
                        Text(
                            text = if (!activeStudioTheme.isDark) "LIGHT" else "DARK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGlassmorfUi) GlassmorfColors.CrystalCyan else primaryColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.forEach { (label, swatchColor, hex) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.CharcoalElevated.copy(alpha = 0.72f)
                                isNeoLight -> NeoLightColors.IconBoxBackground
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            1.dp,
                                            if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                                        isNeoLight -> NeoLightColors.InkPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = hex,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = when {
                                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                                        isNeoLight -> NeoLightColors.InkSecondary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(bubbleSeed = 47) { studioPaletteContent() }
        } else {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isNeoLight) 1.25.dp else 1.dp,
                    color = if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                ),
                shadowElevation = if (isNeoLight) 5.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                studioPaletteContent()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DynamicEdgeLightingSubScreen(
    settings: EdgeLightingSettings,
    selectedShape: EdgeLightingShape,
    onSetEnabled: (Boolean) -> Unit,
    onSetNotificationBorder: (Boolean) -> Unit,
    onSetStyle: (EdgeLightingStyle) -> Unit,
    onSetShape: (EdgeLightingShape) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetStrokeWidth: (Float) -> Unit,
    onSetCornerRadius: (Float) -> Unit,
    onSetMusicReactive: (Boolean) -> Unit
) {
    Column(modifier = Modifier.testTag("card_dynamic_edge_lighting_hierarchy")) {
        SettingToggleCard(
            title = "Dynamic Edge Lighting",
            subtitle = "Enable glowing luminous edge lighting borders around screen during playback",
            checked = settings.isEnabled,
            onCheckedChange = onSetEnabled
        )

        AnimatedVisibility(visible = settings.isEnabled) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                SettingToggleCard(
                    title = "Notification Player Border",
                    subtitle = "Highlight media notification card with matching edge lighting",
                    checked = settings.isNotificationBorderEnabled,
                    onCheckedChange = onSetNotificationBorder
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleCard(
                    title = "Music Reactive Glow",
                    subtitle = "Pulse luminous brightness alongside audio beats",
                    checked = settings.musicReactive,
                    onCheckedChange = onSetMusicReactive
                )

                val isNeoLight = LocalIsNeoLight.current
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Lighting Color Style",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EdgeLightingStyle.entries.forEach { style ->
                        AppThemedFilterChip(
                            selected = settings.style == style,
                            onClick = { onSetStyle(style) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(style.colors.first())
                                )
                            },
                            label = { Text(style.title) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Edge Pattern Shape",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EdgeLightingShape.entries.forEach { shape ->
                        AppThemedFilterChip(
                            selected = selectedShape == shape,
                            onClick = { onSetShape(shape) },
                            label = { Text("${shape.iconSymbol} ${shape.title}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                SliderSettingCard(
                    title = "Border Size",
                    valueLabel = "${String.format("%.1f", settings.strokeWidthDp)} dp",
                    value = settings.strokeWidthDp,
                    valueRange = 8.0f..18.0f,
                    onValueChange = onSetStrokeWidth,
                    sliderTag = "slider_edge_border_size"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SliderSettingCard(
                    title = "Animation Speed",
                    valueLabel = "${String.format("%.1f", settings.animationSpeedSec)} s",
                    value = settings.animationSpeedSec,
                    valueRange = 1.0f..8.0f,
                    onValueChange = onSetSpeed,
                    sliderTag = "slider_edge_anim_speed"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SliderSettingCard(
                    title = "Corner Radius",
                    valueLabel = "${settings.cornerRadiusDp.roundToInt()} dp",
                    value = settings.cornerRadiusDp,
                    valueRange = 0.0f..36.0f,
                    onValueChange = onSetCornerRadius
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioVisualizerSubScreen(
    isVisualizerEnabled: Boolean,
    selectedVisualizerEffectId: Int,
    customVisualizerText: String,
    showVisualizerText: Boolean,
    visualizerTextColorHex: Long,
    onToggleVisualizer: () -> Unit,
    onSelectVisualizerEffect: (Int) -> Unit,
    onSaveCustomVisualizerText: (String) -> Unit,
    onResetCustomVisualizerText: () -> Unit,
    onToggleShowVisualizerText: (Boolean) -> Unit,
    onSelectVisualizerTextColor: (Long) -> Unit
) {
    var draftBrandText by remember(customVisualizerText) { mutableStateOf(customVisualizerText) }
    var selectedCategory by remember { mutableStateOf(VisualizerCategory.ALL) }

    Column(modifier = Modifier.testTag("card_audio_visualizer_hierarchy")) {
        SettingToggleCard(
            title = "Audio Visualizer",
            subtitle = "Enable live dynamic frequency spectrum waveform in player",
            checked = isVisualizerEnabled,
            onCheckedChange = { onToggleVisualizer() }
        )

        AnimatedVisibility(visible = isVisualizerEnabled) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                SettingToggleCard(
                    title = "Display Custom Brand Name",
                    subtitle = "Overlay signature text in the visualizer center",
                    checked = showVisualizerText,
                    onCheckedChange = onToggleShowVisualizerText
                )

                val isNeoLight = LocalIsNeoLight.current
                val isGlassmorfUi = LocalIsGlassmorfUi.current
                if (showVisualizerText) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val signatureContent: @Composable () -> Unit = {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Custom Signature Text",
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draftBrandText,
                                onValueChange = { draftBrandText = it.take(10) },
                                singleLine = true,
                                label = { Text("Brand text (max 10 chars)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSaveCustomVisualizerText(draftBrandText) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResetCustomVisualizerText()
                                        draftBrandText = SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reset")
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Text Color Accent",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VISUALIZER_ACCENT_COLORS.forEach { (label, colorHex) ->
                                    AppThemedFilterChip(
                                        selected = visualizerTextColorHex == colorHex,
                                        onClick = { onSelectVisualizerTextColor(colorHex) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(colorHex))
                                            )
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                    if (isGlassmorfUi) {
                        GlassmorfControlBox(bubbleSeed = 53) { signatureContent() }
                    } else if (isNeoLight) {
                        NeoLightControlBox { signatureContent() }
                    } else {
                        Card(modifier = Modifier.fillMaxWidth()) { signatureContent() }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Visualizer Style",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onBackground
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualizerCategory.entries.forEach { cat ->
                        AppThemedFilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                val filteredEffects = remember(selectedCategory) {
                    if (selectedCategory == VisualizerCategory.ALL) {
                        VisualizerCatalog.EFFECTS
                    } else {
                        VisualizerCatalog.EFFECTS.filter { it.category == selectedCategory }
                    }
                }
                filteredEffects.forEach { effect ->
                    val isSelected = selectedVisualizerEffectId == effect.id
                    if (isGlassmorfUi) {
                        GlassmorfControlBox(
                            isHighlighted = isSelected,
                            bubbleSeed = effect.id * 17 + 9,
                            onClick = { onSelectVisualizerEffect(effect.id) },
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(effect.primaryColor.copy(alpha = 0.25f))
                                        .border(1.5.dp, effect.secondaryColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        effect.name,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) GlassmorfColors.LuminousLilac else GlassmorfColors.InkPrimary
                                    )
                                    Text(
                                        effect.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GlassmorfColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = GlassmorfColors.LuminousLilac)
                                }
                            }
                        }
                    } else if (isNeoLight) {
                        NeoLightControlBox(
                            isHighlighted = isSelected,
                            onClick = { onSelectVisualizerEffect(effect.id) },
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(effect.primaryColor.copy(alpha = 0.25f))
                                        .border(1.5.dp, effect.secondaryColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        effect.name,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary
                                    )
                                    Text(
                                        effect.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeoLightColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = NeoLightColors.AccentBlue)
                                }
                            }
                        }
                    } else {
                        Card(
                            onClick = { onSelectVisualizerEffect(effect.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) effect.primaryColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) BorderStroke(1.2.dp, effect.primaryColor) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(effect.primaryColor.copy(alpha = 0.25f))
                                        .border(1.5.dp, effect.secondaryColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(effect.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(effect.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = effect.primaryColor)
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
private fun GreenHiveVisualizationSubScreen(
    isEnabled: Boolean,
    selectedStyleIndex: Int,
    onSetEnabled: (Boolean) -> Unit,
    onSelectStyle: (Int) -> Unit
) {
    val context = LocalContext.current
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPerm = granted
    }

    Column(modifier = Modifier.testTag("card_green_hive_visualization_hierarchy")) {
        SettingToggleCard(
            title = "Album Art Visualization",
            subtitle = if (isEnabled) {
                "On • Shows live music-beat visualization in place of album art (Green Hive)"
            } else {
                "Off • Shows normal album art on Green Hive Now Playing"
            },
            checked = isEnabled,
            onCheckedChange = { enabled ->
                onSetEnabled(enabled)
                if (enabled && !hasAudioPerm) {
                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        )

        AnimatedVisibility(visible = isEnabled) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visualization Style (5 Styles)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (LocalIsNeoLight.current) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            LocalIsGreenHive.current -> GreenHiveColors.AcidLime.copy(alpha = 0.16f)
                            LocalIsNeoLight.current -> NeoLightColors.IconBoxSelectedBackground
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                LocalIsGreenHive.current -> GreenHiveColors.AcidLime.copy(alpha = 0.45f)
                                LocalIsNeoLight.current -> NeoLightColors.LightBlueOutlineActive
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Text(
                            text = "Green Hive",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                LocalIsGreenHive.current -> GreenHiveColors.AcidLime
                                LocalIsNeoLight.current -> NeoLightColors.AccentBlue
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GreenHiveVisualizationStyle.entries.forEach { style ->
                    val isSelected = selectedStyleIndex == style.index
                    if (LocalIsGreenHive.current) {
                        GreenHiveControlBox(
                            isHighlighted = isSelected,
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .clickable { onSelectStyle(style.index) }
                                .testTag("visualization_style_${style.index}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GreenHiveVisualizationStyleMiniPreview(
                                    style = style,
                                    isSelected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = style.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = GreenHiveColors.InkPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = GreenHiveColors.AcidLime.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = style.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GreenHiveColors.AcidLime,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GreenHiveColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = GreenHiveColors.AcidLime
                                    )
                                }
                            }
                        }
                    } else if (LocalIsNeonUi.current) {
                        NeonFrostedControlBox(
                            isHighlighted = isSelected,
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .clickable { onSelectStyle(style.index) }
                                .testTag("visualization_style_${style.index}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GreenHiveVisualizationStyleMiniPreview(
                                    style = style,
                                    isSelected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = NeonUiColors.InkPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeonUiColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    } else if (LocalIsGlassmorfUi.current) {
                        GlassmorfControlBox(
                            isHighlighted = isSelected,
                            bubbleSeed = style.index * 31 + 7,
                            onClick = { onSelectStyle(style.index) },
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .testTag("visualization_style_${style.index}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GreenHiveVisualizationStyleMiniPreview(
                                    style = style,
                                    isSelected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = style.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (isSelected) GlassmorfColors.LuminousLilac else GlassmorfColors.InkPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF181C23),
                                            border = BorderStroke(0.8.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = style.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GlassmorfColors.CrystalCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GlassmorfColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF181C23))
                                            .border(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.70f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = GlassmorfColors.CrystalCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (LocalIsNeoLight.current) {
                        NeoLightControlBox(
                            isHighlighted = isSelected,
                            onClick = { onSelectStyle(style.index) },
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .testTag("visualization_style_${style.index}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GreenHiveVisualizationStyleMiniPreview(
                                    style = style,
                                    isSelected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = style.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (isSelected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = NeoLightColors.IconBoxSelectedBackground
                                        ) {
                                            Text(
                                                text = style.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = NeoLightColors.AccentBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeoLightColors.InkSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = NeoLightColors.AccentBlue
                                    )
                                }
                            }
                        }
                    } else {
                        Card(
                            onClick = { onSelectStyle(style.index) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("visualization_style_${style.index}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    Color(0xFF84CC16).copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = if (isSelected) {
                                BorderStroke(1.3.dp, Color(0xFF84CC16))
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GreenHiveVisualizationStyleMiniPreview(
                                    style = style,
                                    isSelected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = style.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF84CC16).copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = style.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF4D7C0F),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = Color(0xFF65A30D)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!hasAudioPerm) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val permContent: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "Live Audio FFT Sync",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = when {
                                        LocalIsGlassmorfUi.current -> GlassmorfColors.InkPrimary
                                        LocalIsNeoLight.current -> NeoLightColors.InkPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    "Optional audio session permission for real-time beat FFT waves",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        LocalIsGlassmorfUi.current -> GlassmorfColors.InkSecondary
                                        LocalIsNeoLight.current -> NeoLightColors.InkSecondary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                    if (LocalIsGlassmorfUi.current) {
                        GlassmorfControlBox(bubbleSeed = 61) { permContent() }
                    } else if (LocalIsNeoLight.current) {
                        NeoLightControlBox { permContent() }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            permContent()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalVolumeSliderSubScreen(
    settings: VolumeGaugeSettings,
    onUpdateSettings: (VolumeGaugeSettings) -> Unit
) {
    Column(modifier = Modifier.testTag("card_volume_gauge_settings")) {
        SettingToggleCard(
            title = "System Floating Speedometer HUD",
            subtitle = "Display floating borderless speedometer over other apps ONLY while music is playing. Automatically reverts to native volume when paused.",
            checked = settings.floatingOverlayEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(floatingOverlayEnabled = it)) }
        )

        val isNeoLight = LocalIsNeoLight.current
        val isGlassmorfUi = LocalIsGlassmorfUi.current
        Spacer(modifier = Modifier.height(12.dp))
        val volumeOptionsContent: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Volume Step Size (Hardware Keys)",
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    "Increment/decrement step per single hardware volume key tap",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 5, 10).forEach { step ->
                        AppThemedFilterChip(
                            selected = settings.stepSizePercent == step,
                            onClick = { onUpdateSettings(settings.copy(stepSizePercent = step)) },
                            label = { Text("$step%") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Gauge Screen Position",
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    "Screen edge where digital capsule HUD appears",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VolumeGaugePosition.entries.forEach { pos ->
                        AppThemedFilterChip(
                            selected = settings.position == pos,
                            onClick = { onUpdateSettings(settings.copy(position = pos)) },
                            label = { Text(pos.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Theme Color Scheme",
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    "Illuminated neon gradient or Cassate analog studio vertical fader (auto-active on Cassate UI)",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VolumeGaugeTheme.entries.forEach { theme ->
                        AppThemedFilterChip(
                            selected = settings.theme == theme,
                            onClick = { onUpdateSettings(settings.copy(theme = theme)) },
                            leadingIcon = {
                                if (theme == VolumeGaugeTheme.CASSATE_FADER) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF3A3E45), Color(0xFF1A1C20))
                                                )
                                            )
                                            .border(1.2.dp, Color(0xFFE5A95E), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 8.dp, height = 2.dp)
                                                .background(Color(0xFFE52822))
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(theme.primaryColor)
                                    )
                                }
                            },
                            label = { Text(theme.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Auto-Dismiss Delay",
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    "Duration the HUD stays visible after key press or drag release",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.5f, 2.0f, 3.0f, 5.0f).forEach { delaySec ->
                        AppThemedFilterChip(
                            selected = settings.autoDismissDelaySec == delaySec,
                            onClick = { onUpdateSettings(settings.copy(autoDismissDelaySec = delaySec)) },
                            label = { Text("${delaySec}s") }
                        )
                    }
                }
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(bubbleSeed = 67) { volumeOptionsContent() }
        } else if (isNeoLight) {
            NeoLightControlBox { volumeOptionsContent() }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) { volumeOptionsContent() }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard(
            title = "Tactile Haptic Feedback",
            subtitle = "Vibrate tactile tick on volume steps and dragging",
            checked = settings.hapticEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(hapticEnabled = it)) }
        )
    }
}

@Composable
private fun BarsNavigationSubScreen(
    showTopBar: Boolean,
    showBottomBar: Boolean,
    onToggleTopBar: (Boolean) -> Unit,
    onToggleBottomBar: (Boolean) -> Unit,
    navPillSettings: NavPillSettings = NavPillSettings(),
    onUpdateNavPillSettings: (NavPillSettings) -> Unit = {}
) {
    Column(modifier = Modifier.testTag("lookandfeel_bars_navigation_subscreen_card")) {
        SettingToggleCard(
            title = "Top Header Bar",
            subtitle = "Toggle visibility of top Naasir Music navigation bar",
            checked = showTopBar,
            onCheckedChange = onToggleTopBar
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard(
            title = "Bottom Navigation",
            subtitle = if (showBottomBar) "On • Bottom navigation visible" else "Off • Bottom navigation hidden",
            checked = showBottomBar,
            onCheckedChange = onToggleBottomBar,
            testTag = "switch_show_bottom_bar"
        )
        Spacer(modifier = Modifier.height(10.dp))
        BarsNavigationNavPillSection(
            settings = navPillSettings,
            onUpdateSettings = onUpdateNavPillSettings
        )
    }
}

@Composable
private fun PlayerSubScreen(
    playerState: PlayerState,
    smartShuffleEnabled: Boolean,
    onToggleSmartShuffle: (Boolean) -> Unit,
    springBounceEnabled: Boolean,
    clickAnimationStyle: ClickAnimationStyle,
    onToggleSpringBounce: (Boolean) -> Unit,
    spinningVinyl: Boolean,
    notificationControls: Boolean,
    useSystemMediaNotification: Boolean,
    keepScreenOn: Boolean,
    shakeToSkip: Boolean,
    onSetSpinningVinyl: (Boolean) -> Unit,
    onToggleNotificationControls: (Boolean) -> Unit,
    onToggleUseSystemMediaNotification: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleShakeToSkip: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onSetAutoRotateSpeed: (Float) -> Unit,
    onNavigateToSpatial: () -> Unit
) {
    SettingToggleCard(
        title = "Smart Shuffle",
        subtitle = "Ensures previously played songs do not repeat immediately across all UIs",
        checked = smartShuffleEnabled,
        onCheckedChange = onToggleSmartShuffle,
        testTag = "switch_smart_shuffle"
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Click Animation",
        subtitle = if (springBounceEnabled) {
            "On • Active: ${clickAnimationStyle.title}"
        } else {
            "Off • Standard static press behavior"
        },
        checked = springBounceEnabled,
        onCheckedChange = onToggleSpringBounce,
        testTag = "switch_player_spring_bounce_effects"
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Spinning Vinyl Disc",
        subtitle = "Smoothly rotate album artwork disc while playing",
        checked = spinningVinyl,
        onCheckedChange = onSetSpinningVinyl
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Media Notification Controls",
        subtitle = "Show transport playback buttons in Android notification shade",
        checked = notificationControls,
        onCheckedChange = onToggleNotificationControls
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "System MediaStyle Notification",
        subtitle = "Use native Android MediaSession lock-screen & quick-settings player",
        checked = useSystemMediaNotification,
        onCheckedChange = onToggleUseSystemMediaNotification
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Always Keep Screen On",
        subtitle = "Prevents display from dimming or locking while audio is actively playing",
        checked = keepScreenOn,
        onCheckedChange = onToggleKeepScreenOn
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Shake Device to Skip Track",
        subtitle = "Use accelerometer to skip to the next track when phone is shaken",
        checked = shakeToSkip,
        onCheckedChange = onToggleShakeToSkip
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "360° 8D Spatial Orbit",
        subtitle = "Auto-rotate soundstage continuously around your headphones",
        checked = playerState.autoRotateEnabled,
        onCheckedChange = onToggleAutoRotate
    )
    if (playerState.autoRotateEnabled) {
        Spacer(modifier = Modifier.height(8.dp))
        SliderSettingCard(
            title = "360° Orbit Cycle Duration",
            valueLabel = "${String.format("%.1f", playerState.autoRotateSpeedSec)} s",
            value = playerState.autoRotateSpeedSec,
            valueRange = 2f..20f,
            onValueChange = onSetAutoRotateSpeed
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(onClick = onNavigateToSpatial, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.SurroundSound, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("360° Rotation")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioEngineSubScreen(
    playerState: PlayerState,
    totalSongsCount: Int,
    gaplessPlayback: Boolean,
    crossfadeSec: Int,
    autoplayHeadset: Boolean,
    playbackSpeed: Float,
    playbackPitch: Float,
    onToggleGaplessPlayback: (Boolean) -> Unit,
    onSetCrossfadeSec: (Int) -> Unit,
    onToggleAutoplayHeadset: (Boolean) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPlaybackPitch: (Float) -> Unit,
    onRescanLibrary: () -> Unit,
    onResetAudioSettings: () -> Unit
) {
    SettingToggleCard(
        title = "Gapless Playback",
        subtitle = "Eliminates silence between consecutive tracks for continuous live album listening",
        checked = gaplessPlayback,
        onCheckedChange = onToggleGaplessPlayback
    )
    Spacer(modifier = Modifier.height(8.dp))
    NumberChipSettingCard(
        title = "Crossfade Transitions",
        valueLabel = if (crossfadeSec == 0) "Off" else "${crossfadeSec}s",
        options = (0..10).toList(),
        labelFor = { if (it == 0) "Off" else "${it}s" },
        isSelected = { crossfadeSec == it },
        onSelect = onSetCrossfadeSec,
        chipTagPrefix = "crossfade_chip"
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingToggleCard(
        title = "Auto-Resume on Reconnect",
        subtitle = "Automatically resume playback when headphones are plugged back in",
        checked = autoplayHeadset,
        onCheckedChange = onToggleAutoplayHeadset
    )

    val isNeoLight = LocalIsNeoLight.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    Spacer(modifier = Modifier.height(8.dp))
    NumberChipSettingCard(
        title = "Playback Speed",
        subtitle = "Tempo control without pitch distortion",
        valueLabel = String.format("%.2fx", playbackSpeed),
        options = listOf(0.50f, 0.75f, 0.85f, 1.00f, 1.15f, 1.25f, 1.50f, 1.75f, 2.00f),
        labelFor = { String.format("%.2fx", it) },
        isSelected = { kotlin.math.abs(playbackSpeed - it) < 0.01f },
        onSelect = onSetPlaybackSpeed,
        chipTagPrefix = "playback_speed_chip"
    )
    Spacer(modifier = Modifier.height(8.dp))
    NumberChipSettingCard(
        title = "Audio Pitch Key Shift",
        subtitle = "Frequency transposition (0.8x deep to 1.2x bright)",
        valueLabel = String.format("%.2fx", playbackPitch),
        options = listOf(0.50f, 0.75f, 0.80f, 0.90f, 1.00f, 1.10f, 1.20f, 1.25f, 1.50f),
        labelFor = { String.format("%.2fx", it) },
        isSelected = { kotlin.math.abs(playbackPitch - it) < 0.01f },
        onSelect = onSetPlaybackPitch,
        chipTagPrefix = "playback_pitch_chip"
    )

    Spacer(modifier = Modifier.height(10.dp))
    val libraryIndexContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                "$totalSongsCount Songs Indexed",
                fontWeight = FontWeight.Bold,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                    isNeoLight -> NeoLightColors.InkPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                "Internal device storage & SD card media store",
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                    isNeoLight -> NeoLightColors.InkSecondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRescanLibrary, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rescan Library")
                }
                OutlinedButton(onClick = onResetAudioSettings, modifier = Modifier.weight(1f)) {
                    Text("Reset Audio")
                }
            }
        }
    }
    if (isGlassmorfUi) {
        GlassmorfControlBox(bubbleSeed = 83) { libraryIndexContent() }
    } else if (isNeoLight) {
        NeoLightControlBox { libraryIndexContent() }
    } else {
        Card(modifier = Modifier.fillMaxWidth()) { libraryIndexContent() }
    }
}

@Composable
private fun AboutSubScreen(
    totalSongsCount: Int,
    simpleSongsCount: Int,
    onClearAllFavorites: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val aboutContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Naasir Music",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                    isNeoLight -> NeoLightColors.InkPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "360° 3D Spatial Rotation Player",
                color = when {
                    isGlassmorfUi -> GlassmorfColors.AmethystViolet
                    isNeoLight -> NeoLightColors.AccentBlue
                    else -> MaterialTheme.colorScheme.primary
                },
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                color = when {
                    isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
                    isNeoLight -> NeoLightColors.LightBlueOutline.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "Library Tracks: $totalSongsCount ($simpleSongsCount built-in demo)",
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                    isNeoLight -> NeoLightColors.InkPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• Neo Light, Neon Ui, Green Hive, Astral UI, Slate UI, Cassate UI & Dual player UI + Classic Cover & Walkman Styles\n• 360° 3D Spatial Rotation\n• Dual-Deck Sync & Millisecond Delay Control\n• TWS Quad-Tap Repeat 1\n• Floating Desktop Player & Speedometer Volume HUD",
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                    isNeoLight -> NeoLightColors.InkSecondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onClearAllFavorites) {
                Text("Clear All Favorites")
            }
        }
    }
    if (isGlassmorfUi) {
        GlassmorfControlBox { aboutContent() }
    } else if (isNeoLight) {
        NeoLightControlBox { aboutContent() }
    } else {
        Card(modifier = Modifier.fillMaxWidth()) { aboutContent() }
    }
}

@Composable
private fun LookTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String,
    onClick: () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsAstralUi.current) {
        AstralHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsCassateUi.current) {
        CassateHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsDualPlayerUi.current) {
        DualPlayerHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightHierarchyCard(
            title = title,
            subtitle = subtitle,
            icon = icon,
            onClick = onClick,
            modifier = Modifier.padding(vertical = 6.dp),
            testTag = testTag
        )
        return
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .springBounce(
                shadowColor = accentColor,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.10f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 18.dp
            )
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    val switchMod = if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = NeonUiColors.PurpleNeon,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.18f else 0.08f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 20.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = NeonUiColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeonUiColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = AstralColors.NeonPink,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.18f else 0.08f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 20.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = AstralColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AstralColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = CassateColors.AmberGlow,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.16f else 0.06f,
                pressedGlowAlpha = 0.36f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 18.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = CassateColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CassateColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = GlassmorfColors.AmethystViolet,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.18f else 0.08f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 22.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = GlassmorfColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GlassmorfColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.18f else 0.08f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 20.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = GreenHiveColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GreenHiveColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(
            isHighlighted = checked,
            modifier = Modifier.springBounce(
                shadowColor = NeoLightColors.LightBlueOutlineActive,
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.16f else 0.08f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 22.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = NeoLightColors.InkPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeoLightColors.InkSecondary)
                }
                AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
            }
        }
        return
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .springBounce(
                pressedScale = 0.98f,
                restingGlowAlpha = if (checked) 0.14f else 0.06f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 12.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppThemedSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchMod)
        }
    }
}

@Composable
private fun SliderSettingCard(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    subtitle: String? = null,
    sliderTag: String = ""
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = NeonUiColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = NeonUiColors.PurpleNeon)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeonUiColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = AstralColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = AstralColors.NeonPink)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AstralColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = CassateColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = CassateColors.AmberGlow)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CassateColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = GlassmorfColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = GlassmorfColors.LuminousLilac)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GlassmorfColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = GreenHiveColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = GreenHiveColors.AcidLime)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GreenHiveColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = NeoLightColors.InkPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(valueLabel, fontWeight = FontWeight.Bold, color = NeoLightColors.AccentBlue)
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeoLightColors.InkSecondary)
                }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
                )
            }
        }
        return
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Text(valueLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = if (sliderTag.isNotBlank()) Modifier.testTag(sliderTag) else Modifier
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> NumberChipSettingCard(
    title: String,
    valueLabel: String,
    options: List<T>,
    labelFor: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    subtitle: String? = null,
    chipTagPrefix: String = ""
) {
    val isNeonUi = LocalIsNeonUi.current
    val isAstralUi = LocalIsAstralUi.current
    val isCassateUi = LocalIsCassateUi.current
    val isDualPlayerUi = LocalIsDualPlayerUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isGreenHive = LocalIsGreenHive.current
    val isNeoLight = LocalIsNeoLight.current

    val titleColor = when {
        isNeonUi -> NeonUiColors.InkPrimary
        isAstralUi -> AstralColors.InkPrimary
        isCassateUi -> CassateColors.InkPrimary
        isDualPlayerUi -> DualPlayerColors.InkPrimary
        isGlassmorfUi -> GlassmorfColors.InkPrimary
        isGreenHive -> GreenHiveColors.InkPrimary
        isNeoLight -> NeoLightColors.InkPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = when {
        isNeonUi -> NeonUiColors.InkSecondary
        isAstralUi -> AstralColors.InkSecondary
        isCassateUi -> CassateColors.InkSecondary
        isDualPlayerUi -> DualPlayerColors.InkSecondary
        isGlassmorfUi -> GlassmorfColors.InkSecondary
        isGreenHive -> GreenHiveColors.InkSecondary
        isNeoLight -> NeoLightColors.InkSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val accentColor = when {
        isNeonUi -> NeonUiColors.PurpleNeon
        isAstralUi -> AstralColors.NeonPink
        isCassateUi -> CassateColors.AmberGlow
        isDualPlayerUi -> DualPlayerColors.DeckAGreenBright
        isGlassmorfUi -> GlassmorfColors.LuminousLilac
        isGreenHive -> GreenHiveColors.AcidLime
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Text(valueLabel, fontWeight = FontWeight.Bold, color = accentColor)
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { option ->
                    val label = labelFor(option)
                    val selected = isSelected(option)
                    AppThemedFilterChip(
                        selected = selected,
                        onClick = { onSelect(option) },
                        selectedAccent = accentColor,
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = if (chipTagPrefix.isNotBlank()) {
                            Modifier.testTag("${chipTagPrefix}_${label.replace('.', '_')}")
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }

    when {
        isNeonUi -> NeonFrostedControlBox { content() }
        isAstralUi -> AstralControlBox { content() }
        isCassateUi -> CassateControlBox { content() }
        isDualPlayerUi -> DualPlayerControlBox { content() }
        isGlassmorfUi -> GlassmorfControlBox { content() }
        isGreenHive -> GreenHiveControlBox { content() }
        isNeoLight -> NeoLightControlBox { content() }
        else -> Card(modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun ThemePreviewDeviceCard(
    theme: AppNaturalTheme,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNeoLight = LocalIsNeoLight.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val activeBorderColor = when {
        isGlassmorfUi -> GlassmorfColors.LuminousLilac
        isNeoLight -> NeoLightColors.LightBlueOutlineActive
        else -> MaterialTheme.colorScheme.primary
    }
    val inactiveBorderColor = when {
        isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
        isNeoLight -> NeoLightColors.LightBlueOutline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    val themeDeviceCardBody: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(12.dp)) {
            // Miniature Phone Now-Playing Mockup
            val mockCanvas = if (theme.isDark) Color(0xFF000000) else Color(0xFFF4F6FA)
            val mockBorder = if (theme.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            val mockCard = if (theme.isDark) Color(0xFF0B1A2A) else Color(0xFFE8EEF7)
            val mockBarDark = if (theme.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            val mockBarMuted = if (theme.isDark) Color(0xFF334155) else Color(0xFF94A3B8)
            val mockTrackInactive = if (theme.isDark) Color(0xFF1E293B) else Color(0xFFCBD5E1)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(mockCanvas)
                    .border(1.dp, mockBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(mockBarMuted)
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(mockBarDark)
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(theme.primaryColor)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(mockCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(mockBarDark)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.48f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(mockBarMuted)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    val w = size.width
                    val yMid = size.height / 2f
                    val activeX = w * 0.62f

                    drawLine(
                        color = mockTrackInactive,
                        start = Offset(activeX, yMid),
                        end = Offset(w, yMid),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val wavePath = Path()
                    val amp = 2.2.dp.toPx()
                    val step = 2f
                    var x = 0f
                    var first = true
                    val cycles = 5.5f
                    while (x <= activeX) {
                        val t = (x / activeX).coerceIn(0f, 1f)
                        val y = yMid + amp * kotlin.math.sin(t * cycles * 2f * kotlin.math.PI.toFloat())
                        if (first) {
                            wavePath.moveTo(x, y)
                            first = false
                        } else {
                            wavePath.lineTo(x, y)
                        }
                        x += step
                    }
                    drawPath(
                        path = wavePath,
                        color = theme.primaryColor,
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawCircle(
                        color = theme.primaryColor,
                        radius = 3.2.dp.toPx(),
                        center = Offset(activeX, yMid)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(mockBarMuted)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(theme.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (theme.isDark) Color(0xFF04101A) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(mockBarMuted)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = theme.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkPrimary
                            isNeoLight -> NeoLightColors.InkPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = if (isSelected) {
                            when {
                                isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                isNeoLight -> NeoLightColors.AccentBlue
                                else -> MaterialTheme.colorScheme.primary
                            }
                        } else {
                            when {
                                isGlassmorfUi -> GlassmorfColors.InkSecondary
                                isNeoLight -> NeoLightColors.InkSecondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        }
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isGlassmorfUi -> Color(0xFF181C23)
                                    isNeoLight -> NeoLightColors.AccentBlue
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            .then(
                                if (isGlassmorfUi) Modifier.border(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.70f), CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Active",
                            tint = when {
                                isGlassmorfUi -> GlassmorfColors.CrystalCyan
                                isNeoLight -> Color.White
                                else -> MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(
                                1.5.dp,
                                when {
                                    isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
                                    isNeoLight -> NeoLightColors.LightBlueOutline
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                CircleShape
                            )
                    )
                }
            }
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = isSelected,
            bubbleSeed = theme.name.hashCode(),
            onClick = onClick,
            modifier = modifier
        ) {
            themeDeviceCardBody()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isSelected) 2.dp else if (isNeoLight) 1.25.dp else 1.dp,
                color = if (isSelected) activeBorderColor else inactiveBorderColor
            ),
            shadowElevation = if (isSelected) 5.dp else if (isNeoLight) 3.dp else 1.dp,
            modifier = modifier
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onClick)
        ) {
            themeDeviceCardBody()
        }
    }
}

@Composable
private fun SliderAnimationSubScreen(
    isWavy: Boolean,
    onSetWavy: (Boolean) -> Unit
) {
    Column(modifier = Modifier.testTag("card_slider_animation_settings")) {
        SliderStyleOptionCard(
            title = "Live Wavy Seekbar",
            subtitle = "Flowing neon sine waveform while playing",
            selected = isWavy,
            testTag = "slider_anim_option_wave",
            onClick = { onSetWavy(true) }
        )
        SliderStyleOptionCard(
            title = "Clean Flat Seekbar",
            subtitle = "Minimal linear progress line",
            selected = !isWavy,
            testTag = "slider_anim_option_flat",
            onClick = { onSetWavy(false) }
        )
    }
}

@Composable
private fun SliderStyleOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = NeonUiColors.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeonUiColors.InkSecondary)
            }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = AstralColors.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AstralColors.InkSecondary)
            }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = CassateColors.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CassateColors.InkSecondary)
            }
        }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = GlassmorfColors.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GlassmorfColors.InkSecondary)
            }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = GreenHiveColors.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GreenHiveColors.InkSecondary)
            }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 5.dp)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary
                    )
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeoLightColors.InkSecondary)
                }
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = NeoLightColors.AccentBlue)
                }
            }
        }
        return
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .springBounce(
                pressedScale = 0.97f,
                restingGlowAlpha = if (selected) 0.16f else 0.06f,
                pressedGlowAlpha = 0.44f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 12.dp
            )
            .testTag(testTag),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ClickAnimationSubScreen(
    enabled: Boolean,
    selectedStyle: ClickAnimationStyle,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectStyle: (ClickAnimationStyle) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lookandfeel_click_animation_subscreen")
    ) {
        SettingToggleCard(
            title = "Click Animation",
            subtitle = if (enabled) {
                "On • Active: ${selectedStyle.title}"
            } else {
                "Off • Turn on to reveal ${ClickAnimationStyle.entries.size} animation effects"
            },
            checked = enabled,
            onCheckedChange = onToggleEnabled,
            testTag = "switch_click_animation_master"
        )

        AnimatedVisibility(
            visible = enabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .testTag("click_animation_effects_list")
            ) {
                Text(
                    text = "ANIMATION EFFECTS (${ClickAnimationStyle.entries.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = when {
                        LocalIsAstralUi.current -> AstralColors.InkSecondary
                        LocalIsCassateUi.current -> CassateColors.InkSecondary
                        LocalIsGlassmorfUi.current -> GlassmorfColors.InkSecondary
                        LocalIsNeonUi.current -> NeonUiColors.InkSecondary
                        LocalIsGreenHive.current -> GreenHiveColors.InkSecondary
                        LocalIsNeoLight.current -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                ClickAnimationStyle.entries.forEach { style ->
                    val isSelected = style == selectedStyle
                    val (icon, accentColor) = when (style) {
                        ClickAnimationStyle.SPRING_BOUNCE -> Icons.Default.TouchApp to Color(0xFF06B6D4)
                        ClickAnimationStyle.NEON_PULSE_GLOW -> Icons.Default.AutoAwesome to Color(0xFFA855F7)
                        ClickAnimationStyle.JELLY_WOBBLE -> Icons.Default.Waves to Color(0xFFEC4899)
                        ClickAnimationStyle.PRESS_3D_DEPTH -> Icons.Default.Layers to Color(0xFF3B82F6)
                        ClickAnimationStyle.ELASTIC_POP -> Icons.Default.Bolt to Color(0xFF10B981)
                        ClickAnimationStyle.TILT_SWING -> Icons.Default.Refresh to Color(0xFFF59E0B)
                    }

                    CompositionLocalProvider(
                        LocalSpringBounceEnabled provides true,
                        LocalClickAnimationStyle provides style
                    ) {
                        ClickAnimationOptionCard(
                            title = style.title,
                            subtitle = style.subtitle,
                            icon = icon,
                            accentColor = accentColor,
                            selected = isSelected,
                            testTag = "click_animation_option_${style.id}",
                            onClick = { onSelectStyle(style) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClickAnimationOptionCard(
    title: String,
    subtitle: String,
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
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isGlassmorf) {
                GlassmorfSquareIconBadge(
                    icon = icon,
                    contentDescription = title,
                    size = 46.dp,
                    isHighlighted = selected
                )
            } else if (isNeoLight) {
                NeoLightSquareIconBadge(
                    icon = icon,
                    contentDescription = title,
                    size = 46.dp,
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
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = titleColor
                )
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
                        .background(badgeCheckBg)
                        .then(
                            if (isGlassmorf) Modifier.border(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.70f), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = when {
                            isGlassmorf -> GlassmorfColors.CrystalCyan
                            isHive -> GreenHiveColors.DarkOliveInk
                            else -> Color.White
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(
                            1.5.dp,
                            subtitleColor.copy(alpha = 0.45f),
                            CircleShape
                        )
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
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.56f,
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
        isAstral -> {
            AstralControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.56f,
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
                    .padding(vertical = 5.dp)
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
        isGlassmorf -> {
            GlassmorfControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.56f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 22.dp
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
        isHive -> {
            GreenHiveControlBox(
                isHighlighted = selected,
                onClick = onClick,
                modifier = Modifier
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.56f,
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
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = NeoLightColors.LightBlueOutlineActive,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.18f else 0.08f,
                        pressedGlowAlpha = 0.50f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 22.dp
                    )
                    .testTag(testTag)
            ) {
                RowContent(
                    titleColor = if (selected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary,
                    subtitleColor = NeoLightColors.InkSecondary,
                    badgeCheckBg = NeoLightColors.AccentBlue
                )
            }
        }
        else -> {
            Card(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .springBounce(
                        shadowColor = accentColor,
                        pressedScale = 0.94f,
                        restingGlowAlpha = if (selected) 0.20f else 0.08f,
                        pressedGlowAlpha = 0.52f,
                        glowSpreadDp = 8.dp,
                        cornerRadiusDp = 16.dp
                    )
                    .testTag(testTag),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        accentColor.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                )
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

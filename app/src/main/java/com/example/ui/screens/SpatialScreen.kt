package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import com.example.ui.components.AppThemedFilterChip
import com.example.ui.components.appThemedSwitchColors
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.OrbitTelemetry
import com.example.audio.PlayerState
import kotlinx.coroutines.flow.StateFlow
import com.example.model.AutoRotateDirection
import com.example.model.DpsProfile
import com.example.model.LocalAppThemePalette
import com.example.model.Naasir3dPreset
import com.example.model.ReverbPreset
import com.example.model.SpatialEnvironment
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.NeoLightHierarchyCard
import com.example.ui.components.SpatialRadarVisualizer
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveControlBox
import com.example.ui.greenhive.GreenHiveHierarchyCard
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonFrostedControlBox
import com.example.ui.neon.NeonFrostedHierarchyCard
import com.example.ui.neon.NeonUiColors
import kotlin.math.roundToInt

enum class SpatialSubScreen {
    ROTATION_360,
    VIRTUALIZER,
    ACOUSTIC_ENVIRONMENT,
    EQUALIZER_13_BAND,
    DPS_EFFECTS,
    NAASIR_3D_AUDIO_EFFECT
}

@Composable
fun SpatialScreen(
    playerState: PlayerState,
    onNavigateBack: () -> Unit = {},
    onSetEqualizerEnabled: (Boolean) -> Unit = {},
    onSelectEqualizerPreset: (String) -> Unit = {},
    onSetEqualizerBandGain: (Int, Float) -> Unit = { _, _ -> },
    onSetEqualizerPreAmp: (Float) -> Unit = {},
    onSetEqualizerBassPunch: (Float) -> Unit = {},
    onSetEqualizerTrebleSparkle: (Float) -> Unit = {},
    onSetReverbMaster: (Boolean) -> Unit = {},
    onSetReverbWetDryMix: (Float) -> Unit = {},
    onSetReverbDecayTime: (Float) -> Unit = {},
    onSetReverbPreset: (ReverbPreset) -> Unit = {},
    onSetRotationMaster: (Boolean) -> Unit = {},
    onSetRotationSpeedMultiplier: (Float) -> Unit = {},
    onSetRotationDirection: (AutoRotateDirection) -> Unit = {},
    onSetVirtualizerMaster: (Boolean) -> Unit = {},
    onSetVirtualizerStrength: (Int) -> Unit = {},
    onSetVirtualizerMode: (String) -> Unit = {},
    onSetDpsMaster: (Boolean) -> Unit = {},
    onSetDpsProfile: (DpsProfile) -> Unit = {},
    onSetDpsBassBoost: (Int) -> Unit = {},
    onSetDpsClarity: (Int) -> Unit = {},
    onToggleAutoRotate: (Boolean) -> Unit = {},
    onSetAutoRotateSpeed: (Float) -> Unit = {},
    onSetDirection: (AutoRotateDirection) -> Unit = {},
    onSetStereoWidth: (Float) -> Unit = {},
    onToggleRandomRotation: (Boolean) -> Unit = {},
    onSetManualPan: (Float) -> Unit = {},
    onSetVirtualizer: (Boolean, Int) -> Unit = { _, _ -> },
    onSetBassBoost: (Boolean, Int) -> Unit = { _, _ -> },
    onSetEnvironment: (SpatialEnvironment) -> Unit = {},
    onSetSoundstageDistance: (String) -> Unit = {},
    onSetElevation: (String) -> Unit = {},
    onSetHeadShadow: (Boolean) -> Unit = {},
    onSetBinauralWidener: (Float) -> Unit = {},
    onSetDelayEnabled: (Boolean) -> Unit = {},
    onSetDelayTimeMs: (Int) -> Unit = {},
    onSetDelayFeedbackPercent: (Int) -> Unit = {},
    onSetDelayMixPercent: (Int) -> Unit = {},
    onSetNaasir3dEnabled: (Boolean) -> Unit = {},
    onSelectNaasir3dPreset: (Naasir3dPreset) -> Unit = {},
    onSetNaasir3dDamp: (Float) -> Unit = {},
    onSetNaasir3dFilter: (Float) -> Unit = {},
    onSetNaasir3dFade: (Float) -> Unit = {},
    onSetNaasir3dPreDelay: (Float) -> Unit = {},
    onSetNaasir3dPreDelayMix: (Float) -> Unit = {},
    onSetNaasir3dSize: (Float) -> Unit = {},
    onSetNaasir3dMix: (Float) -> Unit = {},
    onSaveNaasir3dSettings: () -> Unit = {},
    onResetNaasir3dDefaults: () -> Unit = {},
    initialSubScreen: SpatialSubScreen? = null,
    orbitTelemetryFlow: StateFlow<OrbitTelemetry>? = null,
    modifier: Modifier = Modifier
) {
    var activeSubScreen by remember { mutableStateOf<SpatialSubScreen?>(initialSubScreen) }

    LaunchedEffect(initialSubScreen) {
        activeSubScreen = initialSubScreen
    }

    if (activeSubScreen != null) {
        BackHandler { activeSubScreen = null }
    } else {
        BackHandler { onNavigateBack() }
    }

    val isNeoLight = LocalIsNeoLight.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
    ) {
        when (activeSubScreen) {
            null -> {
                SpatialMainDashboard(
                    playerState = playerState,
                    onNavigateBack = onNavigateBack,
                    onOpenSubScreen = { activeSubScreen = it }
                )
            }

            SpatialSubScreen.ROTATION_360 -> Rotation360SubScreen(
                enabled = playerState.autoRotateEnabled,
                speedMultiplier = playerState.rotationSpeedMultiplier,
                direction = playerState.autoRotateDirection,
                stereoWidth = playerState.stereoWidth,
                angleDegrees = playerState.currentAngleDegrees,
                panValue = playerState.currentPanValue,
                orbitTelemetryFlow = orbitTelemetryFlow,
                isPlaying = playerState.isPlaying,
                onToggle = onSetRotationMaster,
                onSpeedMultiplierChange = onSetRotationSpeedMultiplier,
                onDirectionChange = onSetRotationDirection,
                onBack = { activeSubScreen = null }
            )

            SpatialSubScreen.VIRTUALIZER -> VirtualizerSubScreen(
                enabled = playerState.virtualizerEnabled,
                strength = playerState.virtualizerStrength,
                mode = playerState.virtualizerMode,
                onToggle = onSetVirtualizerMaster,
                onStrengthChange = onSetVirtualizerStrength,
                onModeChange = onSetVirtualizerMode,
                onBack = { activeSubScreen = null }
            )

            SpatialSubScreen.ACOUSTIC_ENVIRONMENT -> AcousticEnvironmentSubScreen(
                enabled = playerState.reverbMasterEnabled,
                wetDryMix = playerState.reverbWetDryMix,
                decayTime = playerState.reverbDecayTime,
                selectedEnvironment = playerState.spatialEnvironment,
                onToggle = onSetReverbMaster,
                onWetDryMixChange = onSetReverbWetDryMix,
                onDecayTimeChange = onSetReverbDecayTime,
                onEnvironmentSelect = onSetEnvironment,
                onBack = { activeSubScreen = null }
            )

            SpatialSubScreen.EQUALIZER_13_BAND -> EqualizerScreen(
                equalizerState = playerState.equalizerState,
                onToggleEnabled = onSetEqualizerEnabled,
                onSelectPreset = onSelectEqualizerPreset,
                onSetBandGain = onSetEqualizerBandGain,
                onSetPreAmp = onSetEqualizerPreAmp,
                onSetBassPunch = onSetEqualizerBassPunch,
                onSetTrebleSparkle = onSetEqualizerTrebleSparkle
            )

            SpatialSubScreen.DPS_EFFECTS -> DpsEffectsSubScreen(
                enabled = playerState.dpsEnabled,
                profile = playerState.dpsProfile,
                bassBoost = playerState.dpsBassBoost,
                clarity = playerState.dpsClarity,
                onToggle = onSetDpsMaster,
                onProfileChange = onSetDpsProfile,
                onBassBoostChange = onSetDpsBassBoost,
                onClarityChange = onSetDpsClarity,
                onBack = { activeSubScreen = null }
            )

            SpatialSubScreen.NAASIR_3D_AUDIO_EFFECT -> Naasir3dAudioEffectScreen(
                state = playerState.naasir3dState,
                onToggleEnabled = onSetNaasir3dEnabled,
                onSelectPreset = onSelectNaasir3dPreset,
                onDampChange = onSetNaasir3dDamp,
                onFilterChange = onSetNaasir3dFilter,
                onFadeChange = onSetNaasir3dFade,
                onPreDelayChange = onSetNaasir3dPreDelay,
                onPreDelayMixChange = onSetNaasir3dPreDelayMix,
                onSizeChange = onSetNaasir3dSize,
                onMixChange = onSetNaasir3dMix,
                onSaveSettings = onSaveNaasir3dSettings,
                onResetDefaults = onResetNaasir3dDefaults,
                onNavigateToEqualizer = { activeSubScreen = SpatialSubScreen.EQUALIZER_13_BAND },
                onNavigateToKnobs = { activeSubScreen = SpatialSubScreen.ROTATION_360 },
                onBackClick = { activeSubScreen = null }
            )
        }
    }
}

@Composable
private fun SpatialMainDashboard(
    playerState: PlayerState,
    onNavigateBack: () -> Unit,
    onOpenSubScreen: (SpatialSubScreen) -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("spatial_main_dashboard")
    ) {
        // Clean header: Back arrow + "3D Effects"
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("spatial_dashboard_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "3D Effects",
                style = MaterialTheme.typography.titleLarge,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Top Engine Status Pill Card
        val statusContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildString {
                            append(if (playerState.isOboeExclusiveMode) "Oboe Exclusive" else "AAudio Stream")
                            if (playerState.isMixerBypassed) append(" • Mixer Bypassed")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF059669)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = buildString {
                        append(if (playerState.is64BitAudioEngine) "Pure 64-Bit Float" else "32-Bit PCM")
                        if (playerState.isDvcEnabled) append(" • DVC")
                        if (playerState.isBitPerfectOutput) append(" • Bit-Perfect")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        if (isNeoLight) {
            NeoLightControlBox { statusContent() }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                statusContent()
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SpatialCategoryCard(
            title = "Naasir 3D Audio Effect",
            subtitle = "Pro Studio Reverb, Echo & 3D Spatial Acoustic Engine",
            icon = Icons.Default.SurroundSound,
            accentColor = Color(0xFF1D4ED8),
            testTag = "spatial_card_naasir3d",
            onClick = { onOpenSubScreen(SpatialSubScreen.NAASIR_3D_AUDIO_EFFECT) }
        )

        SpatialCategoryCard(
            title = "13-Band Equalizer",
            subtitle = "Precision frequency curves & 13 fader bands",
            icon = Icons.Default.GraphicEq,
            accentColor = Color(0xFF0284C7),
            testTag = "spatial_card_equalizer",
            onClick = { onOpenSubScreen(SpatialSubScreen.EQUALIZER_13_BAND) }
        )

        SpatialCategoryCard(
            title = "Acoustic Environment",
            subtitle = "Simulate room acoustics and reverb types",
            icon = Icons.Default.SurroundSound,
            accentColor = Color(0xFF059669),
            testTag = "spatial_card_acoustic",
            onClick = { onOpenSubScreen(SpatialSubScreen.ACOUSTIC_ENVIRONMENT) }
        )

        SpatialCategoryCard(
            title = "3D 360° Rotation",
            subtitle = "Dynamic spatialized audio rotation control",
            icon = Icons.Default.Sync,
            accentColor = Color(0xFF9333EA),
            testTag = "spatial_card_rotation",
            onClick = { onOpenSubScreen(SpatialSubScreen.ROTATION_360) }
        )

        SpatialCategoryCard(
            title = "3D Virtualizer",
            subtitle = "Expand stereo field for immersive surround sound",
            icon = Icons.Default.Waves,
            accentColor = Color(0xFF0284C7),
            testTag = "spatial_card_virtualizer",
            onClick = { onOpenSubScreen(SpatialSubScreen.VIRTUALIZER) }
        )

        SpatialCategoryCard(
            title = "DPS Effects",
            subtitle = "Digital Power Station audio enhancement",
            icon = Icons.Default.Bolt,
            accentColor = Color(0xFFD97706),
            testTag = "spatial_card_dps",
            onClick = { onOpenSubScreen(SpatialSubScreen.DPS_EFFECTS) }
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SpatialCategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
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
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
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
private fun MasterSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(
            isHighlighted = checked,
            modifier = Modifier.testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonUiColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeonUiColors.InkSecondary)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = appThemedSwitchColors(activeColorOverride = accentColor)
                )
            }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(
            isHighlighted = checked,
            modifier = Modifier.testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GreenHiveColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GreenHiveColors.InkSecondary)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = appThemedSwitchColors(activeColorOverride = accentColor)
                )
            }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(
            isHighlighted = checked,
            modifier = Modifier.testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeoLightColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NeoLightColors.InkSecondary)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = appThemedSwitchColors(activeColorOverride = accentColor)
                )
            }
        }
        return
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = appThemedSwitchColors(activeColorOverride = accentColor)
            )
        }
    }
}

@Composable
private fun Rotation360SubScreen(
    enabled: Boolean,
    speedMultiplier: Float,
    direction: AutoRotateDirection,
    stereoWidth: Float,
    angleDegrees: Float,
    panValue: Float,
    orbitTelemetryFlow: StateFlow<OrbitTelemetry>? = null,
    isPlaying: Boolean,
    onToggle: (Boolean) -> Unit,
    onSpeedMultiplierChange: (Float) -> Unit,
    onDirectionChange: (AutoRotateDirection) -> Unit,
    onBack: () -> Unit
) {
    val liveOrbit = orbitTelemetryFlow?.collectAsStateWithLifecycle()?.value
    val effectiveAngle = liveOrbit?.angleDegrees ?: angleDegrees
    val effectivePan = liveOrbit?.panValue ?: panValue
    val palette = LocalAppThemePalette.current
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("rotation_360_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("rotation_back_button")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                "3D 360° Rotation",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        SpatialRadarVisualizer(
            angleDegrees = effectiveAngle,
            panValue = effectivePan,
            isRotating = enabled,
            isPlaying = isPlaying,
            direction = direction
        )
        Spacer(modifier = Modifier.height(14.dp))
        MasterSwitchCard(
            title = "360° Orbital Panning",
            subtitle = "Continuous binaural surround orbit",
            checked = enabled,
            accentColor = palette.primaryAccent,
            onCheckedChange = onToggle,
            testTag = "rotation_master_switch"
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Rotation Speed: ${String.format("%.1fx", speedMultiplier)}",
            fontWeight = FontWeight.SemiBold,
            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
        )
        Slider(
            value = speedMultiplier,
            onValueChange = onSpeedMultiplierChange,
            valueRange = 0.2f..4.0f,
            modifier = Modifier.testTag("rotation_speed_slider")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Orbit Direction",
            fontWeight = FontWeight.SemiBold,
            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AutoRotateDirection.entries.forEach { dir ->
                DirectionOptionCard(
                    title = dir.displayName,
                    selected = direction == dir,
                    enabled = enabled,
                    accentColor = palette.primaryAccent,
                    modifier = Modifier.weight(1f),
                    onClick = { onDirectionChange(dir) }
                )
            }
        }
    }
}

@Composable
private fun DirectionOptionCard(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NeonUiColors.PurpleNeon else NeonUiColors.InkPrimary
                )
            }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary
                )
            }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(
            isHighlighted = selected,
            onClick = onClick,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary
                )
            }
        }
        return
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun VirtualizerSubScreen(
    enabled: Boolean,
    strength: Int,
    mode: String,
    onToggle: (Boolean) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onModeChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("virtualizer_sub_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("virtualizer_back_button")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                "3D Virtualizer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        MasterSwitchCard(
            title = "Hardware Virtualizer",
            subtitle = "Widens stereo soundstage & headphone depth",
            checked = enabled,
            accentColor = Color(0xFF0284C7),
            onCheckedChange = onToggle,
            testTag = "virtualizer_master_switch"
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Strength: ${strength / 10}%",
            fontWeight = FontWeight.SemiBold,
            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
        )
        Slider(
            value = strength.toFloat(),
            onValueChange = { onStrengthChange(it.roundToInt()) },
            valueRange = 0f..1000f,
            modifier = Modifier.testTag("virtualizer_strength_slider")
        )
        Spacer(modifier = Modifier.height(12.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Headphones", "External Speakers").forEach { option ->
                AppThemedFilterChip(
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}

@Composable
private fun AcousticEnvironmentSubScreen(
    enabled: Boolean,
    wetDryMix: Float,
    decayTime: Float,
    selectedEnvironment: SpatialEnvironment,
    onToggle: (Boolean) -> Unit,
    onWetDryMixChange: (Float) -> Unit,
    onDecayTimeChange: (Float) -> Unit,
    onEnvironmentSelect: (SpatialEnvironment) -> Unit,
    onBack: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("acoustic_environment_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("acoustic_back_button")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                "Acoustic Environment",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        MasterSwitchCard(
            title = "Room Reverb Engine",
            subtitle = selectedEnvironment.description,
            checked = enabled,
            accentColor = Color(0xFF059669),
            onCheckedChange = onToggle,
            testTag = "acoustic_master_switch"
        )
        Spacer(modifier = Modifier.height(12.dp))
        val reverbContent: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Wet/Dry Mix: ${(wetDryMix * 100).roundToInt()}%",
                    fontWeight = FontWeight.SemiBold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = wetDryMix,
                    onValueChange = onWetDryMixChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("acoustic_strength_slider")
                )
            }
        }
        if (isNeoLight) {
            NeoLightControlBox(modifier = Modifier.testTag("acoustic_reverb_strength_card")) {
                reverbContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("acoustic_reverb_strength_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                reverbContent()
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        SpatialEnvironment.entries.forEach { env ->
            val isEnvSelected = selectedEnvironment == env
            if (isNeoLight) {
                NeoLightControlBox(
                    isHighlighted = isEnvSelected,
                    onClick = { onEnvironmentSelect(env) },
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                env.displayName,
                                fontWeight = FontWeight.Bold,
                                color = if (isEnvSelected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary
                            )
                            Text(
                                env.decayLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeoLightColors.InkSecondary
                            )
                        }
                    }
                }
            } else {
                Card(
                    onClick = { onEnvironmentSelect(env) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isEnvSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(env.displayName, fontWeight = FontWeight.Bold)
                        Text(env.decayLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DpsEffectsSubScreen(
    enabled: Boolean,
    profile: DpsProfile,
    bassBoost: Int,
    clarity: Int,
    onToggle: (Boolean) -> Unit,
    onProfileChange: (DpsProfile) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onClarityChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("dps_effects_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("dps_back_button")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                "DPS Effects",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) Color(0xFF10B981).copy(alpha = 0.15f) else if (isNeoLight) NeoLightColors.IconBoxBackground else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.testTag("dps_active_status_badge")
        ) {
            Text(
                text = if (enabled) "DPS Active • ${profile.displayName}" else "DPS Bypassed",
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color(0xFF10B981) else if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        MasterSwitchCard(
            title = "Dynamic Processing System",
            subtitle = profile.statusDescription,
            checked = enabled,
            accentColor = Color(0xFFD97706),
            onCheckedChange = onToggle,
            testTag = "dps_master_switch"
        )
        Spacer(modifier = Modifier.height(12.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DpsProfile.entries.forEach { p ->
                AppThemedFilterChip(
                    selected = profile == p,
                    onClick = { onProfileChange(p) },
                    label = { Text(p.displayName) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Sub-Bass Boost: $bassBoost%",
            fontWeight = FontWeight.SemiBold,
            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
        )
        Slider(value = bassBoost.toFloat(), onValueChange = { onBassBoostChange(it.roundToInt()) }, valueRange = 0f..100f)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Vocal & High Clarity: $clarity%",
            fontWeight = FontWeight.SemiBold,
            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
        )
        Slider(value = clarity.toFloat(), onValueChange = { onClarityChange(it.roundToInt()) }, valueRange = 0f..100f)
    }
}

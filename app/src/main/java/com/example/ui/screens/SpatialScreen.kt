package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.OrbitTelemetry
import com.example.audio.PlayerState
import com.example.model.AcousticSpace
import com.example.model.AudioFxState
import com.example.model.AutoRotateDirection
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.LocalAppThemePalette
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralControlBox
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateColors
import com.example.ui.cassate.CassateControlBox
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.components.AppThemedSwitch
import com.example.ui.components.IconButton
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.SpatialRadarVisualizer
import com.example.ui.components.Text
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveControlBox
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonFrostedControlBox
import com.example.ui.neon.NeonUiColors
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SpatialSubScreen(val title: String) {
    STUDIO_3D("3D FX"),
    EQUALIZER_10("10-Band EQ"),
    ROTATION_360("360° Orbit")
}

@Composable
fun SpatialScreen(
    playerState: PlayerState,
    onNavigateBack: () -> Unit = {},
    onSetRotationMaster: (Boolean) -> Unit = {},
    onSetRotationSpeedMultiplier: (Float) -> Unit = {},
    onSetRotationDirection: (AutoRotateDirection) -> Unit = {},
    onToggleAutoRotate: (Boolean) -> Unit = {},
    onSetAutoRotateSpeed: (Float) -> Unit = {},
    onSetDirection: (AutoRotateDirection) -> Unit = {},
    onSetStereoWidth: (Float) -> Unit = {},
    onToggleRandomRotation: (Boolean) -> Unit = {},
    onSetManualPan: (Float) -> Unit = {},
    onSetFxEnabled: (Boolean) -> Unit = {},
    onSelectAcousticSpace: (AcousticSpace) -> Unit = {},
    onSetFxStereoExpand: (Float) -> Unit = {},
    onSetFxReverbMix: (Float) -> Unit = {},
    onSetFxOrbitIntensity: (Float) -> Unit = {},
    onSetFxEchoMix: (Float) -> Unit = {},
    onSetFxAquaDepth: (Float) -> Unit = {},
    onSetFxPreampDb: (Float) -> Unit = {},
    onSetFxBassDb: (Float) -> Unit = {},
    onSetFxTrebleDb: (Float) -> Unit = {},
    onSetFxLimiterEnabled: (Boolean) -> Unit = {},
    onSelectEqPreset: (EqPreset) -> Unit = {},
    onSetEqBandGain: (Int, Float) -> Unit = { _, _ -> },
    onResetAudioFx: () -> Unit = {},
    initialSubScreen: SpatialSubScreen? = null,
    orbitTelemetryFlow: StateFlow<OrbitTelemetry>? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val isNeoLight = LocalIsNeoLight.current
    val palette = LocalAppThemePalette.current
    val inkPrimary = resolveInkPrimary()
    val inkSecondary = resolveInkSecondary()
    val accentColor = resolveAccentColor(palette.primaryAccent)
    val fx = playerState.audioFx

    var activeTab by remember(initialSubScreen) {
        mutableStateOf(initialSubScreen ?: SpatialSubScreen.STUDIO_3D)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 96.dp)
        ) {
            // Top bar with Back, Title & Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("rotation_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = inkPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "3D Audio & DSP Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (fx.enabled) fx.space.description else "Bypassed — clean original output",
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onResetAudioFx,
                    modifier = Modifier.testTag("fx_reset_button")
                ) {
                    Icon(
                        Icons.Default.RestartAlt,
                        contentDescription = "Reset FX & EQ",
                        tint = inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode Switcher Pills (3D FX | 10-Band EQ | 360° Orbit)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpatialSubScreen.entries.forEach { tab ->
                    DirectionOptionCard(
                        title = tab.title,
                        selected = activeTab == tab,
                        enabled = true,
                        accentColor = accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("spatial_tab_${tab.name.lowercase()}"),
                        compact = true,
                        onClick = { activeTab = tab }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (activeTab) {
                SpatialSubScreen.STUDIO_3D -> {
                    Studio3DFxContent(
                        fx = fx,
                        accentColor = accentColor,
                        inkPrimary = inkPrimary,
                        inkSecondary = inkSecondary,
                        onSetFxEnabled = onSetFxEnabled,
                        onSelectAcousticSpace = onSelectAcousticSpace,
                        onSetFxStereoExpand = onSetFxStereoExpand,
                        onSetFxReverbMix = onSetFxReverbMix,
                        onSetFxOrbitIntensity = onSetFxOrbitIntensity,
                        onSetFxEchoMix = onSetFxEchoMix,
                        onSetFxAquaDepth = onSetFxAquaDepth,
                        onSetFxPreampDb = onSetFxPreampDb,
                        onSetFxBassDb = onSetFxBassDb,
                        onSetFxTrebleDb = onSetFxTrebleDb,
                        onSetFxLimiterEnabled = onSetFxLimiterEnabled
                    )
                }

                SpatialSubScreen.EQUALIZER_10 -> {
                    Equalizer10BandContent(
                        fx = fx,
                        accentColor = accentColor,
                        inkPrimary = inkPrimary,
                        inkSecondary = inkSecondary,
                        onSetFxEnabled = onSetFxEnabled,
                        onSelectEqPreset = onSelectEqPreset,
                        onSetEqBandGain = onSetEqBandGain,
                        onResetAudioFx = onResetAudioFx
                    )
                }

                SpatialSubScreen.ROTATION_360 -> {
                    Rotation360Content(
                        enabled = playerState.autoRotateEnabled,
                        speedMultiplier = playerState.rotationSpeedMultiplier,
                        direction = playerState.autoRotateDirection,
                        angleDegrees = playerState.currentAngleDegrees,
                        panValue = playerState.currentPanValue,
                        orbitTelemetryFlow = orbitTelemetryFlow,
                        isPlaying = playerState.isPlaying,
                        accentColor = accentColor,
                        inkPrimary = inkPrimary,
                        onToggle = onSetRotationMaster,
                        onSpeedMultiplierChange = onSetRotationSpeedMultiplier,
                        onDirectionChange = onSetRotationDirection
                    )
                }
            }
        }
    }
}

@Composable
private fun Studio3DFxContent(
    fx: AudioFxState,
    accentColor: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    onSetFxEnabled: (Boolean) -> Unit,
    onSelectAcousticSpace: (AcousticSpace) -> Unit,
    onSetFxStereoExpand: (Float) -> Unit,
    onSetFxReverbMix: (Float) -> Unit,
    onSetFxOrbitIntensity: (Float) -> Unit,
    onSetFxEchoMix: (Float) -> Unit,
    onSetFxAquaDepth: (Float) -> Unit,
    onSetFxPreampDb: (Float) -> Unit,
    onSetFxBassDb: (Float) -> Unit,
    onSetFxTrebleDb: (Float) -> Unit,
    onSetFxLimiterEnabled: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.testTag("studio_3d_fx_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MasterSwitchCard(
            title = "3D Audio DSP Engine",
            subtitle = if (fx.enabled) "Active: ${fx.space.displayName}" else "Tap to enable spatial acoustics & EQ",
            checked = fx.enabled,
            accentColor = accentColor,
            onCheckedChange = onSetFxEnabled,
            testTag = "fx_master_switch"
        )

        // 12 Acoustic Environments (3x4 grid)
        Text(
            text = "Acoustic Environments",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = inkSecondary
        )
        val rows = remember { AcousticSpace.entries.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowSpaces ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSpaces.forEach { space ->
                        val isSelected = if (space == AcousticSpace.OFF) {
                            !fx.enabled
                        } else {
                            fx.enabled && fx.space == space
                        }
                        DirectionOptionCard(
                            title = space.shortName,
                            selected = isSelected,
                            enabled = true,
                            accentColor = accentColor,
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fx_space_${space.name.lowercase()}"),
                            onClick = { onSelectAcousticSpace(space) }
                        )
                    }
                    repeat(3 - rowSpaces.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Spatial FX Sliders Card
        ThemedSectionCard(highlighted = fx.enabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Spatial & Liquid Effects",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = inkSecondary
                )
                FxSliderRow(
                    label = "Stereo Expand (3D Width)",
                    valueText = "${fx.stereoExpand.roundToInt()}%",
                    value = fx.stereoExpand,
                    valueRange = 0f..200f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxStereoExpand
                )
                FxSliderRow(
                    label = "Space / Reverb Mix",
                    valueText = "${fx.reverbMix.roundToInt()}%",
                    value = fx.reverbMix,
                    valueRange = 0f..100f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxReverbMix
                )
                FxSliderRow(
                    label = "3D Orbit (8D Auto-Pan)",
                    valueText = "${fx.orbitIntensity.roundToInt()}%",
                    value = fx.orbitIntensity,
                    valueRange = 0f..100f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxOrbitIntensity
                )
                FxSliderRow(
                    label = "Echo / Reflections Delay",
                    valueText = "${fx.echoMix.roundToInt()}%",
                    value = fx.echoMix,
                    valueRange = 0f..80f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxEchoMix
                )
                FxSliderRow(
                    label = "Aqua Filter / Wave Depth",
                    valueText = "${fx.aquaDepth.roundToInt()}%",
                    value = fx.aquaDepth,
                    valueRange = 0f..100f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxAquaDepth
                )
            }
        }

        // Poweramp Tone & Output Limiter Card
        ThemedSectionCard(highlighted = fx.enabled && fx.limiterEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Poweramp Tone & Output",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    DirectionOptionCard(
                        title = if (fx.limiterEnabled) "Limiter ON" else "Limiter OFF",
                        selected = fx.limiterEnabled,
                        enabled = true,
                        accentColor = accentColor,
                        compact = true,
                        modifier = Modifier
                            .width(108.dp)
                            .testTag("fx_limiter_toggle"),
                        onClick = { onSetFxLimiterEnabled(!fx.limiterEnabled) }
                    )
                }

                FxSliderRow(
                    label = "Preamp",
                    valueText = formatDb(fx.preampDb),
                    value = fx.preampDb,
                    valueRange = -12f..12f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxPreampDb
                )
                FxSliderRow(
                    label = "Bass",
                    valueText = formatDb(fx.bassDb),
                    value = fx.bassDb,
                    valueRange = -12f..12f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxBassDb
                )
                FxSliderRow(
                    label = "Treble",
                    valueText = formatDb(fx.trebleDb),
                    value = fx.trebleDb,
                    valueRange = -12f..12f,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onValueChange = onSetFxTrebleDb
                )
            }
        }
    }
}

@Composable
private fun Equalizer10BandContent(
    fx: AudioFxState,
    accentColor: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    onSetFxEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onSetEqBandGain: (Int, Float) -> Unit,
    onResetAudioFx: () -> Unit
) {
    Column(
        modifier = Modifier.testTag("eq_10_band_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MasterSwitchCard(
            title = "10-Band Equalizer",
            subtitle = "Preset: ${fx.eqPreset.displayName}",
            checked = fx.enabled,
            accentColor = accentColor,
            onCheckedChange = onSetFxEnabled,
            testTag = "eq_master_switch"
        )

        // Preset selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqPreset.selectablePresets.forEach { preset ->
                val selected = fx.eqPreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) accentColor.copy(alpha = 0.22f)
                            else inkPrimary.copy(alpha = 0.06f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) accentColor else inkSecondary.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectEqPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("eq_preset_${preset.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.displayName,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) accentColor else inkPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // Vertical 10-band fader bank
        ThemedSectionCard(highlighted = fx.enabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until 10) {
                        val db = fx.eqBandsDb.getOrElse(i) { 0f }
                        Column(
                            modifier = Modifier.width(34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatDbCompact(db),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (abs(db) > 0.25f && fx.enabled) accentColor else inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            VerticalEqSlider(
                                value = db,
                                valueRange = -12f..12f,
                                accentColor = accentColor,
                                onValueChange = { next -> onSetEqBandGain(i, next) },
                                modifier = Modifier.testTag("eq_band_$i")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = EQ_BAND_LABELS[i],
                                fontSize = 10.sp,
                                color = inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Range: -12 dB to +12 dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = inkSecondary
                    )
                    Text(
                        text = "Reset Flat",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onResetAudioFx)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Rotation360Content(
    enabled: Boolean,
    speedMultiplier: Float,
    direction: AutoRotateDirection,
    angleDegrees: Float,
    panValue: Float,
    orbitTelemetryFlow: StateFlow<OrbitTelemetry>? = null,
    isPlaying: Boolean,
    accentColor: Color,
    inkPrimary: Color,
    onToggle: (Boolean) -> Unit,
    onSpeedMultiplierChange: (Float) -> Unit,
    onDirectionChange: (AutoRotateDirection) -> Unit
) {
    val liveOrbit = orbitTelemetryFlow?.collectAsStateWithLifecycle()?.value
    val effectiveAngle = liveOrbit?.angleDegrees ?: angleDegrees
    val effectivePan = liveOrbit?.panValue ?: panValue

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rotation_360_screen")
    ) {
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
            accentColor = accentColor,
            onCheckedChange = onToggle,
            testTag = "rotation_master_switch"
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Rotation Speed: ${String.format("%.1fx", speedMultiplier)}",
            fontWeight = FontWeight.SemiBold,
            color = inkPrimary
        )
        Slider(
            value = speedMultiplier,
            onValueChange = onSpeedMultiplierChange,
            valueRange = 0.2f..4.0f,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            ),
            modifier = Modifier.testTag("rotation_speed_slider")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Orbit Direction",
            fontWeight = FontWeight.SemiBold,
            color = inkPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AutoRotateDirection.entries.forEach { dir ->
                DirectionOptionCard(
                    title = dir.displayName,
                    selected = direction == dir,
                    enabled = enabled,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onDirectionChange(dir) }
                )
            }
        }
    }
}

@Composable
private fun FxSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = inkSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = inkPrimary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
private fun VerticalEqSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = accentColor,
            activeTrackColor = accentColor
        ),
        modifier = modifier
            .graphicsLayer {
                rotationZ = 270f
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = constraints.minHeight,
                        maxWidth = constraints.maxHeight,
                        minHeight = constraints.minWidth,
                        maxHeight = constraints.maxWidth
                    )
                )
                layout(placeable.height, placeable.width) {
                    placeable.place(-placeable.width, 0)
                }
            }
            .width(156.dp)
            .height(32.dp)
    )
}

@Composable
private fun ThemedSectionCard(
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(isHighlighted = highlighted, modifier = modifier) { content() }
        return
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        content()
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
    val inkPrimary = resolveInkPrimary()
    val inkSecondary = resolveInkSecondary()
    ThemedSectionCard(
        highlighted = checked,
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
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = inkSecondary)
            }
            AppThemedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                activeColorOverride = accentColor
            )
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
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val padH = if (compact) 10.dp else 14.dp
    val padV = if (compact) 9.dp else 14.dp
    val fontSize = if (compact) 12.sp else 14.sp

    val selectedTextColor = when {
        LocalIsNeonUi.current -> NeonUiColors.PurpleNeon
        LocalIsGlassmorfUi.current -> GlassmorfColors.LuminousLilac
        LocalIsAstralUi.current -> AstralColors.NeonPink
        LocalIsCassateUi.current -> CassateColors.AmberGlow
        LocalIsGreenHive.current -> GreenHiveColors.AcidLime
        LocalIsNeoLight.current -> NeoLightColors.AccentBlue
        else -> accentColor
    }
    val normalTextColor = resolveInkPrimary()

    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .padding(horizontal = padH, vertical = padV),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = fontSize,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) selectedTextColor else normalTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }

    if (LocalIsNeonUi.current) {
        NeonFrostedControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    if (LocalIsGreenHive.current) {
        GreenHiveControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    if (LocalIsNeoLight.current) {
        NeoLightControlBox(isHighlighted = selected, onClick = onClick, modifier = modifier) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
        }
        return
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        inner()
    }
}

@Composable
private fun resolveInkPrimary(): Color = when {
    LocalIsNeonUi.current -> NeonUiColors.InkPrimary
    LocalIsGlassmorfUi.current -> GlassmorfColors.InkPrimary
    LocalIsAstralUi.current -> AstralColors.InkPrimary
    LocalIsCassateUi.current -> CassateColors.InkPrimary
    LocalIsGreenHive.current -> GreenHiveColors.InkPrimary
    LocalIsNeoLight.current -> NeoLightColors.InkPrimary
    else -> MaterialTheme.colorScheme.onBackground
}

@Composable
private fun resolveInkSecondary(): Color = when {
    LocalIsNeonUi.current -> NeonUiColors.InkSecondary
    LocalIsGlassmorfUi.current -> GlassmorfColors.InkSecondary
    LocalIsAstralUi.current -> AstralColors.InkSecondary
    LocalIsCassateUi.current -> CassateColors.InkSecondary
    LocalIsGreenHive.current -> GreenHiveColors.InkSecondary
    LocalIsNeoLight.current -> NeoLightColors.InkSecondary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun resolveAccentColor(defaultAccent: Color): Color = when {
    LocalIsNeonUi.current -> NeonUiColors.PurpleNeon
    LocalIsGlassmorfUi.current -> GlassmorfColors.LuminousLilac
    LocalIsAstralUi.current -> AstralColors.NeonPink
    LocalIsCassateUi.current -> CassateColors.AmberGlow
    LocalIsGreenHive.current -> GreenHiveColors.AcidLime
    LocalIsNeoLight.current -> NeoLightColors.AccentBlue
    else -> defaultAccent
}

private fun formatDb(db: Float): String {
    val rounded = (db * 2f).roundToInt() / 2f
    val prefix = if (rounded > 0f) "+" else ""
    return if (rounded % 1f == 0f) {
        "$prefix${rounded.toInt()} dB"
    } else {
        "$prefix${String.format("%.1f", rounded)} dB"
    }
}

private fun formatDbCompact(db: Float): String {
    val rounded = db.roundToInt()
    return if (rounded > 0) "+$rounded" else "$rounded"
}

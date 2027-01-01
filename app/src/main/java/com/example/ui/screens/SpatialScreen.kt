package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.OrbitTelemetry
import com.example.audio.PlayerState
import com.example.model.AutoRotateDirection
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

enum class SpatialSubScreen {
    ROTATION_360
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
    initialSubScreen: SpatialSubScreen? = null,
    orbitTelemetryFlow: StateFlow<OrbitTelemetry>? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val isNeoLight = LocalIsNeoLight.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
    ) {
        Rotation360SubScreen(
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
            onBack = onNavigateBack
        )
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
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
                )
            }
        }
        return
    }
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(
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
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GlassmorfColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GlassmorfColors.InkSecondary)
                }
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
                )
            }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(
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
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AstralColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AstralColors.InkSecondary)
                }
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
                )
            }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(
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
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CassateColors.InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CassateColors.InkSecondary)
                }
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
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
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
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
                AppThemedSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColorOverride = accentColor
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
            AppThemedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                activeColorOverride = accentColor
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
    if (LocalIsGlassmorfUi.current) {
        GlassmorfControlBox(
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
                    color = if (selected) GlassmorfColors.LuminousLilac else GlassmorfColors.InkPrimary
                )
            }
        }
        return
    }
    if (LocalIsAstralUi.current) {
        AstralControlBox(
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
                    color = if (selected) AstralColors.NeonPink else AstralColors.InkPrimary
                )
            }
        }
        return
    }
    if (LocalIsCassateUi.current) {
        CassateControlBox(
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
                    color = if (selected) CassateColors.AmberGlow else CassateColors.InkPrimary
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

package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Naasir3dAudioState
import com.example.model.Naasir3dPreset
import com.example.model.ReverbPreset
import com.example.model.reverbPresets
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Screen 3: "Naasir 3D Audio Effect"
 * Matches the user's uploaded screenshots with high fidelity:
 * - Top tab switcher: [Equalizer], [Knobs], [(O) Spatial/Reverb]
 * - 6 rotary dials: Damp, Filter, Fade, Pre-Delay, Pre-Delay Mix, Size
 * - 4 pill action buttons: Reverb, [Preset Name], Save, Reset
 * - Large bottom Mix dial
 * - 8-Preset popup dialog matching Screenshot 1
 */
@Composable
fun Naasir3dAudioEffectScreen(
    state: Naasir3dAudioState = Naasir3dAudioState(),
    onToggleEnabled: (Boolean) -> Unit = {},
    onSelectPreset: (Naasir3dPreset) -> Unit = {},
    onDampChange: (Float) -> Unit = {},
    onFilterChange: (Float) -> Unit = {},
    onFadeChange: (Float) -> Unit = {},
    onPreDelayChange: (Float) -> Unit = {},
    onPreDelayMixChange: (Float) -> Unit = {},
    onSizeChange: (Float) -> Unit = {},
    onMixChange: (Float) -> Unit = {},
    onSaveSettings: () -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onNavigateToEqualizer: () -> Unit = {},
    onNavigateToKnobs: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var showPresetDialog by remember { mutableStateOf(false) }

    val isNeoLight = LocalIsNeoLight.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardBg = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface
    val activeArcTrackColor = if (isNeoLight) NeoLightColors.LightBlueOutline.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    // Preset Dialog
    if (showPresetDialog) {
        NaasirPresetDialog(
            currentPreset = state.selectedPreset,
            onSelectPreset = { preset ->
                onSelectPreset(preset)
                showPresetDialog = false
            },
            onDismiss = { showPresetDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush)
                else Modifier.background(bgColor)
            )
            .testTag("screen_naasir_3d_audio_effect")
    ) {
        // --- TOP BAR: BACK ARROW & 3-SEGMENT ICON TAB SWITCHER ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("naasir_3d_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
            }

            // Segmented Top Tab Switcher
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = androidx.compose.foundation.BorderStroke(
                    if (isNeoLight) 1.25.dp else 1.dp,
                    if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Tab 1: Equalizer Icon
                    IconButton(
                        onClick = onNavigateToEqualizer,
                        modifier = Modifier.testTag("tab_equalizer")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Equalizer",
                            tint = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Tab 2: Knobs/Tone Icon
                    IconButton(
                        onClick = onNavigateToKnobs,
                        modifier = Modifier.testTag("tab_knobs")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Tone Knobs",
                            tint = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Tab 3: Active Spatial / Surround Glyph (O)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                if (isNeoLight) NeoLightColors.IconBoxSelectedBackground else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                CircleShape
                            )
                            .border(
                                1.dp,
                                if (isNeoLight) NeoLightColors.LightBlueOutlineActive else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                CircleShape
                            )
                            .testTag("tab_spatial_active"),
                        contentAlignment = Alignment.Center
                    ) {
                        SpatialSurroundGlyph(
                            color = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                            glyphSize = 22.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(44.dp))
        }

        // --- SCROLLABLE KNOBS & CONTROLS CONTAINER ---
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // --- ROW 1 OF ROTARY KNOBS: Damp, Filter, Fade ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob(
                    value = state.damp,
                    label = "Damp",
                    arcColor = getPowerampArcColor(state.damp, activeArcTrackColor),
                    onValueChange = onDampChange,
                    testTag = "knob_damp"
                )

                RotaryKnob(
                    value = state.filter,
                    label = "Filter",
                    arcColor = getPowerampArcColor(state.filter, activeArcTrackColor),
                    onValueChange = onFilterChange,
                    testTag = "knob_filter"
                )

                RotaryKnob(
                    value = state.fade,
                    label = "Fade",
                    arcColor = getPowerampArcColor(state.fade, activeArcTrackColor),
                    onValueChange = onFadeChange,
                    testTag = "knob_fade"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- ROW 2 OF ROTARY KNOBS: Pre-Delay, Pre-Delay Mix, Size ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob(
                    value = state.preDelay,
                    label = "Pre-Delay",
                    arcColor = getPowerampArcColor(state.preDelay, activeArcTrackColor),
                    onValueChange = onPreDelayChange,
                    testTag = "knob_pre_delay"
                )

                RotaryKnob(
                    value = state.preDelayMix,
                    label = "Pre-Delay Mix",
                    arcColor = getPowerampArcColor(state.preDelayMix, activeArcTrackColor),
                    onValueChange = onPreDelayMixChange,
                    testTag = "knob_pre_delay_mix"
                )

                RotaryKnob(
                    value = state.size,
                    label = "Size",
                    arcColor = getPowerampArcColor(state.size, activeArcTrackColor),
                    onValueChange = onSizeChange,
                    testTag = "knob_size"
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // --- ACTION BUTTONS ROW: Reverb | [Preset Name] | Save | Reset ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reverb Toggle Button
                PillActionButton(
                    text = "Reverb",
                    isActive = state.isEnabled,
                    testTag = "btn_toggle_reverb",
                    onClick = { onToggleEnabled(!state.isEnabled) }
                )

                // Preset Name Button (Clicking opens preset modal)
                PillActionButton(
                    text = state.selectedPreset.displayName,
                    isActive = true,
                    isDropdownStyle = true,
                    testTag = "btn_open_preset_modal",
                    onClick = { showPresetDialog = true }
                )

                // Save Button
                PillActionButton(
                    text = "Save",
                    isActive = false,
                    testTag = "btn_save_settings",
                    onClick = {
                        onSaveSettings()
                        Toast.makeText(context, "Naasir 3D settings saved", Toast.LENGTH_SHORT).show()
                    }
                )

                // Reset Button
                PillActionButton(
                    text = "Reset",
                    isActive = false,
                    testTag = "btn_reset_defaults",
                    onClick = {
                        onResetDefaults()
                        Toast.makeText(context, "Reset to ${state.selectedPreset.displayName} defaults", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // --- MASTER MIX KNOB (LARGE ROTARY DIAL AT BOTTOM) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Mix",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format("%.2f", state.mix),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    RotaryKnob(
                        value = state.mix,
                        label = "",
                        valueText = "",
                        arcColor = getPowerampArcColor(state.mix, activeArcTrackColor),
                        knobSize = 114.dp,
                        arcStrokeWidth = 8.dp,
                        onValueChange = onMixChange,
                        testTag = "knob_master_mix"
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

/**
 * Precision Hardware-Style Rotary Audio Knob:
 * - Sweeping 270° colored arc proportional to the normalized 0.0..1.0 value
 * - Dark 3D center rotor with rotational notch pointer
 * - Touch & Drag gesture support (smooth vertical drag to adjust with zero jitter)
 */
@Composable
fun RotaryKnob(
    value: Float,
    label: String,
    arcColor: Color,
    modifier: Modifier = Modifier,
    valueText: String = String.format(java.util.Locale.US, "%.2f", value.coerceIn(0f, 1f)),
    knobSize: Dp = 82.dp,
    arcStrokeWidth: Dp = 6.dp,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val currentValState by rememberUpdatedState(value.coerceIn(0f, 1f))
    val onValueChangeState by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier.testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)

                        fun updateFromTouch(touchPos: Offset) {
                            val dx = touchPos.x - center.x
                            val dy = touchPos.y - center.y
                            var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angleDeg < 0) angleDeg += 360f

                            // Map angle to [0..1] range across 270° sweep (from 135° to 405°)
                            val shifted = (angleDeg - 135f + 360f) % 360f
                            if (shifted <= 270f) {
                                val norm = (shifted / 270f).coerceIn(0f, 1f)
                                onValueChangeState(norm)
                            }
                        }

                        updateFromTouch(down.position)

                        var lastY = down.position.y
                        while (true) {
                            val event = awaitPointerEvent()
                            val drag = event.changes.firstOrNull() ?: break
                            if (!drag.pressed) break
                            drag.consume()

                            val deltaY = lastY - drag.position.y
                            lastY = drag.position.y

                            // Smooth vertical drag sensitivity: 220dp delta = full range
                            val step = deltaY / 220f
                            val newVal = (currentValState + step).coerceIn(0f, 1f)
                            onValueChangeState(newVal)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
            val isPureWhiteTheme = isLightTheme && MaterialTheme.colorScheme.background.blue > 0.8f
            val knobInnerColor = if (isPureWhiteTheme) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surfaceVariant
            val knobOuterColor = if (isPureWhiteTheme) Color(0xFFDDE4EE) else MaterialTheme.colorScheme.surface
            val knobRingColor = MaterialTheme.colorScheme.outline
            val dotColor = MaterialTheme.colorScheme.primary

            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = arcStrokeWidth.toPx()
                val pad = strokePx / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)
                val centerOffset = Offset(size.width / 2f, size.height / 2f)

                // 1. Inactive Background Track Arc (270° total sweep from 135° to 405°)
                drawArc(
                    color = inactiveTrackColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // 2. Active Poweramp-style Colored Arc
                val sweep = (currentValState * 270f).coerceAtLeast(1f)
                drawArc(
                    color = arcColor,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // 3. Central Knob Body Disc
                val innerRadius = (arcSize.width / 2f) - strokePx * 1.35f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(knobInnerColor, knobOuterColor),
                        center = centerOffset,
                        radius = innerRadius
                    ),
                    radius = innerRadius,
                    center = centerOffset
                )

                // Subtle Outer Edge Ring on the knob disc
                drawCircle(
                    color = knobRingColor,
                    radius = innerRadius,
                    center = centerOffset,
                    style = Stroke(width = 1.2.dp.toPx())
                )

                // Indicator Notch Line / Dot
                val indicatorAngleRad = Math.toRadians((135f + sweep).toDouble())
                val dotDist = innerRadius * 0.72f
                val dotX = centerOffset.x + (dotDist * cos(indicatorAngleRad)).toFloat()
                val dotY = centerOffset.y + (dotDist * sin(indicatorAngleRad)).toFloat()

                drawCircle(
                    color = dotColor,
                    radius = strokePx * 0.42f,
                    center = Offset(dotX, dotY)
                )
            }
        }

        if (label.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (valueText.isNotEmpty()) {
            Text(
                text = valueText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Dynamic spectral heat map color mapping extracted directly from Poweramp UI:
 * - High values (>= 0.88): Bright Red
 * - Medium-high values (0.72..0.88): Amber/Orange
 * - Medium values (0.55..0.72): Lime/Yellow-Green
 * - Normal values (0.35..0.55): Bright Neon Green
 * - Low-medium values (0.20..0.35): Vibrant Cyan
 * - Low values (0.01..0.20): Deep Electric Blue
 * - Inactive/Zero (<= 0.005): Theme track color
 */
fun getPowerampArcColor(value: Float, inactiveColor: Color = Color(0xFF3A3A3C)): Color {
    val v = value.coerceIn(0f, 1f)
    return when {
        v >= 0.88f -> Color(0xFFFF1744) // Bright Red
        v >= 0.72f -> Color(0xFFFF9100) // Amber / Deep Orange
        v >= 0.55f -> Color(0xFF84CC16) // Readable Vivid Lime-Green
        v >= 0.35f -> Color(0xFF00C853) // Vivid Emerald Green
        v >= 0.20f -> Color(0xFF00B8D4) // Deep Cyan
        v > 0.005f -> Color(0xFF2979FF) // Electric Blue
        else -> inactiveColor           // Theme-aware inactive track ring
    }
}

/**
 * Pill Action Button for Reverb, Presets, Save, and Reset controls.
 */
@Composable
fun PillActionButton(
    text: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    isDropdownStyle: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    val containerColor = when {
        isNeoLight && isActive && !isDropdownStyle -> NeoLightColors.CardSelectedTop
        isNeoLight -> NeoLightColors.CardTop
        isActive && !isDropdownStyle -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderColor = when {
        isNeoLight && isActive && !isDropdownStyle -> NeoLightColors.LightBlueOutlineActive
        isNeoLight -> NeoLightColors.LightBlueOutline
        isActive && !isDropdownStyle -> MaterialTheme.colorScheme.primary
        isDropdownStyle -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    val textColor = when {
        isNeoLight && isActive && !isDropdownStyle -> NeoLightColors.AccentBlue
        isNeoLight -> NeoLightColors.InkPrimary
        isActive && !isDropdownStyle -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier
            .border(width = if (isNeoLight) 1.25.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

/**
 * 8-Preset Selection Modal Dialog:
 * Shows:
 * - Auditorium
 * - Echo (default selected)
 * - Great Hall
 * - Light Reverb
 * - Scene
 * - Small Room
 * - Stadium
 * - Studio
 * With (O) surround icon and checkmark next to the active item.
 */
@Composable
fun NaasirPresetDialog(
    currentPreset: Naasir3dPreset,
    onSelectPreset: (Naasir3dPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(
                if (isNeoLight) 1.5.dp else 1.dp,
                if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("dialog_naasir_presets")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                reverbPresets.forEach { preset ->
                    val isSelected = preset.name.equals(currentPreset.displayName, ignoreCase = true)
                    val itemTint = when {
                        isNeoLight && isSelected -> NeoLightColors.AccentBlue
                        isNeoLight -> NeoLightColors.InkPrimary
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    isNeoLight && isSelected -> NeoLightColors.IconBoxSelectedBackground
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                    else -> Color.Transparent
                                }
                            )
                            .clickable {
                                val matchingNaasir = Naasir3dPreset.entries.find { it.displayName.equals(preset.name, ignoreCase = true) }
                                    ?: Naasir3dPreset.ECHO
                                onSelectPreset(matchingNaasir)
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("preset_item_${preset.name.lowercase().replace(" ", "_")}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpatialSurroundGlyph(
                                color = itemTint,
                                glyphSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = preset.name,
                                color = itemTint,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vector Glyph for the (O) surround/spatial symbol seen in the user's screenshots.
 */
@Composable
fun SpatialSurroundGlyph(
    color: Color = Color.White,
    glyphSize: Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(glyphSize)) {
        val stroke = 1.6.dp.toPx()
        val centerOffset = Offset(size.width / 2f, size.height / 2f)

        // Outer Left Arc
        drawArc(
            color = color,
            startAngle = 120f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(2f, 2f),
            size = Size(size.width - 4f, size.height - 4f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Outer Right Arc
        drawArc(
            color = color,
            startAngle = 300f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(2f, 2f),
            size = Size(size.width - 4f, size.height - 4f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Center Audio Source Dot / Small Circle
        drawCircle(
            color = color,
            radius = stroke * 1.4f,
            center = centerOffset
        )
    }
}

package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import com.example.ui.components.AppThemedFilterChip
import com.example.ui.components.AppThemedSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.APP_BUTTON_COLOR_PRESETS
import com.example.model.AppButtonStyleSettings
import com.example.model.ButtonShapeStyle
import com.example.model.ButtonStylePreset
import com.example.model.ButtonSurfaceStyle
import com.example.ui.components.Button
import com.example.ui.components.ClickAnimationStyle
import com.example.ui.components.FilledTonalButton
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalBypassAppButtonOverride
import com.example.ui.components.LocalClickAnimationStyle
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.LocalSpringBounceEnabled
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.OutlinedButton
import com.example.ui.components.Text
import com.example.ui.components.springBounce
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralControlBox
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.glassmorf.drawGlassCardBubbles
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveControlBox
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonFrostedControlBox
import com.example.ui.neon.NeonUiColors
import kotlin.math.roundToInt

private enum class ButtonStudioTab(val label: String) {
    PRESETS("Presets (12)"),
    STYLE_SHAPE("Style & Shape"),
    BUTTON_COLOR("Button Colour"),
    TEXT_ICON("Text & Icon"),
    MOTION_GLOW("Motion & Glow")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonStyleSubScreen(
    settings: AppButtonStyleSettings,
    clickAnimationStyle: ClickAnimationStyle,
    onUpdateSettings: (AppButtonStyleSettings) -> Unit,
    onApplyPreset: (ButtonStylePreset) -> Unit,
    onSelectClickAnimationStyle: (ClickAnimationStyle) -> Unit,
    onResetSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val activePreset = ButtonStylePreset.fromId(settings.presetId)

    fun commit(updated: AppButtonStyleSettings) {
        onUpdateSettings(updated.copy(isEnabled = true))
    }

    ButtonStudioToggleCard(
        title = "Enable Button Style (All UIs)",
        subtitle = if (settings.isEnabled) {
            "On • ${activePreset.title} • ${settings.surfaceStyle.title} • ${settings.shapeStyle.title}"
        } else {
            "Off • Presets, button shapes, colours, gradients, borders & text"
        },
        checked = settings.isEnabled,
        onCheckedChange = { enabled ->
            onUpdateSettings(settings.copy(isEnabled = enabled))
        },
        testTag = "button_style_master_toggle"
    )

    AnimatedVisibility(
        visible = settings.isEnabled,
        enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(220)),
        exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))

            ButtonStyleLivePreviewCard(
                settings = settings,
                onReset = onResetSettings
            )

            Spacer(modifier = Modifier.height(10.dp))

            val isGreenHive = LocalIsGreenHive.current
            val isNeonUi = LocalIsNeonUi.current
            val isNeoLight = LocalIsNeoLight.current
            val chipSelectedBg = when {
                isGreenHive -> GreenHiveColors.AcidLime
                isNeonUi -> NeonUiColors.CyanBright
                isNeoLight -> NeoLightColors.AccentBlue
                else -> MaterialTheme.colorScheme.primary
            }
            val chipSelectedText = when {
                isGreenHive || isNeonUi -> Color(0xFF0A0F14)
                isNeoLight -> Color.White
                else -> MaterialTheme.colorScheme.onPrimary
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ButtonStudioTab.entries.forEachIndexed { idx, tab ->
                    val isSelected = selectedTab == idx
                    AppThemedFilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = idx },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("button_style_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (ButtonStudioTab.entries[selectedTab]) {
                ButtonStudioTab.PRESETS -> {
                    val presets = ButtonStylePreset.entries
                    for (i in presets.indices step 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val left = presets[i]
                            ButtonPresetGridCard(
                                preset = left,
                                selected = settings.presetId == left.id,
                                onClick = { onApplyPreset(left) },
                                modifier = Modifier.weight(1f)
                            )
                            if (i + 1 < presets.size) {
                                val right = presets[i + 1]
                                ButtonPresetGridCard(
                                    preset = right,
                                    selected = settings.presetId == right.id,
                                    onClick = { onApplyPreset(right) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                ButtonStudioTab.STYLE_SHAPE -> {
                    ButtonSectionHeading("BUTTON SURFACE STYLE (6)")
                    val surfaces = ButtonSurfaceStyle.entries
                    for (i in surfaces.indices step 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val left = surfaces[i]
                            SurfaceStyleCard(
                                surface = left,
                                previewSettings = settings.copy(isEnabled = true, surfaceStyle = left),
                                selected = settings.surfaceStyle == left,
                                onClick = { commit(settings.copy(surfaceStyle = left, presetId = "custom")) },
                                modifier = Modifier.weight(1f)
                            )
                            if (i + 1 < surfaces.size) {
                                val right = surfaces[i + 1]
                                SurfaceStyleCard(
                                    surface = right,
                                    previewSettings = settings.copy(isEnabled = true, surfaceStyle = right),
                                    selected = settings.surfaceStyle == right,
                                    onClick = { commit(settings.copy(surfaceStyle = right, presetId = "custom")) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    ButtonSectionHeading("BUTTON SHAPE SILHOUETTE (6)")
                    val shapes = ButtonShapeStyle.entries
                    for (i in shapes.indices step 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val left = shapes[i]
                            ShapeStyleCard(
                                shapeStyle = left,
                                selected = settings.shapeStyle == left,
                                accentColor = settings.resolvePrimaryColor(MaterialTheme.colorScheme.primary),
                                onClick = {
                                    commit(
                                        settings.copy(
                                            shapeStyle = left,
                                            cornerRadiusOverrideDp = -1f,
                                            presetId = "custom"
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (i + 1 < shapes.size) {
                                val right = shapes[i + 1]
                                ShapeStyleCard(
                                    shapeStyle = right,
                                    selected = settings.shapeStyle == right,
                                    accentColor = settings.resolvePrimaryColor(MaterialTheme.colorScheme.primary),
                                    onClick = {
                                        commit(
                                            settings.copy(
                                                shapeStyle = right,
                                                cornerRadiusOverrideDp = -1f,
                                                presetId = "custom"
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ButtonSectionBox {
                        val effectiveCorner = if (settings.cornerRadiusOverrideDp >= 0f) {
                            settings.cornerRadiusOverrideDp
                        } else {
                            settings.shapeStyle.defaultCornerDp
                        }
                        ButtonSliderControl(
                            label = if (settings.cornerRadiusOverrideDp < 0f) {
                                "Corner Curve: Auto (${effectiveCorner.roundToInt()}dp)"
                            } else {
                                "Corner Curve: ${effectiveCorner.roundToInt()}dp"
                            },
                            value = effectiveCorner,
                            valueRange = 0f..28f,
                            onValueChange = { c ->
                                commit(settings.copy(cornerRadiusOverrideDp = c, presetId = "custom"))
                            },
                            testTag = "button_style_corner_slider"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ButtonSliderControl(
                            label = "Border Thickness: ${String.format("%.1f", settings.borderWidthDp)}dp",
                            value = settings.borderWidthDp,
                            valueRange = 0f..3.5f,
                            onValueChange = { bw ->
                                commit(settings.copy(borderWidthDp = bw, presetId = "custom"))
                            },
                            testTag = "button_style_border_slider"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ButtonSliderControl(
                            label = "Button Size Scale: ${(settings.paddingScale * 100).roundToInt()}%",
                            value = settings.paddingScale,
                            valueRange = 0.85f..1.25f,
                            onValueChange = { ps ->
                                commit(settings.copy(paddingScale = ps))
                            },
                            testTag = "button_style_padding_slider"
                        )
                    }
                }

                ButtonStudioTab.BUTTON_COLOR -> {
                    ButtonStudioToggleCard(
                        title = "Custom Button Fill Colour",
                        subtitle = if (settings.useCustomButtonColor) {
                            "Overriding button accent • #${java.lang.Long.toHexString(settings.buttonColorHex).uppercase()}"
                        } else {
                            "Off • Following active UI theme accent colour"
                        },
                        checked = settings.useCustomButtonColor,
                        onCheckedChange = { useCustom ->
                            commit(settings.copy(useCustomButtonColor = useCustom, presetId = "custom"))
                        },
                        testTag = "button_style_custom_color_toggle"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonColorPickerCard(
                        title = "Primary Button Colour (20 Swatches + HEX)",
                        selectedColorHex = settings.buttonColorHex,
                        onColorSelected = { hex ->
                            commit(
                                settings.copy(
                                    useCustomButtonColor = true,
                                    buttonColorHex = hex,
                                    presetId = "custom"
                                )
                            )
                        },
                        testTagPrefix = "btn_primary_color"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonColorPickerCard(
                        title = "Secondary Gradient / Sheen Colour",
                        selectedColorHex = settings.secondaryColorHex,
                        onColorSelected = { hex ->
                            commit(
                                settings.copy(
                                    useCustomButtonColor = true,
                                    secondaryColorHex = hex,
                                    presetId = "custom"
                                )
                            )
                        },
                        testTagPrefix = "btn_secondary_color"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonStudioToggleCard(
                        title = "Custom Border Colour",
                        subtitle = if (settings.useCustomBorderColor) {
                            "Custom border • #${java.lang.Long.toHexString(settings.borderColorHex).uppercase()}"
                        } else {
                            "Auto-matched to button fill & surface"
                        },
                        checked = settings.useCustomBorderColor,
                        onCheckedChange = { useCustom ->
                            commit(settings.copy(useCustomBorderColor = useCustom, presetId = "custom"))
                        },
                        testTag = "button_style_custom_border_color_toggle"
                    )

                    if (settings.useCustomBorderColor) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ButtonColorPickerCard(
                            title = "Border Rim Colour",
                            selectedColorHex = settings.borderColorHex,
                            onColorSelected = { hex ->
                                commit(settings.copy(useCustomBorderColor = true, borderColorHex = hex, presetId = "custom"))
                            },
                            testTagPrefix = "btn_border_color"
                        )
                    }
                }

                ButtonStudioTab.TEXT_ICON -> {
                    ButtonStudioToggleCard(
                        title = "Custom Button Text & Icon Colour",
                        subtitle = if (settings.useCustomTextColor) {
                            "Custom ink • #${java.lang.Long.toHexString(settings.textColorHex).uppercase()}"
                        } else {
                            "Auto Contrast • Always picks crisp legible label colour"
                        },
                        checked = settings.useCustomTextColor,
                        onCheckedChange = { useCustom ->
                            commit(settings.copy(useCustomTextColor = useCustom, presetId = "custom"))
                        },
                        testTag = "button_style_custom_text_color_toggle"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonColorPickerCard(
                        title = "Button Text & Icon Colour (20 Swatches + HEX)",
                        selectedColorHex = settings.textColorHex,
                        onColorSelected = { hex ->
                            commit(
                                settings.copy(
                                    useCustomTextColor = true,
                                    textColorHex = hex,
                                    presetId = "custom"
                                )
                            )
                        },
                        testTagPrefix = "btn_text_color"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonStudioToggleCard(
                        title = "Bold Button Labels",
                        subtitle = if (settings.isBoldText) "Strong bold weight on all button text" else "Clean medium label weight",
                        checked = settings.isBoldText,
                        onCheckedChange = { bold ->
                            commit(settings.copy(isBoldText = bold))
                        },
                        testTag = "button_style_bold_text_toggle"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonStudioToggleCard(
                        title = "UPPERCASE Button Labels",
                        subtitle = if (settings.isAllCapsText) "All button labels rendered in CAPS" else "Natural title-case button labels",
                        checked = settings.isAllCapsText,
                        onCheckedChange = { caps ->
                            commit(settings.copy(isAllCapsText = caps))
                        },
                        testTag = "button_style_allcaps_toggle"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ButtonSectionBox {
                        ButtonSliderControl(
                            label = "Label Size Scale: ${(settings.textSizeScale * 100).roundToInt()}%",
                            value = settings.textSizeScale,
                            valueRange = 0.85f..1.25f,
                            onValueChange = { scale ->
                                commit(settings.copy(textSizeScale = scale))
                            },
                            testTag = "button_style_text_size_slider"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ButtonSliderControl(
                            label = "Label Letter Spacing: ${String.format("%.1f", settings.letterSpacingSp)} sp",
                            value = settings.letterSpacingSp,
                            valueRange = -0.4f..2.5f,
                            onValueChange = { ls ->
                                commit(settings.copy(letterSpacingSp = ls))
                            },
                            testTag = "button_style_letter_spacing_slider"
                        )
                    }
                }

                ButtonStudioTab.MOTION_GLOW -> {
                    ButtonStudioToggleCard(
                        title = "Button Halo & Neon Glow",
                        subtitle = if (settings.glowEnabled) {
                            "On • Glow Intensity ${(settings.glowIntensity * 100).roundToInt()}%"
                        } else {
                            "Off • Flat shadow-free buttons"
                        },
                        checked = settings.glowEnabled,
                        onCheckedChange = { glow ->
                            commit(settings.copy(glowEnabled = glow))
                        },
                        testTag = "button_style_glow_toggle"
                    )

                    if (settings.glowEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ButtonSectionBox {
                            ButtonSliderControl(
                                label = "Glow Intensity: ${(settings.glowIntensity * 100).roundToInt()}%",
                                value = settings.glowIntensity,
                                valueRange = 0.0f..1.0f,
                                onValueChange = { gi ->
                                    commit(settings.copy(glowIntensity = gi))
                                },
                                testTag = "button_style_glow_slider"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ButtonSectionHeading("TAP PHYSICS ANIMATION (${ClickAnimationStyle.entries.size})")
                    ClickAnimationStyle.entries.forEach { style ->
                        val isSelected = style == clickAnimationStyle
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
                            ButtonMotionOptionCard(
                                title = style.title,
                                subtitle = style.subtitle,
                                icon = icon,
                                accentColor = accentColor,
                                selected = isSelected,
                                onClick = { onSelectClickAnimationStyle(style) }
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(22.dp))
}

@Composable
private fun ButtonStyleLivePreviewCard(
    settings: AppButtonStyleSettings,
    onReset: () -> Unit
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val activePreset = ButtonStylePreset.fromId(settings.presetId)

    val cardBg = when {
        isGlassmorfUi -> GlassmorfColors.CharcoalGlassMid
        isAstralUi -> AstralColors.CharcoalMid
        isGreenHive -> Color(0xFF131A07)
        isNeonUi -> Color(0xFF0D1428)
        else -> Color(0xFF0F172A)
    }
    val stageBrush = when {
        isGlassmorfUi -> Brush.horizontalGradient(listOf(Color(0xFF12121A), Color(0xFF281F3A), Color(0xFF34224F)))
        isAstralUi -> Brush.horizontalGradient(listOf(Color(0xFF131317), Color(0xFF23192B), Color(0xFF2B1C38)))
        isGreenHive -> Brush.horizontalGradient(listOf(Color(0xFF0E1404), Color(0xFF212D0B), Color(0xFF2F3F14)))
        isNeonUi -> Brush.horizontalGradient(listOf(Color(0xFF090E1E), Color(0xFF1A2242), Color(0xFF2B1C48)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF0B1120), Color(0xFF1E293B), Color(0xFF273549)))
    }
    val headerAccent = settings.resolvePrimaryColor(
        when {
            isGlassmorfUi -> GlassmorfColors.LuminousLilac
            isAstralUi -> AstralColors.NeonPink
            isGreenHive -> GreenHiveColors.AcidLime
            isNeonUi -> NeonUiColors.CyanBright
            else -> MaterialTheme.colorScheme.primary
        }
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isGlassmorfUi) Color.Transparent else cardBg,
        border = BorderStroke(1.2.dp, headerAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("button_style_live_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isGlassmorfUi) {
                        Modifier
                            .background(GlassmorfColors.FrostedCardBrush)
                            .drawBehind { drawGlassCardBubbles(seed = 59, isHighlighted = true) }
                    } else Modifier
                )
                .padding(14.dp)
        ) {
            CompositionLocalProvider(LocalBypassAppButtonOverride provides true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartButton,
                            contentDescription = null,
                            tint = headerAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        androidx.compose.material3.Text(
                            text = "LIVE STUDIO • ${if (settings.presetId == "custom") "Custom" else activePreset.title}",
                            color = headerAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(
                            1.dp,
                            if (isGlassmorfUi) GlassmorfColors.AmethystViolet.copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isGlassmorfUi) GlassmorfColors.InkPrimary else Color.White
                        ),
                        modifier = Modifier.testTag("button_style_reset_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Button Style",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        androidx.compose.material3.Text(
                            text = "Reset All",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            CompositionLocalProvider(
                LocalBypassAppButtonOverride provides false,
                LocalAppButtonStyleSettings provides settings
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(stageBrush)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {},
                            modifier = Modifier.testTag("preview_primary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "Play Mix", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {},
                            modifier = Modifier.testTag("preview_outlined_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "Shuffle", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {},
                            modifier = Modifier.testTag("preview_tonal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "3D Audio", maxLines = 1)
                        }

                        // Live Transport Orb Preview
                        val orbBg = settings.resolveBackgroundBrush(
                            primaryFallback = headerAccent,
                            secondaryFallback = Color(settings.secondaryColorHex)
                        )
                        val orbInk = settings.resolveContentColor(
                            primaryFallback = headerAccent,
                            textFallback = Color.White
                        )
                        val orbBorder = settings.resolveBorderStroke(headerAccent)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .springBounce(isCircle = true, shadowColor = headerAccent)
                                    .clip(CircleShape)
                                    .background(orbBg)
                                    .then(if (orbBorder != null) Modifier.border(orbBorder, CircleShape) else Modifier)
                                    .clickable { },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = null,
                                    tint = orbInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .springBounce(
                                        isCircle = true,
                                        shadowColor = headerAccent,
                                        restingGlowAlpha = if (settings.glowEnabled) 0.25f else 0f
                                    )
                                    .clip(CircleShape)
                                    .background(orbBg)
                                    .then(if (orbBorder != null) Modifier.border(orbBorder, CircleShape) else Modifier)
                                    .clickable { },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = orbInk,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .springBounce(isCircle = true, shadowColor = headerAccent)
                                    .clip(CircleShape)
                                    .background(orbBg)
                                    .then(if (orbBorder != null) Modifier.border(orbBorder, CircleShape) else Modifier)
                                    .clickable { },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = null,
                                    tint = orbInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ButtonPresetGridCard(
    preset: ButtonStylePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current
    val previewSettings = remember(preset) { preset.toSettings(enable = true) }
    val accent = Color(preset.buttonColorHex)

    val container = when {
        isGlassmorfUi -> if (selected) GlassmorfColors.AmethystViolet.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
        isAstralUi -> if (selected) AstralColors.NeonPink.copy(alpha = 0.20f) else AstralColors.CardDarkTop
        isGreenHive -> if (selected) GreenHiveColors.AcidLime.copy(alpha = 0.20f) else GreenHiveColors.CardOliveTop
        isNeonUi -> if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
        isNeoLight -> if (selected) NeoLightColors.AccentBlue.copy(alpha = 0.12f) else NeoLightColors.CardTop
        else -> if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderCol = when {
        selected -> accent
        isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
        isAstralUi -> AstralColors.SubtleOutline
        isGreenHive -> GreenHiveColors.SageBorder
        isNeonUi -> Color.White.copy(alpha = 0.65f)
        isNeoLight -> NeoLightColors.LightBlueOutline.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val titleCol = when {
        isGlassmorfUi -> GlassmorfColors.InkPrimary
        isAstralUi -> AstralColors.InkPrimary
        isGreenHive -> GreenHiveColors.InkPrimary
        isNeonUi -> NeonUiColors.InkPrimary
        isNeoLight -> NeoLightColors.InkPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subCol = when {
        isGlassmorfUi -> GlassmorfColors.InkSecondary
        isAstralUi -> AstralColors.InkSecondary
        isGreenHive -> GreenHiveColors.InkSecondary
        isNeonUi -> NeonUiColors.InkSecondary
        isNeoLight -> NeoLightColors.InkSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cardBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live miniature styled pill preview
            val shape = previewSettings.resolveShape()
            val brush = previewSettings.resolveBackgroundBrush(
                primaryFallback = Color(preset.buttonColorHex),
                secondaryFallback = Color(preset.secondaryColorHex)
            )
            val borderStroke = previewSettings.resolveBorderStroke(Color(preset.buttonColorHex))
            val ink = previewSettings.resolveContentColor(Color(preset.buttonColorHex), Color.White)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(shape)
                        .background(brush, shape)
                        .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Text(
                        text = if (preset.isAllCapsText) "PLAY" else "Play",
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (preset.isAllCapsText) 1.sp else 0.2.sp
                    )
                }
                if (selected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = if (accent.luminance() > 0.55f) Color.Black else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = preset.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.tagline,
                    fontSize = 10.5.sp,
                    color = subCol,
                    maxLines = 2,
                    lineHeight = 13.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = selected,
            bubbleSeed = preset.id.hashCode(),
            onClick = onClick,
            modifier = modifier.testTag("button_preset_card_${preset.id}")
        ) { cardBody() }
    } else {
        Card(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .testTag("button_preset_card_${preset.id}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = container),
            border = BorderStroke(if (selected) 1.7.dp else 1.dp, borderCol)
        ) { cardBody() }
    }
}

@Composable
private fun SurfaceStyleCard(
    surface: ButtonSurfaceStyle,
    previewSettings: AppButtonStyleSettings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current
    val primary = previewSettings.resolvePrimaryColor(MaterialTheme.colorScheme.primary)

    val container = when {
        isGlassmorfUi -> if (selected) GlassmorfColors.AmethystViolet.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
        isAstralUi -> if (selected) AstralColors.NeonPink.copy(alpha = 0.20f) else AstralColors.CardDarkTop
        isGreenHive -> if (selected) GreenHiveColors.AcidLime.copy(alpha = 0.20f) else GreenHiveColors.CardOliveTop
        isNeonUi -> if (selected) NeonUiColors.CyanBright.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
        isNeoLight -> if (selected) NeoLightColors.AccentBlue.copy(alpha = 0.12f) else NeoLightColors.CardTop
        else -> if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderCol = if (selected) primary else MaterialTheme.colorScheme.outlineVariant

    val surfaceBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val shape = RoundedCornerShape(10.dp)
            val brush = previewSettings.resolveBackgroundBrush(
                primaryFallback = primary,
                secondaryFallback = Color(previewSettings.secondaryColorHex)
            )
            val border = previewSettings.resolveBorderStroke(primary)
            val ink = previewSettings.resolveContentColor(primary, Color.White)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(shape)
                    .background(brush, shape)
                    .then(
                        if (surface == ButtonSurfaceStyle.METALLIC_3D) {
                            Modifier.drawBehind {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                                        startY = 0f,
                                        endY = size.height * 0.5f
                                    )
                                )
                            }
                        } else Modifier
                    )
                    .then(if (border != null) Modifier.border(border, shape) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    text = surface.title,
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = surface.subtitle,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (isGlassmorfUi) GlassmorfColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = selected,
            bubbleSeed = surface.id.hashCode(),
            onClick = onClick,
            modifier = modifier.testTag("button_surface_${surface.id}")
        ) { surfaceBody() }
    } else {
        Card(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .testTag("button_surface_${surface.id}"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = container),
            border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderCol)
        ) { surfaceBody() }
    }
}

@Composable
private fun ShapeStyleCard(
    shapeStyle: ButtonShapeStyle,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current
    val container = when {
        isGlassmorfUi -> if (selected) GlassmorfColors.AmethystViolet.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
        isAstralUi -> if (selected) AstralColors.NeonPink.copy(alpha = 0.20f) else AstralColors.CardDarkTop
        isGreenHive -> if (selected) GreenHiveColors.AcidLime.copy(alpha = 0.20f) else GreenHiveColors.CardOliveTop
        isNeonUi -> if (selected) NeonUiColors.CyanBright.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
        isNeoLight -> if (selected) NeoLightColors.AccentBlue.copy(alpha = 0.12f) else NeoLightColors.CardTop
        else -> if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow
    }
    val shape = shapeStyle.toShape()

    val shapeBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(shape)
                    .background(accentColor.copy(alpha = 0.20f), shape)
                    .border(1.5.dp, accentColor, shape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    text = shapeStyle.title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isGreenHive -> GreenHiveColors.InkPrimary
                        isNeonUi -> NeonUiColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Text(
                text = shapeStyle.subtitle,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isGlassmorfUi) GlassmorfColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = selected,
            bubbleSeed = shapeStyle.id.hashCode(),
            onClick = onClick,
            modifier = modifier.testTag("button_shape_${shapeStyle.id}")
        ) { shapeBody() }
    } else {
        Card(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .testTag("button_shape_${shapeStyle.id}"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = container),
            border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant)
        ) { shapeBody() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonColorPickerCard(
    title: String,
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit,
    testTagPrefix: String
) {
    var hexInput by remember(selectedColorHex) {
        mutableStateOf(
            String.format("#%06X", (selectedColorHex and 0xFFFFFFL).toInt())
        )
    }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedColorHex) {
        hexInput = String.format("#%06X", (selectedColorHex and 0xFFFFFFL).toInt())
        hexError = false
    }

    ButtonSectionBox(bubbleSeed = title.hashCode()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(selectedColorHex))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            APP_BUTTON_COLOR_PRESETS.forEachIndexed { idx, preset ->
                val isSelected = (selectedColorHex and 0xFFFFFFL) == (preset.colorHex and 0xFFFFFFL)
                val checkTint = if (preset.color.luminance() > 0.55f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(preset.color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(preset.colorHex) }
                        .testTag("${testTagPrefix}_swatch_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = preset.name,
                            tint = checkTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CompositionLocalProvider(LocalBypassAppButtonOverride provides true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw.take(9)
                        hexError = false
                    },
                    label = { Text("Custom HEX (#RRGGBB)", fontSize = 11.sp) },
                    singleLine = true,
                    isError = hexError,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_hex_input")
                )
                androidx.compose.material3.Button(
                    onClick = {
                        val cleaned = hexInput.trim().let { if (it.startsWith("#")) it else "#$it" }
                        try {
                            val parsedInt = AndroidColor.parseColor(cleaned)
                            val hexLong = parsedInt.toLong() and 0xFFFFFFFFL
                            hexError = false
                            onColorSelected(hexLong)
                        } catch (_: Throwable) {
                            hexError = true
                        }
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_hex_apply")
                ) {
                    androidx.compose.material3.Text("Apply", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ButtonStudioToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    val titleColor = when {
        isGlassmorfUi -> GlassmorfColors.InkPrimary
        isAstralUi -> AstralColors.InkPrimary
        isGreenHive -> GreenHiveColors.InkPrimary
        isNeonUi -> NeonUiColors.InkPrimary
        isNeoLight -> NeoLightColors.InkPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        isGlassmorfUi -> GlassmorfColors.InkSecondary
        isAstralUi -> AstralColors.InkSecondary
        isGreenHive -> GreenHiveColors.InkSecondary
        isNeonUi -> NeonUiColors.InkSecondary
        isNeoLight -> NeoLightColors.InkSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    @Composable
    fun RowBody() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            AppThemedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }

    when {
        isGlassmorfUi -> GlassmorfControlBox(
            isHighlighted = checked,
            bubbleSeed = title.hashCode(),
            modifier = Modifier.fillMaxWidth()
        ) { RowBody() }
        isAstralUi -> AstralControlBox(modifier = Modifier.fillMaxWidth()) { RowBody() }
        isGreenHive -> GreenHiveControlBox(modifier = Modifier.fillMaxWidth()) { RowBody() }
        isNeonUi -> NeonFrostedControlBox(modifier = Modifier.fillMaxWidth()) { RowBody() }
        isNeoLight -> NeoLightControlBox(modifier = Modifier.fillMaxWidth()) { RowBody() }
        else -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) { RowBody() }
    }
}

@Composable
private fun ButtonSectionBox(
    bubbleSeed: Int = 17,
    content: @Composable () -> Unit
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    when {
        isGlassmorfUi -> GlassmorfControlBox(bubbleSeed = bubbleSeed, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
        isAstralUi -> AstralControlBox(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
        isGreenHive -> GreenHiveControlBox(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
        isNeonUi -> NeonFrostedControlBox(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
        isNeoLight -> NeoLightControlBox(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
        else -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
    }
}

@Composable
private fun ButtonSectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        color = when {
            LocalIsGlassmorfUi.current -> GlassmorfColors.InkSecondary
            LocalIsAstralUi.current -> AstralColors.InkSecondary
            LocalIsNeonUi.current -> NeonUiColors.InkSecondary
            LocalIsGreenHive.current -> GreenHiveColors.InkSecondary
            LocalIsNeoLight.current -> NeoLightColors.InkSecondary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun ButtonSliderControl(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current
    val accent = when {
        isGlassmorfUi -> GlassmorfColors.LuminousLilac
        isAstralUi -> AstralColors.NeonPink
        isGreenHive -> GreenHiveColors.AcidLime
        isNeonUi -> NeonUiColors.CyanBright
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                isGlassmorfUi -> GlassmorfColors.InkPrimary
                isAstralUi -> AstralColors.InkPrimary
                isGreenHive -> GreenHiveColors.InkPrimary
                isNeonUi -> NeonUiColors.InkPrimary
                isNeoLight -> NeoLightColors.InkPrimary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun ButtonMotionOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current
    val container = when {
        isGlassmorfUi -> if (selected) GlassmorfColors.AmethystViolet.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
        isAstralUi -> if (selected) AstralColors.NeonPink.copy(alpha = 0.20f) else AstralColors.CardDarkTop
        isGreenHive -> if (selected) GreenHiveColors.AcidLime.copy(alpha = 0.20f) else GreenHiveColors.CardOliveTop
        isNeonUi -> if (selected) accentColor.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
        isNeoLight -> if (selected) NeoLightColors.AccentBlue.copy(alpha = 0.12f) else NeoLightColors.CardTop
        else -> if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow
    }

    val motionBody: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGlassmorfUi) GlassmorfColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = if (isGlassmorfUi) GlassmorfColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = selected,
            bubbleSeed = title.hashCode(),
            onClick = onClick,
            modifier = Modifier
                .padding(vertical = 4.dp)
                .springBounce(
                    shadowColor = accentColor,
                    pressedScale = 0.94f,
                    restingGlowAlpha = if (selected) 0.20f else 0.08f
                )
        ) { motionBody() }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .springBounce(
                    shadowColor = accentColor,
                    pressedScale = 0.94f,
                    restingGlowAlpha = if (selected) 0.20f else 0.08f
                )
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = container),
            border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant)
        ) { motionBody() }
    }
}

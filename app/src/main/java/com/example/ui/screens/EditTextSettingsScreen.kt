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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import com.example.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.OutlinedButton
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.APP_TEXT_COLOR_PRESETS
import com.example.model.AppTextEditSettings
import com.example.model.AppTextFontStyle
import com.example.model.AppTextWeightMode
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalBypassAppTextOverride
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.Text
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralControlBox
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateColors
import com.example.ui.cassate.CassateControlBox
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.dualplayer.DualPlayerColors
import com.example.ui.dualplayer.DualPlayerControlBox
import com.example.ui.dualplayer.LocalIsDualPlayerUi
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

private enum class EditTextTab(val label: String) {
    STYLES("20 Styles"),
    COLOR("Colour"),
    SIZE_LOOK("Size & Look"),
    OUTLINE("Outline"),
    SHADOW("Shadow")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTextSubScreen(
    settings: AppTextEditSettings,
    onUpdateSettings: (AppTextEditSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val activeStyle = AppTextFontStyle.fromIndex(settings.fontStyleIndex)

    fun commit(updated: AppTextEditSettings) {
        onUpdateSettings(updated.copy(isEnabled = true))
    }

    // 1. Master Whole-App Text Editor Switch (All settings below remain folded until ON)
    EditTextToggleCard(
        title = "Enable Text Editor (All UIs)",
        subtitle = if (settings.isEnabled) {
            "On across all UIs • ${activeStyle.displayName} • ${(settings.textSizeScale * 100).roundToInt()}%"
        } else {
            "Off • Toggle ON to expand 20 styles, 20+ colours, size, outline & shadow"
        },
        checked = settings.isEnabled,
        onCheckedChange = { enabled ->
            onUpdateSettings(settings.copy(isEnabled = enabled))
        },
        testTag = "edit_text_master_toggle"
    )

    // 2. All Edit Text controls remain folded until the master toggle is switched ON
    AnimatedVisibility(
        visible = settings.isEnabled,
        enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(220)),
        exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))

            // Live Preview Card + Safety Reset Bar
            EditTextPreviewAndResetCard(
                settings = settings,
                onReset = onResetSettings
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Tabs (20 Styles / Colour / Size & Look / Outline / Shadow)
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
                EditTextTab.entries.forEachIndexed { idx, tab ->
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
                        modifier = Modifier.testTag("edit_text_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (EditTextTab.entries[selectedTab]) {
        EditTextTab.STYLES -> {
            // Default reset chip + 20 Font Styles grid rendered in their own Typeface
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Text Style (${AppTextFontStyle.CUSTOM_STYLES.size} Fonts + Default)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = {
                        onUpdateSettings(settings.copy(fontStyleIndex = 0))
                    },
                    modifier = Modifier.testTag("edit_text_font_default_button")
                ) {
                    Text(
                        text = if (settings.fontStyleIndex == 0) "System Default ✓" else "System Default",
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val customStyles = AppTextFontStyle.CUSTOM_STYLES
            for (rowIdx in customStyles.indices step 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val leftStyle = customStyles[rowIdx]
                    FontStyleOptionCard(
                        style = leftStyle,
                        selected = settings.isEnabled && settings.fontStyleIndex == leftStyle.index,
                        onClick = { commit(settings.copy(fontStyleIndex = leftStyle.index)) },
                        modifier = Modifier.weight(1f)
                    )
                    if (rowIdx + 1 < customStyles.size) {
                        val rightStyle = customStyles[rowIdx + 1]
                        FontStyleOptionCard(
                            style = rightStyle,
                            selected = settings.isEnabled && settings.fontStyleIndex == rightStyle.index,
                            onClick = { commit(settings.copy(fontStyleIndex = rightStyle.index)) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        EditTextTab.COLOR -> {
            EditTextToggleCard(
                title = "Custom Whole-App Text Colour",
                subtitle = if (settings.useCustomTextColor) {
                    "Overriding all app text colours • #${java.lang.Long.toHexString(settings.textColorHex).uppercase()}"
                } else {
                    "Off • Keeping active theme text colours"
                },
                checked = settings.useCustomTextColor,
                onCheckedChange = { useCustom ->
                    commit(settings.copy(useCustomTextColor = useCustom))
                },
                testTag = "edit_text_custom_color_toggle"
            )

            Spacer(modifier = Modifier.height(10.dp))

            ColorPresetAndCustomPickerSection(
                title = "20 Colour Presets & Custom Picker",
                selectedColorHex = settings.textColorHex,
                onColorSelected = { newHex ->
                    commit(settings.copy(useCustomTextColor = true, textColorHex = newHex))
                },
                testTagPrefix = "text_color"
            )

            Spacer(modifier = Modifier.height(10.dp))

            EditTextSliderCard(
                title = "Text Opacity",
                valueLabel = "${(settings.opacity * 100).roundToInt()}%",
                value = settings.opacity,
                valueRange = 0.35f..1.0f,
                onValueChange = { op -> commit(settings.copy(opacity = op)) },
                testTag = "edit_text_opacity_slider"
            )
        }

        EditTextTab.SIZE_LOOK -> {
            EditTextSliderCard(
                title = "Global Text Size Scale",
                valueLabel = "${(settings.textSizeScale * 100).roundToInt()}%",
                value = settings.textSizeScale,
                valueRange = 0.75f..1.45f,
                onValueChange = { scale -> commit(settings.copy(textSizeScale = scale)) },
                testTag = "edit_text_size_slider"
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "75%" to 0.75f,
                    "90%" to 0.90f,
                    "100%" to 1.00f,
                    "115%" to 1.15f,
                    "130%" to 1.30f,
                    "145%" to 1.45f
                ).forEach { (label, scaleVal) ->
                    val isNear = kotlin.math.abs(settings.textSizeScale - scaleVal) < 0.03f
                    AppThemedFilterChip(
                        selected = isNear,
                        onClick = { commit(settings.copy(textSizeScale = scaleVal)) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Font Weight",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppTextWeightMode.entries.forEach { mode ->
                    val selected = settings.weightModeIndex == mode.index
                    AppThemedFilterChip(
                        selected = selected,
                        onClick = { commit(settings.copy(weightModeIndex = mode.index)) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            EditTextToggleCard(
                title = "Italic Style",
                subtitle = "Slant all text across the entire app",
                checked = settings.isItalic,
                onCheckedChange = { italic -> commit(settings.copy(isItalic = italic)) },
                testTag = "edit_text_italic_toggle"
            )

            Spacer(modifier = Modifier.height(8.dp))

            EditTextToggleCard(
                title = "ALL CAPS Mode",
                subtitle = "Display all app labels & titles in uppercase",
                checked = settings.isAllCaps,
                onCheckedChange = { caps -> commit(settings.copy(isAllCaps = caps)) },
                testTag = "edit_text_all_caps_toggle"
            )

            Spacer(modifier = Modifier.height(8.dp))

            EditTextSliderCard(
                title = "Letter Spacing",
                valueLabel = String.format("%.1f sp", settings.letterSpacingSp),
                value = settings.letterSpacingSp,
                valueRange = -0.8f..4.5f,
                onValueChange = { spacing -> commit(settings.copy(letterSpacingSp = spacing)) },
                testTag = "edit_text_letter_spacing_slider"
            )
        }

        EditTextTab.OUTLINE -> {
            EditTextToggleCard(
                title = "Text Outline / Border",
                subtitle = if (settings.outlineEnabled) {
                    "On • ${String.format("%.1f", settings.outlineWidthDp)} dp crisp stroke border"
                } else {
                    "Off • Add crisp colored border around every letter"
                },
                checked = settings.outlineEnabled,
                onCheckedChange = { enabled -> commit(settings.copy(outlineEnabled = enabled)) },
                testTag = "edit_text_outline_toggle"
            )

            AnimatedVisibility(visible = settings.outlineEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    EditTextSliderCard(
                        title = "Outline Thickness",
                        valueLabel = String.format("%.1f dp", settings.outlineWidthDp),
                        value = settings.outlineWidthDp,
                        valueRange = 0.5f..6.0f,
                        onValueChange = { w -> commit(settings.copy(outlineEnabled = true, outlineWidthDp = w)) },
                        testTag = "edit_text_outline_width_slider"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ColorPresetAndCustomPickerSection(
                        title = "Outline Colour (20 Presets + Custom)",
                        selectedColorHex = settings.outlineColorHex,
                        onColorSelected = { hex ->
                            commit(settings.copy(outlineEnabled = true, outlineColorHex = hex))
                        },
                        testTagPrefix = "outline_color"
                    )
                }
            }
        }

        EditTextTab.SHADOW -> {
            EditTextToggleCard(
                title = "Text Shadow & Neon Glow",
                subtitle = if (settings.shadowEnabled) {
                    "On • Blur ${settings.shadowBlurDp.roundToInt()}dp • Offset (${settings.shadowOffsetXDp.roundToInt()}, ${settings.shadowOffsetYDp.roundToInt()})"
                } else {
                    "Off • Add drop shadow or glowing neon aura to text"
                },
                checked = settings.shadowEnabled,
                onCheckedChange = { enabled -> commit(settings.copy(shadowEnabled = enabled)) },
                testTag = "edit_text_shadow_toggle"
            )

            AnimatedVisibility(visible = settings.shadowEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    EditTextSliderCard(
                        title = "Shadow Blur / Glow Radius",
                        valueLabel = "${settings.shadowBlurDp.roundToInt()} dp",
                        value = settings.shadowBlurDp,
                        valueRange = 0f..24f,
                        onValueChange = { blur -> commit(settings.copy(shadowEnabled = true, shadowBlurDp = blur)) },
                        testTag = "edit_text_shadow_blur_slider"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    EditTextSliderCard(
                        title = "Shadow Offset X",
                        valueLabel = String.format("%.1f dp", settings.shadowOffsetXDp),
                        value = settings.shadowOffsetXDp,
                        valueRange = -8f..8f,
                        onValueChange = { ox -> commit(settings.copy(shadowEnabled = true, shadowOffsetXDp = ox)) },
                        testTag = "edit_text_shadow_x_slider"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    EditTextSliderCard(
                        title = "Shadow Offset Y",
                        valueLabel = String.format("%.1f dp", settings.shadowOffsetYDp),
                        value = settings.shadowOffsetYDp,
                        valueRange = -8f..8f,
                        onValueChange = { oy -> commit(settings.copy(shadowEnabled = true, shadowOffsetYDp = oy)) },
                        testTag = "edit_text_shadow_y_slider"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ColorPresetAndCustomPickerSection(
                        title = "Shadow / Glow Colour (20 Presets + Custom)",
                        selectedColorHex = settings.shadowColorHex,
                        onColorSelected = { hex ->
                            commit(settings.copy(shadowEnabled = true, shadowColorHex = hex))
                        },
                        testTagPrefix = "shadow_color"
                    )
                }
            }
        }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))
}

@Composable
private fun EditTextPreviewAndResetCard(
    settings: AppTextEditSettings,
    onReset: () -> Unit
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isCassateUi = LocalIsCassateUi.current
    val isDualPlayerUi = LocalIsDualPlayerUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val activeFont = AppTextFontStyle.fromIndex(settings.fontStyleIndex)
    val baseDensity = LocalDensity.current
    val previewDensity = remember(baseDensity, settings.isEnabled, settings.textSizeScale) {
        if (settings.isEnabled) {
            Density(baseDensity.density, baseDensity.fontScale * settings.textSizeScale)
        } else {
            baseDensity
        }
    }

    val cardBg = when {
        isGlassmorfUi -> GlassmorfColors.CharcoalGlassMid
        isDualPlayerUi -> DualPlayerColors.NavyMid
        isCassateUi -> CassateColors.BrushedCharcoalMid
        isAstralUi -> AstralColors.CharcoalMid
        isGreenHive -> Color(0xFF151C08)
        isNeonUi -> Color(0xFF0E162B)
        else -> Color(0xFF111827)
    }
    val accent = when {
        isGlassmorfUi -> GlassmorfColors.LuminousLilac
        isDualPlayerUi -> DualPlayerColors.DeckAGreenBright
        isCassateUi -> CassateColors.AmberGlow
        isAstralUi -> AstralColors.NeonPink
        isGreenHive -> GreenHiveColors.AcidLime
        isNeonUi -> NeonUiColors.CyanBright
        else -> MaterialTheme.colorScheme.primary
    }
    val stageBrush = when {
        isGlassmorfUi -> Brush.horizontalGradient(listOf(Color(0xFF12121A), Color(0xFF281F3A), Color(0xFF33224C)))
        isDualPlayerUi -> Brush.horizontalGradient(listOf(Color(0xFF0B141D), Color(0xFF1B2B22), Color(0xFF2C2314)))
        isCassateUi -> Brush.horizontalGradient(listOf(Color(0xFF101114), Color(0xFF212429), Color(0xFF2B2219)))
        isAstralUi -> Brush.horizontalGradient(listOf(Color(0xFF131317), Color(0xFF23192B), Color(0xFF2B1C38)))
        isGreenHive -> Brush.horizontalGradient(listOf(Color(0xFF0E1404), Color(0xFF26330C), Color(0xFF3A4A1C)))
        isNeonUi -> Brush.horizontalGradient(listOf(Color(0xFF090E1E), Color(0xFF1B2447), Color(0xFF2E1E4E)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155)))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isGlassmorfUi) Color.Transparent else cardBg,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_text_live_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isGlassmorfUi) {
                        Modifier
                            .background(GlassmorfColors.FrostedCardBrush)
                            .drawBehind { drawGlassCardBubbles(seed = 73, isHighlighted = true) }
                    } else Modifier
                )
                .padding(14.dp)
        ) {
            // Emergency Reset header always stays crisp & readable
            CompositionLocalProvider(LocalBypassAppTextOverride provides true) {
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
                            imageVector = Icons.Default.TextFields,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        androidx.compose.material3.Text(
                            text = "LIVE PREVIEW • ${activeFont.displayName}",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(
                            1.dp,
                            if (isGlassmorfUi) GlassmorfColors.AmethystViolet.copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isGlassmorfUi) GlassmorfColors.InkPrimary else Color.White
                        ),
                        modifier = Modifier.testTag("edit_text_reset_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset All Text Styles",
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

            // Contrasting preview stage so custom text colors, outlines & glow pop in every UI
            CompositionLocalProvider(
                LocalBypassAppTextOverride provides false,
                LocalAppTextEditSettings provides settings,
                LocalDensity provides previewDensity
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(stageBrush)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Naasir Music Beat",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "01 • ALL UIs LIVE • 03:45",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontStyleOptionCard(
    style: AppTextFontStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isCassateUi = LocalIsCassateUi.current
    val isDualPlayerUi = LocalIsDualPlayerUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    val containerColor = when {
        isGlassmorfUi -> if (selected) GlassmorfColors.AmethystViolet.copy(alpha = 0.24f) else GlassmorfColors.FrostedDarkTop
        isDualPlayerUi -> if (selected) DualPlayerColors.DeckAGreen.copy(alpha = 0.20f) else DualPlayerColors.CardNavyTop
        isCassateUi -> if (selected) CassateColors.AmberGlow.copy(alpha = 0.20f) else CassateColors.CardDarkTop
        isAstralUi -> if (selected) AstralColors.NeonPink.copy(alpha = 0.22f) else AstralColors.CardDarkTop
        isGreenHive -> if (selected) GreenHiveColors.AcidLime.copy(alpha = 0.22f) else GreenHiveColors.CardOliveTop
        isNeonUi -> if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f)
        isNeoLight -> if (selected) NeoLightColors.CardSelectedTop else NeoLightColors.CardTop
        else -> if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isNeoLight -> if (selected) NeoLightColors.LightBlueOutlineActive else NeoLightColors.LightBlueOutline
        selected -> MaterialTheme.colorScheme.primary
        isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
        isDualPlayerUi -> DualPlayerColors.SubtleOutline
        isCassateUi -> CassateColors.SteelOutline
        isAstralUi -> AstralColors.SubtleOutline
        isGreenHive -> GreenHiveColors.SageBorder
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    }

    val fontBody: @Composable () -> Unit = {
        CompositionLocalProvider(LocalBypassAppTextOverride provides true) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Text(
                        text = style.categoryTag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.LuminousLilac
                            isNeoLight -> NeoLightColors.AccentBlue
                            else -> MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = when {
                                isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                isNeoLight -> NeoLightColors.AccentBlue
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                androidx.compose.material3.Text(
                    text = style.displayName,
                    fontFamily = style.fontFamily,
                    fontSize = if (style == AppTextFontStyle.PRESS_START_2P) 11.sp else 15.sp,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                androidx.compose.material3.Text(
                    text = "Naasir Music 123",
                    fontFamily = style.fontFamily,
                    fontSize = if (style == AppTextFontStyle.PRESS_START_2P) 9.sp else 12.sp,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = selected,
            bubbleSeed = style.index * 23 + 7,
            onClick = onClick,
            modifier = modifier.testTag("edit_text_font_style_${style.index}")
        ) { fontBody() }
    } else {
        Surface(
            shape = RoundedCornerShape(if (isNeoLight) 18.dp else 14.dp),
            color = containerColor,
            border = BorderStroke(if (selected) 1.8.dp else if (isNeoLight) 1.25.dp else 1.dp, borderColor),
            shadowElevation = if (isNeoLight) (if (selected) 5.dp else 3.dp) else 0.dp,
            modifier = modifier
                .clip(RoundedCornerShape(if (isNeoLight) 18.dp else 14.dp))
                .clickable(onClick = onClick)
                .testTag("edit_text_font_style_${style.index}")
        ) { fontBody() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPresetAndCustomPickerSection(
    title: String,
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit,
    testTagPrefix: String
) {
    val selectedInt = selectedColorHex.toInt()
    val hsv = remember { FloatArray(3) }
    AndroidColor.colorToHSV(selectedInt, hsv)

    var hue by remember(selectedColorHex) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(selectedColorHex) { mutableFloatStateOf(hsv[1]) }
    var bri by remember(selectedColorHex) { mutableFloatStateOf(hsv[2]) }
    var hexInput by remember(selectedColorHex) {
        mutableStateOf("#%06X".format(0xFFFFFF and selectedColorHex.toInt()))
    }
    var showCustomPicker by remember { mutableStateOf(false) }

    LaunchedEffect(selectedColorHex) {
        val fresh = FloatArray(3)
        AndroidColor.colorToHSV(selectedColorHex.toInt(), fresh)
        hue = fresh[0]
        sat = fresh[1]
        bri = fresh[2]
        hexInput = "#%06X".format(0xFFFFFF and selectedColorHex.toInt())
    }

    fun emitHsv(newH: Float, newS: Float, newB: Float) {
        val argb = AndroidColor.HSVToColor(0xFF, floatArrayOf(newH, newS, newB))
        val hexLong = (argb.toLong() and 0xFFFFFFFFL)
        onColorSelected(hexLong)
    }

    val isNeoLight = LocalIsNeoLight.current
    EditTextCardContainer {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(selectedColorHex))
                            .border(
                                1.5.dp,
                                if (isNeoLight) NeoLightColors.InkSecondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
                AppThemedFilterChip(
                    selected = showCustomPicker,
                    onClick = { showCustomPicker = !showCustomPicker },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (showCustomPicker) "Hide Custom" else "Custom HSV") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 20 Color Swatches Grid
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                APP_TEXT_COLOR_PRESETS.forEachIndexed { idx, preset ->
                    val isSelected = (preset.colorHex and 0x00FFFFFFL) == (selectedColorHex and 0x00FFFFFFL)
                    val swatchColor = preset.color
                    val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(preset.colorHex) }
                            .testTag("${testTagPrefix}_preset_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = preset.name,
                                tint = checkTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showCustomPicker) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = "Hue (${hue.roundToInt()}°)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            emitHsv(it, sat.coerceAtLeast(0.15f), bri.coerceAtLeast(0.2f))
                        },
                        valueRange = 0f..360f
                    )

                    Text(
                        text = "Saturation (${(sat * 100).roundToInt()}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = sat,
                        onValueChange = {
                            sat = it
                            emitHsv(hue, it, bri)
                        },
                        valueRange = 0f..1f
                    )

                    Text(
                        text = "Brightness (${(bri * 100).roundToInt()}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = bri,
                        onValueChange = {
                            bri = it
                            emitHsv(hue, sat, it)
                        },
                        valueRange = 0.04f..1f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                hexInput = raw.take(9)
                            },
                            label = { Text("Hex Colour (#RRGGBB)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = hexInput.trim().removePrefix("#")
                                val parsed = cleaned.toLongOrNull(16)
                                if (parsed != null && (cleaned.length == 6 || cleaned.length == 8)) {
                                    val fullArgb = if (cleaned.length == 6) (0xFF000000L or parsed) else parsed
                                    onColorSelected(fullArgb)
                                }
                            }
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTextToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val isNeoLight = LocalIsNeoLight.current
    EditTextCardContainer {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            AppThemedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun EditTextSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val isNeoLight = LocalIsNeoLight.current
    EditTextCardContainer {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatSize,
                        contentDescription = null,
                        tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = valueLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                    activeTrackColor = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun EditTextCardContainer(
    content: @Composable () -> Unit
) {
    when {
        LocalIsNeonUi.current -> {
            NeonFrostedControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        LocalIsGlassmorfUi.current -> {
            GlassmorfControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        LocalIsAstralUi.current -> {
            AstralControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        LocalIsCassateUi.current -> {
            CassateControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        LocalIsGreenHive.current -> {
            GreenHiveControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        LocalIsNeoLight.current -> {
            NeoLightControlBox(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
        else -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                content()
            }
        }
    }
}

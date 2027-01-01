package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppButtonStyleSettings
import com.example.model.ButtonSurfaceStyle
import com.example.model.compositeOver
import com.example.model.contrastRatio
import com.example.model.mixColors
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralToggleSwitch
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateColors
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.dualplayer.DualPlayerColors
import com.example.ui.dualplayer.LocalIsDualPlayerUi
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.glassmorf.drawGlassCardBubbles
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonUiColors

val LocalAppButtonStyleSettings = compositionLocalOf { AppButtonStyleSettings() }
val LocalBypassAppButtonOverride = compositionLocalOf { false }
val LocalButtonForceAllCaps = compositionLocalOf { false }

@Composable
private fun StyledMaterialButtonImpl(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    primaryFallback: Color,
    secondaryFallback: Color,
    isOutlinedVariant: Boolean,
    isTonalVariant: Boolean,
    isTextOnlyVariant: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val effectiveShape = settings.resolveShape()
    val cornerDp = settings.resolveCornerDp()
    val primaryColor = settings.resolvePrimaryColor(primaryFallback)
    val glowColor = settings.resolveGlowColor(primaryFallback)
    val hostSurface = MaterialTheme.colorScheme.surface
    val bgBrush = if (isTextOnlyVariant) {
        Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.14f),
                settings.resolveSecondaryColor(secondaryFallback).copy(alpha = 0.08f)
            )
        )
    } else {
        settings.resolveBackgroundBrush(
            primaryFallback = primaryFallback,
            secondaryFallback = secondaryFallback,
            isOutlinedVariant = isOutlinedVariant,
            isTonalVariant = isTonalVariant,
            surfaceColor = hostSurface
        )
    }
    val border = if (isTextOnlyVariant) {
        if (settings.borderWidthDp > 0.2f) {
            BorderStroke(0.9.dp, primaryColor.copy(alpha = 0.42f))
        } else null
    } else {
        settings.resolveBorderStroke(
            primaryFallback = primaryFallback,
            isOutlinedVariant = isOutlinedVariant,
            surfaceColor = hostSurface
        )
    }
    val contentColor = settings.resolveContentColor(
        primaryFallback = primaryFallback,
        textFallback = MaterialTheme.colorScheme.onPrimary,
        isOutlinedVariant = isOutlinedVariant,
        isTonalVariant = isTonalVariant,
        isTextOnlyVariant = isTextOnlyVariant,
        surfaceColor = hostSurface
    )

    val padScale = settings.paddingScale.coerceIn(0.85f, 1.25f)
    val minHeight = (40f * padScale).dp
    val hPad = (16f * padScale).dp
    val vPad = (8f * padScale).dp
    val glowAlpha = if (settings.glowEnabled && !isTextOnlyVariant && !isOutlinedVariant) {
        (0.18f + settings.glowIntensity * 0.22f).coerceIn(0.08f, 0.42f)
    } else 0f

    val baseTextStyle = LocalTextStyle.current
    val resolvedFontSize = if (baseTextStyle.fontSize != androidx.compose.ui.unit.TextUnit.Unspecified) {
        (baseTextStyle.fontSize.value * settings.textSizeScale).sp
    } else {
        (14f * settings.textSizeScale).sp
    }
    val styledText = baseTextStyle.copy(
        fontSize = resolvedFontSize,
        lineHeight = (resolvedFontSize.value * 1.24f).sp,
        fontWeight = if (settings.isBoldText) FontWeight.Bold else FontWeight.Medium,
        letterSpacing = settings.letterSpacingSp.sp
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 64.dp, minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .springBounce(
                enabled = enabled,
                shape = effectiveShape,
                shadowColor = glowColor,
                pressedScale = 0.94f,
                restingGlowAlpha = glowAlpha,
                pressedGlowAlpha = (glowAlpha + 0.30f).coerceAtMost(0.75f),
                glowSpreadDp = (6f + settings.glowIntensity * 6f).dp,
                cornerRadiusDp = cornerDp,
                isCircle = false
            )
            .clip(effectiveShape)
            .background(brush = bgBrush, shape = effectiveShape)
            .then(
                if (settings.surfaceStyle == ButtonSurfaceStyle.METALLIC_3D && !isTextOnlyVariant) {
                    Modifier.drawBehind {
                        if (size.width > 1f && size.height > 1f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                    startY = 0f,
                                    endY = size.height * 0.48f
                                )
                            )
                        }
                    }
                } else {
                    Modifier
                }
            )
            .then(if (border != null) Modifier.border(border, effectiveShape) else Modifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                onClick = onClick
            )
            .padding(horizontal = hPad, vertical = vPad),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalButtonForceAllCaps provides settings.isAllCapsText,
            LocalBypassAppTextColorOverride provides true
        ) {
            ProvideTextStyle(value = styledText) {
                Row(
                    modifier = Modifier.clipToBounds(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val cs = MaterialTheme.colorScheme
    val container = colors.containerColor
    val isExplicitMuted = container != Color.Unspecified &&
        container != cs.primary &&
        container != cs.secondary &&
        container != cs.tertiary &&
        container != cs.error &&
        (
            container == cs.surface ||
            container == cs.surfaceVariant ||
            container == cs.surfaceContainer ||
            container == cs.surfaceContainerLow ||
            container == cs.surfaceContainerHigh ||
            container == cs.surfaceContainerHighest ||
            container == cs.secondaryContainer ||
            container == cs.outlineVariant
        )
    StyledMaterialButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        primaryFallback = if (!isExplicitMuted && container != Color.Unspecified) container else cs.primary,
        secondaryFallback = cs.secondary,
        isOutlinedVariant = isExplicitMuted,
        isTonalVariant = false,
        isTextOnlyVariant = false,
        content = content
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    StyledMaterialButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        primaryFallback = MaterialTheme.colorScheme.primary,
        secondaryFallback = MaterialTheme.colorScheme.secondary,
        isOutlinedVariant = true,
        isTonalVariant = false,
        isTextOnlyVariant = false,
        content = content
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.filledTonalShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    StyledMaterialButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        primaryFallback = MaterialTheme.colorScheme.primary,
        secondaryFallback = MaterialTheme.colorScheme.secondary,
        isOutlinedVariant = false,
        isTonalVariant = true,
        isTextOnlyVariant = false,
        content = content
    )
}

@Composable
fun ElevatedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.elevatedShape,
    colors: ButtonColors = ButtonDefaults.elevatedButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.elevatedButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.ElevatedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    StyledMaterialButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        primaryFallback = MaterialTheme.colorScheme.primary,
        secondaryFallback = MaterialTheme.colorScheme.secondary,
        isOutlinedVariant = false,
        isTonalVariant = false,
        isTextOnlyVariant = false,
        content = content
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.TextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    StyledMaterialButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        primaryFallback = if (colors.contentColor != Color.Unspecified) colors.contentColor else MaterialTheme.colorScheme.primary,
        secondaryFallback = MaterialTheme.colorScheme.secondary,
        isOutlinedVariant = false,
        isTonalVariant = true,
        isTextOnlyVariant = true,
        content = content
    )
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val settings = LocalAppButtonStyleSettings.current
    val bypass = LocalBypassAppButtonOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            interactionSource = interactionSource,
            content = content
        )
        return
    }

    val hostSurface = MaterialTheme.colorScheme.surface
    val primaryColor = settings.resolvePrimaryColor(MaterialTheme.colorScheme.primary)
    val iconShape = settings.resolveShape()
    val bgAlpha = when (settings.surfaceStyle) {
        ButtonSurfaceStyle.SOLID, ButtonSurfaceStyle.GRADIENT, ButtonSurfaceStyle.METALLIC_3D -> 0.16f
        ButtonSurfaceStyle.GLASS, ButtonSurfaceStyle.SOFT_TONAL -> 0.14f
        ButtonSurfaceStyle.NEON_OUTLINE -> 0.22f
    }
    val effectiveIconBg = primaryColor.copy(alpha = bgAlpha).compositeOver(hostSurface)
    val safeFallbackInk = if (effectiveIconBg.luminance() >= 0.45f) Color(0xFF0B1020) else Color.White
    val candidateTint = when {
        settings.useCustomTextColor -> Color(settings.textColorHex)
        settings.useCustomButtonColor -> primaryColor
        else -> MaterialTheme.colorScheme.primary
    }
    val iconTint = if (contrastRatio(candidateTint, effectiveIconBg) >= 3.2f) {
        candidateTint
    } else if (!settings.useCustomTextColor && contrastRatio(mixColors(candidateTint, safeFallbackInk, 0.58f), effectiveIconBg) >= 3.8f) {
        mixColors(candidateTint, safeFallbackInk, 0.58f)
    } else {
        safeFallbackInk
    }
    val hasBorder = settings.borderWidthDp > 0.2f
    val borderColor = if (settings.useCustomBorderColor) {
        Color(settings.borderColorHex).copy(alpha = 0.55f)
    } else {
        primaryColor.copy(alpha = 0.38f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(iconShape)
            .background(
                color = primaryColor.copy(alpha = bgAlpha),
                shape = iconShape
            )
            .then(
                if (hasBorder) {
                    Modifier.border(
                        width = (settings.borderWidthDp * 0.65f).coerceIn(0.6f, 1.8f).dp,
                        color = borderColor,
                        shape = iconShape
                    )
                } else Modifier
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = iconTint),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides iconTint,
            LocalBypassAppTextColorOverride provides true
        ) {
            content()
        }
    }
}

fun AppButtonStyleSettings.resolveOrbShape(): Shape {
    return if (shapeStyle == com.example.model.ButtonShapeStyle.PILL) {
        CircleShape
    } else {
        resolveShape()
    }
}

@Composable
fun appThemedSwitchColors(
    activeColorOverride: Color? = null
): SwitchColors {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    val checkedTrack = when {
        activeColorOverride != null -> activeColorOverride
        isGlassmorfUi -> Color(0xFF181C23)
        isAstralUi -> AstralColors.NeonPink
        isGreenHive -> GreenHiveColors.AcidLime
        isNeonUi -> NeonUiColors.PurpleNeon
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }
    val checkedThumb = when {
        isGlassmorfUi && activeColorOverride == null -> GlassmorfColors.CrystalCyan
        checkedTrack.luminance() > 0.45f -> Color(0xFF0A0F18)
        else -> Color.White
    }
    val checkedBorder = when {
        isGlassmorfUi && activeColorOverride == null -> GlassmorfColors.AmethystViolet
        else -> checkedTrack
    }

    val uncheckedTrack: Color
    val uncheckedThumb: Color
    val uncheckedBorder: Color
    when {
        isGlassmorfUi -> {
            uncheckedTrack = Color(0xFFB4BDCB)
            uncheckedThumb = Color(0xFF252A34)
            uncheckedBorder = Color(0xFF7B8597)
        }
        isAstralUi -> {
            uncheckedTrack = Color(0xFF1D1D26)
            uncheckedThumb = Color(0xFFDCDCE6)
            uncheckedBorder = Color(0xFF474759)
        }
        isGreenHive -> {
            uncheckedTrack = Color(0xFF1A2208)
            uncheckedThumb = Color(0xFFD6E2BC)
            uncheckedBorder = Color(0xFF84A042)
        }
        isNeonUi -> {
            uncheckedTrack = Color(0xFFC9D4E5)
            uncheckedThumb = Color(0xFF334155)
            uncheckedBorder = Color(0xFF64748B)
        }
        isNeoLight -> {
            uncheckedTrack = Color(0xFFD6E1F2)
            uncheckedThumb = Color(0xFF475569)
            uncheckedBorder = Color(0xFF64748B)
        }
        else -> {
            val isLightSurface = MaterialTheme.colorScheme.surface.luminance() >= 0.45f
            uncheckedTrack = if (isLightSurface) Color(0xFFDCE3EF) else Color(0xFF1E293B)
            uncheckedThumb = if (isLightSurface) Color(0xFF475569) else Color(0xFFDCE4F2)
            uncheckedBorder = if (isLightSurface) Color(0xFF64748B) else Color(0xFF7B8CA6)
        }
    }

    return SwitchDefaults.colors(
        checkedThumbColor = checkedThumb,
        checkedTrackColor = checkedTrack,
        checkedBorderColor = checkedBorder,
        uncheckedThumbColor = uncheckedThumb,
        uncheckedTrackColor = uncheckedTrack,
        uncheckedBorderColor = uncheckedBorder,
        disabledCheckedThumbColor = checkedThumb.copy(alpha = 0.72f),
        disabledCheckedTrackColor = checkedTrack.copy(alpha = 0.42f),
        disabledCheckedBorderColor = checkedTrack.copy(alpha = 0.42f),
        disabledUncheckedThumbColor = uncheckedThumb.copy(alpha = 0.55f),
        disabledUncheckedTrackColor = uncheckedTrack.copy(alpha = 0.42f),
        disabledUncheckedBorderColor = uncheckedBorder.copy(alpha = 0.45f)
    )
}

@Composable
fun AppThemedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColorOverride: Color? = null
) {
    if (LocalIsAstralUi.current) {
        AstralToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    } else {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
            colors = appThemedSwitchColors(activeColorOverride = activeColorOverride)
        )
    }
}

@Composable
fun appThemedFilterChipColors(
    selectedAccent: Color? = null
): SelectableChipColors {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isCassateUi = LocalIsCassateUi.current
    val isDualPlayerUi = LocalIsDualPlayerUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    val selectedBg = when {
        selectedAccent != null -> selectedAccent
        isDualPlayerUi -> DualPlayerColors.DeckAGreenBright
        isCassateUi -> CassateColors.AmberGlow
        isGlassmorfUi -> GlassmorfColors.AmethystViolet
        isAstralUi -> AstralColors.NeonPink
        isGreenHive -> GreenHiveColors.AcidLime
        isNeonUi -> NeonUiColors.PurpleNeon
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }
    val selectedInk = if (selectedBg.luminance() > 0.45f) Color(0xFF0A0F18) else Color.White

    val unselectedBg: Color
    val unselectedInk: Color
    when {
        isDualPlayerUi -> {
            unselectedBg = DualPlayerColors.CardNavyTop
            unselectedInk = DualPlayerColors.InkPrimary
        }
        isGlassmorfUi -> {
            unselectedBg = GlassmorfColors.CharcoalElevated
            unselectedInk = GlassmorfColors.InkPrimary
        }
        isAstralUi -> {
            unselectedBg = AstralColors.CharcoalElevated
            unselectedInk = AstralColors.InkPrimary
        }
        isGreenHive -> {
            unselectedBg = GreenHiveColors.CardOliveTop
            unselectedInk = GreenHiveColors.InkPrimary
        }
        isNeonUi -> {
            unselectedBg = Color(0xFFE3EAF4)
            unselectedInk = NeonUiColors.InkPrimary
        }
        isNeoLight -> {
            unselectedBg = NeoLightColors.CardTop
            unselectedInk = NeoLightColors.InkPrimary
        }
        else -> {
            unselectedBg = MaterialTheme.colorScheme.surface
            unselectedInk = MaterialTheme.colorScheme.onSurface
        }
    }

    return FilterChipDefaults.filterChipColors(
        selectedContainerColor = selectedBg,
        selectedLabelColor = selectedInk,
        selectedLeadingIconColor = selectedInk,
        selectedTrailingIconColor = selectedInk,
        containerColor = unselectedBg,
        labelColor = unselectedInk,
        iconColor = unselectedInk
    )
}

@Composable
fun appThemedFilterChipBorder(
    selected: Boolean,
    selectedAccent: Color? = null
): BorderStroke {
    val isGreenHive = LocalIsGreenHive.current
    val isAstralUi = LocalIsAstralUi.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val isNeonUi = LocalIsNeonUi.current
    val isNeoLight = LocalIsNeoLight.current

    val activeBorder = when {
        selectedAccent != null -> selectedAccent
        isGlassmorfUi -> GlassmorfColors.LuminousLilac
        isAstralUi -> AstralColors.NeonPink
        isGreenHive -> GreenHiveColors.AcidLime
        isNeonUi -> NeonUiColors.CyanBright
        isNeoLight -> NeoLightColors.AccentBlue
        else -> MaterialTheme.colorScheme.primary
    }
    val inactiveBorder = when {
        isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
        isAstralUi -> AstralColors.SubtleOutline
        isGreenHive -> Color(0xFF6B8430)
        isNeonUi -> Color(0xFF7B8DA6)
        isNeoLight -> Color(0xFF7B92B8)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)
    }
    return BorderStroke(
        width = if (selected) 1.4.dp else 1.0.dp,
        color = if (selected) activeBorder else inactiveBorder
    )
}

@Composable
fun AppThemedFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedAccent: Color? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = FilterChipDefaults.shape,
    interactionSource: MutableInteractionSource? = null
) {
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val chipColors = appThemedFilterChipColors(selectedAccent)
    val chipBorder = appThemedFilterChipBorder(selected, selectedAccent)

    if (isGlassmorfUi) {
        val tintBrush = if (selected) {
            GlassmorfColors.OrbActiveBrush
        } else {
            GlassmorfColors.FrostedCardBrush
        }
        val contentColor = if (selected) {
            selectedAccent ?: GlassmorfColors.CrystalCyan
        } else {
            GlassmorfColors.InkPrimary
        }
        Box(
            modifier = modifier.minimumInteractiveComponentSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(tintBrush)
                    .drawBehind {
                        drawGlassCardBubbles(seed = 37, isHighlighted = selected)
                    }
                    .border(chipBorder, shape)
                    .clickable(
                        enabled = enabled,
                        role = Role.Checkbox,
                        interactionSource = interactionSource,
                        indication = ripple(),
                        onClick = onClick
                    )
                    .defaultMinSize(minHeight = 32.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .alpha(if (enabled) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalBypassAppTextColorOverride provides true
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                    }
                    ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                        label()
                    }
                    if (trailingIcon != null) {
                        trailingIcon()
                    }
                }
            }
        }
        return
    }

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            CompositionLocalProvider(LocalBypassAppTextColorOverride provides true) {
                label()
            }
        },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon?.let { iconContent ->
            {
                CompositionLocalProvider(LocalBypassAppTextColorOverride provides true) {
                    iconContent()
                }
            }
        },
        trailingIcon = trailingIcon?.let { iconContent ->
            {
                CompositionLocalProvider(LocalBypassAppTextColorOverride provides true) {
                    iconContent()
                }
            }
        },
        shape = shape,
        colors = chipColors,
        border = chipBorder,
        interactionSource = interactionSource
    )
}

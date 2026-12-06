package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppTextEditSettings
import com.example.model.AppTextFontStyle
import com.example.model.AppTextWeightMode
import kotlin.math.abs

val LocalAppTextEditSettings = compositionLocalOf { AppTextEditSettings() }
val LocalBypassAppTextOverride = compositionLocalOf { false }
val LocalBypassAppTextColorOverride = compositionLocalOf { false }

fun buildAppShadow(settings: AppTextEditSettings, density: Density): Shadow? {
    if (!settings.isEnabled || !settings.shadowEnabled) return null
    val offX = with(density) { settings.shadowOffsetXDp.dp.toPx() }
    val offY = with(density) { settings.shadowOffsetYDp.dp.toPx() }
    val blur = with(density) { settings.shadowBlurDp.dp.toPx() }.coerceAtLeast(0.5f)
    return Shadow(
        color = Color(settings.shadowColorHex),
        offset = Offset(offX, offY),
        blurRadius = blur
    )
}

fun resolveAppMergedTextStyle(
    baseStyle: TextStyle,
    settings: AppTextEditSettings,
    density: Density
): TextStyle {
    if (!settings.isEnabled) return baseStyle
    val customFont = AppTextFontStyle.fromIndex(settings.fontStyleIndex)
    val customWeight = AppTextWeightMode.fromIndex(settings.weightModeIndex).fontWeight
    val customShadow = buildAppShadow(settings, density)

    return baseStyle.copy(
        fontFamily = if (customFont.index > 0) customFont.fontFamily else baseStyle.fontFamily,
        fontWeight = customWeight ?: baseStyle.fontWeight,
        fontStyle = if (settings.isItalic) FontStyle.Italic else baseStyle.fontStyle,
        letterSpacing = if (abs(settings.letterSpacingSp) > 0.04f) settings.letterSpacingSp.sp else baseStyle.letterSpacing,
        shadow = customShadow ?: baseStyle.shadow
    )
}

fun buildCustomTypography(
    base: Typography,
    settings: AppTextEditSettings,
    density: Density
): Typography {
    if (!settings.isEnabled) return base
    fun patch(s: TextStyle): TextStyle = resolveAppMergedTextStyle(s, settings, density)
    return base.copy(
        displayLarge = patch(base.displayLarge),
        displayMedium = patch(base.displayMedium),
        displaySmall = patch(base.displaySmall),
        headlineLarge = patch(base.headlineLarge),
        headlineMedium = patch(base.headlineMedium),
        headlineSmall = patch(base.headlineSmall),
        titleLarge = patch(base.titleLarge),
        titleMedium = patch(base.titleMedium),
        titleSmall = patch(base.titleSmall),
        bodyLarge = patch(base.bodyLarge),
        bodyMedium = patch(base.bodyMedium),
        bodySmall = patch(base.bodySmall),
        labelLarge = patch(base.labelLarge),
        labelMedium = patch(base.labelMedium),
        labelSmall = patch(base.labelSmall)
    )
}

@Composable
private fun resolveEffectiveColor(
    callerColor: Color,
    styleColor: Color,
    settings: AppTextEditSettings
): Color {
    val contentColor = LocalContentColor.current
    val bypassTextColor = LocalBypassAppTextColorOverride.current
    val baseColor = when {
        callerColor != Color.Unspecified -> callerColor
        styleColor != Color.Unspecified -> styleColor
        else -> contentColor
    }
    return when {
        settings.useCustomTextColor && !bypassTextColor -> {
            val target = Color(settings.textColorHex)
            target.copy(alpha = (target.alpha * baseColor.alpha * settings.opacity).coerceIn(0.22f, 1f))
        }
        settings.opacity < 0.999f && !bypassTextColor -> {
            baseColor.copy(alpha = (baseColor.alpha * settings.opacity).coerceIn(0.22f, 1f))
        }
        else -> callerColor
    }
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val settings = LocalAppTextEditSettings.current
    val bypass = LocalBypassAppTextOverride.current
    val buttonAllCaps = LocalButtonForceAllCaps.current
    val resolvedInputText = if (buttonAllCaps) text.uppercase() else text
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.Text(
            text = resolvedInputText,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontStyle = fontStyle,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
            style = style
        )
        return
    }

    val density = LocalDensity.current
    val displayText = if (settings.isAllCaps || buttonAllCaps) text.uppercase() else text
    val selectedFont = AppTextFontStyle.fromIndex(settings.fontStyleIndex)
    val selectedWeight = AppTextWeightMode.fromIndex(settings.weightModeIndex).fontWeight
    val resolvedFontFamily = if (selectedFont.index > 0) selectedFont.fontFamily else fontFamily
    val resolvedFontWeight = selectedWeight ?: fontWeight
    val resolvedFontStyle = if (settings.isItalic) FontStyle.Italic else fontStyle
    val resolvedLetterSpacing = if (abs(settings.letterSpacingSp) > 0.04f) settings.letterSpacingSp.sp else letterSpacing
    val resolvedShadow = buildAppShadow(settings, density)
    val resolvedColor = resolveEffectiveColor(color, style.color, settings)

    if (settings.outlineEnabled && settings.outlineWidthDp > 0.1f) {
        val strokePx = with(density) { (settings.outlineWidthDp * 2f).dp.toPx() }
        val outlineColor = Color(settings.outlineColorHex)
        val strokeStyle = style.copy(
            shadow = resolvedShadow ?: style.shadow,
            drawStyle = Stroke(
                width = strokePx,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
        val fillStyle = style.copy(
            shadow = null,
            drawStyle = null
        )
        val boxAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
        Box(
            modifier = modifier,
            contentAlignment = boxAlignment,
            propagateMinConstraints = true
        ) {
            androidx.compose.material3.Text(
                text = displayText,
                modifier = Modifier.matchParentSize(),
                color = outlineColor,
                fontSize = fontSize,
                fontStyle = resolvedFontStyle,
                fontWeight = resolvedFontWeight,
                fontFamily = resolvedFontFamily,
                letterSpacing = resolvedLetterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                style = strokeStyle
            )
            androidx.compose.material3.Text(
                text = displayText,
                color = resolvedColor,
                fontSize = fontSize,
                fontStyle = resolvedFontStyle,
                fontWeight = resolvedFontWeight,
                fontFamily = resolvedFontFamily,
                letterSpacing = resolvedLetterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                onTextLayout = onTextLayout,
                style = fillStyle
            )
        }
    } else {
        val finalStyle = if (resolvedShadow != null) style.copy(shadow = resolvedShadow) else style
        androidx.compose.material3.Text(
            text = displayText,
            modifier = modifier,
            color = resolvedColor,
            fontSize = fontSize,
            fontStyle = resolvedFontStyle,
            fontWeight = resolvedFontWeight,
            fontFamily = resolvedFontFamily,
            letterSpacing = resolvedLetterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
            style = finalStyle
        )
    }
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val settings = LocalAppTextEditSettings.current
    val bypass = LocalBypassAppTextOverride.current
    if (!settings.isEnabled || bypass) {
        androidx.compose.material3.Text(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontStyle = fontStyle,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
            style = style
        )
        return
    }

    val density = LocalDensity.current
    val displayText = if (settings.isAllCaps) {
        val upper = text.text.uppercase()
        val len = upper.length
        AnnotatedString(
            text = upper,
            spanStyles = text.spanStyles.map {
                it.copy(start = it.start.coerceIn(0, len), end = it.end.coerceIn(0, len))
            },
            paragraphStyles = text.paragraphStyles.map {
                it.copy(start = it.start.coerceIn(0, len), end = it.end.coerceIn(0, len))
            }
        )
    } else {
        text
    }

    val selectedFont = AppTextFontStyle.fromIndex(settings.fontStyleIndex)
    val selectedWeight = AppTextWeightMode.fromIndex(settings.weightModeIndex).fontWeight
    val resolvedFontFamily = if (selectedFont.index > 0) selectedFont.fontFamily else fontFamily
    val resolvedFontWeight = selectedWeight ?: fontWeight
    val resolvedFontStyle = if (settings.isItalic) FontStyle.Italic else fontStyle
    val resolvedLetterSpacing = if (abs(settings.letterSpacingSp) > 0.04f) settings.letterSpacingSp.sp else letterSpacing
    val resolvedShadow = buildAppShadow(settings, density)
    val resolvedColor = resolveEffectiveColor(color, style.color, settings)

    if (settings.outlineEnabled && settings.outlineWidthDp > 0.1f) {
        val strokePx = with(density) { (settings.outlineWidthDp * 2f).dp.toPx() }
        val outlineColor = Color(settings.outlineColorHex)
        val strokeStyle = style.copy(
            shadow = resolvedShadow ?: style.shadow,
            drawStyle = Stroke(
                width = strokePx,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
        val fillStyle = style.copy(shadow = null, drawStyle = null)
        val boxAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
        Box(
            modifier = modifier,
            contentAlignment = boxAlignment,
            propagateMinConstraints = true
        ) {
            androidx.compose.material3.Text(
                text = displayText,
                modifier = Modifier.matchParentSize(),
                color = outlineColor,
                fontSize = fontSize,
                fontStyle = resolvedFontStyle,
                fontWeight = resolvedFontWeight,
                fontFamily = resolvedFontFamily,
                letterSpacing = resolvedLetterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                style = strokeStyle
            )
            androidx.compose.material3.Text(
                text = displayText,
                color = resolvedColor,
                fontSize = fontSize,
                fontStyle = resolvedFontStyle,
                fontWeight = resolvedFontWeight,
                fontFamily = resolvedFontFamily,
                letterSpacing = resolvedLetterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                onTextLayout = onTextLayout,
                style = fillStyle
            )
        }
    } else {
        val finalStyle = if (resolvedShadow != null) style.copy(shadow = resolvedShadow) else style
        androidx.compose.material3.Text(
            text = displayText,
            modifier = modifier,
            color = resolvedColor,
            fontSize = fontSize,
            fontStyle = resolvedFontStyle,
            fontWeight = resolvedFontWeight,
            fontFamily = resolvedFontFamily,
            letterSpacing = resolvedLetterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
            style = finalStyle
        )
    }
}

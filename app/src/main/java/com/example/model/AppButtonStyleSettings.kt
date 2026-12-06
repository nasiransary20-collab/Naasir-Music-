package com.example.model

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ButtonShapeStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultCornerDp: Float
) {
    PILL("pill", "Pill Capsule", "Smooth full-capsule edges", 26f),
    ROUNDED("rounded", "Soft Rounded", "Balanced modern 16dp curve", 16f),
    SQUIRCLE("squircle", "Sleek Squircle", "Compact pro 10dp corner", 10f),
    SHARP("sharp", "Sharp Brutal", "Crisp architectural 3dp edge", 3f),
    CYBER_CUT("cyber_cut", "Cyber Cut", "Diagonal sci-fi beveled corners", 12f),
    ASYMMETRIC("asymmetric", "Dynamic Leaf", "Diagonal fluid leaf silhouette", 20f);

    fun toShape(cornerOverrideDp: Float = -1f): Shape {
        val corner = if (cornerOverrideDp >= 0f) cornerOverrideDp else defaultCornerDp
        return when (this) {
            PILL -> if (cornerOverrideDp >= 0f) RoundedCornerShape(corner.dp) else RoundedCornerShape(50)
            ROUNDED -> RoundedCornerShape(corner.dp)
            SQUIRCLE -> RoundedCornerShape(corner.dp)
            SHARP -> RoundedCornerShape(corner.dp)
            CYBER_CUT -> CutCornerShape(
                topStart = corner.dp,
                bottomEnd = corner.dp,
                topEnd = (corner * 0.25f).coerceAtLeast(2f).dp,
                bottomStart = (corner * 0.25f).coerceAtLeast(2f).dp
            )
            ASYMMETRIC -> RoundedCornerShape(
                topStart = corner.dp,
                bottomEnd = corner.dp,
                topEnd = (corner * 0.3f).coerceAtLeast(3f).dp,
                bottomStart = (corner * 0.3f).coerceAtLeast(3f).dp
            )
        }
    }

    companion object {
        fun fromId(id: String?): ButtonShapeStyle {
            return entries.firstOrNull { it.id == id } ?: PILL
        }
    }
}

enum class ButtonSurfaceStyle(
    val id: String,
    val title: String,
    val subtitle: String
) {
    SOLID("solid", "Solid Fill", "Rich solid accent fill with crisp contrast"),
    GRADIENT("gradient", "Dual Gradient", "Vibrant 2-tone diagonal studio blend"),
    GLASS("glass", "Frosted Glass", "Translucent tinted glass with luminous rim"),
    NEON_OUTLINE("neon_outline", "Neon Outline", "Dark core framed by glowing border"),
    SOFT_TONAL("soft_tonal", "Soft Tonal", "Velvet pastel fill with subtle edge"),
    METALLIC_3D("metallic_3d", "3D Glossy", "Beveled specular sheen & tactile depth");

    companion object {
        fun fromId(id: String?): ButtonSurfaceStyle {
            return entries.firstOrNull { it.id == id } ?: SOLID
        }
    }
}

data class AppButtonColorPreset(
    val name: String,
    val colorHex: Long
) {
    val color: Color get() = Color(colorHex)
}

val APP_BUTTON_COLOR_PRESETS: List<AppButtonColorPreset> = listOf(
    AppButtonColorPreset("Electric Cyan", 0xFF00E5FFL),
    AppButtonColorPreset("Royal Violet", 0xFFA855F7L),
    AppButtonColorPreset("Acid Lime", 0xFFA6EB12L),
    AppButtonColorPreset("Hot Magenta", 0xFFFF18C6L),
    AppButtonColorPreset("Neon Pink", 0xFFFF2E93L),
    AppButtonColorPreset("Emerald Mint", 0xFF10B981L),
    AppButtonColorPreset("Solar Gold", 0xFFFFD700L),
    AppButtonColorPreset("Sunset Coral", 0xFFFF5E3AL),
    AppButtonColorPreset("Sky Azure", 0xFF38BDF8L),
    AppButtonColorPreset("Cobalt Blue", 0xFF2563EBL),
    AppButtonColorPreset("Crimson Red", 0xFFEF4444L),
    AppButtonColorPreset("Amber Flame", 0xFFF59E0BL),
    AppButtonColorPreset("Pure White", 0xFFFFFFFFL),
    AppButtonColorPreset("Ice Silver", 0xFFE2E8F0L),
    AppButtonColorPreset("Soft Lavender", 0xFFD8B4FEL),
    AppButtonColorPreset("Rose Quartz", 0xFFFB7185L),
    AppButtonColorPreset("Deep Teal", 0xFF0F766EL),
    AppButtonColorPreset("Deep Olive", 0xFF365314L),
    AppButtonColorPreset("Midnight Navy", 0xFF0F172AL),
    AppButtonColorPreset("Obsidian Black", 0xFF090D16L)
)

enum class ButtonStylePreset(
    val id: String,
    val title: String,
    val tagline: String,
    val shapeStyle: ButtonShapeStyle,
    val surfaceStyle: ButtonSurfaceStyle,
    val useCustomButtonColor: Boolean,
    val buttonColorHex: Long,
    val secondaryColorHex: Long,
    val useCustomTextColor: Boolean,
    val textColorHex: Long,
    val borderWidthDp: Float,
    val useCustomBorderColor: Boolean,
    val borderColorHex: Long,
    val glowEnabled: Boolean,
    val glowIntensity: Float,
    val isBoldText: Boolean,
    val isAllCapsText: Boolean,
    val recommendedClickAnimId: String
) {
    SYSTEM_DEFAULT(
        id = "system_default",
        title = "Studio Clean",
        tagline = "Theme-matched crisp pill buttons",
        shapeStyle = ButtonShapeStyle.PILL,
        surfaceStyle = ButtonSurfaceStyle.SOLID,
        useCustomButtonColor = false,
        buttonColorHex = 0xFF2563EBL,
        secondaryColorHex = 0xFF06B6D4L,
        useCustomTextColor = false,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 0.8f,
        useCustomBorderColor = false,
        borderColorHex = 0xFFFFFFFFL,
        glowEnabled = false,
        glowIntensity = 0.25f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "spring_bounce"
    ),
    CYBER_NEON(
        id = "cyber_neon",
        title = "Cyber Neon",
        tagline = "Cyan-violet glow & beveled cut",
        shapeStyle = ButtonShapeStyle.CYBER_CUT,
        surfaceStyle = ButtonSurfaceStyle.GRADIENT,
        useCustomButtonColor = true,
        buttonColorHex = 0xFF00E5FFL,
        secondaryColorHex = 0xFFA855F7L,
        useCustomTextColor = true,
        textColorHex = 0xFF040914L,
        borderWidthDp = 1.6f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFFFFFFFL,
        glowEnabled = true,
        glowIntensity = 0.85f,
        isBoldText = true,
        isAllCapsText = true,
        recommendedClickAnimId = "neon_pulse_glow"
    ),
    ACID_HIVE(
        id = "acid_hive",
        title = "Acid Hive",
        tagline = "Electric lime & deep moss vibe",
        shapeStyle = ButtonShapeStyle.ROUNDED,
        surfaceStyle = ButtonSurfaceStyle.METALLIC_3D,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFA6EB12L,
        secondaryColorHex = 0xFF365314L,
        useCustomTextColor = true,
        textColorHex = 0xFF0D1503L,
        borderWidthDp = 1.4f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFD9F99DL,
        glowEnabled = true,
        glowIntensity = 0.72f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "elastic_pop"
    ),
    LIQUID_OBSIDIAN(
        id = "liquid_obsidian",
        title = "Obsidian Gold",
        tagline = "Luxury dark gloss with gold edge",
        shapeStyle = ButtonShapeStyle.SQUIRCLE,
        surfaceStyle = ButtonSurfaceStyle.NEON_OUTLINE,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFFFD700L,
        secondaryColorHex = 0xFFF59E0BL,
        useCustomTextColor = true,
        textColorHex = 0xFFFFFBEBL,
        borderWidthDp = 1.6f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFFFD700L,
        glowEnabled = true,
        glowIntensity = 0.65f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "press_3d_depth"
    ),
    SUNSET_FLAME(
        id = "sunset_flame",
        title = "Sunset Flame",
        tagline = "Warm coral-amber dual gradient",
        shapeStyle = ButtonShapeStyle.PILL,
        surfaceStyle = ButtonSurfaceStyle.GRADIENT,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFFF5E3AL,
        secondaryColorHex = 0xFFF59E0BL,
        useCustomTextColor = true,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 1.0f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFFFEDD5L,
        glowEnabled = true,
        glowIntensity = 0.70f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "spring_bounce"
    ),
    FROSTED_ICE(
        id = "frosted_ice",
        title = "Frosted Ice",
        tagline = "Translucent azure crystal glass",
        shapeStyle = ButtonShapeStyle.PILL,
        surfaceStyle = ButtonSurfaceStyle.GLASS,
        useCustomButtonColor = true,
        buttonColorHex = 0xFF38BDF8L,
        secondaryColorHex = 0xFFE2E8F0L,
        useCustomTextColor = false,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 1.4f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFBAE6FDL,
        glowEnabled = true,
        glowIntensity = 0.60f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "jelly_wobble"
    ),
    HOT_SYNTH(
        id = "hot_synth",
        title = "Hot Synthwave",
        tagline = "Magenta-pink dark neon frame",
        shapeStyle = ButtonShapeStyle.CYBER_CUT,
        surfaceStyle = ButtonSurfaceStyle.NEON_OUTLINE,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFFF18C6L,
        secondaryColorHex = 0xFF00E5FFL,
        useCustomTextColor = true,
        textColorHex = 0xFFFFD6F4L,
        borderWidthDp = 1.8f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFFF2E93L,
        glowEnabled = true,
        glowIntensity = 0.90f,
        isBoldText = true,
        isAllCapsText = true,
        recommendedClickAnimId = "neon_pulse_glow"
    ),
    EMERALD_PRO(
        id = "emerald_pro",
        title = "Emerald Studio",
        tagline = "Mint-teal 3D studio hardware look",
        shapeStyle = ButtonShapeStyle.ROUNDED,
        surfaceStyle = ButtonSurfaceStyle.METALLIC_3D,
        useCustomButtonColor = true,
        buttonColorHex = 0xFF10B981L,
        secondaryColorHex = 0xFF0F766EL,
        useCustomTextColor = true,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 1.2f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFA7F3D0L,
        glowEnabled = true,
        glowIntensity = 0.58f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "press_3d_depth"
    ),
    ROYAL_LEAF(
        id = "royal_leaf",
        title = "Royal Orchid",
        tagline = "Dynamic leaf shape & violet sheen",
        shapeStyle = ButtonShapeStyle.ASYMMETRIC,
        surfaceStyle = ButtonSurfaceStyle.GRADIENT,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFA855F7L,
        secondaryColorHex = 0xFFFF2E93L,
        useCustomTextColor = true,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 1.2f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFF3E8FFL,
        glowEnabled = true,
        glowIntensity = 0.72f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "tilt_swing"
    ),
    BRUTAL_CRIMSON(
        id = "brutal_crimson",
        title = "Crimson Edge",
        tagline = "Sharp bold crimson statement",
        shapeStyle = ButtonShapeStyle.SHARP,
        surfaceStyle = ButtonSurfaceStyle.SOLID,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFEF4444L,
        secondaryColorHex = 0xFF991B1BL,
        useCustomTextColor = true,
        textColorHex = 0xFFFFFFFFL,
        borderWidthDp = 1.6f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFFEE2E2L,
        glowEnabled = true,
        glowIntensity = 0.55f,
        isBoldText = true,
        isAllCapsText = true,
        recommendedClickAnimId = "press_3d_depth"
    ),
    SOFT_LAVENDER(
        id = "soft_lavender",
        title = "Velvet Pastel",
        tagline = "Gentle tonal lavender & rose",
        shapeStyle = ButtonShapeStyle.PILL,
        surfaceStyle = ButtonSurfaceStyle.SOFT_TONAL,
        useCustomButtonColor = true,
        buttonColorHex = 0xFFD8B4FEL,
        secondaryColorHex = 0xFFFB7185L,
        useCustomTextColor = true,
        textColorHex = 0xFF2E1065L,
        borderWidthDp = 1.0f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFA855F7L,
        glowEnabled = false,
        glowIntensity = 0.30f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "spring_bounce"
    ),
    MONO_STEALTH(
        id = "mono_stealth",
        title = "Stealth Mono",
        tagline = "Minimalist obsidian & crisp white",
        shapeStyle = ButtonShapeStyle.SQUIRCLE,
        surfaceStyle = ButtonSurfaceStyle.SOLID,
        useCustomButtonColor = true,
        buttonColorHex = 0xFF0F172AL,
        secondaryColorHex = 0xFF334155L,
        useCustomTextColor = true,
        textColorHex = 0xFFF8FAFCL,
        borderWidthDp = 1.4f,
        useCustomBorderColor = true,
        borderColorHex = 0xFFCBD5E1L,
        glowEnabled = false,
        glowIntensity = 0.20f,
        isBoldText = true,
        isAllCapsText = false,
        recommendedClickAnimId = "press_3d_depth"
    );

    fun toSettings(enable: Boolean = true): AppButtonStyleSettings = AppButtonStyleSettings(
        isEnabled = enable,
        presetId = id,
        shapeStyle = shapeStyle,
        surfaceStyle = surfaceStyle,
        useCustomButtonColor = useCustomButtonColor,
        buttonColorHex = buttonColorHex,
        secondaryColorHex = secondaryColorHex,
        useCustomTextColor = useCustomTextColor,
        textColorHex = textColorHex,
        borderWidthDp = borderWidthDp,
        useCustomBorderColor = useCustomBorderColor,
        borderColorHex = borderColorHex,
        glowEnabled = glowEnabled,
        glowIntensity = glowIntensity,
        cornerRadiusOverrideDp = -1f,
        textSizeScale = 1.0f,
        letterSpacingSp = if (isAllCapsText) 0.9f else 0.2f,
        isBoldText = isBoldText,
        isAllCapsText = isAllCapsText,
        paddingScale = 1.0f
    )

    companion object {
        fun fromId(id: String?): ButtonStylePreset {
            return entries.firstOrNull { it.id == id } ?: SYSTEM_DEFAULT
        }
    }
}

@Immutable
data class AppButtonStyleSettings(
    val isEnabled: Boolean = false,
    val presetId: String = ButtonStylePreset.SYSTEM_DEFAULT.id,
    val shapeStyle: ButtonShapeStyle = ButtonShapeStyle.PILL,
    val surfaceStyle: ButtonSurfaceStyle = ButtonSurfaceStyle.SOLID,
    val useCustomButtonColor: Boolean = false,
    val buttonColorHex: Long = 0xFF00E5FFL,
    val secondaryColorHex: Long = 0xFFA855F7L,
    val useCustomTextColor: Boolean = false,
    val textColorHex: Long = 0xFFFFFFFFL,
    val borderWidthDp: Float = 1.2f,
    val useCustomBorderColor: Boolean = false,
    val borderColorHex: Long = 0xFFFFFFFFL,
    val glowEnabled: Boolean = true,
    val glowIntensity: Float = 0.65f,
    val cornerRadiusOverrideDp: Float = -1f,
    val textSizeScale: Float = 1.0f,
    val letterSpacingSp: Float = 0.2f,
    val isBoldText: Boolean = true,
    val isAllCapsText: Boolean = false,
    val paddingScale: Float = 1.0f
) {
    fun resolveShape(): Shape = shapeStyle.toShape(cornerRadiusOverrideDp)

    fun resolveCornerDp(): Dp =
        (if (cornerRadiusOverrideDp >= 0f) cornerRadiusOverrideDp else shapeStyle.defaultCornerDp).dp

    fun resolvePrimaryColor(themeFallback: Color): Color {
        return if (useCustomButtonColor) Color(buttonColorHex) else themeFallback
    }

    fun resolveSecondaryColor(themeFallback: Color): Color {
        return if (useCustomButtonColor) Color(secondaryColorHex) else themeFallback
    }

    fun resolveBackgroundBrush(
        primaryFallback: Color,
        secondaryFallback: Color,
        isOutlinedVariant: Boolean = false,
        isTonalVariant: Boolean = false,
        surfaceColor: Color = Color(0xFF101526)
    ): Brush {
        val p = resolvePrimaryColor(primaryFallback)
        val s = resolveSecondaryColor(secondaryFallback)
        val isLightHost = surfaceColor.luminance() >= 0.45f

        if (isOutlinedVariant) {
            val fillA = if (surfaceStyle == ButtonSurfaceStyle.GLASS) 0.10f else if (isLightHost) 0.06f else 0.12f
            val fillB = if (surfaceStyle == ButtonSurfaceStyle.GLASS) 0.05f else if (isLightHost) 0.03f else 0.08f
            return Brush.linearGradient(listOf(p.copy(alpha = fillA), surfaceColor.copy(alpha = fillB)))
        }

        if (isTonalVariant) {
            val fillA = if (isLightHost) 0.18f else 0.24f
            val fillB = if (isLightHost) 0.11f else 0.16f
            return Brush.linearGradient(listOf(p.copy(alpha = fillA), s.copy(alpha = fillB)))
        }

        return when (surfaceStyle) {
            ButtonSurfaceStyle.SOLID -> Brush.linearGradient(listOf(p, p))
            ButtonSurfaceStyle.GRADIENT -> Brush.linearGradient(listOf(p, s))
            ButtonSurfaceStyle.GLASS -> Brush.verticalGradient(
                listOf(p.copy(alpha = 0.34f), s.copy(alpha = 0.22f))
            )
            ButtonSurfaceStyle.NEON_OUTLINE -> Brush.linearGradient(
                listOf(Color(0xFF0B1120).copy(alpha = 0.92f), Color(0xFF171E33).copy(alpha = 0.90f))
            )
            ButtonSurfaceStyle.SOFT_TONAL -> Brush.linearGradient(
                listOf(p.copy(alpha = 0.24f), s.copy(alpha = 0.16f))
            )
            ButtonSurfaceStyle.METALLIC_3D -> Brush.verticalGradient(
                listOf(
                    p.copy(alpha = 1f),
                    Color(
                        red = (p.red * 0.72f + s.red * 0.28f).coerceIn(0f, 1f),
                        green = (p.green * 0.72f + s.green * 0.28f).coerceIn(0f, 1f),
                        blue = (p.blue * 0.72f + s.blue * 0.28f).coerceIn(0f, 1f),
                        alpha = 1f
                    )
                )
            )
        }
    }

    fun resolveContentColor(
        primaryFallback: Color,
        textFallback: Color,
        isOutlinedVariant: Boolean = false,
        isTonalVariant: Boolean = false,
        isTextOnlyVariant: Boolean = false,
        surfaceColor: Color = Color(0xFF101526)
    ): Color {
        val p = resolvePrimaryColor(primaryFallback)
        val s = resolveSecondaryColor(primaryFallback)
        val isLightHost = surfaceColor.luminance() >= 0.45f

        val bgA: Color
        val bgB: Color
        when {
            isTextOnlyVariant -> {
                val c = p.copy(alpha = 0.14f).compositeOver(surfaceColor)
                bgA = c; bgB = c
            }
            isOutlinedVariant -> {
                val alphaA = if (surfaceStyle == ButtonSurfaceStyle.GLASS) 0.10f else if (isLightHost) 0.06f else 0.12f
                val c = p.copy(alpha = alphaA).compositeOver(surfaceColor)
                bgA = c; bgB = surfaceColor.copy(alpha = 1f)
            }
            isTonalVariant || surfaceStyle == ButtonSurfaceStyle.SOFT_TONAL -> {
                val alphaA = if (isTonalVariant && isLightHost) 0.18f else 0.24f
                val alphaB = if (isTonalVariant && isLightHost) 0.11f else 0.16f
                bgA = p.copy(alpha = alphaA).compositeOver(surfaceColor)
                bgB = s.copy(alpha = alphaB).compositeOver(surfaceColor)
            }
            surfaceStyle == ButtonSurfaceStyle.GLASS -> {
                bgA = p.copy(alpha = 0.34f).compositeOver(surfaceColor)
                bgB = s.copy(alpha = 0.22f).compositeOver(surfaceColor)
            }
            surfaceStyle == ButtonSurfaceStyle.NEON_OUTLINE -> {
                val c = Color(0xFF0E1528)
                bgA = c; bgB = c
            }
            surfaceStyle == ButtonSurfaceStyle.GRADIENT -> {
                bgA = p.copy(alpha = 1f)
                bgB = s.copy(alpha = 1f)
            }
            surfaceStyle == ButtonSurfaceStyle.METALLIC_3D -> {
                bgA = p.copy(alpha = 1f)
                bgB = Color(
                    red = (p.red * 0.72f + s.red * 0.28f).coerceIn(0f, 1f),
                    green = (p.green * 0.72f + s.green * 0.28f).coerceIn(0f, 1f),
                    blue = (p.blue * 0.72f + s.blue * 0.28f).coerceIn(0f, 1f),
                    alpha = 1f
                )
            }
            else -> {
                bgA = p.copy(alpha = 1f)
                bgB = bgA
            }
        }

        fun minContrast(fg: Color): Float = minOf(contrastRatio(fg, bgA), contrastRatio(fg, bgB))
        val darkInk = Color(0xFF090D16)
        val lightInk = Color.White
        val bestInk = if (minContrast(darkInk) >= minContrast(lightInk)) darkInk else lightInk

        if (useCustomTextColor) {
            val custom = Color(textColorHex)
            return if (minContrast(custom) >= 2.8f) custom else bestInk
        }

        if (isTextOnlyVariant || isOutlinedVariant || isTonalVariant ||
            surfaceStyle == ButtonSurfaceStyle.SOFT_TONAL ||
            surfaceStyle == ButtonSurfaceStyle.NEON_OUTLINE
        ) {
            if (minContrast(p) >= 4.2f) return p
            val shiftedMid = mixColors(p, bestInk, 0.55f)
            if (minContrast(shiftedMid) >= 4.5f) return shiftedMid
            val shiftedStrong = mixColors(p, bestInk, 0.78f)
            if (minContrast(shiftedStrong) >= 4.5f) return shiftedStrong
            return bestInk
        }

        if (!useCustomButtonColor && textFallback != Color.Unspecified && minContrast(textFallback) >= 4.5f) {
            return textFallback
        }
        return bestInk
    }

    fun resolveBorderStroke(
        primaryFallback: Color,
        isOutlinedVariant: Boolean = false,
        surfaceColor: Color = Color(0xFF101526)
    ): BorderStroke? {
        val width = if (isOutlinedVariant) borderWidthDp.coerceAtLeast(1.4f) else borderWidthDp
        if (width <= 0.05f) return null
        val p = resolvePrimaryColor(primaryFallback)
        val isLightHost = surfaceColor.luminance() >= 0.45f
        val safeInk = if (isLightHost) Color(0xFF1E293B) else Color.White
        val rawBorder = when {
            useCustomBorderColor -> Color(borderColorHex).copy(alpha = if (isOutlinedVariant) 0.95f else 0.85f)
            isOutlinedVariant || surfaceStyle == ButtonSurfaceStyle.NEON_OUTLINE -> p
            surfaceStyle == ButtonSurfaceStyle.GLASS -> if (isLightHost) safeInk.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.62f)
            else -> p.copy(alpha = 0.52f)
        }
        val finalBorder = if (isOutlinedVariant && contrastRatio(rawBorder, surfaceColor) < 2.3f) {
            mixColors(rawBorder, safeInk, 0.58f)
        } else {
            rawBorder
        }
        return BorderStroke(width.dp, finalBorder)
    }

    fun resolveGlowColor(primaryFallback: Color): Color {
        return resolvePrimaryColor(primaryFallback)
    }
}

fun Color.compositeOver(background: Color): Color {
    val a = alpha.coerceIn(0f, 1f)
    val inv = 1f - a
    return Color(
        red = (red * a + background.red * inv).coerceIn(0f, 1f),
        green = (green * a + background.green * inv).coerceIn(0f, 1f),
        blue = (blue * a + background.blue * inv).coerceIn(0f, 1f),
        alpha = 1f
    )
}

fun contrastRatio(fg: Color, bg: Color): Float {
    val bgOpaque = bg.copy(alpha = 1f)
    val fgOpaque = if (fg.alpha < 0.999f) fg.compositeOver(bgOpaque) else fg
    val l1 = fgOpaque.luminance()
    val l2 = bgOpaque.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

internal fun mixColors(a: Color, b: Color, fractionB: Float): Color {
    val t = fractionB.coerceIn(0f, 1f)
    val inv = 1f - t
    return Color(
        red = (a.red * inv + b.red * t).coerceIn(0f, 1f),
        green = (a.green * inv + b.green * t).coerceIn(0f, 1f),
        blue = (a.blue * inv + b.blue * t).coerceIn(0f, 1f),
        alpha = 1f
    )
}

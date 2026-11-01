package com.example.model

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Single Unified Theme:
 * BLUE (Deep Midnight Slate background, Electric Neon Cyan/Blue accents #06B6D4, high-contrast crisp text)
 */
enum class AppNaturalTheme(
    val title: String,
    val description: String,
    val isDark: Boolean,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val cardColor: Color,
    val primaryColor: Color,
    val secondaryColor: Color,
    val onBackgroundColor: Color,
    val onSurfaceColor: Color,
    val onSurfaceVariantColor: Color,
    val outlineColor: Color,
    val palette: List<Color>
) {
    WHITE(
        title = "White",
        description = "Clean modern Porcelain White with deep charcoal accents",
        isDark = false,
        backgroundColor = Color(0xFFF8FAFC),
        surfaceColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFF1F5F9),
        primaryColor = Color(0xFF0F172A),
        secondaryColor = Color(0xFF2563EB),
        onBackgroundColor = Color(0xFF0F172A),
        onSurfaceColor = Color(0xFF0F172A),
        onSurfaceVariantColor = Color(0xFF64748B),
        outlineColor = Color(0xFFCBD5E1),
        palette = listOf(Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF2563EB), Color(0xFF64748B))
    ),
    DARK(
        title = "Dark",
        description = "AMOLED Pitch Black with high-contrast White & Neon Cyan accents",
        isDark = true,
        backgroundColor = Color(0xFF000000),
        surfaceColor = Color(0xFF0A0E17),
        cardColor = Color(0xFF131926),
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFF38BDF8),
        onBackgroundColor = Color(0xFFFFFFFF),
        onSurfaceColor = Color(0xFFFFFFFF),
        onSurfaceVariantColor = Color(0xFF94A3B8),
        outlineColor = Color(0xFF1E293B),
        palette = listOf(Color(0xFF000000), Color(0xFF00E5FF), Color(0xFF38BDF8), Color(0xFFFFFFFF))
    ),
    GREEN(
        title = "Green",
        description = "Cyber Emerald & Matrix Green with vivid high-contrast accents",
        isDark = true,
        backgroundColor = Color(0xFF031008),
        surfaceColor = Color(0xFF071F11),
        cardColor = Color(0xFF0E311D),
        primaryColor = Color(0xFF00E676),
        secondaryColor = Color(0xFF10B981),
        onBackgroundColor = Color(0xFFF0FDF4),
        onSurfaceColor = Color(0xFFFFFFFF),
        onSurfaceVariantColor = Color(0xFF86EFAC),
        outlineColor = Color(0xFF14532D),
        palette = listOf(Color(0xFF031008), Color(0xFF00E676), Color(0xFF10B981), Color(0xFFF0FDF4))
    ),
    GOLDEN(
        title = "Golden",
        description = "Royal Luxury Gold with rich warm amber & obsidian accents",
        isDark = true,
        backgroundColor = Color(0xFF0D0A04),
        surfaceColor = Color(0xFF1A1408),
        cardColor = Color(0xFF29200D),
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFF59E0B),
        onBackgroundColor = Color(0xFFFFFBEB),
        onSurfaceColor = Color(0xFFFFFFFF),
        onSurfaceVariantColor = Color(0xFFFCD34D),
        outlineColor = Color(0xFF78350F),
        palette = listOf(Color(0xFF0D0A04), Color(0xFFFFD700), Color(0xFFF59E0B), Color(0xFFFFFBEB))
    );

    // Backward-compatibility aliases
    val primary: Color get() = primaryColor
    val secondary: Color get() = secondaryColor
    val background: Color get() = backgroundColor
    val surface: Color get() = surfaceColor
    val surfaceVariant: Color get() = cardColor

    val primaryColorInt: Int
        get() = android.graphics.Color.argb(
            (primaryColor.alpha * 255).toInt(),
            (primaryColor.red * 255).toInt(),
            (primaryColor.green * 255).toInt(),
            (primaryColor.blue * 255).toInt()
        )

    companion object {
        val BLUE: AppNaturalTheme get() = DARK
        val RED: AppNaturalTheme get() = GOLDEN
        val ORANGE: AppNaturalTheme get() = GOLDEN
        val PINK: AppNaturalTheme get() = GOLDEN
        val BLACK: AppNaturalTheme get() = DARK
        val PURPLE: AppNaturalTheme get() = DARK
        val COSMIC_ORBIT: AppNaturalTheme get() = DARK
        val PURE_BLACK: AppNaturalTheme get() = DARK
        val PURE_WHITE: AppNaturalTheme get() = WHITE
        val DEEP_FOREST: AppNaturalTheme get() = GREEN
        val OCEAN_NAVY: AppNaturalTheme get() = DARK
        val WARM_AMBER: AppNaturalTheme get() = GOLDEN
        val ROYAL_VIOLET: AppNaturalTheme get() = DARK
        val CRIMSON_RUBY: AppNaturalTheme get() = GOLDEN
        val SLATE_GRAPHITE: AppNaturalTheme get() = DARK
        val DESERT_SAND: AppNaturalTheme get() = GOLDEN
        val COSMIC_DARK: AppNaturalTheme get() = DARK
        val SUNSET_CRIMSON: AppNaturalTheme get() = GOLDEN
        val EMERALD_MATRIX: AppNaturalTheme get() = GREEN
        val OLED_MIDNIGHT: AppNaturalTheme get() = DARK
        val COSMIC_AURORA: AppNaturalTheme get() = GREEN
        val RETRO_WAVE: AppNaturalTheme get() = DARK
        val CYBER_NEON: AppNaturalTheme get() = GREEN
        val DEEP_OCEAN: AppNaturalTheme get() = DARK
        val TOXIC_LIME: AppNaturalTheme get() = GREEN
        val ROYAL_AMETHYST: AppNaturalTheme get() = DARK
        val SOLAR_FLARE: AppNaturalTheme get() = GOLDEN

        fun fromNameSafe(name: String?): AppNaturalTheme {
            return when (name?.uppercase()) {
                "WHITE", "LIGHT", "PURE_WHITE" -> WHITE
                "DARK", "BLACK", "PURE_BLACK", "OLED_MIDNIGHT", "COSMIC_DARK", "BLUE" -> DARK
                "GREEN", "EMERALD", "DEEP_FOREST", "TOXIC_LIME", "EMERALD_MATRIX" -> GREEN
                "GOLDEN", "GOLD", "WARM_AMBER", "SOLAR_FLARE" -> GOLDEN
                else -> DARK
            }
        }
    }

    fun toColorScheme(): ColorScheme {
        return if (!isDark) {
            lightColorScheme(
                primary = primaryColor,
                onPrimary = Color.White,
                primaryContainer = cardColor,
                onPrimaryContainer = primaryColor,
                secondary = secondaryColor,
                onSecondary = Color.White,
                secondaryContainer = cardColor,
                onSecondaryContainer = onSurfaceColor,
                tertiary = secondaryColor,
                onTertiary = Color.White,
                background = backgroundColor,
                onBackground = onBackgroundColor,
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = cardColor,
                onSurfaceVariant = onSurfaceVariantColor,
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.5f)
            )
        } else {
            darkColorScheme(
                primary = primaryColor,
                onPrimary = Color.Black,
                primaryContainer = cardColor,
                onPrimaryContainer = primaryColor,
                secondary = secondaryColor,
                onSecondary = Color.Black,
                secondaryContainer = cardColor,
                onSecondaryContainer = onSurfaceColor,
                tertiary = secondaryColor,
                onTertiary = Color.Black,
                background = backgroundColor,
                onBackground = onBackgroundColor,
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = cardColor,
                onSurfaceVariant = onSurfaceVariantColor,
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.5f)
            )
        }
    }
}

package com.example.model

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Dual Studio Themes:
 * - WHITE: Porcelain Studio Light with royal cobalt accents
 * - DARK: AMOLED Pitch Black with electric neon cyan accents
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
    val onPrimaryColor: Color,
    val onSecondaryColor: Color,
    val onBackgroundColor: Color,
    val onSurfaceColor: Color,
    val onSurfaceVariantColor: Color,
    val outlineColor: Color,
    val palette: List<Color>
) {
    WHITE(
        title = "White",
        description = "Porcelain Studio Light with royal cobalt buttons & crisp slate typography",
        isDark = false,
        backgroundColor = Color(0xFFF4F6FA),
        surfaceColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFE9EEF6),
        primaryColor = Color(0xFF1D4ED8),
        secondaryColor = Color(0xFF0284C7),
        onPrimaryColor = Color(0xFFFFFFFF),
        onSecondaryColor = Color(0xFFFFFFFF),
        onBackgroundColor = Color(0xFF0F172A),
        onSurfaceColor = Color(0xFF0F172A),
        onSurfaceVariantColor = Color(0xFF475569),
        outlineColor = Color(0xFFCBD5E1),
        palette = listOf(Color(0xFFF4F6FA), Color(0xFF1D4ED8), Color(0xFF0F172A), Color(0xFF0284C7))
    ),
    DARK(
        title = "Dark",
        description = "AMOLED Pitch Black with precision cyan controls & snow-white typography",
        isDark = true,
        backgroundColor = Color(0xFF000000),
        surfaceColor = Color(0xFF0B101B),
        cardColor = Color(0xFF131B2E),
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFF38BDF8),
        onPrimaryColor = Color(0xFF04101A),
        onSecondaryColor = Color(0xFF04101A),
        onBackgroundColor = Color(0xFFF8FAFC),
        onSurfaceColor = Color(0xFFF8FAFC),
        onSurfaceVariantColor = Color(0xFF94A3B8),
        outlineColor = Color(0xFF1E293B),
        palette = listOf(Color(0xFF000000), Color(0xFF00E5FF), Color(0xFFF8FAFC), Color(0xFF38BDF8))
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
        val BLACK: AppNaturalTheme get() = DARK
        val PURE_BLACK: AppNaturalTheme get() = DARK
        val PURE_WHITE: AppNaturalTheme get() = WHITE
        val OCEAN_NAVY: AppNaturalTheme get() = DARK
        val SLATE_GRAPHITE: AppNaturalTheme get() = DARK
        val COSMIC_DARK: AppNaturalTheme get() = DARK
        val OLED_MIDNIGHT: AppNaturalTheme get() = DARK
        val DEEP_OCEAN: AppNaturalTheme get() = DARK

        fun fromNameSafe(name: String?): AppNaturalTheme {
            return when (name?.uppercase()) {
                "DARK", "BLACK", "PURE_BLACK", "OLED_MIDNIGHT", "COSMIC_DARK" -> DARK
                else -> WHITE
            }
        }
    }

    fun toColorScheme(): ColorScheme {
        return if (!isDark) {
            lightColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = cardColor,
                onPrimaryContainer = primaryColor,
                secondary = secondaryColor,
                onSecondary = onSecondaryColor,
                secondaryContainer = cardColor,
                onSecondaryContainer = onSurfaceColor,
                tertiary = secondaryColor,
                onTertiary = onSecondaryColor,
                tertiaryContainer = cardColor,
                onTertiaryContainer = onSurfaceColor,
                background = backgroundColor,
                onBackground = onBackgroundColor,
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = cardColor,
                onSurfaceVariant = onSurfaceVariantColor,
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF8FAFC),
                surfaceContainer = surfaceColor,
                surfaceContainerHigh = cardColor,
                surfaceContainerHighest = Color(0xFFE0E7F1),
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.6f),
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        } else {
            darkColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = cardColor,
                onPrimaryContainer = primaryColor,
                secondary = secondaryColor,
                onSecondary = onSecondaryColor,
                secondaryContainer = cardColor,
                onSecondaryContainer = onSurfaceColor,
                tertiary = secondaryColor,
                onTertiary = onSecondaryColor,
                tertiaryContainer = cardColor,
                onTertiaryContainer = onSurfaceColor,
                background = backgroundColor,
                onBackground = onBackgroundColor,
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = cardColor,
                onSurfaceVariant = onSurfaceVariantColor,
                surfaceContainerLowest = backgroundColor,
                surfaceContainerLow = surfaceColor,
                surfaceContainer = surfaceColor,
                surfaceContainerHigh = cardColor,
                surfaceContainerHighest = cardColor,
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.6f),
                error = Color(0xFFEF4444),
                onError = Color.White
            )
        }
    }
}

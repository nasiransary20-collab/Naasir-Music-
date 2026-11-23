package com.example.model

import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

/**
 * Whole-app customizable font styles:
 * Index 0 is System Default; Indices 1..20 provide 20 distinct bundled Google Fonts.
 */
enum class AppTextFontStyle(
    val index: Int,
    val displayName: String,
    val categoryTag: String,
    @FontRes val fontResId: Int?
) {
    SYSTEM_DEFAULT(0, "System Default", "Default", null),
    INTER(1, "Inter", "Clean Sans", R.font.inter),
    ORBITRON(2, "Orbitron", "Futuristic", R.font.orbitron),
    AUDIOWIDE(3, "Audiowide", "Techno", R.font.audiowide),
    RAJDHANI(4, "Rajdhani", "Sleek Cyber", R.font.rajdhani),
    CINZEL(5, "Cinzel", "Royal Serif", R.font.cinzel),
    PLAYFAIR_DISPLAY(6, "Playfair Display", "Editorial", R.font.playfair_display),
    PACIFICO(7, "Pacifico", "Brush Script", R.font.pacifico),
    LOBSTER(8, "Lobster", "Retro Script", R.font.lobster),
    DANCING_SCRIPT(9, "Dancing Script", "Calligraphy", R.font.dancing_script),
    PERMANENT_MARKER(10, "Marker", "Street Bold", R.font.permanent_marker),
    BEBAS_NEUE(11, "Bebas Neue", "Tall Poster", R.font.bebas_neue),
    RIGHTEOUS(12, "Righteous", "Groovy", R.font.righteous),
    RUSSO_ONE(13, "Russo One", "Heavy Pro", R.font.russo_one),
    BUNGEE(14, "Bungee", "Block Urban", R.font.bungee),
    PRESS_START_2P(15, "Press Start", "8-Bit Arcade", R.font.press_start_2p),
    MONOTON(16, "Monoton", "Neon Inline", R.font.monoton),
    JETBRAINS_MONO(17, "JetBrains Mono", "Code Mono", R.font.jetbrains_mono),
    SPACE_GROTESK(18, "Space Grotesk", "Geometric", R.font.space_grotesk),
    OUTFIT(19, "Outfit", "Rounded", R.font.outfit),
    CAVEAT(20, "Caveat", "Handwritten", R.font.caveat);

    val fontFamily: FontFamily by lazy {
        val resId = fontResId
        if (resId == null) {
            FontFamily.Default
        } else {
            FontFamily(Font(resId, FontWeight.Normal))
        }
    }

    companion object {
        val CUSTOM_STYLES: List<AppTextFontStyle> = entries.filter { it.index in 1..20 }

        fun fromIndex(index: Int): AppTextFontStyle {
            return entries.firstOrNull { it.index == index } ?: SYSTEM_DEFAULT
        }
    }
}

enum class AppTextWeightMode(
    val index: Int,
    val label: String,
    val fontWeight: FontWeight?
) {
    DEFAULT(0, "Default", null),
    LIGHT(1, "Light", FontWeight.Light),
    NORMAL(2, "Normal", FontWeight.Normal),
    MEDIUM(3, "Medium", FontWeight.Medium),
    SEMI_BOLD(4, "SemiBold", FontWeight.SemiBold),
    BOLD(5, "Bold", FontWeight.Bold),
    EXTRA_BOLD(6, "ExtraBold", FontWeight.ExtraBold);

    companion object {
        fun fromIndex(index: Int): AppTextWeightMode {
            return entries.firstOrNull { it.index == index } ?: DEFAULT
        }
    }
}

data class AppTextColorPreset(
    val name: String,
    val colorHex: Long
) {
    val color: Color get() = Color(colorHex)
}

/**
 * 20 rich color presets covering vibrant neon, bright accents, clean neutrals, and dark inks.
 */
val APP_TEXT_COLOR_PRESETS: List<AppTextColorPreset> = listOf(
    AppTextColorPreset("Pure White", 0xFFFFFFFFL),
    AppTextColorPreset("Acid Lime", 0xFFA6EB12L),
    AppTextColorPreset("Electric Cyan", 0xFF00F0FFL),
    AppTextColorPreset("Hot Magenta", 0xFFFF18C6L),
    AppTextColorPreset("Solar Gold", 0xFFFFD700L),
    AppTextColorPreset("Neon Pink", 0xFFFF2E93L),
    AppTextColorPreset("Emerald Mint", 0xFF10F99AL),
    AppTextColorPreset("Sunset Coral", 0xFFFF5E3AL),
    AppTextColorPreset("Royal Violet", 0xFFB24BF3L),
    AppTextColorPreset("Sky Azure", 0xFF38BDF8L),
    AppTextColorPreset("Crimson Red", 0xFFFF2A4BL),
    AppTextColorPreset("Amber Flame", 0xFFFF9F1CL),
    AppTextColorPreset("Ice Silver", 0xFFE2E8F0L),
    AppTextColorPreset("Soft Lavender", 0xFFE9D5FFL),
    AppTextColorPreset("Rose Quartz", 0xFFFDA4AFL),
    AppTextColorPreset("Warm Cream", 0xFFFFFBEBL),
    AppTextColorPreset("Deep Olive", 0xFF2B3A0EL),
    AppTextColorPreset("Midnight Navy", 0xFF0F172AL),
    AppTextColorPreset("Charcoal Ink", 0xFF1E293BL),
    AppTextColorPreset("Obsidian Black", 0xFF05070AL)
)

data class AppTextEditSettings(
    val isEnabled: Boolean = false,
    val fontStyleIndex: Int = 0,
    val useCustomTextColor: Boolean = false,
    val textColorHex: Long = 0xFFFFFFFFL,
    val textSizeScale: Float = 1.0f,
    val weightModeIndex: Int = 0,
    val isItalic: Boolean = false,
    val isAllCaps: Boolean = false,
    val letterSpacingSp: Float = 0f,
    val opacity: Float = 1.0f,
    val outlineEnabled: Boolean = false,
    val outlineWidthDp: Float = 2.0f,
    val outlineColorHex: Long = 0xFF000000L,
    val shadowEnabled: Boolean = false,
    val shadowBlurDp: Float = 6.0f,
    val shadowOffsetXDp: Float = 2.0f,
    val shadowOffsetYDp: Float = 2.0f,
    val shadowColorHex: Long = 0xCC000000L
)

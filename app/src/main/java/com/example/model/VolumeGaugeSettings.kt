package com.example.model

import androidx.compose.ui.graphics.Color

enum class VolumeGaugePosition(val displayName: String) {
    RIGHT("Right Edge"),
    LEFT("Left Edge")
}

enum class VolumeGaugeTheme(
    val displayName: String,
    val primaryColor: Color,
    val glowColor: Color,
    val gradientColors: List<Color> = listOf(primaryColor, glowColor),
    val isRainbow: Boolean = false
) {
    APP_THEME(
        displayName = "Match App Theme",
        primaryColor = Color(0xFF1D4ED8),
        glowColor = Color(0xFF0284C7),
        gradientColors = listOf(Color(0xFF1D4ED8), Color(0xFF0284C7))
    ),
    CYAN_NEON(
        displayName = "Cyan Neon",
        primaryColor = Color(0xFF00E5FF),
        glowColor = Color(0xFF38BDF8),
        gradientColors = listOf(Color(0xFF00E5FF), Color(0xFF38BDF8), Color(0xFF0284C7))
    ),
    CYBER_VIOLET(
        displayName = "Cyber Violet",
        primaryColor = Color(0xFFA855F7),
        glowColor = Color(0xFFE879F9),
        gradientColors = listOf(Color(0xFFA855F7), Color(0xFFE879F9), Color(0xFF7C3AED))
    ),
    LIME_GREEN(
        displayName = "Lime Green",
        primaryColor = Color(0xFF10B981),
        glowColor = Color(0xFF34D399),
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF059669))
    ),
    ELECTRIC_AMBER(
        displayName = "Electric Amber",
        primaryColor = Color(0xFFF59E0B),
        glowColor = Color(0xFFFBBF24),
        gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFFBBF24), Color(0xFFD97706))
    ),
    RAINBOW_3K(
        displayName = "3K Rainbow",
        primaryColor = Color(0xFFFF007F),
        glowColor = Color(0xFF00F0FF),
        gradientColors = listOf(
            Color(0xFFFF0055), // Red / Hot Pink
            Color(0xFFFF5500), // Vivid Orange
            Color(0xFFFFD600), // Bright Solar Yellow
            Color(0xFF00FF66), // Electric Neon Green
            Color(0xFF00E5FF), // Pure Electric Cyan
            Color(0xFF7000FF), // Deep Cyber Violet
            Color(0xFFFF00CC)  // Hot Magenta
        ),
        isRainbow = true
    ),
    LAVA_FIRE(
        displayName = "Lava Fire",
        primaryColor = Color(0xFFFF3D00),
        glowColor = Color(0xFFFF9100),
        gradientColors = listOf(
            Color(0xFFD50000), // Deep Crimson Red
            Color(0xFFFF1744), // Molten Flame
            Color(0xFFFF5722), // Blaze Orange
            Color(0xFFFF9100), // Glowing Amber
            Color(0xFFFFD600)  // Golden Spark
        )
    ),
    CYBERPUNK_NEON(
        displayName = "Cyberpunk",
        primaryColor = Color(0xFF00F5FF),
        glowColor = Color(0xFFFF007F),
        gradientColors = listOf(
            Color(0xFFFF007F), // Neon Tokyo Pink
            Color(0xFF9D00FF), // Cyber Violet
            Color(0xFF0066FF), // Electric Blue
            Color(0xFF00F5FF)  // Hyper Cyan
        )
    ),
    SUNSET_GOLD(
        displayName = "Sunset Gold",
        primaryColor = Color(0xFFFF6D00),
        glowColor = Color(0xFFFFD600),
        gradientColors = listOf(
            Color(0xFFFF3D00),
            Color(0xFFFF9100),
            Color(0xFFFFD600),
            Color(0xFFFF6D00)
        )
    ),
    COSMIC_AURORA(
        displayName = "Cosmic Aurora",
        primaryColor = Color(0xFF00F5D4),
        glowColor = Color(0xFF7B2CBF),
        gradientColors = listOf(
            Color(0xFF00F5D4),
            Color(0xFF00BBF9),
            Color(0xFF9B5DE5),
            Color(0xFFF15BB5)
        )
    ),
    CASSATE_FADER(
        displayName = "Cassate Fader",
        primaryColor = Color(0xFFE5A95E),
        glowColor = Color(0xFFE52822),
        gradientColors = listOf(
            Color(0xFFB5BAC2),
            Color(0xFFE5A95E),
            Color(0xFFE52822)
        )
    )
}

data class VolumeGaugeSettings(
    val stepSizePercent: Int = 5, // 2, 5, 10
    val position: VolumeGaugePosition = VolumeGaugePosition.RIGHT,
    val theme: VolumeGaugeTheme = VolumeGaugeTheme.CYBERPUNK_NEON,
    val hapticEnabled: Boolean = true,
    val autoDismissDelaySec: Float = 2.0f, // 1.5, 2.0, 3.0, 5.0
    val floatingOverlayEnabled: Boolean = true
)

package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

enum class FloatingLayoutStyle(
    val id: String,
    val title: String,
    val tagline: String,
    val badge: String
) {
    TURNTABLE_VINYL(
        id = "turntable_vinyl",
        title = "Turntable Vinyl",
        tagline = "Hardware pill chassis with spinning vinyl platter & tonearm",
        badge = "CLASSIC"
    ),
    LIQUID_GLASS(
        id = "liquid_glass",
        title = "Liquid Glass",
        tagline = "Sculpted iridescent droplet glass with top art & crystal orbs",
        badge = "LIQUID"
    ),
    SLATE_FLOATING(
        id = "slate_floating",
        title = "Slate Floating",
        tagline = "Frosted slate silver chassis with glowing obsidian waveform dial",
        badge = "SLATE"
    );

    companion object {
        fun fromId(id: String?): FloatingLayoutStyle {
            return entries.firstOrNull { it.id == id } ?: TURNTABLE_VINYL
        }
    }
}

@Immutable
data class FloatingPlayerAppearance(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val cardBgTopHex: Long,
    val cardBgBottomHex: Long,
    val borderColorHex: Long,
    val borderAlpha: Float,
    val accentPrimaryHex: Long,
    val accentSecondaryHex: Long,
    val titleColorHex: Long,
    val subtitleColorHex: Long,
    val discBgHex: Long,
    val discRingHex: Long,
    val discGrooveHex: Long,
    val unplayedTrackHex: Long,
    val unplayedTrackAlpha: Float,
    val controlTintHex: Long,
    val mutedControlTintHex: Long,
    val playButtonContentHex: Long,
    val cornerRadiusDp: Float,
    val isLightSurface: Boolean
)

enum class FloatingUiPreset(
    val id: String,
    val title: String,
    val tagline: String,
    val badge: String,
    val appearance: FloatingPlayerAppearance
) {
    CYBER_FROST(
        id = "cyber_frost",
        title = "Cyber Frost",
        tagline = "Frosted dark navy glass & electric cyan",
        badge = "CYBER",
        appearance = FloatingPlayerAppearance(
            id = "cyber_frost",
            title = "Cyber Frost",
            subtitle = "Frosted dark navy glass & electric cyan",
            badgeLabel = "CYBER",
            cardBgTopHex = 0xFF0E172AL,
            cardBgBottomHex = 0xFF080E1BL,
            borderColorHex = 0xFF00E5FFL,
            borderAlpha = 0.38f,
            accentPrimaryHex = 0xFF00E5FFL,
            accentSecondaryHex = 0xFF0091EAL,
            titleColorHex = 0xFFFFFFFFL,
            subtitleColorHex = 0xFF94A3B8L,
            discBgHex = 0xFF0C0E14L,
            discRingHex = 0xFF00E5FFL,
            discGrooveHex = 0xFF1E293BL,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.24f,
            controlTintHex = 0xFFFFFFFFL,
            mutedControlTintHex = 0xFF64748BL,
            playButtonContentHex = 0xFF080B14L,
            cornerRadiusDp = 20f,
            isLightSurface = false
        )
    ),
    NEON_PRISM(
        id = "neon_prism",
        title = "Neon Prism",
        tagline = "Pearl glass with violet-cyan neon glow",
        badge = "NEON",
        appearance = FloatingPlayerAppearance(
            id = "neon_prism",
            title = "Neon Prism",
            subtitle = "Pearl glass with violet-cyan neon glow",
            badgeLabel = "NEON",
            cardBgTopHex = 0xFFF1F5FBL,
            cardBgBottomHex = 0xFFDCE4F0L,
            borderColorHex = 0xFF8B5CF6L,
            borderAlpha = 0.48f,
            accentPrimaryHex = 0xFF8B5CF6L,
            accentSecondaryHex = 0xFF22D3EEL,
            titleColorHex = 0xFF141A29L,
            subtitleColorHex = 0xFF475569L,
            discBgHex = 0xFF1B1F30L,
            discRingHex = 0xFF8B5CF6L,
            discGrooveHex = 0xFF312A5FL,
            unplayedTrackHex = 0xFF141A29L,
            unplayedTrackAlpha = 0.16f,
            controlTintHex = 0xFF141A29L,
            mutedControlTintHex = 0xFF64748BL,
            playButtonContentHex = 0xFFFFFFFFL,
            cornerRadiusDp = 22f,
            isLightSurface = true
        )
    ),
    GREEN_HIVE(
        id = "green_hive",
        title = "Green Hive",
        tagline = "Deep olive moss & acid lime energy",
        badge = "HIVE",
        appearance = FloatingPlayerAppearance(
            id = "green_hive",
            title = "Green Hive",
            subtitle = "Deep olive moss & acid lime energy",
            badgeLabel = "HIVE",
            cardBgTopHex = 0xFF28340FL,
            cardBgBottomHex = 0xFF141B06L,
            borderColorHex = 0xFFBEF228L,
            borderAlpha = 0.45f,
            accentPrimaryHex = 0xFFBEF228L,
            accentSecondaryHex = 0xFF84CC16L,
            titleColorHex = 0xFFF9FBE7L,
            subtitleColorHex = 0xFFB5C29BL,
            discBgHex = 0xFF121804L,
            discRingHex = 0xFFBEF228L,
            discGrooveHex = 0xFF334313L,
            unplayedTrackHex = 0xFFF9FBE7L,
            unplayedTrackAlpha = 0.22f,
            controlTintHex = 0xFFF9FBE7L,
            mutedControlTintHex = 0xFF86946DL,
            playButtonContentHex = 0xFF121804L,
            cornerRadiusDp = 20f,
            isLightSurface = false
        )
    ),
    NEO_LIGHT(
        id = "neo_light",
        title = "Neo Light",
        tagline = "Alabaster frosted sky & cobalt blue rim",
        badge = "NEO",
        appearance = FloatingPlayerAppearance(
            id = "neo_light",
            title = "Neo Light",
            subtitle = "Alabaster frosted sky & cobalt blue rim",
            badgeLabel = "NEO",
            cardBgTopHex = 0xFFF6F8FDL,
            cardBgBottomHex = 0xFFE3ECFAL,
            borderColorHex = 0xFF60A5FAL,
            borderAlpha = 0.65f,
            accentPrimaryHex = 0xFF3B82F6L,
            accentSecondaryHex = 0xFF9368F8L,
            titleColorHex = 0xFF1E293BL,
            subtitleColorHex = 0xFF56657DL,
            discBgHex = 0xFFE2E6F7L,
            discRingHex = 0xFF3B82F6L,
            discGrooveHex = 0xFF93C5FDL,
            unplayedTrackHex = 0xFF1E293BL,
            unplayedTrackAlpha = 0.14f,
            controlTintHex = 0xFF1E293BL,
            mutedControlTintHex = 0xFF64748BL,
            playButtonContentHex = 0xFFFFFFFFL,
            cornerRadiusDp = 22f,
            isLightSurface = true
        )
    ),
    CLASSIC_STUDIO(
        id = "classic_studio",
        title = "Classic Studio",
        tagline = "Crisp matte charcoal & royal blue trim",
        badge = "STUDIO",
        appearance = FloatingPlayerAppearance(
            id = "classic_studio",
            title = "Classic Studio",
            subtitle = "Crisp matte charcoal & royal blue trim",
            badgeLabel = "STUDIO",
            cardBgTopHex = 0xFF181C24L,
            cardBgBottomHex = 0xFF0E1117L,
            borderColorHex = 0xFF60A5FAL,
            borderAlpha = 0.34f,
            accentPrimaryHex = 0xFF3B82F6L,
            accentSecondaryHex = 0xFF06B6D4L,
            titleColorHex = 0xFFF8FAFFL,
            subtitleColorHex = 0xFF94A3B8L,
            discBgHex = 0xFF090B10L,
            discRingHex = 0xFF3B82F6L,
            discGrooveHex = 0xFF273042L,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.20f,
            controlTintHex = 0xFFF8FAFFL,
            mutedControlTintHex = 0xFF64748BL,
            playButtonContentHex = 0xFFFFFFFFL,
            cornerRadiusDp = 18f,
            isLightSurface = false
        )
    ),
    AMOLED_STEALTH(
        id = "amoled_stealth",
        title = "AMOLED Stealth",
        tagline = "Pure pitch-black card & razor ice glow",
        badge = "OLED",
        appearance = FloatingPlayerAppearance(
            id = "amoled_stealth",
            title = "AMOLED Stealth",
            subtitle = "Pure pitch-black card & razor ice glow",
            badgeLabel = "OLED",
            cardBgTopHex = 0xFF05070BL,
            cardBgBottomHex = 0xFF000000L,
            borderColorHex = 0xFF38BDF8L,
            borderAlpha = 0.42f,
            accentPrimaryHex = 0xFF38BDF8L,
            accentSecondaryHex = 0xFF10B981L,
            titleColorHex = 0xFFFFFFFFL,
            subtitleColorHex = 0xFF9CA3AFL,
            discBgHex = 0xFF000000L,
            discRingHex = 0xFF38BDF8L,
            discGrooveHex = 0xFF111827L,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.18f,
            controlTintHex = 0xFFF9FAFB,
            mutedControlTintHex = 0xFF6B7280L,
            playButtonContentHex = 0xFF030712L,
            cornerRadiusDp = 16f,
            isLightSurface = false
        )
    ),
    SUNSET_SYNTHWAVE(
        id = "sunset_synthwave",
        title = "Sunset Synth",
        tagline = "Deep twilight plum & hot coral magenta",
        badge = "SYNTH",
        appearance = FloatingPlayerAppearance(
            id = "sunset_synthwave",
            title = "Sunset Synth",
            subtitle = "Deep twilight plum & hot coral magenta",
            badgeLabel = "SYNTH",
            cardBgTopHex = 0xFF2B103FL,
            cardBgBottomHex = 0xFF140720L,
            borderColorHex = 0xFFFF2E93L,
            borderAlpha = 0.50f,
            accentPrimaryHex = 0xFFFF5E3AL,
            accentSecondaryHex = 0xFFFF18C6L,
            titleColorHex = 0xFFFFF7FAL,
            subtitleColorHex = 0xFFD8B4FEL,
            discBgHex = 0xFF170924L,
            discRingHex = 0xFFFF2E93L,
            discGrooveHex = 0xFF4C1D95L,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.22f,
            controlTintHex = 0xFFFFF7FAL,
            mutedControlTintHex = 0xFFA78BFAL,
            playButtonContentHex = 0xFFFFFFFFL,
            cornerRadiusDp = 20f,
            isLightSurface = false
        )
    ),
    ROYAL_GOLD(
        id = "royal_gold",
        title = "Royal Gold",
        tagline = "Dark espresso obsidian & 24K gold rim",
        badge = "GOLD",
        appearance = FloatingPlayerAppearance(
            id = "royal_gold",
            title = "Royal Gold",
            subtitle = "Dark espresso obsidian & 24K gold rim",
            badgeLabel = "GOLD",
            cardBgTopHex = 0xFF1C170DL,
            cardBgBottomHex = 0xFF0E0B06L,
            borderColorHex = 0xFFFFD700L,
            borderAlpha = 0.48f,
            accentPrimaryHex = 0xFFFFD700L,
            accentSecondaryHex = 0xFFF59E0BL,
            titleColorHex = 0xFFFFFBEBL,
            subtitleColorHex = 0xFFD6C79CL,
            discBgHex = 0xFF120E07L,
            discRingHex = 0xFFFFD700L,
            discGrooveHex = 0xFF423212L,
            unplayedTrackHex = 0xFFFFFBEBL,
            unplayedTrackAlpha = 0.22f,
            controlTintHex = 0xFFFFFBEBL,
            mutedControlTintHex = 0xFFA38F61L,
            playButtonContentHex = 0xFF141006L,
            cornerRadiusDp = 18f,
            isLightSurface = false
        )
    ),
    CRIMSON_PULSE(
        id = "crimson_pulse",
        title = "Crimson Bass",
        tagline = "Graphite carbon & punchy scarlet glow",
        badge = "BASS",
        appearance = FloatingPlayerAppearance(
            id = "crimson_pulse",
            title = "Crimson Bass",
            subtitle = "Graphite carbon & punchy scarlet glow",
            badgeLabel = "BASS",
            cardBgTopHex = 0xFF1E0B10L,
            cardBgBottomHex = 0xFF0E0508L,
            borderColorHex = 0xFFEF4444L,
            borderAlpha = 0.50f,
            accentPrimaryHex = 0xFFEF4444L,
            accentSecondaryHex = 0xFFFB7185L,
            titleColorHex = 0xFFFFF1F2L,
            subtitleColorHex = 0xFFFCA5A5L,
            discBgHex = 0xFF14070BL,
            discRingHex = 0xFFEF4444L,
            discGrooveHex = 0xFF4C111DL,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.20f,
            controlTintHex = 0xFFFFF1F2L,
            mutedControlTintHex = 0xFFB87680L,
            playButtonContentHex = 0xFFFFFFFFL,
            cornerRadiusDp = 16f,
            isLightSurface = false
        )
    ),
    AURORA_EMERALD(
        id = "aurora_emerald",
        title = "Aurora Mint",
        tagline = "Deep oceanic teal & bioluminescent mint",
        badge = "AURORA",
        appearance = FloatingPlayerAppearance(
            id = "aurora_emerald",
            title = "Aurora Mint",
            subtitle = "Deep oceanic teal & bioluminescent mint",
            badgeLabel = "AURORA",
            cardBgTopHex = 0xFF082226L,
            cardBgBottomHex = 0xFF041316L,
            borderColorHex = 0xFF10B981L,
            borderAlpha = 0.46f,
            accentPrimaryHex = 0xFF10B981L,
            accentSecondaryHex = 0xFF2DD4BFL,
            titleColorHex = 0xFFECFDF5L,
            subtitleColorHex = 0xFF99F6E4L,
            discBgHex = 0xFF05181BL,
            discRingHex = 0xFF2DD4BFL,
            discGrooveHex = 0xFF134E4AL,
            unplayedTrackHex = 0xFFECFDF5L,
            unplayedTrackAlpha = 0.22f,
            controlTintHex = 0xFFECFDF5L,
            mutedControlTintHex = 0xFF5EEAD4L.let { 0xFF5E9E95L },
            playButtonContentHex = 0xFF041316L,
            cornerRadiusDp = 22f,
            isLightSurface = false
        )
    );

    companion object {
        fun fromId(id: String?): FloatingUiPreset {
            return entries.firstOrNull { it.id == id } ?: CYBER_FROST
        }
    }
}

private fun Color.toHexLong(): Long = (toArgb().toLong() and 0xFFFFFFFFL)

fun resolveFloatingPlayerAppearance(
    syncWithAppUi: Boolean,
    selectedPreset: FloatingUiPreset,
    albumArtStyle: String,
    naturalTheme: AppNaturalTheme,
    themePalette: AppThemePalette
): FloatingPlayerAppearance {
    if (!syncWithAppUi) {
        return selectedPreset.appearance
    }

    return when (albumArtStyle) {
        "Neon Ui" -> FloatingUiPreset.NEON_PRISM.appearance.copy(
            title = "Neon UI (Auto)",
            subtitle = "Matched to active Neon UI design"
        )
        "Green Hive" -> FloatingUiPreset.GREEN_HIVE.appearance.copy(
            title = "Green Hive (Auto)",
            subtitle = "Matched to active Green Hive design"
        )
        "Astral UI" -> FloatingUiPreset.NEON_PRISM.appearance.copy(
            id = "astral_ui_auto",
            title = "Astral UI (Auto)",
            subtitle = "Matched to active Astral UI design",
            badgeLabel = "ASTRAL",
            cardBgTopHex = 0xFF1F1F27L,
            cardBgBottomHex = 0xFF141419L,
            borderColorHex = 0xFFFF4D8DL,
            borderAlpha = 0.58f,
            accentPrimaryHex = 0xFFFF4D8DL,
            accentSecondaryHex = 0xFFA855F7L,
            titleColorHex = 0xFFF6F6FBL,
            subtitleColorHex = 0xFF9C9CA9L,
            discBgHex = 0xFF0A0A0EL,
            discRingHex = 0xFFFF4D8DL,
            discGrooveHex = 0xFF282834L,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.16f,
            controlTintHex = 0xFFF6F6FBL,
            mutedControlTintHex = 0xFF8C5FD4L,
            playButtonContentHex = 0xFFFFFFFFL,
            isLightSurface = false
        )
        "Cassate UI" -> FloatingUiPreset.NEON_PRISM.appearance.copy(
            id = "cassate_ui_auto",
            title = "Cassate UI (Auto)",
            subtitle = "Matched to active Cassate UI design",
            badgeLabel = "CASSATE",
            cardBgTopHex = 0xFF232529L,
            cardBgBottomHex = 0xFF141517L,
            borderColorHex = 0xFF8C929BL,
            borderAlpha = 0.62f,
            accentPrimaryHex = 0xFFFF9F43L,
            accentSecondaryHex = 0xFFCFD4DBL,
            titleColorHex = 0xFFF3F4F6L,
            subtitleColorHex = 0xFFA0A5AEL,
            discBgHex = 0xFF0A0B0DL,
            discRingHex = 0xFFFF9F43L,
            discGrooveHex = 0xFF31343AL,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.16f,
            controlTintHex = 0xFFCFD4DBL,
            mutedControlTintHex = 0xFF6F747DL,
            playButtonContentHex = 0xFF16120EL,
            isLightSurface = false
        )
        "Dual player UI" -> FloatingUiPreset.NEON_PRISM.appearance.copy(
            id = "dual_player_ui_auto",
            title = "Dual player UI (Auto)",
            subtitle = "Matched to active Dual player UI design",
            badgeLabel = "DUAL",
            cardBgTopHex = 0xFF1A252FL,
            cardBgBottomHex = 0xFF0C141DL,
            borderColorHex = 0xFF9BE15DL,
            borderAlpha = 0.62f,
            accentPrimaryHex = 0xFFA5EC5EL,
            accentSecondaryHex = 0xFFF4B65AL,
            titleColorHex = 0xFFF4F7FAL,
            subtitleColorHex = 0xFF9AA8B7L,
            discBgHex = 0xFF080E14L,
            discRingHex = 0xFFF4B65AL,
            discGrooveHex = 0xFF223140L,
            unplayedTrackHex = 0xFFFFFFFFL,
            unplayedTrackAlpha = 0.16f,
            controlTintHex = 0xFFF4F7FAL,
            mutedControlTintHex = 0xFF6B7C8FL,
            playButtonContentHex = 0xFF0C141DL,
            isLightSurface = false
        )
        "Slate UI", "Glassmorf UI" -> FloatingUiPreset.NEO_LIGHT.appearance.copy(
            id = "slate_ui_auto",
            title = "Slate UI (Auto)",
            subtitle = "Matched to active Slate UI design",
            badgeLabel = "SLATE",
            cardBgTopHex = 0xFFE3E9F3L,
            cardBgBottomHex = 0xFFB8C0CEL,
            borderColorHex = 0xFF8F6BFFL,
            borderAlpha = 0.56f,
            accentPrimaryHex = 0xFF35D6EAL,
            accentSecondaryHex = 0xFF8F6BFFL,
            titleColorHex = 0xFF1A1E27L,
            subtitleColorHex = 0xFF3F4656L,
            discBgHex = 0xFF14181FL,
            discRingHex = 0xFF8F6BFFL,
            discGrooveHex = 0xFF282E39L,
            unplayedTrackHex = 0xFF15181FL,
            unplayedTrackAlpha = 0.28f,
            controlTintHex = 0xFF1A1E27L,
            mutedControlTintHex = 0xFF5A6272L,
            playButtonContentHex = 0xFF101318L,
            cornerRadiusDp = 28f,
            isLightSurface = true
        )
        "Neo Light", "Cassette Tape" -> FloatingUiPreset.NEO_LIGHT.appearance.copy(
            title = "Neo Light (Auto)",
            subtitle = "Matched to active Neo Light design"
        )
        else -> {
            val primary = themePalette.c1Primary
            val secondary = themePalette.c2Secondary
            val primaryHex = primary.toHexLong()
            val secondaryHex = secondary.toHexLong()
            val onPrimaryHex = if (primary.luminance() > 0.54f) 0xFF090D16L else 0xFFFFFFFFL

            if (naturalTheme.isDark) {
                FloatingUiPreset.CLASSIC_STUDIO.appearance.copy(
                    id = "classic_dark_auto",
                    title = "Classic Dark (Auto)",
                    subtitle = "Matched to ${themePalette.name}",
                    badgeLabel = "AUTO",
                    cardBgTopHex = themePalette.surface.toHexLong(),
                    cardBgBottomHex = themePalette.background.toHexLong(),
                    borderColorHex = primaryHex,
                    borderAlpha = 0.42f,
                    accentPrimaryHex = primaryHex,
                    accentSecondaryHex = secondaryHex,
                    titleColorHex = 0xFFF8FAFFL,
                    subtitleColorHex = 0xFF94A3B8L,
                    discBgHex = 0xFF0A0D14L,
                    discRingHex = primaryHex,
                    discGrooveHex = 0xFF263042L,
                    unplayedTrackHex = 0xFFFFFFFFL,
                    unplayedTrackAlpha = 0.22f,
                    controlTintHex = 0xFFF8FAFFL,
                    mutedControlTintHex = 0xFF94A3B8L,
                    playButtonContentHex = onPrimaryHex
                )
            } else {
                FloatingUiPreset.NEO_LIGHT.appearance.copy(
                    id = "classic_light_auto",
                    title = "Classic Light (Auto)",
                    subtitle = "Matched to ${themePalette.name}",
                    badgeLabel = "AUTO",
                    cardBgTopHex = 0xFFFCFDFFL,
                    cardBgBottomHex = 0xFFEBF0F8L,
                    borderColorHex = primaryHex,
                    borderAlpha = 0.45f,
                    accentPrimaryHex = primaryHex,
                    accentSecondaryHex = secondaryHex,
                    titleColorHex = 0xFF0F172AL,
                    subtitleColorHex = 0xFF475569L,
                    discBgHex = 0xFFE2E8F0L,
                    discRingHex = primaryHex,
                    discGrooveHex = 0xFFCBD5E1L,
                    unplayedTrackHex = 0xFF0F172AL,
                    unplayedTrackAlpha = 0.14f,
                    controlTintHex = 0xFF0F172AL,
                    mutedControlTintHex = 0xFF64748BL,
                    playButtonContentHex = onPrimaryHex
                )
            }
        }
    }
}

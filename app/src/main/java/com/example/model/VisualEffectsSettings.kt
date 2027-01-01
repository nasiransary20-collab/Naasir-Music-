package com.example.model

enum class OrbitalWaveStyle(
    val id: String,
    val title: String,
    val subtitle: String
) {
    ORBITAL_VORTEX(
        id = "orbital_vortex",
        title = "Orbital Vortex",
        subtitle = "Swirling dual-axis oval rings with glowing 12 o'clock arc wedge"
    ),
    SONIC_RIPPLE(
        id = "sonic_ripple",
        title = "Sonic Pulse Ripple",
        subtitle = "Concentric expanding beat-synced sonar wave rings around the disc"
    ),
    RADIAL_EQ_HALO(
        id = "radial_eq_halo",
        title = "Radial EQ Halo",
        subtitle = "Dancing radial equalizer frequency spikes orbiting the play button"
    ),
    DOUBLE_HELIX(
        id = "double_helix",
        title = "Double Helix Wave",
        subtitle = "Twin counter-rotating sinusoidal harmonic ribbons wrapping the orb"
    ),
    SOLAR_CORONA(
        id = "solar_corona",
        title = "Solar Corona",
        subtitle = "Pulsing multi-petal luminous starlight corona aura wave"
    );

    companion object {
        fun fromId(id: String?): OrbitalWaveStyle =
            entries.firstOrNull { it.id == id } ?: ORBITAL_VORTEX
    }
}

enum class OrbitalWaveColor(
    val id: String,
    val title: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    ACID_LIME(
        id = "acid_lime",
        title = "Acid Lime",
        primaryHex = 0xFFBEF228L,
        secondaryHex = 0xFF84CC16L
    ),
    ELECTRIC_CYAN(
        id = "electric_cyan",
        title = "Electric Cyan",
        primaryHex = 0xFF00E5FFL,
        secondaryHex = 0xFF3B82F6L
    ),
    NEON_MAGENTA(
        id = "neon_magenta",
        title = "Neon Magenta",
        primaryHex = 0xFFFF2ED1L,
        secondaryHex = 0xFFA855F7L
    ),
    SOLAR_GOLD(
        id = "solar_gold",
        title = "Solar Gold",
        primaryHex = 0xFFFFD700L,
        secondaryHex = 0xFFFF7A00L
    ),
    CRIMSON_EMBER(
        id = "crimson_ember",
        title = "Crimson Ember",
        primaryHex = 0xFFFF3B5CL,
        secondaryHex = 0xFFFB923CL
    );

    companion object {
        fun fromId(id: String?): OrbitalWaveColor =
            entries.firstOrNull { it.id == id } ?: ACID_LIME
    }
}

data class OrbitalWaveSettings(
    val enabled: Boolean = true,
    val style: OrbitalWaveStyle = OrbitalWaveStyle.ORBITAL_VORTEX,
    val color: OrbitalWaveColor = OrbitalWaveColor.ACID_LIME
)

enum class NavPillSpringStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    GLOWING_PILL(
        id = "glowing_pill",
        title = "Spring Glowing Pill",
        subtitle = "Classic luminous neon capsule with rim glow & bouncy overshoot",
        badge = "Classic"
    ),
    LIQUID_JELLY(
        id = "liquid_jelly",
        title = "Liquid Jelly Stretch",
        subtitle = "Elastic jelly pill that stretches with drag speed & wobbles on drop",
        badge = "New 1"
    ),
    MAGNETIC_PLASMA(
        id = "magnetic_plasma",
        title = "Magnetic Plasma Dock",
        subtitle = "High-stiffness magnetic snap with dual-rail laser edge highlights",
        badge = "New 2"
    ),
    AURORA_SHIMMER(
        id = "aurora_shimmer",
        title = "Aurora Shimmer Wave",
        subtitle = "Prismatic flowing gradient aura with luminous top & bottom sheen",
        badge = "New 3"
    ),
    CYBER_PULSE_RING(
        id = "cyber_pulse_ring",
        title = "Cyber Pulse Ripple",
        subtitle = "3D levitating pill emitting expanding shockwave rings while sliding",
        badge = "New 4"
    );

    companion object {
        fun fromId(id: String?): NavPillSpringStyle =
            entries.firstOrNull { it.id == id } ?: GLOWING_PILL
    }
}

data class NavPillSettings(
    val enabled: Boolean = true,
    val style: NavPillSpringStyle = NavPillSpringStyle.GLOWING_PILL
)

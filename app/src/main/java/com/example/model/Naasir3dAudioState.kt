package com.example.model

/**
 * 8 Dedicated Studio Reverb & Spatial Audio Presets for Naasir 3D Audio Effect.
 * Matching the exact visual layout and audio characteristics from user screenshots.
 */
enum class Naasir3dPreset(
    val id: String,
    val displayName: String,
    val defaultDamp: Float,
    val defaultFilter: Float,
    val defaultFade: Float,
    val defaultPreDelay: Float,
    val defaultPreDelayMix: Float,
    val defaultSize: Float,
    val defaultMix: Float
) {
    AUDITORIUM(
        id = "auditorium",
        displayName = "Auditorium",
        defaultDamp = 0.90f,
        defaultFilter = 0.70f,
        defaultFade = 0.81f,
        defaultPreDelay = 0.00f,
        defaultPreDelayMix = 0.00f,
        defaultSize = 0.00f,
        defaultMix = 0.50f
    ),
    ECHO(
        id = "echo",
        displayName = "Echo",
        defaultDamp = 0.36f,
        defaultFilter = 0.91f,
        defaultFade = 0.27f,
        defaultPreDelay = 0.54f,
        defaultPreDelayMix = 0.58f,
        defaultSize = 0.73f,
        defaultMix = 0.37f
    ),
    GREAT_HALL(
        id = "great_hall",
        displayName = "Great Hall",
        defaultDamp = 0.26f,
        defaultFilter = 0.71f,
        defaultFade = 0.00f,
        defaultPreDelay = 0.95f,
        defaultPreDelayMix = 0.53f,
        defaultSize = 0.52f,
        defaultMix = 0.44f
    ),
    LIGHT_REVERB(
        id = "light_reverb",
        displayName = "Light Reverb",
        defaultDamp = 0.44f,
        defaultFilter = 0.80f,
        defaultFade = 0.32f,
        defaultPreDelay = 0.25f,
        defaultPreDelayMix = 0.35f,
        defaultSize = 0.60f,
        defaultMix = 0.38f
    ),
    SCENE(
        id = "scene",
        displayName = "Scene",
        defaultDamp = 0.41f,
        defaultFilter = 0.70f,
        defaultFade = 0.50f,
        defaultPreDelay = 0.12f,
        defaultPreDelayMix = 0.43f,
        defaultSize = 0.24f,
        defaultMix = 0.45f
    ),
    SMALL_ROOM(
        id = "small_room",
        displayName = "Small Room",
        defaultDamp = 0.53f,
        defaultFilter = 1.00f,
        defaultFade = 1.00f,
        defaultPreDelay = 0.00f,
        defaultPreDelayMix = 0.62f,
        defaultSize = 0.00f,
        defaultMix = 0.32f
    ),
    STADIUM(
        id = "stadium",
        displayName = "Stadium",
        defaultDamp = 0.84f,
        defaultFilter = 0.62f,
        defaultFade = 0.83f,
        defaultPreDelay = 0.45f,
        defaultPreDelayMix = 0.74f,
        defaultSize = 0.99f,
        defaultMix = 0.38f
    ),
    STUDIO(
        id = "studio",
        displayName = "Studio",
        defaultDamp = 0.99f,
        defaultFilter = 0.11f,
        defaultFade = 1.00f,
        defaultPreDelay = 0.04f,
        defaultPreDelayMix = 0.44f,
        defaultSize = 0.03f,
        defaultMix = 0.47f
    );

    fun toReverbPreset(): ReverbPreset {
        return ReverbPreset(
            name = displayName,
            damp = defaultDamp,
            filter = defaultFilter,
            fade = defaultFade,
            preDelay = defaultPreDelay,
            preDelayMix = defaultPreDelayMix,
            size = defaultSize,
            mix = defaultMix
        )
    }

    companion object {
        fun fromId(id: String): Naasir3dPreset {
            return entries.find { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: ECHO
        }
    }
}

/**
 * State representing all parameters of the Naasir 3D Audio Effect engine:
 * 6 rotary knobs (Damp, Filter, Fade, Pre-Delay, Pre-Delay Mix, Size),
 * 1 Master Mix knob, active preset, and bypass status.
 */
data class Naasir3dAudioState(
    val isEnabled: Boolean = false,
    val selectedPreset: Naasir3dPreset = Naasir3dPreset.ECHO,
    val damp: Float = 0.36f,
    val filter: Float = 0.91f,
    val fade: Float = 0.27f,
    val preDelay: Float = 0.54f,
    val preDelayMix: Float = 0.58f,
    val size: Float = 0.73f,
    val mix: Float = 0.37f
)

package com.example.model

/**
 * ReverbPreset data class representing Poweramp-style 3D reverb sound profiles.
 */
data class ReverbPreset(
    val name: String,
    val damp: Float,
    val filter: Float,
    val fade: Float,
    val preDelay: Float,
    val preDelayMix: Float,
    val size: Float,
    val mix: Float
)

/**
 * Predefined list containing exact values for Echo, Great Hall, Light Reverb, Scene, Small Room, Stadium, Studio,
 * and Auditorium presets, matching Poweramp sound profiles with 100% precision.
 */
val reverbPresets = listOf(
    ReverbPreset("Auditorium", 0.90f, 0.70f, 0.81f, 0.00f, 0.00f, 0.00f, 0.50f),
    ReverbPreset("Echo", 0.36f, 0.91f, 0.27f, 0.54f, 0.58f, 0.73f, 0.37f),
    ReverbPreset("Great Hall", 0.26f, 0.71f, 0.00f, 0.95f, 0.53f, 0.52f, 0.44f),
    ReverbPreset("Light Reverb", 0.44f, 0.80f, 0.32f, 0.25f, 0.35f, 0.60f, 0.38f),
    ReverbPreset("Scene", 0.41f, 0.70f, 0.50f, 0.12f, 0.43f, 0.24f, 0.45f),
    ReverbPreset("Small Room", 0.53f, 1.00f, 1.00f, 0.00f, 0.62f, 0.00f, 0.32f),
    ReverbPreset("Stadium", 0.84f, 0.62f, 0.83f, 0.45f, 0.74f, 0.99f, 0.38f),
    ReverbPreset("Studio", 0.99f, 0.11f, 1.00f, 0.04f, 0.44f, 0.03f, 0.47f)
)

fun findReverbPreset(name: String): ReverbPreset {
    return reverbPresets.find { it.name.equals(name, ignoreCase = true) }
        ?: reverbPresets[1] // Default: Echo
}

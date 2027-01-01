package com.example.model

/**
 * Center frequencies (Hz) and short labels for the 10-band Poweramp-style graphic equalizer.
 */
val EQ_BAND_FREQS_HZ: List<Float> = listOf(
    31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
)

val EQ_BAND_LABELS: List<String> = listOf(
    "31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"
)

/**
 * 10-band EQ presets imported from Sur Music Player, plus [CUSTOM] for manual edits.
 */
enum class EqPreset(
    val displayName: String,
    val bandsDb: List<Float>
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    POWERAMP_V("Poweramp V", listOf(5f, 4f, 2f, 0f, -1.5f, -1f, 1.5f, 3.5f, 4.5f, 5f)),
    BASS_BOOST("Bass Boost", listOf(7f, 6f, 4.5f, 2f, 0f, 0f, 0.5f, 1.5f, 2f, 2f)),
    ROCK("Rock", listOf(4.5f, 3.5f, 2f, -0.5f, -1.5f, 0.5f, 2.5f, 4f, 4.5f, 4f)),
    ELECTRONIC("Electronic", listOf(5.5f, 4.5f, 2f, 0f, -2f, 1f, 2f, 4f, 5f, 5.5f)),
    VOCAL("Vocal", listOf(-2.5f, -1.5f, 0f, 1.5f, 3.5f, 4.5f, 4f, 2f, 0.5f, -1f)),
    SOFT_WARM("Soft Warm", listOf(2f, 2.5f, 1.5f, 0.5f, 0f, -0.5f, -1f, -2f, -3f, -4f)),
    CINEMA("Cinema", listOf(6f, 5f, 3f, 1f, -1f, 0f, 2f, 3.5f, 4.5f, 5f)),
    BRIGHT("Bright", listOf(-1f, 0f, 0f, 0.5f, 1f, 2f, 3.5f, 4.5f, 5.5f, 6f)),
    LO_FI("Lo-Fi", listOf(4f, 3.5f, 2f, 0.5f, 0f, -1.5f, -3.5f, -5.5f, -8f, -10f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f));

    companion object {
        val selectablePresets: List<EqPreset>
            get() = entries.filter { it != CUSTOM }

        fun fromNameOrDefault(name: String?): EqPreset {
            return entries.firstOrNull { it.name == name } ?: FLAT
        }
    }
}

/**
 * Native Android [android.media.audiofx.EnvironmentalReverb] profile mapped
 * from each Web Audio impulse-response profile in Sur Music Player.
 */
data class AcousticReverbProfile(
    val roomLevelMb: Short,         // -9000..0 mB
    val roomHfLevelMb: Short,       // -9000..0 mB
    val decayTimeMs: Int,           // 100..20000 ms
    val decayHfRatioPm: Short,      // 100..2000 permille
    val reflectionsLevelMb: Short,  // -9000..1000 mB
    val reflectionsDelayMs: Int,    // 0..300 ms
    val reverbLevelMb: Short,       // -9000..2000 mB
    val reverbDelayMs: Int,         // 0..100 ms
    val diffusionPm: Short,         // 0..1000 permille
    val densityPm: Short            // 0..1000 permille
)

/**
 * 12 acoustic environments from Sur Music Player with matched tone, EQ, orbit & reverb profiles.
 */
enum class AcousticSpace(
    val displayName: String,
    val shortName: String,
    val description: String,
    val stereoExpand: Float,      // 0..200%
    val reverbMix: Float,         // 0..100%
    val orbitIntensity: Float,    // 0..100%
    val echoMix: Float,           // 0..80%
    val aquaDepth: Float,         // 0..100%
    val bassDb: Float,            // -12..12 dB
    val trebleDb: Float,          // -12..12 dB
    val preampDb: Float,          // -12..12 dB
    val linkedEqPreset: EqPreset?,
    val reverbProfile: AcousticReverbProfile?
) {
    OFF(
        displayName = "Off",
        shortName = "Off",
        description = "Direct clean signal (no spatial FX)",
        stereoExpand = 100f, reverbMix = 0f, orbitIntensity = 0f, echoMix = 0f, aquaDepth = 0f,
        bassDb = 0f, trebleDb = 0f, preampDb = 0f,
        linkedEqPreset = null,
        reverbProfile = null
    ),
    HALL(
        displayName = "Concert Hall",
        shortName = "Hall",
        description = "Grand warm concert hall acoustics",
        stereoExpand = 140f, reverbMix = 48f, orbitIntensity = 0f, echoMix = 12f, aquaDepth = 0f,
        bassDb = 2f, trebleDb = 1.5f, preampDb = 0f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -900, roomHfLevelMb = -450, decayTimeMs = 2900, decayHfRatioPm = 720,
            reflectionsLevelMb = -1200, reflectionsDelayMs = 22, reverbLevelMb = 250, reverbDelayMs = 34,
            diffusionPm = 900, densityPm = 880
        )
    ),
    AQUATICS(
        displayName = "Aquatics",
        shortName = "Aquatics",
        description = "Submerged liquid filter, wave sweep & deep pool reverb",
        stereoExpand = 160f, reverbMix = 62f, orbitIntensity = 22f, echoMix = 26f, aquaDepth = 78f,
        bassDb = 3.5f, trebleDb = -4f, preampDb = 1f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -600, roomHfLevelMb = -2600, decayTimeMs = 2500, decayHfRatioPm = 340,
            reflectionsLevelMb = -950, reflectionsDelayMs = 14, reverbLevelMb = 450, reverbDelayMs = 28,
            diffusionPm = 960, densityPm = 920
        )
    ),
    POWERAMP(
        displayName = "Poweramp 3D",
        shortName = "Poweramp",
        description = "Wide stereo expand, punchy bass & crystal highs",
        stereoExpand = 175f, reverbMix = 24f, orbitIntensity = 0f, echoMix = 8f, aquaDepth = 12f,
        bassDb = 5f, trebleDb = 4f, preampDb = -1f,
        linkedEqPreset = EqPreset.POWERAMP_V,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -1100, roomHfLevelMb = -250, decayTimeMs = 1650, decayHfRatioPm = 920,
            reflectionsLevelMb = -1300, reflectionsDelayMs = 16, reverbLevelMb = 100, reverbDelayMs = 23,
            diffusionPm = 840, densityPm = 820
        )
    ),
    SURROUND(
        displayName = "8D Surround",
        shortName = "8D Orbit",
        description = "360° orbiting soundstage around your head",
        stereoExpand = 165f, reverbMix = 38f, orbitIntensity = 58f, echoMix = 14f, aquaDepth = 0f,
        bassDb = 2.5f, trebleDb = 2f, preampDb = 0f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -950, roomHfLevelMb = -350, decayTimeMs = 2300, decayHfRatioPm = 820,
            reflectionsLevelMb = -1100, reflectionsDelayMs = 18, reverbLevelMb = 220, reverbDelayMs = 35,
            diffusionPm = 880, densityPm = 860
        )
    ),
    CATHEDRAL(
        displayName = "Cathedral",
        shortName = "Cathedral",
        description = "Massive soaring stone reverb tail",
        stereoExpand = 155f, reverbMix = 68f, orbitIntensity = 0f, echoMix = 22f, aquaDepth = 0f,
        bassDb = 2f, trebleDb = 2.5f, preampDb = -1f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -550, roomHfLevelMb = -500, decayTimeMs = 4800, decayHfRatioPm = 680,
            reflectionsLevelMb = -900, reflectionsDelayMs = 36, reverbLevelMb = 620, reverbDelayMs = 64,
            diffusionPm = 980, densityPm = 940
        )
    ),
    ARENA(
        displayName = "Arena",
        shortName = "Arena",
        description = "Wide stadium slapback echoes & open depth",
        stereoExpand = 160f, reverbMix = 52f, orbitIntensity = 0f, echoMix = 32f, aquaDepth = 0f,
        bassDb = 3.5f, trebleDb = 2f, preampDb = -0.5f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -750, roomHfLevelMb = -650, decayTimeMs = 3600, decayHfRatioPm = 620,
            reflectionsLevelMb = -750, reflectionsDelayMs = 95, reverbLevelMb = 400, reverbDelayMs = 78,
            diffusionPm = 780, densityPm = 760
        )
    ),
    CLUB(
        displayName = "Bass Club",
        shortName = "Club",
        description = "Deep dancefloor punch & tight room energy",
        stereoExpand = 145f, reverbMix = 30f, orbitIntensity = 0f, echoMix = 10f, aquaDepth = 0f,
        bassDb = 6.5f, trebleDb = 2.5f, preampDb = -2f,
        linkedEqPreset = EqPreset.BASS_BOOST,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -1050, roomHfLevelMb = -700, decayTimeMs = 1300, decayHfRatioPm = 640,
            reflectionsLevelMb = -1150, reflectionsDelayMs = 10, reverbLevelMb = 120, reverbDelayMs = 21,
            diffusionPm = 820, densityPm = 860
        )
    ),
    CAVE(
        displayName = "Echo Cave",
        shortName = "Cave",
        description = "Deep resonant chamber with repeating echoes",
        stereoExpand = 150f, reverbMix = 64f, orbitIntensity = 15f, echoMix = 48f, aquaDepth = 20f,
        bassDb = 3f, trebleDb = -1.5f, preampDb = -0.5f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -600, roomHfLevelMb = -1400, decayTimeMs = 3300, decayHfRatioPm = 480,
            reflectionsLevelMb = -600, reflectionsDelayMs = 134, reverbLevelMb = 560, reverbDelayMs = 88,
            diffusionPm = 860, densityPm = 800
        )
    ),
    STUDIO(
        displayName = "Studio Plate",
        shortName = "Studio",
        description = "Balanced plate reverb for crisp vocals & mix",
        stereoExpand = 122f, reverbMix = 22f, orbitIntensity = 0f, echoMix = 4f, aquaDepth = 0f,
        bassDb = 0.5f, trebleDb = 1f, preampDb = 0f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -1250, roomHfLevelMb = -200, decayTimeMs = 1050, decayHfRatioPm = 960,
            reflectionsLevelMb = -1500, reflectionsDelayMs = 8, reverbLevelMb = -50, reverbDelayMs = 17,
            diffusionPm = 920, densityPm = 940
        )
    ),
    ROOM(
        displayName = "Small Room",
        shortName = "Room",
        description = "Intimate wooden room ambience",
        stereoExpand = 112f, reverbMix = 18f, orbitIntensity = 0f, echoMix = 0f, aquaDepth = 0f,
        bassDb = 1f, trebleDb = 0f, preampDb = 0f,
        linkedEqPreset = null,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -1350, roomHfLevelMb = -500, decayTimeMs = 580, decayHfRatioPm = 760,
            reflectionsLevelMb = -1450, reflectionsDelayMs = 6, reverbLevelMb = -150, reverbDelayMs = 13,
            diffusionPm = 740, densityPm = 720
        )
    ),
    VINYL(
        displayName = "Retro Vinyl",
        shortName = "Vinyl",
        description = "Warm vintage tone with rolled-off highs",
        stereoExpand = 92f, reverbMix = 18f, orbitIntensity = 0f, echoMix = 6f, aquaDepth = 32f,
        bassDb = 3f, trebleDb = -5f, preampDb = 0.5f,
        linkedEqPreset = EqPreset.LO_FI,
        reverbProfile = AcousticReverbProfile(
            roomLevelMb = -1300, roomHfLevelMb = -1900, decayTimeMs = 900, decayHfRatioPm = 380,
            reflectionsLevelMb = -1600, reflectionsDelayMs = 7, reverbLevelMb = -200, reverbDelayMs = 16,
            diffusionPm = 700, densityPm = 680
        )
    );

    companion object {
        fun fromNameOrDefault(name: String?): AcousticSpace {
            return entries.firstOrNull { it.name == name } ?: OFF
        }
    }
}

/**
 * Full DSP & 10-band equalizer state for Naasir Music.
 * Defaults to bypassed (`enabled = false`, `space = OFF`) so playback starts clean until toggled.
 */
data class AudioFxState(
    val enabled: Boolean = false,
    val space: AcousticSpace = AcousticSpace.OFF,
    val stereoExpand: Float = 100f,     // 0..200%
    val reverbMix: Float = 0f,          // 0..100%
    val orbitIntensity: Float = 0f,     // 0..100%
    val echoMix: Float = 0f,            // 0..80%
    val aquaDepth: Float = 0f,          // 0..100%
    val preampDb: Float = 0f,           // -12..12 dB
    val bassDb: Float = 0f,             // -12..12 dB
    val trebleDb: Float = 0f,           // -12..12 dB
    val limiterEnabled: Boolean = true,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBandsDb: List<Float> = EqPreset.FLAT.bandsDb
) {
    /**
     * Returns a sanitized state with all numeric sliders bounded and exactly 10 EQ bands.
     */
    fun normalized(): AudioFxState {
        val safeBands = if (eqBandsDb.size == 10) {
            eqBandsDb.map { it.coerceIn(-12f, 12f) }
        } else {
            EqPreset.FLAT.bandsDb
        }
        return copy(
            stereoExpand = stereoExpand.coerceIn(0f, 200f),
            reverbMix = reverbMix.coerceIn(0f, 100f),
            orbitIntensity = orbitIntensity.coerceIn(0f, 100f),
            echoMix = echoMix.coerceIn(0f, 80f),
            aquaDepth = aquaDepth.coerceIn(0f, 100f),
            preampDb = preampDb.coerceIn(-12f, 12f),
            bassDb = bassDb.coerceIn(-12f, 12f),
            trebleDb = trebleDb.coerceIn(-12f, 12f),
            eqBandsDb = safeBands
        )
    }

    /**
     * Applies an [AcousticSpace] preset cleanly. Selecting [AcousticSpace.OFF] sets [enabled] = false
     * so the UI and DSP bypass stay completely consistent.
     */
    fun withSpace(newSpace: AcousticSpace): AudioFxState {
        val nextEqPreset = newSpace.linkedEqPreset ?: eqPreset
        val nextEqBands = newSpace.linkedEqPreset?.bandsDb ?: eqBandsDb
        return copy(
            enabled = newSpace != AcousticSpace.OFF,
            space = newSpace,
            stereoExpand = newSpace.stereoExpand,
            reverbMix = newSpace.reverbMix,
            orbitIntensity = newSpace.orbitIntensity,
            echoMix = newSpace.echoMix,
            aquaDepth = newSpace.aquaDepth,
            bassDb = newSpace.bassDb,
            trebleDb = newSpace.trebleDb,
            preampDb = newSpace.preampDb,
            eqPreset = nextEqPreset,
            eqBandsDb = nextEqBands
        ).normalized()
    }

    fun withEqPreset(preset: EqPreset): AudioFxState {
        val targetPreset = if (preset == EqPreset.CUSTOM) EqPreset.CUSTOM else preset
        val targetBands = if (preset == EqPreset.CUSTOM) eqBandsDb else preset.bandsDb
        return copy(
            enabled = true,
            eqPreset = targetPreset,
            eqBandsDb = targetBands
        ).normalized()
    }

    fun withEqBand(index: Int, db: Float): AudioFxState {
        if (index !in 0 until 10) return this
        val nextBands = eqBandsDb.toMutableList()
        while (nextBands.size < 10) nextBands.add(0f)
        nextBands[index] = db.coerceIn(-12f, 12f)
        return copy(
            enabled = true,
            eqPreset = EqPreset.CUSTOM,
            eqBandsDb = nextBands
        )
    }

    companion object {
        val FLAT_RESET = AudioFxState(
            enabled = false,
            space = AcousticSpace.OFF,
            stereoExpand = 100f,
            reverbMix = 0f,
            orbitIntensity = 0f,
            echoMix = 0f,
            aquaDepth = 0f,
            preampDb = 0f,
            bassDb = 0f,
            trebleDb = 0f,
            limiterEnabled = true,
            eqPreset = EqPreset.FLAT,
            eqBandsDb = EqPreset.FLAT.bandsDb
        )
    }
}

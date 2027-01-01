package com.example

import com.example.audio.AudioFxEngine
import com.example.model.AcousticSpace
import com.example.model.AudioFxState
import com.example.model.EQ_BAND_FREQS_HZ
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFxModelsTest {

    @Test
    fun `all 12 acoustic spaces exist and non-off spaces carry reverb profiles`() {
        assertEquals(12, AcousticSpace.entries.size)
        assertNull(AcousticSpace.OFF.reverbProfile)
        AcousticSpace.entries
            .filter { it != AcousticSpace.OFF }
            .forEach { space ->
                assertNotNull("Expected reverbProfile for $space", space.reverbProfile)
            }
    }

    @Test
    fun `all eq presets define exactly 10 bands`() {
        assertEquals(10, EQ_BAND_FREQS_HZ.size)
        assertEquals(10, EQ_BAND_LABELS.size)
        assertEquals(10, EqPreset.selectablePresets.size)
        EqPreset.entries.forEach { preset ->
            assertEquals("Expected 10 bands for $preset", 10, preset.bandsDb.size)
        }
    }

    @Test
    fun `withSpace applies linked eq preset and sets enabled consistently`() {
        val poweramp = AudioFxState().withSpace(AcousticSpace.POWERAMP)
        assertTrue(poweramp.enabled)
        assertEquals(AcousticSpace.POWERAMP, poweramp.space)
        assertEquals(175f, poweramp.stereoExpand, 0.01f)
        assertEquals(EqPreset.POWERAMP_V, poweramp.eqPreset)
        assertEquals(EqPreset.POWERAMP_V.bandsDb, poweramp.eqBandsDb)

        val off = poweramp.withSpace(AcousticSpace.OFF)
        assertFalse(off.enabled)
        assertEquals(AcousticSpace.OFF, off.space)
        assertEquals(100f, off.stereoExpand, 0.01f)
        assertEquals(0f, off.reverbMix, 0.01f)
    }

    @Test
    fun `custom eq band edits switch preset to CUSTOM and preserve values`() {
        val custom = AudioFxState()
            .withEqBand(0, 6.5f)
            .withEqBand(9, -15f) // should clamp to -12
        assertTrue(custom.enabled)
        assertEquals(EqPreset.CUSTOM, custom.eqPreset)
        assertEquals(6.5f, custom.eqBandsDb[0], 0.01f)
        assertEquals(-12f, custom.eqBandsDb[9], 0.01f)
        assertEquals(custom, AudioFxState.fromSafeCopy(custom))
    }

    @Test
    fun `normalized clamps all out-of-range parameters`() {
        val bad = AudioFxState(
            stereoExpand = 450f,
            reverbMix = -20f,
            orbitIntensity = 180f,
            echoMix = 120f,
            aquaDepth = 130f,
            preampDb = 30f,
            bassDb = -25f,
            trebleDb = 19f,
            eqBandsDb = listOf(1f, 2f) // invalid size
        ).normalized()

        assertEquals(200f, bad.stereoExpand, 0.01f)
        assertEquals(0f, bad.reverbMix, 0.01f)
        assertEquals(100f, bad.orbitIntensity, 0.01f)
        assertEquals(80f, bad.echoMix, 0.01f)
        assertEquals(100f, bad.aquaDepth, 0.01f)
        assertEquals(12f, bad.preampDb, 0.01f)
        assertEquals(-12f, bad.bassDb, 0.01f)
        assertEquals(12f, bad.trebleDb, 0.01f)
        assertEquals(10, bad.eqBandsDb.size)
    }

    @Test
    fun `dsp helper math behaves predictably`() {
        assertEquals(0f, AudioFxEngine.computeAuxSendLevel(AudioFxState.FLAT_RESET), 0.001f)
        val hall = AudioFxState().withSpace(AcousticSpace.HALL)
        assertTrue(AudioFxEngine.computeAuxSendLevel(hall) > 0.3f)

        // Tone shelves affect low and high bands without coloring mids
        assertTrue(AudioFxEngine.computeToneShelfBias(0, 6f, 0f) > 0f)
        assertEquals(0f, AudioFxEngine.computeToneShelfBias(4, 6f, 6f), 0.001f)
        assertTrue(AudioFxEngine.computeToneShelfBias(9, 0f, 6f) > 0f)

        // Aquatics cuts high bands deeply and leaves sub-bass untouched
        assertEquals(0f, AudioFxEngine.computeAquaBandCutDb(0, 0.8f, true, 0.5f), 0.001f)
        assertTrue(AudioFxEngine.computeAquaBandCutDb(9, 0.8f, true, 0.5f) < -8f)

        // Closest band mapping works across standard 5-band Android frequencies
        assertEquals(1, AudioFxEngine.findClosestEqBandIndex(60f))
        assertEquals(3, AudioFxEngine.findClosestEqBandIndex(230f))
        assertEquals(5, AudioFxEngine.findClosestEqBandIndex(910f))
        assertEquals(7, AudioFxEngine.findClosestEqBandIndex(3600f))
        assertEquals(9, AudioFxEngine.findClosestEqBandIndex(14000f))
    }

    private fun AudioFxState.Companion.fromSafeCopy(src: AudioFxState): AudioFxState {
        return src.copy(
            eqPreset = EqPreset.fromNameOrDefault(src.eqPreset.name),
            space = AcousticSpace.fromNameOrDefault(src.space.name)
        ).normalized()
    }
}

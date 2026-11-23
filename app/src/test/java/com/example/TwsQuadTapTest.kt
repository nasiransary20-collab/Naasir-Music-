package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.audio.TwsAudioDeviceHelper
import com.example.audio.TwsQuadTapDetector
import com.example.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwsQuadTapTest {

    @Test
    fun `four consecutive taps within window with TWS connected triggers Repeat 1 and restores initial play state`() {
        var now = 1000L
        val detector = TwsQuadTapDetector(timeProvider = { now })

        val tap1 = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true)
        assertFalse(tap1.triggered)

        now += 250L
        val tap2 = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false)
        assertFalse(tap2.triggered)

        now += 250L
        val tap3 = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true)
        assertFalse(tap3.triggered)

        now += 250L
        val tap4 = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false)
        assertTrue(tap4.triggered)
        // Initial playing state at Tap 1 was true
        assertTrue(tap4.restorePlayingState)
    }

    @Test
    fun `four spaced single taps with 1100ms gaps within 7000ms window trigger Repeat 1`() {
        var now = 5000L
        val detector = TwsQuadTapDetector(timeProvider = { now })

        // Simulates 4 separate single Play/Pause taps (~1.1s apart) so TWS does not enter Gaming Mode
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)
        now += 1100L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        now += 1100L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)
        now += 1100L
        val tap4 = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true)

        assertTrue(tap4.triggered)
        assertFalse(tap4.restorePlayingState)
    }

    @Test
    fun `taps do not trigger when external TWS or headset is disconnected`() {
        var now = 1000L
        val detector = TwsQuadTapDetector(timeProvider = { now })

        repeat(4) {
            now += 250L
            val result = detector.registerTap(isExternalAudioConnected = false, currentlyPlaying = true)
            assertFalse(result.triggered)
        }
    }

    @Test
    fun `stale taps outside 7000ms window expire and require full 4 fresh taps`() {
        var now = 1000L
        val detector = TwsQuadTapDetector(timeProvider = { now })

        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        now += 200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)

        // Wait past 7000ms window so earlier taps expire
        now += 7200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        now += 200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)
        now += 200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        now += 200L
        val fourthFresh = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false)
        assertTrue(fourthFresh.triggered)
    }

    @Test
    fun `hardware bounce under 60ms and post-trigger cooldown under 700ms are ignored`() {
        var now = 1000L
        val detector = TwsQuadTapDetector(timeProvider = { now })

        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        // Bounce 20ms later -> ignored
        now += 20L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)

        now += 200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false).triggered)
        now += 200L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
        now += 200L
        // Only 3 valid taps so far -> 4th valid tap triggers now
        val triggeredResult = detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = false)
        assertTrue(triggeredResult.triggered)

        // Trailing taps inside 700ms cooldown should be ignored
        now += 300L
        assertFalse(detector.registerTap(isExternalAudioConnected = true, currentlyPlaying = true).triggered)
    }

    @Test
    fun `AudioPlayerManager enableRepeatOne directly sets RepeatMode ONE from OFF or ALL`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)

        player.setRepeatMode(RepeatMode.OFF)
        assertEquals(RepeatMode.OFF, player.state.value.repeatMode)

        player.enableRepeatOne()
        assertEquals(RepeatMode.ONE, player.state.value.repeatMode)

        player.setRepeatMode(RepeatMode.ALL)
        assertEquals(RepeatMode.ALL, player.state.value.repeatMode)

        player.enableRepeatOne()
        assertEquals(RepeatMode.ONE, player.state.value.repeatMode)
    }

    @Test
    fun `TwsAudioDeviceHelper checks output devices safely without throwing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Just verify safe execution on Robolectric environment
        val connected = TwsAudioDeviceHelper.isExternalHeadsetOrTwsConnected(context)
        assertFalse(connected)
    }
}

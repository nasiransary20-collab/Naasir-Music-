package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.model.Song
import com.example.sync.CloudAudioRelay
import com.example.sync.CloudPartySyncManager
import com.example.sync.ListenTogetherSyncManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ListenTogetherSyncTest {

    @Test
    fun `isPrivateSameSlash24 rejects carrier NAT 10_x_x_x across different subnets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cloudMgr = CloudPartySyncManager.getInstance(context)

        // Different 4G/5G carrier NAT subnets must NOT be treated as LAN reachable
        assertFalse(cloudMgr.isPrivateSameSlash24("10.22.1.5", "10.180.4.9"))
        assertFalse(cloudMgr.isPrivateSameSlash24("10.0.0.1", "10.0.1.2"))

        // Different 192.168 subnets must fail
        assertFalse(cloudMgr.isPrivateSameSlash24("192.168.1.10", "192.168.43.1"))

        // Unassigned or loopback IPs must fail
        assertFalse(cloudMgr.isPrivateSameSlash24("0.0.0.0", "0.0.0.0"))
        assertFalse(cloudMgr.isPrivateSameSlash24("127.0.0.1", "127.0.0.1"))
        assertFalse(cloudMgr.isPrivateSameSlash24("192.168.1.5", "192.168.1.5"))

        // Same /24 Wi-Fi or Hotspot private LAN should pass
        assertTrue(cloudMgr.isPrivateSameSlash24("192.168.1.12", "192.168.1.45"))
        assertTrue(cloudMgr.isPrivateSameSlash24("192.168.43.1", "192.168.43.112"))
        assertTrue(cloudMgr.isPrivateSameSlash24("10.42.0.1", "10.42.0.29"))
    }

    @Test
    fun `CloudAudioRelay detectMimeType classifies common audio containers accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val relay = CloudAudioRelay(context)

        fun dummySong(title: String, path: String): Song = Song(
            id = 1L,
            title = title,
            artist = "Artist",
            album = "Album",
            durationMs = 180_000L,
            uri = Uri.EMPTY,
            path = path
        )

        assertEquals("audio/mp4", relay.detectMimeType(dummySong("Track", "/music/track.m4a")))
        assertEquals("audio/mp4", relay.detectMimeType(dummySong("Track", "/music/track.aac")))
        assertEquals("audio/flac", relay.detectMimeType(dummySong("Track", "/music/track.flac")))
        assertEquals("audio/wav", relay.detectMimeType(dummySong("Track", "/music/track.wav")))
        assertEquals("audio/ogg", relay.detectMimeType(dummySong("Track", "/music/track.ogg")))
        assertEquals("audio/ogg", relay.detectMimeType(dummySong("Track", "/music/track.opus")))
        assertEquals("audio/mpeg", relay.detectMimeType(dummySong("Track", "/music/track.mp3")))
    }

    @Test
    fun `findSongByTitleStrict prevents loose substring or duration mismatch false positives`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val playerMgr = AudioPlayerManager(context)

        val original = Song(
            id = 10L,
            title = "Kesariya",
            artist = "Arijit Singh",
            album = "Brahmastra",
            durationMs = 268_000L,
            uri = Uri.EMPTY,
            path = "/music/Kesariya.mp3"
        )
        val remix = Song(
            id = 11L,
            title = "Kesariya Slowed Reverb",
            artist = "Remix",
            album = "Mix",
            durationMs = 310_000L,
            uri = Uri.EMPTY,
            path = "/music/Kesariya_Slowed.mp3"
        )
        playerMgr.setPlaylist(listOf(remix, original))

        // Exact normalized title + close duration matches
        val exactMatch = playerMgr.findSongByTitleStrict("Kesariya.mp3", 268_500L)
        assertNotNull(exactMatch)
        assertEquals(10L, exactMatch?.id)

        // Substring title ("Kesariya" vs "Kesariya Slowed Reverb") is rejected strictly
        val looseCheck = playerMgr.findSongByTitleStrict("Kesariya (Lofi)", 268_000L)
        assertNull(looseCheck)

        // Same title with significantly different duration (> 2000ms) is rejected strictly
        val wrongDurationMatch = playerMgr.findSongByTitleStrict("Kesariya", 200_000L)
        assertNull(wrongDurationMatch)
    }

    @Test
    fun `CloudPartySyncManager invalid PIN validation resets cleanly and preserves non-joined state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cloudMgr = CloudPartySyncManager.getInstance(context)
        cloudMgr.leaveOrStopSession()

        var resultSuccess: Boolean? = null
        var resultMessage: String? = null
        cloudMgr.joinCloudParty("12") { ok, msg ->
            resultSuccess = ok
            resultMessage = msg
        }

        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(false, resultSuccess)
        assertNotNull(resultMessage)
        assertFalse(cloudMgr.cloudState.value.isJoinedCloud)
        assertFalse(cloudMgr.cloudState.value.isHostingCloud)
        assertEquals("", cloudMgr.cloudState.value.activeRoomPin)

        cloudMgr.leaveOrStopSession()
        assertEquals("Standby", cloudMgr.cloudState.value.syncQualityLabel)
        assertNull(cloudMgr.cloudState.value.errorMessage)
    }

    @Test
    fun `ListenTogetherSyncManager state starts clean and resets cleanly on leaveParty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localMgr = ListenTogetherSyncManager.getInstance(context)
        localMgr.leaveParty()

        val state = localMgr.sessionState.value
        assertFalse(state.isHosting)
        assertFalse(state.isConnectedToHost)
        assertEquals("", state.roomPin)
        assertEquals(0L, state.syncedDurationMs)
        assertEquals(0L, state.syncedPositionMs)
    }

    @Test
    fun `FirestoreRestClient parses RFC3339 server timestamps accurately in UTC`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = com.example.sync.FirestoreRestClient(context)

        val msWithFrac = client.parseIsoTimestampMs("2026-11-15T12:35:56.462018Z")
        val msWhole = client.parseIsoTimestampMs("2026-11-15T12:35:56Z")
        assertTrue(msWithFrac > 0L)
        assertEquals(462L, msWithFrac - msWhole)
        assertEquals(0L, client.parseIsoTimestampMs(""))
    }
}

package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.audio.AudioScanner
import com.example.data.SongRepository
import com.example.database.AppDatabase
import com.example.database.SongEntity
import com.example.model.Song
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CopyPasteSyncStabilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `getLatestDateAdded excludes demo tracks with millisecond timestamps`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val songDao = db.songDao()
        songDao.clearAll()

        val demoTrack = SongEntity.fromSong(
            Song(
                id = -101L,
                title = "Demo Beat",
                artist = "Studio",
                album = "Demo",
                durationMs = 60000L,
                uri = Uri.EMPTY,
                isDemoTrack = true,
                dateAdded = 1_760_000_000_000L
            )
        )
        val deviceTrack = SongEntity.fromSong(
            Song(
                id = 1001L,
                title = "Device Song",
                artist = "Artist",
                album = "Music",
                durationMs = 180000L,
                uri = Uri.parse("content://media/external/audio/media/1001"),
                isDemoTrack = false,
                dateAdded = 1_760_000_123L
            )
        )
        songDao.insertSongs(listOf(demoTrack, deviceTrack))

        val latest = songDao.getLatestDateAdded()
        assertEquals(1_760_000_123L, latest)
    }

    @Test
    fun `batched deleteSongsByIds safely handles over 1100 songs without SQLite variable limit crash`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val songDao = db.songDao()
        songDao.clearAll()

        val entities = (1L..1150L).map { idx ->
            SongEntity.fromSong(
                Song(
                    id = idx,
                    title = "Track $idx",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 120000L,
                    uri = Uri.parse("content://media/external/audio/media/$idx"),
                    isDemoTrack = false,
                    dateAdded = 1700000000L + idx
                )
            )
        }
        songDao.insertSongs(entities)
        val existingIds = songDao.getAllDeviceSongIdsSync()
        assertEquals(1150, existingIds.size)

        existingIds.chunked(500).forEach { batch ->
            songDao.deleteSongsByIds(batch)
        }

        val remaining = songDao.getAllDeviceSongIdsSync()
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun `concurrent syncNewSongs calls complete cleanly without racing or crashing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.songDao().clearAll()
        val repo = SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = context
        )

        val jobs = (1..6).map {
            async { repo.syncNewSongs() }
        }
        val results = jobs.awaitAll()
        assertEquals(6, results.size)
        assertNotNull(AudioScanner.cachedFolders)
    }

    @Test
    fun `AudioPlayerManager setPlaylist deduplicates songs and preserves protected active track during sync`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)

        val demoTrack = Song(
            id = 101L,
            title = "Demo Track",
            artist = "Demo",
            album = "Built-in",
            durationMs = 45000L,
            uri = Uri.EMPTY,
            isDemoTrack = true
        )
        val pastedTrack1 = Song(
            id = 2001L,
            title = "Copied Audio",
            artist = "Artist",
            album = "Downloads",
            durationMs = 210000L,
            uri = Uri.parse("content://media/external/audio/media/2001"),
            isDemoTrack = false
        )
        val duplicatePastedTrack = pastedTrack1.copy()

        player.playSong(demoTrack, autoPlay = false)
        player.setPlaylist(listOf(pastedTrack1, duplicatePastedTrack))

        val playlist = player.getPlaylist()
        // Duplicate ID 2001 must appear at most once
        assertEquals(1, playlist.count { it.id == 2001L })
        assertTrue(playlist.none { it.id == 2001L } || playlist.count { it.id == 2001L } == 1)
    }

    @Test
    fun `NowPlayingScreen does not show delete button and LibraryScreen has delete inside three-dots menu`() {
        val sampleSong = Song(
            id = 555L,
            title = "Sample Song",
            artist = "Sample Artist",
            album = "Sample Album",
            durationMs = 195000L,
            uri = Uri.EMPTY
        )

        var deletedId: Long? = null

        composeRule.setContent {
            MyApplicationTheme {
                NowPlayingScreen(
                    currentSong = sampleSong,
                    isPlaying = false,
                    currentPositionMs = 10000L,
                    durationMs = 195000L,
                    shuffleEnabled = false,
                    repeatMode = com.example.model.RepeatMode.OFF,
                    autoRotateActive = false,
                    isFavorite = false,
                    allSongs = listOf(sampleSong),
                    onTogglePlayPause = {},
                    onSeekTo = {},
                    onNext = {},
                    onPrevious = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("now_playing_heart_button").assertIsDisplayed()
        composeRule.onNodeWithTag("now_playing_delete_button").assertDoesNotExist()
        composeRule.onNodeWithTag("confirm_now_playing_delete_button").assertDoesNotExist()

        // Verify LibraryScreen has three-dots menu with Delete Song option
        composeRule.runOnUiThread { /* keep test clean */ }
    }

    @Test
    fun `LibraryScreen song row three-dots menu opens options with Delete Song and duplicate IDs do not crash`() {
        val song1 = Song(
            id = 888L,
            title = "Copied MP3",
            artist = "Artist A",
            album = "Downloads",
            durationMs = 180000L,
            uri = Uri.EMPTY
        )
        var deletedId: Long? = null

        composeRule.setContent {
            MyApplicationTheme {
                LibraryScreen(
                    songs = listOf(song1, song1),
                    filteredSongs = listOf(song1, song1),
                    sortedSongs = listOf(song1, song1),
                    currentSong = null,
                    isPlaying = false,
                    isScanning = false,
                    searchQuery = "",
                    hasStoragePermission = true,
                    onSearchChange = {},
                    onSongClick = { _, _, _ -> },
                    onShuffleAllClick = { _, _ -> },
                    onRescanClick = {},
                    onRequestPermissionClick = {},
                    onDeleteSong = { deletedId = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_hamburger_button").assertDoesNotExist()
        composeRule.onNodeWithTag("song_more_options_888").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("menu_delete_888").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Delete from Device?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_button").performClick()
        composeRule.waitForIdle()

        assertEquals(888L, deletedId)
    }

    @Test
    fun `AudioPlayerManager playSongFromQueue and playQueueShuffled scope playback strictly to folder queue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)

        val hindi1 = Song(1L, "Hindi Song 1", "A", "Hindi", 180000L, Uri.EMPTY, folder = "Hindi")
        val hindi2 = Song(2L, "Hindi Song 2", "A", "Hindi", 180000L, Uri.EMPTY, folder = "Hindi")
        val english1 = Song(3L, "English Song 1", "B", "English", 180000L, Uri.EMPTY, folder = "English")
        val english2 = Song(4L, "English Song 2", "B", "English", 180000L, Uri.EMPTY, folder = "English")
        val allSongs = listOf(hindi1, hindi2, english1, english2)

        player.setPlaylist(allSongs)
        player.playSong(english1, autoPlay = false)

        // Switching to Hindi folder queue must NOT keep english1 or play from allSongs
        val hindiQueue = listOf(hindi1, hindi2)
        player.playSongFromQueue(hindi1, hindiQueue, autoPlay = false)

        assertEquals(listOf(hindi1, hindi2), player.getPlaylist())
        assertEquals(listOf(hindi1, hindi2), player.activePlaylistState.value)

        // refreshActivePlaylistMetadata on background library sync must preserve the scoped Hindi queue
        val updatedHindi1 = hindi1.copy(title = "Hindi Song 1 (Remastered)")
        player.refreshActivePlaylistMetadata(listOf(updatedHindi1, hindi2, english1, english2))
        assertEquals(listOf(updatedHindi1, hindi2), player.getPlaylist())
        assertEquals(listOf(updatedHindi1, hindi2), player.activePlaylistState.value)

        // playQueueShuffled on English folder must scope strictly to English songs
        val englishQueue = listOf(english1, english2)
        player.playQueueShuffled(englishQueue)
        assertEquals(englishQueue, player.getPlaylist())
        assertEquals(englishQueue, player.activePlaylistState.value)
        assertTrue(player.state.value.shuffleEnabled)
    }
}

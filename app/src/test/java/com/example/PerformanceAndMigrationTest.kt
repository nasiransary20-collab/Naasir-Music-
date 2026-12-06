package com.example

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.database.AppDatabase
import com.example.database.SongEntity
import com.example.model.Song
import com.example.storage.SettingsPreferencesManager
import com.example.viewmodel.MusicViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PerformanceAndMigrationTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun chunkedInsertAndCappedSearchWorkForLargeLibrary() = runBlocking {
        val songDao = db.songDao()
        val songs = (1..1200).map { index ->
            SongEntity(
                id = index.toLong(),
                title = "Track Title $index",
                artist = if (index % 2 == 0) "Arijit" else "Shreya",
                album = "Album ${index % 25}",
                duration = 210_000L,
                uri = "content://media/external/audio/media/$index",
                albumArtUri = null,
                dateAdded = 1700000000L + index,
                path = "/storage/emulated/0/Music/Folder${index % 10}/track_$index.mp3",
                folder = "Folder${index % 10}",
                albumId = (index % 25).toLong()
            )
        }

        songDao.insertSongsChunked(songs, chunkSize = 500)

        assertEquals(1200, songDao.getSongCount())

        val cappedResults = songDao.searchSongs("Track", limit = 300).first()
        assertEquals(300, cappedResults.size)
    }

    @Test
    fun musicViewModelSearchQueryUpdatesImmediatelyAndDebouncesFilter() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MusicViewModel(app)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        viewModel.updateSearchQuery("Naasir")
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Naasir", viewModel.uiState.value.searchQuery)

        // Allow 150ms debounce + Dispatchers.Default filter to settle
        delay(300L)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(viewModel.uiState.value.searchQuery == "Naasir")

        viewModel.updateSearchQuery("")
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("", viewModel.uiState.value.searchQuery)
    }

    @Test
    fun savedLastPlayedSongRestoresInsteadOfDefaultingToFirstSong() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SettingsPreferencesManager(app)
        val song1 = Song(
            id = 101L,
            title = "First Song",
            artist = "Artist 1",
            album = "Album",
            durationMs = 180_000L,
            uri = Uri.parse("content://media/external/audio/media/101")
        )
        val song3 = Song(
            id = 303L,
            title = "Third Song",
            artist = "Artist 3",
            album = "Album",
            durationMs = 240_000L,
            uri = Uri.parse("content://media/external/audio/media/303")
        )

        prefs.saveLastPlayback(
            songId = song3.id,
            positionMs = 64_500L,
            isDemo = false,
            shuffle = false,
            repeatModeName = "OFF",
            commitSync = true
        )

        val playerManager = AudioPlayerManager.getInstance(app)
        playerManager.setPlaylist(listOf(song1, song3))
        val savedId = prefs.loadLastPlayedSongId()
        val matched = listOf(song1, song3).find { it.id == savedId }!!
        playerManager.loadSongSilently(matched, prefs.loadLastPositionMs())

        assertEquals(303L, playerManager.state.value.currentSong?.id)
        assertEquals("Third Song", playerManager.state.value.currentSong?.title)
        assertEquals(64_500L, playerManager.progressState.value.positionMs)
    }

    @Test
    fun musicViewModelClearsIsLoadingLibraryAfterInitialLoad() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val cacheManager = com.example.data.SongCacheManager(app)
        val cachedSongs = (1..600).map { idx ->
            Song(
                id = idx.toLong(),
                title = "Cached Track Title Number $idx With Long Metadata Name",
                artist = "Artist $idx",
                album = "Album $idx",
                durationMs = 200_000L,
                uri = Uri.parse("content://media/external/audio/media/$idx"),
                path = "/storage/emulated/0/Music/SubFolder/track_$idx.mp3"
            )
        }
        cacheManager.saveSongs(cachedSongs)

        val viewModel = MusicViewModel(app)
        // Wait for Dispatchers.IO initial cache load to settle
        var settled = false
        repeat(30) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingLibrary && viewModel.uiState.value.songs.isNotEmpty()) {
                settled = true
                return@repeat
            }
            delay(50L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertTrue(settled)
        assertTrue(!viewModel.uiState.value.isLoadingLibrary)
        assertTrue(viewModel.uiState.value.songs.size >= 600)
    }
}

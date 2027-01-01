package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.data.DeviceDeleteResult
import com.example.data.SongRepository
import com.example.database.AppDatabase
import com.example.model.AppButtonStyleSettings
import com.example.model.ButtonSurfaceStyle
import com.example.model.Song
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.screens.LibraryScreen
import com.example.viewmodel.MusicViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SongDeviceDeleteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `deleting app-private audio file removes physical file and DB cache cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = context
        )

        val tempDir = File(context.filesDir, "test_audio").apply { mkdirs() }
        val audioFile = File(tempDir, "delete_me.wav").apply {
            writeBytes(ByteArray(256) { 1 })
        }
        assertTrue(audioFile.exists())

        val song = Song(
            id = 777001L,
            title = "Test Song",
            artist = "Test Artist",
            album = "Test Album",
            durationMs = 60000L,
            uri = Uri.fromFile(audioFile),
            path = audioFile.absolutePath,
            isDemoTrack = true
        )

        repo.saveSongs(listOf(song))
        val deleteResult = repo.deleteSongFromDevice(song)
        assertTrue(deleteResult is DeviceDeleteResult.Deleted)
        assertFalse("Physical file must be deleted from storage", audioFile.exists())

        repo.finalizeSongDeletionFromDb(song.id)
        val remaining = db.songDao().getAllSongsSync()
        assertFalse(remaining.any { it.id == song.id })
        val meta = db.songMetadataDao().getMetadata(song.id)
        assertTrue(meta?.isDeleted == true)
    }

    @Test
    fun `deleting stale nonexistent MediaStore URI completes safely without crash`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = context
        )

        val staleSong = Song(
            id = 888999111L,
            title = "Already Removed",
            artist = "Unknown",
            album = "Downloads",
            durationMs = 120000L,
            uri = Uri.parse("content://media/external/audio/media/888999111"),
            path = "/storage/emulated/0/Music/nonexistent_song_file_12345.mp3",
            isDemoTrack = false
        )

        val result = repo.deleteSongFromDevice(staleSong)
        assertTrue(
            "Stale missing URI/file should resolve cleanly as Deleted instead of crashing",
            result is DeviceDeleteResult.Deleted
        )
    }

    @Test
    fun `deleting live stream virtual track returns Failed safely`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = context
        )

        val streamSong = Song(
            id = 999999L,
            title = "Party Stream",
            artist = "Host",
            album = "Streams",
            durationMs = 180000L,
            uri = Uri.parse("http://127.0.0.1:8080/stream"),
            isDemoTrack = false
        )

        val result = repo.deleteSongFromDevice(streamSong)
        assertTrue(result is DeviceDeleteResult.Failed)
    }

    @Test
    fun `AudioPlayerManager releaseMediaPlayerIfHolding and removeSong clear state safely`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)
        val song1 = Song(
            id = 501L,
            title = "Track One",
            artist = "Artist",
            album = "Album",
            durationMs = 45000L,
            uri = Uri.EMPTY
        )
        val song2 = Song(
            id = 502L,
            title = "Track Two",
            artist = "Artist",
            album = "Album",
            durationMs = 55000L,
            uri = Uri.EMPTY
        )
        player.setPlaylist(listOf(song1, song2))
        val wasPlaying = player.releaseMediaPlayerIfHolding(song1.id)
        assertFalse(wasPlaying)

        player.removeSong(song1.id, autoAdvanceIfWasPlaying = false)
        player.removeSong(song2.id, autoAdvanceIfWasPlaying = false)
        // Ensure no exception and safe cleanup
        assertEquals(false, player.state.value.isPlaying)
        assertNull(player.state.value.currentSong)
    }

    @Test
    fun `MusicViewModel onDeleteConsentResult false preserves pending state cleanly without crash`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MusicViewModel(app)
        // Calling onDeleteConsentResult when nothing is pending must be a safe no-op
        vm.onDeleteConsentResult(granted = false)
        vm.onDeleteConsentResult(granted = true)
        assertNull(vm.pendingDeletePrompt.value)
    }

    @Test
    fun `deleting current song advances cleanly to remaining song without crash`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(context.filesDir, "test_audio").apply { mkdirs() }
        val f1 = File(tempDir, "current_track.wav").apply { writeBytes(ByteArray(256) { 1 }) }
        val f2 = File(tempDir, "next_track.wav").apply { writeBytes(ByteArray(256) { 2 }) }

        val ds1 = org.robolectric.shadows.util.DataSource.toDataSource(f1.absolutePath)
        val ds2 = org.robolectric.shadows.util.DataSource.toDataSource(f2.absolutePath)
        org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(
            ds1,
            org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(45000, 0)
        )
        org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(
            ds2,
            org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(55000, 0)
        )

        val player = AudioPlayerManager(context)
        val song1 = Song(
            id = 601L,
            title = "Current Track",
            artist = "Artist",
            album = "Album",
            durationMs = 45000L,
            uri = Uri.fromFile(f1),
            path = f1.absolutePath,
            isDemoTrack = true
        )
        val song2 = Song(
            id = 602L,
            title = "Next Track",
            artist = "Artist",
            album = "Album",
            durationMs = 55000L,
            uri = Uri.fromFile(f2),
            path = f2.absolutePath,
            isDemoTrack = true
        )
        player.setPlaylist(listOf(song1, song2))
        player.loadSongSilently(song1, 0L)

        // Wait briefly for IO prepareAndSetup to populate currentSong
        val deadline = System.currentTimeMillis() + 3000L
        while (player.state.value.currentSong?.id != song1.id && System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25L)
        }
        assertEquals(song1.id, player.state.value.currentSong?.id)

        player.releaseMediaPlayerIfHolding(song1.id)
        player.removeSong(song1.id, autoAdvanceIfWasPlaying = false)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(song2.id, player.state.value.currentSong?.id)
        assertFalse(player.state.value.isPlaying)
    }

    @Test
    fun `deleting only song in playlist stops MediaPlaybackService safely without throwing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)
        val onlySong = Song(
            id = 701L,
            title = "Only Track",
            artist = "Solo",
            album = "Single",
            durationMs = 30000L,
            uri = Uri.EMPTY
        )
        player.setPlaylist(listOf(onlySong))
        player.releaseMediaPlayerIfHolding(onlySong.id)
        player.removeSong(onlySong.id, autoAdvanceIfWasPlaying = true)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertNull(player.state.value.currentSong)
        assertFalse(player.state.value.isPlaying)
        // Must also be safe when MediaPlaybackService.stop is called repeatedly while stopped
        com.example.audio.MediaPlaybackService.stop(context)
        assertFalse(com.example.audio.MediaPlaybackService.isServiceRunning)
    }

    @Test
    fun `AudioScanner removeSongFromCache does not crash when cache empty or populated`() {
        com.example.audio.AudioScanner.removeSongFromCache(123456L)
    }

    @Test
    fun `concurrent effects updates and releaseMediaPlayerIfHolding do not deadlock or throw`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = AudioPlayerManager(context)
        val tempDir = File(context.filesDir, "test_audio_concurrent").apply { mkdirs() }
        val f1 = File(tempDir, "concurrent_track.wav").apply { writeBytes(ByteArray(256) { 3 }) }
        val ds1 = org.robolectric.shadows.util.DataSource.toDataSource(f1.absolutePath)
        org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(
            ds1,
            org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(30000, 0)
        )
        val song = Song(
            id = 801L,
            title = "Concurrent Track",
            artist = "Tester",
            album = "Suite",
            durationMs = 30000L,
            uri = Uri.fromFile(f1),
            path = f1.absolutePath,
            isDemoTrack = true
        )
        player.setPlaylist(listOf(song))
        player.loadSongSilently(song, 0L)
        kotlinx.coroutines.delay(50L)

        // Rapidly trigger effect updates concurrently with releasing & removing the song
        player.applyAllEffects()
        player.releaseMediaPlayerIfHolding(song.id)
        player.removeSong(song.id, autoAdvanceIfWasPlaying = true)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertFalse(player.state.value.isPlaying)
        player.release()
    }

    @Test
    fun `FloatingPlayerService stop and update helpers are safe no-ops when stopped`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.audio.FloatingPlayerService.stop(context)
        com.example.audio.FloatingPlayerService.stopPreview(context)
        com.example.audio.FloatingPlayerService.updateRainbowEdge(context, enabled = true)
        com.example.audio.FloatingPlayerService.updateOpacity(context, opacity = 0.8f)
        assertFalse(com.example.audio.FloatingPlayerService.isRunning)
    }

    @Test
    fun `MediaNotificationManager buildNotification non-blocking succeeds for deleted song path`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val notification = com.example.audio.MediaNotificationManager.buildNotification(
            context = context,
            title = "Deleted Track",
            artist = "Unknown",
            album = "Downloads",
            uriString = "content://media/external/audio/media/999888777",
            albumArtUriString = "content://media/external/audio/albumart/999888777",
            songPath = "/nonexistent/deleted_file.mp3",
            isPlaying = false,
            positionMs = 0L,
            durationMs = 120000L,
            shuffleEnabled = false,
            repeatMode = com.example.model.RepeatMode.OFF,
            mediaSession = null,
            allowBlockingArtworkLoad = false
        )
        assertTrue(notification != null)
    }

    @Test
    fun `MusicViewModel deleteSong removes song from library and player while concurrent syncNewSongsSilently runs`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = com.example.database.AppDatabase.getDatabase(app)
        val repo = com.example.data.SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = app
        )

        val tempDir = File(app.filesDir, "vm_delete_test").apply { mkdirs() }
        val file1 = File(tempDir, "vm_song_1.wav").apply { writeBytes(ByteArray(256) { 1 }) }
        val file2 = File(tempDir, "vm_song_2.wav").apply { writeBytes(ByteArray(256) { 2 }) }
        val song1 = Song(
            id = 9101L,
            title = "VM Delete Song One",
            artist = "Tester",
            album = "Suite",
            durationMs = 45000L,
            uri = Uri.fromFile(file1),
            path = file1.absolutePath,
            isDemoTrack = true
        )
        val song2 = Song(
            id = 9102L,
            title = "VM Keep Song Two",
            artist = "Tester",
            album = "Suite",
            durationMs = 55000L,
            uri = Uri.fromFile(file2),
            path = file2.absolutePath,
            isDemoTrack = true
        )
        repo.saveSongs(listOf(song1, song2))

        val vm = MusicViewModel(app)
        val loadDeadline = System.currentTimeMillis() + 3000L
        while (vm.uiState.value.songs.none { it.id == song1.id } && System.currentTimeMillis() < loadDeadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25L)
        }

        vm.deleteSong(song1.id)
        vm.syncNewSongsSilently()

        val deleteDeadline = System.currentTimeMillis() + 3000L
        while ((vm.uiState.value.songs.any { it.id == song1.id } || file1.exists()) && System.currentTimeMillis() < deleteDeadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25L)
        }

        assertFalse("Physical file should be removed", file1.exists())
        assertFalse("Deleted song should be removed from UI state", vm.uiState.value.songs.any { it.id == song1.id })
        assertTrue("Meta table should mark deleted song", db.songMetadataDao().getMetadata(song1.id)?.isDeleted == true)
    }

    @Test
    fun `deleting actively playing song resets audioSessionId cleanly during teardown`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(context.filesDir, "test_audio_playing_delete").apply { mkdirs() }
        val f1 = File(tempDir, "playing_track.wav").apply { writeBytes(ByteArray(256) { 5 }) }
        val ds1 = org.robolectric.shadows.util.DataSource.toDataSource(f1.absolutePath)
        org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(
            ds1,
            org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(45000, 0)
        )

        val player = AudioPlayerManager(context)
        val song1 = Song(
            id = 9201L,
            title = "Active Playing Track",
            artist = "Tester",
            album = "Suite",
            durationMs = 45000L,
            uri = Uri.fromFile(f1),
            path = f1.absolutePath,
            isDemoTrack = true
        )
        player.setPlaylist(listOf(song1))
        player.playSong(song1, autoPlay = true)

        val deadline = System.currentTimeMillis() + 3000L
        while (player.state.value.currentSong?.id != song1.id && System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25L)
        }

        player.releaseMediaPlayerIfHolding(song1.id)
        player.removeSong(song1.id, autoAdvanceIfWasPlaying = true)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertNull(player.state.value.currentSong)
        assertFalse(player.state.value.isPlaying)
        assertEquals(0, player.state.value.audioSessionId)
        player.release()
    }

    @Test
    fun `MediaPlaybackService stop before onStartCommand cancels pending start safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val song = Song(
            id = 9301L,
            title = "Race Track",
            artist = "Tester",
            album = "Suite",
            durationMs = 60000L,
            uri = Uri.EMPTY
        )
        val controller = org.robolectric.Robolectric.buildService(com.example.audio.MediaPlaybackService::class.java)
        com.example.audio.FloatingPlayerService.setAppInForeground(true)
        com.example.audio.MediaPlaybackService.startOrUpdate(
            context = context,
            song = song,
            isPlaying = true,
            positionMs = 0L,
            durationMs = 60000L
        )
        // User deletes the last song immediately before Android dispatches onStartCommand
        com.example.audio.MediaPlaybackService.stop(context)

        val service = controller.create().get()
        val intent = android.content.Intent(context, com.example.audio.MediaPlaybackService::class.java).apply {
            action = com.example.audio.MediaPlaybackService.ACTION_UPDATE
            putExtra(com.example.audio.MediaPlaybackService.EXTRA_SONG_TITLE, song.title)
            putExtra(com.example.audio.MediaPlaybackService.EXTRA_IS_PLAYING, true)
        }
        service.onStartCommand(intent, 0, 1)

        assertFalse(com.example.audio.MediaPlaybackService.isServiceRunning)
        assertFalse(com.example.audio.MediaPlaybackService.isForegroundActive)
        controller.destroy()
    }

    @Test
    fun `LibraryScreen delete dialog with METALLIC_3D button style and SpeedScrollHandle deletes without crash`() {
        val initialSongs = (1L..8L).map { idx ->
            Song(
                id = 10000L + idx,
                title = "Library Track $idx",
                artist = "Artist $idx",
                album = "Album $idx",
                durationMs = 120000L + idx * 1000L,
                uri = Uri.EMPTY
            )
        }
        val targetToDelete = initialSongs[2]
        var deletedId: Long? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val songsState = remember { mutableStateOf(initialSongs) }
            CompositionLocalProvider(
                LocalAppButtonStyleSettings provides AppButtonStyleSettings(
                    isEnabled = true,
                    surfaceStyle = ButtonSurfaceStyle.METALLIC_3D
                )
            ) {
                LibraryScreen(
                    songs = songsState.value,
                    filteredSongs = songsState.value,
                    sortedSongs = songsState.value,
                    currentSong = targetToDelete,
                    isPlaying = true,
                    isScanning = false,
                    searchQuery = "",
                    hasStoragePermission = true,
                    onSearchChange = {},
                    onSongClick = { _, _, _ -> },
                    onShuffleAllClick = { _, _ -> },
                    onRescanClick = {},
                    onRequestPermissionClick = {},
                    onDeleteSong = { id ->
                        deletedId = id
                        songsState.value = songsState.value.filter { it.id != id }
                    }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("song_more_options_${targetToDelete.id}").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("menu_delete_${targetToDelete.id}").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("confirm_delete_button").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(targetToDelete.id, deletedId)
        assertTrue(composeRule.onAllNodesWithText(targetToDelete.title).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Library Track 1").assertExists()
    }

    @Test
    fun `finalizeSongDeletionFromDb tombstones deleted song so concurrent saveSongs and cache reads exclude it`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = SongRepository(
            dao = db.songMetadataDao(),
            songDao = db.songDao(),
            favoriteDao = db.favoriteDao(),
            playlistDao = db.playlistDao(),
            context = context
        )

        val songA = Song(id = 9501L, title = "Keep Track", artist = "A", album = "X", durationMs = 30000L, uri = Uri.EMPTY)
        val songB = Song(id = 9502L, title = "Delete Tombstone Track", artist = "B", album = "X", durationMs = 30000L, uri = Uri.EMPTY)
        repo.saveSongs(listOf(songA, songB))

        val deleteJob = async { repo.finalizeSongDeletionFromDb(songB.id) }
        val syncJob = async { repo.syncNewSongs() }
        deleteJob.await()
        syncJob.await()

        // Even if a stale snapshot tries to save both songs again, deleted ID remains excluded
        repo.saveSongs(listOf(songA, songB))

        val deletedIds = db.songMetadataDao().getDeletedSongIdsSync()
        assertTrue(deletedIds.contains(songB.id))

        val cached = repo.getCachedSongs()
        val cachedSync = repo.getCachedSongsSync()
        assertFalse(cached.any { it.id == songB.id })
        assertFalse(cachedSync.any { it.id == songB.id })
    }

    @Test
    fun `MediaContentObserver onChange with Uri and without Uri does not cause StackOverflowError`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)
        val observer = com.example.audio.MediaContentObserver(
            context = context,
            coroutineScope = scope,
            onMediaChanged = {}
        )
        observer.register()
        observer.onChange(false)
        observer.onChange(false, Uri.parse("content://media/external/audio/media/12345"))
        observer.unregister()
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        Unit
    }
}

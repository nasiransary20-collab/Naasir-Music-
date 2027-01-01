package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppNaturalTheme
import com.example.model.FloatingUiPreset
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager
import com.example.ui.cassate.CassateBottomNavigationBar
import com.example.ui.cassate.CassateMiniPlayer
import com.example.ui.cassate.CassateNowPlayingScreen
import com.example.ui.cassate.CassateUiColorScheme
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.screens.ALL_UI_DESIGNS
import com.example.viewmodel.AppTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CassateUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Cassate UI is registered in ALL_UI_DESIGNS and persists in SettingsPreferencesManager`() {
        val option = ALL_UI_DESIGNS.firstOrNull { it.id == "Cassate UI" }
        assertTrue("Cassate UI must exist in ALL_UI_DESIGNS", option != null)
        assertEquals("Cassate", option?.badge)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)
        prefs.saveAlbumArtStyle("Cassate UI")
        assertEquals("Cassate UI", prefs.loadAlbumArtStyle())
    }

    @Test
    fun `resolveFloatingPlayerAppearance matches Cassate UI when syncWithAppUi is enabled`() {
        val appearance = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Cassate UI",
            naturalTheme = AppNaturalTheme.DARK,
            themePalette = getPaletteForPreset(AppNaturalTheme.DARK)
        )
        assertEquals("cassate_ui_auto", appearance.id)
        assertFalse(appearance.isLightSurface)
        assertEquals(0xFFFF9F43L, appearance.accentPrimaryHex)
        assertEquals(0xFFCFD4DBL, appearance.accentSecondaryHex)
    }

    @Test
    fun `CassateNowPlayingScreen engages magnetic head onto reel tape when playing and retracts when paused`() {
        val song = Song(
            id = 505L,
            title = "Night Drive",
            artist = "Neon Echo",
            album = "Synthwave Dreams",
            durationMs = 212_000L,
            uri = Uri.EMPTY
        )
        var isPlaying by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    CassateNowPlayingScreen(
                        currentSong = song,
                        isPlaying = isPlaying,
                        currentPositionMs = 54_000L,
                        durationMs = 212_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(song),
                        onTogglePlayPause = { isPlaying = !isPlaying },
                        onSeekTo = {},
                        onNext = {},
                        onPrevious = {},
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithText("NOW PLAYING").assertIsDisplayed()
        composeRule.onNodeWithText("NIGHT DRIVE", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("SYNTHWAVE DREAMS", substring = true).assertIsDisplayed()

        // While paused: head is retracted down (away from tape)
        val headNodePaused = composeRule.onNodeWithTag("cassate_tape_head").assertIsDisplayed()
        headNodePaused.assert(
            SemanticsMatcher("head retracted") {
                it.config.getOrElse(SemanticsProperties.StateDescription) { "" }
                    .contains("retracted", ignoreCase = true)
            }
        )
        val pausedBounds = headNodePaused.getUnclippedBoundsInRoot()

        // Push Play button -> magnetic head moves UP to touch tape & reel bridge
        composeRule.onNodeWithTag("now_playing_play_pause_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(600L)

        composeRule.runOnIdle {
            assertTrue("Clicking Play should toggle isPlaying = true", isPlaying)
        }
        val headNodePlaying = composeRule.onNodeWithTag("cassate_tape_head").assertIsDisplayed()
        headNodePlaying.assert(
            SemanticsMatcher("head engaged") {
                it.config.getOrElse(SemanticsProperties.StateDescription) { "" }
                    .contains("engaged", ignoreCase = true)
            }
        )
        val engagedBounds = headNodePlaying.getUnclippedBoundsInRoot()

        assertTrue(
            "Magnetic head must move UP to touch tape reel when playing (engagedTop=${engagedBounds.top}, pausedTop=${pausedBounds.top})",
            engagedBounds.top < pausedBounds.top
        )
    }

    @Test
    fun `CassateNowPlayingScreen dispatches all five mechanical push button callbacks`() {
        var playPauseClicks = 0
        var nextClicks = 0
        var prevClicks = 0
        var shuffleClicks = 0
        var repeatClicks = 0
        var favClicks = 0

        val song = Song(
            id = 88L,
            title = "Chrome Echo",
            artist = "Analog Tape",
            album = "Side A",
            durationMs = 190_000L,
            uri = Uri.EMPTY
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    CassateNowPlayingScreen(
                        currentSong = song,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 190_000L,
                        shuffleEnabled = true,
                        repeatMode = RepeatMode.ALL,
                        isFavorite = true,
                        allSongs = listOf(song),
                        onTogglePlayPause = { playPauseClicks++ },
                        onSeekTo = {},
                        onNext = { nextClicks++ },
                        onPrevious = { prevClicks++ },
                        onToggleShuffle = { shuffleClicks++ },
                        onCycleRepeat = { repeatClicks++ },
                        onToggleFavorite = { favClicks++ },
                        onSongSelect = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("now_playing_repeat_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_prev_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_play_pause_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_shuffle_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_favorite_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(1, repeatClicks)
            assertEquals(1, prevClicks)
            assertEquals(1, playPauseClicks)
            assertEquals(1, nextClicks)
            assertEquals(1, shuffleClicks)
            assertEquals(1, favClicks)
        }
    }

    @Test
    fun `CassateBottomNavigationBar and CassateMiniPlayer render and dispatch callbacks`() {
        val selected = mutableListOf<AppTab>()
        var miniPlayPause = 0
        var miniNext = 0
        var miniPrev = 0
        val song = Song(
            id = 12L,
            title = "Night Drive",
            artist = "Neon Echo",
            album = "Synthwave Dreams",
            durationMs = 200_000L,
            uri = Uri.EMPTY
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    androidx.compose.foundation.layout.Column {
                        CassateMiniPlayer(
                            currentSong = song,
                            isPlaying = true,
                            progressMs = 60_000L,
                            durationMs = 200_000L,
                            onPlayPauseClick = { miniPlayPause++ },
                            onPreviousClick = { miniPrev++ },
                            onNextClick = { miniNext++ },
                            onExpandClick = {},
                            isSeekBarWavy = true
                        )
                        CassateBottomNavigationBar(
                            selectedTab = AppTab.NOW_PLAYING,
                            hasActiveAudioFx = true,
                            onSelectTab = { selected.add(it) }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("mini_player_prev").performClick()
        composeRule.onNodeWithTag("mini_player_play_pause").performClick()
        composeRule.onNodeWithTag("mini_player_next").performClick()

        composeRule.onNodeWithTag("nav_tab_library").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_now_playing").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_spatial_3d").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(1, miniPrev)
            assertEquals(1, miniPlayPause)
            assertEquals(1, miniNext)
            assertEquals(
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS),
                selected
            )
        }
    }

    @Test
    fun `CassateNowPlayingScreen dropdown opens hamburger cassette drawer and dragging tape loads preserving play state`() {
        val songOne = Song(
            id = 101L,
            title = "Midnight Analog",
            artist = "Tape Synth",
            album = "Side A",
            durationMs = 185_000L,
            uri = Uri.EMPTY
        )
        val songTwo = Song(
            id = 202L,
            title = "Velvet Echo",
            artist = "Chrome Deck",
            album = "Side B",
            durationMs = 210_000L,
            uri = Uri.EMPTY
        )
        var currentSong by mutableStateOf(songOne)
        var isPlaying by mutableStateOf(true)
        var loadedWhenPlayingState: Boolean? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    CassateNowPlayingScreen(
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        currentPositionMs = 30_000L,
                        durationMs = currentSong.durationMs,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(songOne, songTwo),
                        onTogglePlayPause = { isPlaying = !isPlaying },
                        onSeekTo = {},
                        onNext = {},
                        onPrevious = {},
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = { currentSong = it; isPlaying = true },
                        onLoadSongPreservingPlayState = { dropped ->
                            currentSong = dropped
                            loadedWhenPlayingState = isPlaying
                        }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        // Open hamburger-style cassette drawer via top-left dropdown button
        composeRule.onNodeWithTag("cassate_song_drawer_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)

        composeRule.onNodeWithTag("cassate_hamburger_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("cassate_drawer_song_list").assertIsDisplayed()
        composeRule.onNodeWithTag("cassate_drawer_tape_item_202").assertIsDisplayed()

        // Drag second cassette tape grip handle out onto the right Now Playing screen / deck while playing
        composeRule.onNodeWithTag("cassate_tape_drag_handle_202", useUnmergedTree = true).performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 520f, durationMillis = 250L)
        }
        composeRule.mainClock.advanceTimeBy(450L)

        composeRule.runOnIdle {
            assertEquals(202L, currentSong.id)
            assertEquals(true, loadedWhenPlayingState)
            assertTrue("Should stay playing when dragged during playing state", isPlaying)
        }

        // Now pause and drag first cassette tape onto deck -> should stay paused
        isPlaying = false
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithTag("cassate_song_drawer_button").performClick()
        composeRule.mainClock.advanceTimeBy(400L)

        composeRule.onNodeWithTag("cassate_tape_drag_handle_101", useUnmergedTree = true).performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 520f, durationMillis = 250L)
        }
        composeRule.mainClock.advanceTimeBy(450L)

        composeRule.runOnIdle {
            assertEquals(101L, currentSong.id)
            assertEquals(false, loadedWhenPlayingState)
            assertFalse("Should stay paused when dragged during paused state", isPlaying)
        }
    }

    @Test
    fun `CassateNowPlayingScreen shows white leader touching head at end of song duration`() {
        val song = Song(
            id = 777L,
            title = "Finale Tape",
            artist = "Chrome Master",
            album = "Side A",
            durationMs = 200_000L,
            uri = Uri.EMPTY
        )
        var positionMs by mutableStateOf(100_000L)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    CassateNowPlayingScreen(
                        currentSong = song,
                        isPlaying = true,
                        currentPositionMs = positionMs,
                        durationMs = song.durationMs,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(song),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = {},
                        onPrevious = {},
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(200L)

        // Mid-song: white leader not active yet
        composeRule.onNodeWithTag("cassate_tape_head").assert(
            SemanticsMatcher("no white leader mid-song") {
                !it.config.getOrElse(SemanticsProperties.StateDescription) { "" }
                    .contains("white leader", ignoreCase = true)
            }
        )

        // End of song duration: white leader tape reaches and touches the magnetic head
        positionMs = 199_500L
        composeRule.mainClock.advanceTimeBy(200L)

        composeRule.onNodeWithTag("cassate_tape_head").assert(
            SemanticsMatcher("white leader touching head at song end") {
                it.config.getOrElse(SemanticsProperties.StateDescription) { "" }
                    .contains("white leader touching head", ignoreCase = true)
            }
        )
    }
}

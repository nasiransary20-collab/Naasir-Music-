package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.CategoryIndex
import com.example.model.FloatingUiPreset
import com.example.model.LibraryCategory
import com.example.model.NavPillSettings
import com.example.model.NavPillSpringStyle
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalNavPillSettings
import com.example.ui.glassmorf.GlassmorfBottomNavigationBar
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.GlassmorfHierarchyCard
import com.example.ui.glassmorf.GlassmorfLibraryScreen
import com.example.ui.glassmorf.GlassmorfMiniPlayer
import com.example.ui.glassmorf.GlassmorfNowPlayingScreen
import com.example.ui.glassmorf.GlassmorfSideNavigationDrawerContent
import com.example.ui.glassmorf.GlassmorfUiColorScheme
import com.example.ui.glassmorf.LocalIsGlassmorfUi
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
class GlassmorfUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Slate UI is registered in ALL_UI_DESIGNS and persists in SettingsPreferencesManager`() {
        val option = ALL_UI_DESIGNS.firstOrNull { it.id == "Slate UI" }
        assertTrue("Slate UI must exist in ALL_UI_DESIGNS", option != null)
        assertEquals("Slate", option?.badge)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)
        assertEquals("Green Hive", prefs.loadAlbumArtStyle())

        prefs.saveAlbumArtStyle("Slate UI")
        assertEquals("Slate UI", prefs.loadAlbumArtStyle())
    }

    @Test
    fun `resolveFloatingPlayerAppearance matches Slate UI when syncWithAppUi is enabled`() {
        val appearance = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Slate UI",
            naturalTheme = AppNaturalTheme.DARK,
            themePalette = getPaletteForPreset(AppNaturalTheme.DARK)
        )
        assertEquals("slate_ui_auto", appearance.id)
        assertEquals("SLATE", appearance.badgeLabel)
        assertTrue(appearance.isLightSurface)
    }

    @Test
    fun `GlassmorfNowPlayingScreen renders volume orb dock header and dispatches control callbacks`() {
        var playPauseClicks = 0
        var nextClicks = 0
        var prevClicks = 0
        var shuffleClicks = 0
        var repeatClicks = 0
        var drawerClicks = 0
        var backClicks = 0
        var favToggles = 0
        var volUpClicks = 0
        var volDownClicks = 0

        val song = Song(
            id = 88L,
            title = "Dreamscape",
            artist = "Luna Vale",
            album = "Liquid Horizons",
            durationMs = 236_000L,
            uri = Uri.EMPTY
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGlassmorfUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    GlassmorfNowPlayingScreen(
                        currentSong = song,
                        isPlaying = true,
                        currentPositionMs = 84_000L,
                        durationMs = 236_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(song),
                        volumeLevel = 0.65f,
                        onVolumeUp = { volUpClicks++ },
                        onVolumeDown = { volDownClicks++ },
                        onTogglePlayPause = { playPauseClicks++ },
                        onSeekTo = {},
                        onNext = { nextClicks++ },
                        onPrevious = { prevClicks++ },
                        onToggleShuffle = { shuffleClicks++ },
                        onCycleRepeat = { repeatClicks++ },
                        onToggleFavorite = { favToggles++ },
                        onSongSelect = {},
                        onBack = { backClicks++ },
                        onOpenDrawer = { drawerClicks++ }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("top_bar_menu_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("glassmorf_more_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithText("Shuffle: Off").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithTag("glassmorf_more_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithText("Music Library").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("glassmorf_side_percent_orb").assertIsDisplayed()
        composeRule.onNodeWithText("65%").assertIsDisplayed()
        composeRule.onNodeWithTag("glassmorf_now_playing_title").assertIsDisplayed()
        composeRule.onNodeWithTag("glassmorf_now_playing_artist").assertIsDisplayed()
        composeRule.onNodeWithText("Dreamscape", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Luna Vale", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Repeat").assertDoesNotExist()
        composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed()
        composeRule.onNodeWithTag("glassmorf_transport_dock").assertIsDisplayed()

        composeRule.onNodeWithTag("glassmorf_favorite_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("glassmorf_volume_down_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_repeat_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("glassmorf_volume_up_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_prev_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_play_pause_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithText("Up Next (1)").assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(1, backClicks)
            assertEquals(1, drawerClicks)
            assertEquals(1, favToggles)
            assertEquals(1, shuffleClicks)
            assertEquals(1, volDownClicks)
            assertEquals(1, volUpClicks)
            assertEquals(1, prevClicks)
            assertEquals(1, playPauseClicks)
            assertEquals(1, nextClicks)
            assertEquals(1, repeatClicks)
        }
    }

    @Test
    fun `GlassmorfNowPlayingScreen keeps orb seekbar and dock vertically locked across text size changes`() {
        val compactSong = Song(
            id = 1L,
            title = "Mist",
            artist = "",
            album = "A",
            durationMs = 180_000L,
            uri = Uri.EMPTY
        )
        val largeSong = Song(
            id = 2L,
            title = "Dreamscape Symphony Extended Liquid Glass Crystal Edition 2026",
            artist = "Luna Vale & The Cosmic Ambient Orchestra Collective",
            album = "B",
            durationMs = 315_000L,
            uri = Uri.EMPTY
        )

        var useLargeTextMode by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val editSettings = if (useLargeTextMode) {
                AppTextEditSettings(
                    isEnabled = true,
                    textSizeScale = 1.45f,
                    letterSpacingSp = 3f,
                    isAllCaps = true
                )
            } else {
                AppTextEditSettings(
                    isEnabled = true,
                    textSizeScale = 0.75f,
                    letterSpacingSp = 0f,
                    isAllCaps = false
                )
            }
            val effectiveFontScale = if (useLargeTextMode) 1.3f * 1.45f else 0.85f * 0.75f
            val activeSong = if (useLargeTextMode) largeSong else compactSong

            CompositionLocalProvider(
                LocalIsGlassmorfUi provides true,
                LocalAppTextEditSettings provides editSettings,
                LocalDensity provides Density(density = 1f, fontScale = effectiveFontScale)
            ) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    GlassmorfNowPlayingScreen(
                        currentSong = activeSong,
                        isPlaying = false,
                        currentPositionMs = 45_000L,
                        durationMs = activeSong.durationMs,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(compactSong, largeSong),
                        isBottomBarVisible = true,
                        isSeekBarWavy = true,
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
        composeRule.mainClock.advanceTimeBy(100L)

        val orbSmall = composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val seekSmall = composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dockSmall = composeRule.onNodeWithTag("glassmorf_transport_dock").assertIsDisplayed().getUnclippedBoundsInRoot()

        useLargeTextMode = true
        composeRule.mainClock.advanceTimeBy(150L)

        val orbLarge = composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val seekLarge = composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dockLarge = composeRule.onNodeWithTag("glassmorf_transport_dock").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertEquals(orbSmall.top.value, orbLarge.top.value, 0.5f)
        assertEquals(orbSmall.bottom.value, orbLarge.bottom.value, 0.5f)
        assertEquals(seekSmall.top.value, seekLarge.top.value, 0.5f)
        assertEquals(seekSmall.bottom.value, seekLarge.bottom.value, 0.5f)
        assertEquals(dockSmall.top.value, dockLarge.top.value, 0.5f)
        assertEquals(dockSmall.bottom.value, dockLarge.bottom.value, 0.5f)
    }

    @Test
    fun `GlassmorfBottomNavigationBar and GlassmorfMiniPlayer render cleanly and dispatch tab selections`() {
        val selected = mutableListOf<AppTab>()
        val song = Song(
            id = 55L,
            title = "Dreamscape",
            artist = "Luna Vale",
            album = "Liquid",
            durationMs = 236_000L,
            uri = Uri.EMPTY
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalIsGlassmorfUi provides true,
                LocalNavPillSettings provides NavPillSettings(
                    enabled = true,
                    style = NavPillSpringStyle.GLOWING_PILL
                )
            ) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    Column {
                        GlassmorfMiniPlayer(
                            currentSong = song,
                            isPlaying = true,
                            progressMs = 84_000L,
                            durationMs = 236_000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onExpandClick = {},
                            isSeekBarWavy = true
                        )
                        GlassmorfBottomNavigationBar(
                            selectedTab = AppTab.NOW_PLAYING,
                            hasActiveAudioFx = true,
                            onSelectTab = { selected.add(it) }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("mini_player_container").assertIsDisplayed()
        composeRule.onNodeWithTag("main_bottom_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_library").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_now_playing").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_spatial_3d").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS),
                selected
            )
        }
    }

    @Test
    fun `GlassmorfHierarchyCard and GlassmorfControlBox render bubbles and dispatch clicks`() {
        var hierarchyClicks = 0
        var controlBoxClicks = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGlassmorfUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    Column {
                        GlassmorfHierarchyCard(
                            title = "10-Band Equalizer",
                            subtitle = "Liquid Crystal Sound Tuning",
                            icon = Icons.Default.Equalizer,
                            isSelected = true,
                            badgeLabel = "ACTIVE",
                            onClick = { hierarchyClicks++ },
                            testTag = "test_hierarchy_card"
                        )
                        GlassmorfControlBox(
                            isHighlighted = true,
                            bubbleSeed = 42,
                            onClick = { controlBoxClicks++ }
                        ) {
                            Text(
                                text = "Bubble Control Box",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("test_hierarchy_card").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Bubble Control Box").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(1, hierarchyClicks)
            assertEquals(1, controlBoxClicks)
        }
    }

    @Test
    fun `GlassmorfLibraryScreen renders filter chips, grouped hierarchy folders, and track rows`() {
        val song1 = Song(
            id = 101L,
            title = "Velvet Aurora",
            artist = "Luna Vale",
            album = "Starlight",
            folder = "ChillMix",
            durationMs = 210_000L,
            uri = Uri.EMPTY
        )
        val song2 = Song(
            id = 102L,
            title = "Crystal Tide",
            artist = "Nova Echo",
            album = "Oceanic",
            folder = "NightDrive",
            durationMs = 195_000L,
            uri = Uri.EMPTY
        )
        val songs = listOf(song1, song2)
        val selectedCategories = mutableListOf<LibraryCategory>()
        val clickedSongs = mutableListOf<Song>()

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGlassmorfUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    GlassmorfLibraryScreen(
                        songs = songs,
                        filteredSongs = songs,
                        sortedSongs = songs,
                        categoryIndex = CategoryIndex(),
                        currentSong = song1,
                        isPlaying = true,
                        isScanning = false,
                        searchQuery = "",
                        hasStoragePermission = true,
                        activeCategory = LibraryCategory.SONGS,
                        onSelectCategory = { selectedCategories.add(it) },
                        onSearchChange = {},
                        onSongClick = { song, _, _ -> clickedSongs.add(song) },
                        onShuffleAllClick = { _, _ -> },
                        onRescanClick = {},
                        onRequestPermissionClick = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("song_row_101").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("song_row_102").assertIsDisplayed()
        composeRule.onNodeWithText("Folders").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithText("ChillMix").assertIsDisplayed()
        composeRule.onNodeWithText("NightDrive").assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(listOf(song1), clickedSongs)
            assertEquals(listOf(LibraryCategory.FOLDERS), selectedCategories)
        }
    }

    @Test
    fun `GlassmorfSideNavigationDrawerContent renders menu items and dispatches selection callbacks`() {
        val pickedCategories = mutableListOf<LibraryCategory>()
        var settingsClicked = 0
        var shuffleToggled: Boolean? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGlassmorfUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    GlassmorfSideNavigationDrawerContent(
                        totalSongsCount = 42,
                        activeCategory = LibraryCategory.SONGS,
                        onSelectCategory = { pickedCategories.add(it) },
                        onNavigateSettings = { settingsClicked++ },
                        onCloseDrawer = {},
                        smartShuffleEnabled = true,
                        onToggleSmartShuffle = { shuffleToggled = it }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("drawer_smart_shuffle_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("drawer_item_favorites").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("drawer_item_settings").assertExists().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(listOf(LibraryCategory.FAVORITES), pickedCategories)
            assertEquals(1, settingsClicked)
            assertEquals(false, shuffleToggled)
        }
    }
}

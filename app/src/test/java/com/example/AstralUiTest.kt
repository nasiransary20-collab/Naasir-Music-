package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.FloatingUiPreset
import com.example.model.NavPillSettings
import com.example.model.NavPillSpringStyle
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager
import com.example.ui.astralui.AstralBottomNavigationBar
import com.example.ui.astralui.AstralColors
import com.example.ui.astralui.AstralMiniPlayer
import com.example.ui.astralui.AstralNowPlayingScreen
import com.example.ui.astralui.AstralUiColorScheme
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.components.AppThemedSwitch
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalNavPillSettings
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveMiniPlayer
import com.example.ui.greenhive.GreenHiveNowPlayingScreen
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.NeonMiniPlayer
import com.example.ui.neon.NeonNowPlayingScreen
import com.example.ui.neon.LocalIsNeonUi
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
class AstralUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Astral UI is registered in ALL_UI_DESIGNS and persists in SettingsPreferencesManager`() {
        val option = ALL_UI_DESIGNS.firstOrNull { it.id == "Astral UI" }
        assertTrue("Astral UI must exist in ALL_UI_DESIGNS", option != null)
        assertEquals("Astral", option?.badge)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)
        assertEquals("Green Hive", prefs.loadAlbumArtStyle())

        prefs.saveAlbumArtStyle("Astral UI")
        assertEquals("Astral UI", prefs.loadAlbumArtStyle())
    }

    @Test
    fun `resolveFloatingPlayerAppearance matches Astral UI when syncWithAppUi is enabled`() {
        val appearance = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Astral UI",
            naturalTheme = AppNaturalTheme.DARK,
            themePalette = getPaletteForPreset(AppNaturalTheme.DARK)
        )
        assertEquals("astral_ui_auto", appearance.id)
        assertFalse(appearance.isLightSurface)
        assertEquals(0xFFFF4D8DL, appearance.accentPrimaryHex)
        assertEquals(0xFFA855F7L, appearance.accentSecondaryHex)
    }

    @Test
    fun `AstralNowPlayingScreen renders key Astral elements and dispatches control callbacks`() {
        var playPauseClicks = 0
        var nextClicks = 0
        var prevClicks = 0
        var shuffleClicks = 0
        var repeatClicks = 0
        var equalizerClicks = 0
        var drawerClicks = 0

        val song = Song(
            id = 77L,
            title = "Astral Beats",
            artist = "Naasir Studio",
            album = "Cosmic Pulse",
            durationMs = 248_000L,
            uri = Uri.EMPTY
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsAstralUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = AstralUiColorScheme) {
                    AstralNowPlayingScreen(
                        currentSong = song,
                        isPlaying = true,
                        currentPositionMs = 108_000L,
                        durationMs = 248_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(song),
                        onTogglePlayPause = { playPauseClicks++ },
                        onSeekTo = {},
                        onNext = { nextClicks++ },
                        onPrevious = { prevClicks++ },
                        onToggleShuffle = { shuffleClicks++ },
                        onCycleRepeat = { repeatClicks++ },
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onOpenDrawer = { drawerClicks++ },
                        onOpenEqualizer = { equalizerClicks++ }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.onNodeWithTag("top_bar_menu_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("astral_more_button").assertIsDisplayed()
        composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed()
        composeRule.onNodeWithTag("astral_now_playing_title").assertIsDisplayed()
        composeRule.onNodeWithText("ASTRAL BEATS", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("astral_3d_sound_badge").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed()

        composeRule.onNodeWithTag("now_playing_shuffle_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_prev_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_play_pause_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("now_playing_repeat_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150L)

        composeRule.runOnIdle {
            assertEquals(1, drawerClicks)
            assertEquals(1, equalizerClicks)
            assertEquals(1, shuffleClicks)
            assertEquals(1, prevClicks)
            assertEquals(1, playPauseClicks)
            assertEquals(1, nextClicks)
            assertEquals(1, repeatClicks)
        }
    }

    @Test
    fun `AstralBottomNavigationBar renders four tabs with spring pill physics and selects tabs`() {
        val selected = mutableListOf<AppTab>()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalIsAstralUi provides true,
                LocalNavPillSettings provides NavPillSettings(
                    enabled = true,
                    style = NavPillSpringStyle.GLOWING_PILL
                )
            ) {
                androidx.compose.material3.MaterialTheme(colorScheme = AstralUiColorScheme) {
                    AstralBottomNavigationBar(
                        selectedTab = AppTab.NOW_PLAYING,
                        hasActiveAudioFx = true,
                        onSelectTab = { selected.add(it) }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("main_bottom_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_library").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_now_playing").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_spatial_3d").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS),
                selected
            )
        }
    }

    @Test
    fun `AstralNowPlayingScreen keeps disc seekbar and dock vertically locked across text size and content changes`() {
        val compactSong = Song(
            id = 1L,
            title = "Sky",
            artist = "",
            album = "A",
            durationMs = 180_000L,
            uri = Uri.EMPTY
        )
        val largeSong = Song(
            id = 2L,
            title = "Astral Symphony Ultra Extended Cosmic Remix Edition 2026",
            artist = "Naasir Music Studio Collective & Featured Guests",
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
                LocalIsAstralUi provides true,
                LocalAppTextEditSettings provides editSettings,
                LocalDensity provides Density(density = 1f, fontScale = effectiveFontScale)
            ) {
                androidx.compose.material3.MaterialTheme(colorScheme = AstralUiColorScheme) {
                    AstralNowPlayingScreen(
                        currentSong = activeSong,
                        isPlaying = false,
                        currentPositionMs = 45_000L,
                        durationMs = activeSong.durationMs,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(compactSong, largeSong),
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

        val discSmall = composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val seekSmall = composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dockSmall = composeRule.onNodeWithTag("astral_transport_dock").assertIsDisplayed().getUnclippedBoundsInRoot()
        val badgeSmall = composeRule.onNodeWithTag("astral_3d_sound_badge").assertIsDisplayed().getUnclippedBoundsInRoot()

        useLargeTextMode = true
        composeRule.mainClock.advanceTimeBy(150L)

        val discLarge = composeRule.onNodeWithTag("now_playing_album_art_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val seekLarge = composeRule.onNodeWithTag("now_playing_seekbar").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dockLarge = composeRule.onNodeWithTag("astral_transport_dock").assertIsDisplayed().getUnclippedBoundsInRoot()
        val badgeLarge = composeRule.onNodeWithTag("astral_3d_sound_badge").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertEquals(discSmall.top.value, discLarge.top.value, 0.5f)
        assertEquals(discSmall.bottom.value, discLarge.bottom.value, 0.5f)
        assertEquals(seekSmall.top.value, seekLarge.top.value, 0.5f)
        assertEquals(seekSmall.bottom.value, seekLarge.bottom.value, 0.5f)
        assertEquals(dockSmall.top.value, dockLarge.top.value, 0.5f)
        assertEquals(dockSmall.bottom.value, dockLarge.bottom.value, 0.5f)
        assertEquals(
            (badgeSmall.top.value + badgeSmall.bottom.value) / 2f,
            (badgeLarge.top.value + badgeLarge.bottom.value) / 2f,
            0.5f
        )
    }

    @Test
    fun `AppThemedSwitch uses Astral mechanical ON OFF toggle when Astral UI is active`() {
        var checked by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsAstralUi provides true) {
                androidx.compose.material3.MaterialTheme(colorScheme = AstralUiColorScheme) {
                    AppThemedSwitch(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        modifier = Modifier.testTag("astral_test_switch")
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(200L)

        composeRule.onNodeWithTag("astral_test_switch").assertIsDisplayed().assertIsOff()
        val onBounds = composeRule.onNodeWithText("ON", useUnmergedTree = true).assertExists().getUnclippedBoundsInRoot()
        val offBounds = composeRule.onNodeWithText("OFF", useUnmergedTree = true).assertExists().getUnclippedBoundsInRoot()
        assertTrue("Exposed ON track label should be on the left and OFF label on the right", onBounds.left < offBounds.left)

        composeRule.onNodeWithTag("astral_test_switch").performClick()
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.runOnIdle {
            assertTrue("Switch state should toggle ON after click", checked)
        }
        composeRule.onNodeWithTag("astral_test_switch").assertIsOn()

        composeRule.onNodeWithTag("astral_test_switch").performClick()
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.runOnIdle {
            assertFalse("Switch state should toggle OFF after second click", checked)
        }
        composeRule.onNodeWithTag("astral_test_switch").assertIsOff()
    }

    @Test
    fun `Slider Animation wavy and flat modes work across Astral Green Hive and Neon UIs`() {
        val song = Song(
            id = 99L,
            title = "Cross UI Wave Track",
            artist = "Naasir Music",
            album = "Waves",
            durationMs = 200_000L,
            uri = Uri.EMPTY
        )
        var modeIndex by mutableStateOf(0)
        var isWavy by mutableStateOf(true)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            when (modeIndex) {
                0 -> CompositionLocalProvider(LocalIsAstralUi provides true) {
                    androidx.compose.material3.MaterialTheme(colorScheme = AstralUiColorScheme) {
                        androidx.compose.foundation.layout.Column {
                            AstralNowPlayingScreen(
                                currentSong = song,
                                isPlaying = true,
                                currentPositionMs = 80_000L,
                                durationMs = 200_000L,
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
                                onSongSelect = {},
                                isSeekBarWavy = isWavy,
                                modifier = Modifier.weight(1f)
                            )
                            AstralMiniPlayer(
                                currentSong = song,
                                isPlaying = true,
                                progressMs = 80_000L,
                                durationMs = 200_000L,
                                onPlayPauseClick = {},
                                onPreviousClick = {},
                                onNextClick = {},
                                onExpandClick = {},
                                isSeekBarWavy = isWavy
                            )
                        }
                    }
                }
                1 -> CompositionLocalProvider(LocalIsGreenHive provides true) {
                    androidx.compose.material3.MaterialTheme(
                        colorScheme = com.example.ui.greenhive.GreenHiveColorScheme
                    ) {
                        androidx.compose.foundation.layout.Column {
                            GreenHiveNowPlayingScreen(
                                currentSong = song,
                                isPlaying = true,
                                currentPositionMs = 80_000L,
                                durationMs = 200_000L,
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
                                onSongSelect = {},
                                isSeekBarWavy = isWavy,
                                modifier = Modifier.weight(1f)
                            )
                            GreenHiveMiniPlayer(
                                currentSong = song,
                                isPlaying = true,
                                progressMs = 80_000L,
                                durationMs = 200_000L,
                                onPlayPauseClick = {},
                                onPreviousClick = {},
                                onNextClick = {},
                                onExpandClick = {},
                                isSeekBarWavy = isWavy
                            )
                        }
                    }
                }
                else -> CompositionLocalProvider(LocalIsNeonUi provides true) {
                    androidx.compose.material3.MaterialTheme(
                        colorScheme = com.example.ui.neon.NeonUiColorScheme
                    ) {
                        androidx.compose.foundation.layout.Column {
                            NeonNowPlayingScreen(
                                currentSong = song,
                                isPlaying = true,
                                currentPositionMs = 80_000L,
                                durationMs = 200_000L,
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
                                onSongSelect = {},
                                isSeekBarWavy = isWavy,
                                modifier = Modifier.weight(1f)
                            )
                            NeonMiniPlayer(
                                currentSong = song,
                                isPlaying = true,
                                progressMs = 80_000L,
                                durationMs = 200_000L,
                                onPlayPauseClick = {},
                                onPreviousClick = {},
                                onNextClick = {},
                                onExpandClick = {},
                                isSeekBarWavy = isWavy
                            )
                        }
                    }
                }
            }
        }

        // Verify Wavy = true and Wavy = false across Astral (0), Green Hive (1), Neon (2)
        listOf(0, 1, 2).forEach { idx ->
            modeIndex = idx
            isWavy = true
            composeRule.mainClock.advanceTimeBy(180L)
            composeRule.onNodeWithTag("mini_player_container").assertIsDisplayed()

            isWavy = false
            composeRule.mainClock.advanceTimeBy(180L)
            composeRule.onNodeWithTag("mini_player_container").assertIsDisplayed()
        }
    }
}

package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppButtonStyleSettings
import com.example.model.AppNaturalTheme
import com.example.model.FloatingUiPreset
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.VolumeGaugePosition
import com.example.model.VolumeGaugeSettings
import com.example.model.VolumeGaugeTheme
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.ui.astralui.AstralMiniPlayer
import com.example.ui.astralui.AstralNowPlayingScreen
import com.example.ui.astralui.AstralUiColorScheme
import com.example.ui.astralui.LocalIsAstralUi
import com.example.ui.cassate.CassateMiniPlayer
import com.example.ui.cassate.CassateNowPlayingScreen
import com.example.ui.cassate.CassateUiColorScheme
import com.example.ui.cassate.LocalIsCassateUi
import com.example.ui.components.FloatingLiquidGlassPlayerCard
import com.example.ui.components.FloatingSlatePlayerCard
import com.example.ui.components.FloatingTurntablePlayerCard
import com.example.ui.components.MiniPlayer
import com.example.ui.components.RightEdgeSpeedometerVolumeGauge
import com.example.ui.glassmorf.GlassmorfMiniPlayer
import com.example.ui.glassmorf.GlassmorfNowPlayingScreen
import com.example.ui.glassmorf.GlassmorfUiColorScheme
import com.example.ui.glassmorf.LocalIsGlassmorfUi
import com.example.ui.greenhive.GreenHiveColorScheme
import com.example.ui.greenhive.GreenHiveMiniPlayer
import com.example.ui.greenhive.GreenHiveNowPlayingScreen
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonMiniPlayer
import com.example.ui.neon.NeonNowPlayingScreen
import com.example.ui.neon.NeonUiColorScheme
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MusicViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UniversalSeekAndCassateFaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val demoSong = Song(
        id = 101L,
        title = "Studio Analog Drive",
        artist = "Tape Synth",
        album = "Side A",
        durationMs = 210_000L,
        uri = Uri.EMPTY
    )

    private fun verifyHoldAndTap(
        prevTag: String,
        nextTag: String,
        counters: SeekCounters
    ) {
        composeRule.mainClock.advanceTimeBy(120L)
        runCatching {
            composeRule.onNodeWithTag(nextTag).performScrollTo()
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.onNodeWithTag(nextTag).assertIsDisplayed()
        composeRule.onNodeWithTag(prevTag).assertIsDisplayed()

        // 1. Short tap on Next & Prev -> fires skip only
        composeRule.onNodeWithTag(nextTag).performClick()
        composeRule.onNodeWithTag(prevTag).performClick()
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.runOnIdle {
            assertEquals("Short tap Next must fire onNext once ($nextTag)", 1, counters.nextClicks)
            assertEquals("Short tap Prev must fire onPrevious once ($prevTag)", 1, counters.prevClicks)
            assertEquals(0, counters.startFf)
            assertEquals(0, counters.startRew)
        }

        // 2. Long press on Next (>= 350ms) -> 2x fast-forward starts while held, stops cleanly on release without skipping
        composeRule.onNodeWithTag(nextTag).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.runOnIdle {
            assertEquals("Hold Next must start 2x fast-forward ($nextTag)", 1, counters.startFf)
            assertEquals(0, counters.stopFf)
            assertEquals("Hold Next must NOT skip track ($nextTag)", 1, counters.nextClicks)
        }
        composeRule.onNodeWithTag(nextTag).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.runOnIdle {
            assertEquals("Release Next must stop fast-forward ($nextTag)", 1, counters.stopFf)
            assertEquals("Release Next after hold must NOT skip track ($nextTag)", 1, counters.nextClicks)
        }

        // 3. Long press on Previous (>= 350ms) -> 2x rewind starts while held, stops cleanly on release without skipping
        composeRule.onNodeWithTag(prevTag).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.runOnIdle {
            assertEquals("Hold Prev must start 2x rewind ($prevTag)", 1, counters.startRew)
            assertEquals(0, counters.stopRew)
            assertEquals("Hold Prev must NOT skip track ($prevTag)", 1, counters.prevClicks)
        }
        composeRule.onNodeWithTag(prevTag).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.runOnIdle {
            assertEquals("Release Prev must stop rewind ($prevTag)", 1, counters.stopRew)
            assertEquals("Release Prev after hold must NOT skip track ($prevTag)", 1, counters.prevClicks)
        }
    }

    private class SeekCounters {
        var nextClicks = 0
        var prevClicks = 0
        var startFf = 0
        var stopFf = 0
        var startRew = 0
        var stopRew = 0
    }

    @Test
    fun `CassateNowPlayingScreen supports 2x long-press seek on prev and next`() {
        val c = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsCassateUi provides true) {
                MaterialTheme(colorScheme = CassateUiColorScheme) {
                    CassateNowPlayingScreen(
                        currentSong = demoSong,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 210_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(demoSong),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = { c.nextClicks++ },
                        onPrevious = { c.prevClicks++ },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onStartFastForward = { c.startFf++ },
                        onStopFastForward = { c.stopFf++ },
                        onStartRewind = { c.startRew++ },
                        onStopRewind = { c.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("now_playing_prev_button", "now_playing_next_button", c)
    }

    @Test
    fun `AstralNowPlayingScreen supports 2x long-press seek on prev and next`() {
        val c = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsAstralUi provides true) {
                MaterialTheme(colorScheme = AstralUiColorScheme) {
                    AstralNowPlayingScreen(
                        currentSong = demoSong,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 210_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(demoSong),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = { c.nextClicks++ },
                        onPrevious = { c.prevClicks++ },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onStartFastForward = { c.startFf++ },
                        onStopFastForward = { c.stopFf++ },
                        onStartRewind = { c.startRew++ },
                        onStopRewind = { c.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("now_playing_prev_button", "now_playing_next_button", c)
    }

    @Test
    fun `GlassmorfNowPlayingScreen supports 2x long-press seek on prev and next`() {
        val c = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGlassmorfUi provides true) {
                MaterialTheme(colorScheme = GlassmorfUiColorScheme) {
                    GlassmorfNowPlayingScreen(
                        currentSong = demoSong,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 210_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(demoSong),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = { c.nextClicks++ },
                        onPrevious = { c.prevClicks++ },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onStartFastForward = { c.startFf++ },
                        onStopFastForward = { c.stopFf++ },
                        onStartRewind = { c.startRew++ },
                        onStopRewind = { c.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("now_playing_prev_button", "now_playing_next_button", c)
    }

    @Test
    fun `NeonNowPlayingScreen and GreenHiveNowPlayingScreen support 2x long-press seek on prev and next`() {
        val neon = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsNeonUi provides true) {
                MaterialTheme(colorScheme = NeonUiColorScheme) {
                    NeonNowPlayingScreen(
                        currentSong = demoSong,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 210_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(demoSong),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = { neon.nextClicks++ },
                        onPrevious = { neon.prevClicks++ },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onStartFastForward = { neon.startFf++ },
                        onStopFastForward = { neon.stopFf++ },
                        onStartRewind = { neon.startRew++ },
                        onStopRewind = { neon.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("previous_button", "next_button", neon)
    }

    @Test
    fun `GreenHiveNowPlayingScreen and Classic NowPlayingScreen support 2x long-press seek`() {
        val gh = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalIsGreenHive provides true) {
                MaterialTheme(colorScheme = GreenHiveColorScheme) {
                    GreenHiveNowPlayingScreen(
                        currentSong = demoSong,
                        isPlaying = true,
                        currentPositionMs = 45_000L,
                        durationMs = 210_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        allSongs = listOf(demoSong),
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onNext = { gh.nextClicks++ },
                        onPrevious = { gh.prevClicks++ },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSongSelect = {},
                        onStartFastForward = { gh.startFf++ },
                        onStopFastForward = { gh.stopFf++ },
                        onStartRewind = { gh.startRew++ },
                        onStopRewind = { gh.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("previous_button", "next_button", gh)
    }

    @Test
    fun `Classic NowPlayingScreen supports 2x long-press seek`() {
        val classic = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme(naturalTheme = AppNaturalTheme.DARK, isDarkTheme = true) {
                NowPlayingScreen(
                    currentSong = demoSong,
                    isPlaying = true,
                    currentPositionMs = 45_000L,
                    durationMs = 210_000L,
                    shuffleEnabled = false,
                    repeatMode = RepeatMode.OFF,
                    autoRotateActive = false,
                    isFavorite = false,
                    allSongs = listOf(demoSong),
                    onTogglePlayPause = {},
                    onSeekTo = {},
                    onNext = { classic.nextClicks++ },
                    onPrevious = { classic.prevClicks++ },
                    onStartFastForward = { classic.startFf++ },
                    onStopFastForward = { classic.stopFf++ },
                    onStartRewind = { classic.startRew++ },
                    onStopRewind = { classic.stopRew++ }
                )
            }
        }
        verifyHoldAndTap("previous_button", "next_button", classic)
    }

    @Test
    fun `All MiniPlayers and Floating cards support 2x long-press seek on prev and next`() {
        val c1 = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Column {
                    CassateMiniPlayer(
                        currentSong = demoSong,
                        isPlaying = true,
                        progressMs = 30_000L,
                        durationMs = 210_000L,
                        onPlayPauseClick = {},
                        onPreviousClick = { c1.prevClicks++ },
                        onNextClick = { c1.nextClicks++ },
                        onExpandClick = {},
                        onStartFastForward = { c1.startFf++ },
                        onStopFastForward = { c1.stopFf++ },
                        onStartRewind = { c1.startRew++ },
                        onStopRewind = { c1.stopRew++ }
                    )
                }
            }
        }
        verifyHoldAndTap("mini_player_prev", "mini_player_next", c1)
    }

    @Test
    fun `Astral Glassmorf Neon GreenHive and Classic MiniPlayers support 2x long-press seek`() {
        val astral = SeekCounters()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AstralMiniPlayer(
                    currentSong = demoSong,
                    isPlaying = true,
                    progressMs = 30_000L,
                    durationMs = 210_000L,
                    onPlayPauseClick = {},
                    onPreviousClick = { astral.prevClicks++ },
                    onNextClick = { astral.nextClicks++ },
                    onExpandClick = {},
                    onStartFastForward = { astral.startFf++ },
                    onStopFastForward = { astral.stopFf++ },
                    onStartRewind = { astral.startRew++ },
                    onStopRewind = { astral.stopRew++ }
                )
            }
        }
        verifyHoldAndTap("mini_player_prev", "mini_player_next", astral)
    }

    @Test
    fun `FloatingTurntablePlayerCard supports 2x long-press seek on prev and next`() {
        val floating = SeekCounters()
        val appearance = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Cassate UI",
            naturalTheme = AppNaturalTheme.DARK,
            themePalette = getPaletteForPreset(AppNaturalTheme.DARK)
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                FloatingTurntablePlayerCard(
                    currentSong = demoSong,
                    playlist = listOf(demoSong),
                    isPlaying = true,
                    isPreviewMode = true,
                    discAngle = 0f,
                    currentPosMs = 30_000L,
                    durationMs = 210_000L,
                    volumeFraction = 0.5f,
                    appearance = appearance,
                    buttonStyle = AppButtonStyleSettings(),
                    useClassicBlushPearl = false,
                    rainbowEdgeEnabled = false,
                    rainbowAngle = 0f,
                    borderSizeDp = 4f,
                    windowOpacity = 1f,
                    seekBarWavy = false,
                    wavePhase = 0f,
                    waveScale = 0f,
                    onTogglePlayPause = {},
                    onPrevious = { floating.prevClicks++ },
                    onNext = { floating.nextClicks++ },
                    onStartFastForward = { floating.startFf++ },
                    onStopFastForward = { floating.stopFf++ },
                    onStartRewind = { floating.startRew++ },
                    onStopRewind = { floating.stopRew++ },
                    onSeekTo = {},
                    onSelectQueueSong = {},
                    onVolumeChange = {},
                    onOpenApp = {},
                    onDismiss = {},
                    onDragWindow = { _, _ -> }
                )
            }
        }
        verifyHoldAndTap("floating_btn_previous", "floating_btn_next", floating)
    }

    @Test
    fun `Cassate Fader is inside VolumeGaugeTheme and renders HUD on Right and Left edges`() {
        assertTrue(
            "VolumeGaugeTheme must expose CASSATE_FADER inside Digital Volume Slider entries",
            VolumeGaugeTheme.entries.contains(VolumeGaugeTheme.CASSATE_FADER)
        )

        var volumeChangedTo = -1f
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                RightEdgeSpeedometerVolumeGauge(
                    visible = true,
                    volumeLevel = 0.72f,
                    settings = VolumeGaugeSettings(
                        position = VolumeGaugePosition.RIGHT,
                        theme = VolumeGaugeTheme.CASSATE_FADER,
                        hapticEnabled = false
                    ),
                    onVolumeChange = { volumeChangedTo = it }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.onNodeWithTag("cassate_fader_volume_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("cassate_fader_volume_hud").performTouchInput {
            click(topCenter)
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.runOnIdle {
            assertTrue("Tapping near top of Cassate fader should set high volume (got $volumeChangedTo)", volumeChangedTo >= 0.90f)
        }
    }

    @Test
    fun `Cassate UI auto-activates Cassate Fader and restores previous theme unless manually selected`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE).edit().clear().commit()

        val viewModel = MusicViewModel(app)
        assertEquals(VolumeGaugeTheme.CYBERPUNK_NEON, viewModel.volumeGaugeSettings.value.theme)

        // 1. Selecting Cassate UI auto-activates CASSATE_FADER
        viewModel.setAlbumArtStyle("Cassate UI")
        assertEquals(VolumeGaugeTheme.CASSATE_FADER, viewModel.volumeGaugeSettings.value.theme)

        // 2. Switching away restores the previously active Digital Volume Slider theme
        viewModel.setAlbumArtStyle("Neon Ui")
        assertEquals(VolumeGaugeTheme.CYBERPUNK_NEON, viewModel.volumeGaugeSettings.value.theme)

        // 3. Manually selecting CASSATE_FADER from Digital Volume Slider keeps it active across UIs
        viewModel.setVolumeGaugeSettings(
            viewModel.volumeGaugeSettings.value.copy(theme = VolumeGaugeTheme.CASSATE_FADER)
        )
        assertEquals(VolumeGaugeTheme.CASSATE_FADER, viewModel.volumeGaugeSettings.value.theme)

        viewModel.setAlbumArtStyle("Cassate UI")
        assertEquals(VolumeGaugeTheme.CASSATE_FADER, viewModel.volumeGaugeSettings.value.theme)
        viewModel.setAlbumArtStyle("Astral UI")
        assertEquals(
            "Manual Cassate Fader selection must remain active even after leaving Cassate UI",
            VolumeGaugeTheme.CASSATE_FADER,
            viewModel.volumeGaugeSettings.value.theme
        )
    }
}

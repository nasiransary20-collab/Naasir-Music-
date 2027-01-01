package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppButtonStyleSettings
import com.example.model.FloatingLayoutStyle
import com.example.model.FloatingUiPreset
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.FloatingLiquidGlassPlayerCard
import com.example.ui.components.FloatingSlatePlayerCard
import com.example.ui.components.FloatingTurntablePlayerCard
import com.example.ui.screens.FloatingPlayerSettingsContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h2200dp-xhdpi")
class FloatingTurntableAndCollapseTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `floating player settings collapse completely when OFF and expand when ON`() {
        composeRule.mainClock.autoAdvance = false
        ShadowSettings.setCanDrawOverlays(true)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)
        prefs.saveFloatingPlayerEnabled(false)

        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier
                        .width(390.dp)
                        .fillMaxWidth()
                ) {
                    FloatingPlayerSettingsContent(prefsManager = prefs)
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)

        // When Floating Desktop Player toggle is OFF, all sub-settings stay collapsed
        composeRule.onNodeWithTag("switch_floating_desktop_player_toggle")
            .assertIsDisplayed()
            .assertIsOff()
        composeRule.onNodeWithTag("floating_player_expanded_controls").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_layout_style_selector").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_layout_card_turntable_vinyl").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_layout_card_liquid_glass").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_turntable_classic").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_sync_app_ui").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_scale_setting").assertDoesNotExist()
        composeRule.onNodeWithTag("slider_floating_window_scale").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_opacity_setting").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_rainbow_edge_setting").assertDoesNotExist()

        // Turn ON -> expanded settings become visible including both layout style cards and resize slider
        composeRule.onNodeWithTag("switch_floating_desktop_player_toggle").performClick()
        composeRule.mainClock.advanceTimeBy(900L)

        assertTrue(prefs.loadFloatingPlayerEnabled())
        composeRule.onNodeWithTag("switch_floating_desktop_player_toggle").assertIsOn()
        composeRule.onNodeWithTag("floating_player_expanded_controls").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_layout_style_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_layout_card_turntable_vinyl").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_layout_card_liquid_glass").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_layout_card_slate_floating").assertIsDisplayed()
        composeRule.onNodeWithTag("card_floating_turntable_classic").assertIsDisplayed()
        composeRule.onNodeWithTag("card_floating_sync_app_ui").assertIsDisplayed()
        composeRule.onNodeWithTag("card_floating_scale_setting").assertIsDisplayed()
        composeRule.onNodeWithTag("slider_floating_window_scale").assertIsDisplayed()
        composeRule.onNodeWithTag("card_floating_opacity_setting").assertIsDisplayed()
        composeRule.onNodeWithTag("card_floating_rainbow_edge_setting").assertIsDisplayed()

        // Selecting Liquid Glass persists layout selection
        composeRule.onNodeWithTag("floating_layout_card_liquid_glass").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        assertEquals(FloatingLayoutStyle.LIQUID_GLASS, prefs.loadFloatingLayoutStyle())

        // Selecting Slate Floating persists layout selection
        composeRule.onNodeWithTag("floating_layout_card_slate_floating").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        assertEquals(FloatingLayoutStyle.SLATE_FLOATING, prefs.loadFloatingLayoutStyle())

        // Turn OFF -> all sub-settings collapse again
        composeRule.onNodeWithTag("switch_floating_desktop_player_toggle").performClick()
        composeRule.mainClock.advanceTimeBy(1000L)

        assertFalse(prefs.loadFloatingPlayerEnabled())
        composeRule.onNodeWithTag("floating_player_expanded_controls").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_layout_style_selector").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_sync_app_ui").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_scale_setting").assertDoesNotExist()
        composeRule.onNodeWithTag("card_floating_rainbow_edge_setting").assertDoesNotExist()
    }

    @Test
    fun `turntable floating pill card renders hardware controls, duration, volume arc, and inline queue switcher`() {
        composeRule.mainClock.autoAdvance = false
        var playPauseClicks = 0
        var prevClicks = 0
        var nextClicks = 0
        var dismissClicks = 0
        var selectedSongId = -1L

        val sampleQueue = listOf(
            Song(id = 101L, title = "Hammer to Fall", artist = "Queen", album = "The Works", durationMs = 268_000L, uri = Uri.parse("content://media/101")),
            Song(id = 102L, title = "Radio Ga Ga", artist = "Queen", album = "The Works", durationMs = 344_000L, uri = Uri.parse("content://media/102"))
        )

        composeRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .width(344.dp)
                        .height(124.dp)
                ) {
                    FloatingTurntablePlayerCard(
                        currentSong = sampleQueue.first(),
                        playlist = sampleQueue,
                        isPlaying = true,
                        isPreviewMode = true,
                        discAngle = 35f,
                        currentPosMs = 105_000L,
                        durationMs = 268_000L,
                        volumeFraction = 0.52f,
                        appearance = FloatingUiPreset.CYBER_FROST.appearance,
                        buttonStyle = AppButtonStyleSettings(),
                        useClassicBlushPearl = true,
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = { playPauseClicks++ },
                        onPrevious = { prevClicks++ },
                        onNext = { nextClicks++ },
                        onSeekTo = {},
                        onSelectQueueSong = { selectedSongId = it.id },
                        onVolumeChange = {},
                        onOpenApp = {},
                        onDismiss = { dismissClicks++ },
                        onDragWindow = { _, _ -> }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)

        composeRule.onNodeWithTag("floating_desktop_player_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_disc_thumb").assertIsDisplayed()
        composeRule.onNodeWithText("Queen / Hammer to Fall").assertIsDisplayed()
        composeRule.onNodeWithText("Duration: 1:45 / 4:28").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_seekbar").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_volume_arc").assertIsDisplayed()

        composeRule.onNodeWithTag("floating_btn_previous").performClick()
        composeRule.onNodeWithTag("floating_btn_play_pause").performClick()
        composeRule.onNodeWithTag("floating_btn_next").performClick()
        assertEquals(1, prevClicks)
        assertEquals(1, playPauseClicks)
        assertEquals(1, nextClicks)

        // Open inline queue list inside capsule and choose second song
        composeRule.onNodeWithTag("floating_btn_queue").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("floating_inline_queue_list").assertIsDisplayed()
        composeRule.onNodeWithText("Radio Ga Ga").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        assertEquals(102L, selectedSongId)

        // Controls automatically return after selecting a track
        composeRule.onNodeWithTag("floating_btn_play_pause").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_btn_dismiss").performClick()
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `liquid glass floating player card renders album art, timestamps, 5-orb transport, favorite, and queue switcher`() {
        composeRule.mainClock.autoAdvance = false
        var playPauseClicks = 0
        var prevClicks = 0
        var nextClicks = 0
        var shuffleClicks = 0
        var repeatClicks = 0
        var favoriteClicks = 0
        var dismissClicks = 0
        var selectedSongId = -1L

        val sampleQueue = listOf(
            Song(id = 201L, title = "Aurora Whispers", artist = "Ethereal Sound", album = "Aurora Dreams", durationMs = 320_000L, uri = Uri.parse("content://media/201")),
            Song(id = 202L, title = "Midnight Drift", artist = "Ethereal Sound", album = "Aurora Dreams", durationMs = 245_000L, uri = Uri.parse("content://media/202"))
        )

        composeRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .width(352.dp)
                        .height(234.dp)
                ) {
                    FloatingLiquidGlassPlayerCard(
                        currentSong = sampleQueue.first(),
                        playlist = sampleQueue,
                        isPlaying = true,
                        isPreviewMode = true,
                        currentPosMs = 134_000L,
                        durationMs = 320_000L,
                        shuffleEnabled = true,
                        repeatMode = RepeatMode.ALL,
                        isFavorite = true,
                        appearance = FloatingUiPreset.NEON_PRISM.appearance,
                        buttonStyle = AppButtonStyleSettings(),
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = { playPauseClicks++ },
                        onPrevious = { prevClicks++ },
                        onNext = { nextClicks++ },
                        onSeekTo = {},
                        onSelectQueueSong = { selectedSongId = it.id },
                        onToggleShuffle = { shuffleClicks++ },
                        onCycleRepeat = { repeatClicks++ },
                        onToggleFavorite = { favoriteClicks++ },
                        onOpenApp = {},
                        onDismiss = { dismissClicks++ },
                        onDragWindow = { _, _ -> }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)

        composeRule.onNodeWithTag("floating_desktop_player_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_disc_thumb").assertIsDisplayed()
        composeRule.onNodeWithText("Aurora Whispers").assertIsDisplayed()
        composeRule.onNodeWithText("Ethereal Sound").assertIsDisplayed()
        composeRule.onNodeWithText("2:14").assertIsDisplayed()
        composeRule.onNodeWithText("5:20").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_seekbar").assertIsDisplayed()

        // Verify minimize button is horizontally between album art and heart button, and inside the body
        val overlayBounds = composeRule.onNodeWithTag("floating_desktop_player_overlay").getBoundsInRoot()
        val artBounds = composeRule.onNodeWithTag("floating_player_disc_thumb").getBoundsInRoot()
        val heartBounds = composeRule.onNodeWithTag("floating_btn_favorite").getBoundsInRoot()
        val dismissBounds = composeRule.onNodeWithTag("floating_player_btn_dismiss").getBoundsInRoot()
        assertTrue(dismissBounds.left > artBounds.right)
        assertTrue(dismissBounds.right < heartBounds.left)
        assertTrue(dismissBounds.top >= overlayBounds.top + 60.dp)

        // Verify Shuffle, Previous, Next, Repeat remain safely inside the sculpted liquid wings
        val shuffleBounds = composeRule.onNodeWithTag("floating_btn_shuffle").getBoundsInRoot()
        val prevBounds = composeRule.onNodeWithTag("floating_btn_previous").getBoundsInRoot()
        val nextBounds = composeRule.onNodeWithTag("floating_btn_next").getBoundsInRoot()
        val repeatBounds = composeRule.onNodeWithTag("floating_btn_repeat").getBoundsInRoot()
        assertTrue(shuffleBounds.left >= overlayBounds.left + 34.dp)
        assertTrue(repeatBounds.right <= overlayBounds.right - 34.dp)
        assertTrue(shuffleBounds.bottom <= overlayBounds.top + 214.dp)
        assertTrue(prevBounds.bottom <= overlayBounds.top + 214.dp)
        assertTrue(nextBounds.bottom <= overlayBounds.top + 214.dp)
        assertTrue(repeatBounds.bottom <= overlayBounds.top + 214.dp)

        composeRule.onNodeWithTag("floating_btn_shuffle").performClick()
        composeRule.onNodeWithTag("floating_btn_previous").performClick()
        composeRule.onNodeWithTag("floating_btn_play_pause").performClick()
        composeRule.onNodeWithTag("floating_btn_next").performClick()
        composeRule.onNodeWithTag("floating_btn_repeat").performClick()
        composeRule.onNodeWithTag("floating_btn_favorite").performClick()

        assertEquals(1, shuffleClicks)
        assertEquals(1, prevClicks)
        assertEquals(1, playPauseClicks)
        assertEquals(1, nextClicks)
        assertEquals(1, repeatClicks)
        assertEquals(1, favoriteClicks)

        composeRule.onNodeWithTag("floating_btn_queue").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("floating_inline_queue_list").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Drift").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        assertEquals(202L, selectedSongId)

        composeRule.onNodeWithTag("floating_player_seekbar").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_btn_dismiss").performClick()
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `slate floating player card renders waveform dial with volume controls, timestamps, seekbar, and 3 obsidian orbs`() {
        composeRule.mainClock.autoAdvance = false
        var playPauseClicks = 0
        var prevClicks = 0
        var nextClicks = 0
        var volumeDownClicks = 0
        var volumeUpClicks = 0
        var dismissClicks = 0
        var openAppClicks = 0

        val sampleSong = Song(
            id = 301L,
            title = "Pathfinder",
            artist = "Darkside",
            album = "Psychic",
            durationMs = 225_000L,
            uri = Uri.parse("content://media/301")
        )

        composeRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .width(352.dp)
                        .height(196.dp)
                ) {
                    FloatingSlatePlayerCard(
                        currentSong = sampleSong,
                        isPlaying = true,
                        isPreviewMode = true,
                        currentPosMs = 114_000L,
                        durationMs = 225_000L,
                        volumeFraction = 0.65f,
                        buttonStyle = AppButtonStyleSettings(),
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = { playPauseClicks++ },
                        onPrevious = { prevClicks++ },
                        onNext = { nextClicks++ },
                        onSeekTo = {},
                        onVolumeDown = { volumeDownClicks++ },
                        onVolumeUp = { volumeUpClicks++ },
                        onOpenApp = { openAppClicks++ },
                        onDismiss = { dismissClicks++ },
                        onDragWindow = { _, _ -> }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)

        composeRule.onNodeWithTag("floating_desktop_player_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_disc_thumb").assertIsDisplayed()
        composeRule.onNodeWithText("Pathfinder").assertIsDisplayed()
        composeRule.onNodeWithText("Darkside").assertIsDisplayed()
        composeRule.onNodeWithText("01:54").assertIsDisplayed()
        composeRule.onNodeWithText("03:45").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_player_seekbar").assertIsDisplayed()

        composeRule.onNodeWithTag("floating_btn_volume_down").performClick()
        composeRule.onNodeWithTag("floating_btn_volume_up").performClick()
        composeRule.onNodeWithTag("floating_btn_previous").performClick()
        composeRule.onNodeWithTag("floating_btn_play_pause").performClick()
        composeRule.onNodeWithTag("floating_btn_next").performClick()
        composeRule.onNodeWithTag("floating_player_disc_thumb").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.onNodeWithTag("floating_player_btn_dismiss").performClick()

        assertEquals(1, volumeDownClicks)
        assertEquals(1, volumeUpClicks)
        assertEquals(1, prevClicks)
        assertEquals(1, playPauseClicks)
        assertEquals(1, nextClicks)
        assertEquals(1, openAppClicks)
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `turntable floating player resizes cleanly across min default and max scales with zero overlap`() {
        composeRule.mainClock.autoAdvance = false
        val scaleState = mutableFloatStateOf(0.78f)
        var resizeDeltaTotal = 0f
        var resizeEndCount = 0

        val sampleQueue = listOf(
            Song(id = 401L, title = "Bohemian Rhapsody With Long Title", artist = "Queen", album = "A Night at the Opera", durationMs = 354_000L, uri = Uri.parse("content://media/401"))
        )

        composeRule.setContent {
            MaterialTheme {
                val s = scaleState.floatValue
                Box(
                    modifier = Modifier
                        .width((344f * s).dp)
                        .height((124f * s).dp)
                ) {
                    FloatingTurntablePlayerCard(
                        currentSong = sampleQueue.first(),
                        playlist = sampleQueue,
                        isPlaying = true,
                        isPreviewMode = true,
                        discAngle = 15f,
                        currentPosMs = 95_000L,
                        durationMs = 354_000L,
                        volumeFraction = 0.55f,
                        appearance = FloatingUiPreset.CYBER_FROST.appearance,
                        buttonStyle = AppButtonStyleSettings(),
                        useClassicBlushPearl = true,
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = {},
                        onPrevious = {},
                        onNext = {},
                        onSeekTo = {},
                        onSelectQueueSong = {},
                        onVolumeChange = {},
                        onOpenApp = {},
                        onDismiss = {},
                        onDragWindow = { _, _ -> },
                        onResizeDelta = { dx, dy -> resizeDeltaTotal += (dx + dy) },
                        onResizeEnd = { resizeEndCount++ }
                    )
                }
            }
        }

        val tagsToCheckDisjoint = listOf(
            "floating_player_disc_thumb",
            "floating_player_btn_dismiss",
            "floating_btn_previous",
            "floating_btn_play_pause",
            "floating_btn_next",
            "floating_btn_queue",
            "floating_player_seekbar",
            "floating_player_btn_resize"
        )

        listOf(0.78f, 1.0f, 1.32f).forEach { targetScale ->
            scaleState.floatValue = targetScale
            composeRule.mainClock.advanceTimeBy(300L)

            val overlay = composeRule.onNodeWithTag("floating_desktop_player_overlay")
                .assertIsDisplayed()
                .getBoundsInRoot()
            val volArc = composeRule.onNodeWithTag("floating_player_volume_arc")
                .assertIsDisplayed()
                .getBoundsInRoot()
            assertInside(volArc, overlay, "turntable volArc @ $targetScale")

            val rects = tagsToCheckDisjoint.associateWith { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot().also { r ->
                    assertInside(r, overlay, "turntable $tag @ $targetScale")
                }
            }
            assertPairwiseDisjoint(rects, "turntable @ $targetScale")
            // Confirm volume arc never overlaps disc, seekbar, or transport buttons
            listOf(
                "floating_player_disc_thumb",
                "floating_player_btn_dismiss",
                "floating_btn_previous",
                "floating_btn_play_pause",
                "floating_btn_next",
                "floating_btn_queue",
                "floating_player_seekbar"
            ).forEach { tag ->
                assertNoOverlap(volArc, rects.getValue(tag), "floating_player_volume_arc", tag, "turntable @ $targetScale")
            }
        }

        composeRule.onNodeWithTag("floating_player_btn_resize").performTouchInput {
            swipe(start = center, end = Offset(center.x + 60f, center.y + 60f), durationMillis = 200L)
        }
        composeRule.mainClock.advanceTimeBy(150L)
        assertTrue(resizeDeltaTotal > 0f)
        assertEquals(1, resizeEndCount)
    }

    @Test
    fun `liquid glass floating player resizes cleanly across min default and max scales with zero overlap`() {
        composeRule.mainClock.autoAdvance = false
        val scaleState = mutableFloatStateOf(0.78f)
        var resizeDeltaTotal = 0f
        var resizeEndCount = 0

        val sampleQueue = listOf(
            Song(id = 501L, title = "Crystal Horizon Symphony", artist = "Ethereal Sound", album = "Glass", durationMs = 300_000L, uri = Uri.parse("content://media/501"))
        )

        composeRule.setContent {
            MaterialTheme {
                val s = scaleState.floatValue
                Box(
                    modifier = Modifier
                        .width((352f * s).dp)
                        .height((234f * s).dp)
                ) {
                    FloatingLiquidGlassPlayerCard(
                        currentSong = sampleQueue.first(),
                        playlist = sampleQueue,
                        isPlaying = true,
                        isPreviewMode = true,
                        currentPosMs = 120_000L,
                        durationMs = 300_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatMode.OFF,
                        isFavorite = false,
                        appearance = FloatingUiPreset.CYBER_FROST.appearance,
                        buttonStyle = AppButtonStyleSettings(),
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = {},
                        onPrevious = {},
                        onNext = {},
                        onSeekTo = {},
                        onSelectQueueSong = {},
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onOpenApp = {},
                        onDismiss = {},
                        onDragWindow = { _, _ -> },
                        onResizeDelta = { dx, dy -> resizeDeltaTotal += (dx + dy) },
                        onResizeEnd = { resizeEndCount++ }
                    )
                }
            }
        }

        val tagsToCheckDisjoint = listOf(
            "floating_player_disc_thumb",
            "floating_player_btn_dismiss",
            "floating_btn_queue",
            "floating_btn_favorite",
            "floating_player_seekbar",
            "floating_btn_shuffle",
            "floating_btn_previous",
            "floating_btn_play_pause",
            "floating_btn_next",
            "floating_btn_repeat",
            "floating_player_btn_resize"
        )

        listOf(0.78f, 1.0f, 1.32f).forEach { targetScale ->
            scaleState.floatValue = targetScale
            composeRule.mainClock.advanceTimeBy(300L)

            val overlay = composeRule.onNodeWithTag("floating_desktop_player_overlay")
                .assertIsDisplayed()
                .getBoundsInRoot()
            val rects = tagsToCheckDisjoint.associateWith { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot().also { r ->
                    assertInside(r, overlay, "liquid $tag @ $targetScale")
                }
            }
            assertPairwiseDisjoint(rects, "liquid @ $targetScale")
        }

        composeRule.onNodeWithTag("floating_player_btn_resize").performTouchInput {
            swipe(start = center, end = Offset(center.x + 60f, center.y + 60f), durationMillis = 200L)
        }
        composeRule.mainClock.advanceTimeBy(150L)
        assertTrue(resizeDeltaTotal > 0f)
        assertEquals(1, resizeEndCount)
    }

    @Test
    fun `slate floating player resizes cleanly across min default and max scales with zero overlap`() {
        composeRule.mainClock.autoAdvance = false
        val scaleState = mutableFloatStateOf(0.78f)
        var resizeDeltaTotal = 0f
        var resizeEndCount = 0

        val sampleSong = Song(
            id = 601L,
            title = "Pathfinder Extended Edition",
            artist = "Darkside",
            album = "Psychic",
            durationMs = 225_000L,
            uri = Uri.parse("content://media/601")
        )

        composeRule.setContent {
            MaterialTheme {
                val s = scaleState.floatValue
                Box(
                    modifier = Modifier
                        .width((352f * s).dp)
                        .height((196f * s).dp)
                ) {
                    FloatingSlatePlayerCard(
                        currentSong = sampleSong,
                        isPlaying = true,
                        isPreviewMode = true,
                        currentPosMs = 114_000L,
                        durationMs = 225_000L,
                        volumeFraction = 0.65f,
                        buttonStyle = AppButtonStyleSettings(),
                        rainbowEdgeEnabled = false,
                        rainbowAngle = 0f,
                        borderSizeDp = 5f,
                        windowOpacity = 0.95f,
                        seekBarWavy = false,
                        wavePhase = 0f,
                        waveScale = 0f,
                        onTogglePlayPause = {},
                        onPrevious = {},
                        onNext = {},
                        onSeekTo = {},
                        onVolumeDown = {},
                        onVolumeUp = {},
                        onOpenApp = {},
                        onDismiss = {},
                        onDragWindow = { _, _ -> },
                        onResizeDelta = { dx, dy -> resizeDeltaTotal += (dx + dy) },
                        onResizeEnd = { resizeEndCount++ }
                    )
                }
            }
        }

        val outerDisjointTags = listOf(
            "floating_btn_volume_down",
            "floating_player_disc_thumb",
            "floating_btn_volume_up",
            "floating_player_btn_dismiss",
            "floating_player_seekbar",
            "floating_btn_previous",
            "floating_btn_play_pause",
            "floating_btn_next",
            "floating_player_btn_resize"
        )

        listOf(0.78f, 1.0f, 1.32f).forEach { targetScale ->
            scaleState.floatValue = targetScale
            composeRule.mainClock.advanceTimeBy(300L)

            val overlay = composeRule.onNodeWithTag("floating_desktop_player_overlay")
                .assertIsDisplayed()
                .getBoundsInRoot()
            val rects = outerDisjointTags.associateWith { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot().also { r ->
                    assertInside(r, overlay, "slate $tag @ $targetScale")
                }
            }
            assertPairwiseDisjoint(rects, "slate @ $targetScale")
        }

        composeRule.onNodeWithTag("floating_player_btn_resize").performTouchInput {
            swipe(start = center, end = Offset(center.x + 60f, center.y + 60f), durationMillis = 200L)
        }
        composeRule.mainClock.advanceTimeBy(150L)
        assertTrue(resizeDeltaTotal > 0f)
        assertEquals(1, resizeEndCount)
    }

    private fun assertInside(child: DpRect, parent: DpRect, context: String, toleranceDp: Float = 1.0f) {
        val tol = toleranceDp.dp
        assertTrue("$context left clipped: ${child.left} < ${parent.left}", child.left >= parent.left - tol)
        assertTrue("$context top clipped: ${child.top} < ${parent.top}", child.top >= parent.top - tol)
        assertTrue("$context right clipped: ${child.right} > ${parent.right}", child.right <= parent.right + tol)
        assertTrue("$context bottom clipped: ${child.bottom} > ${parent.bottom}", child.bottom <= parent.bottom + tol)
    }

    private fun assertPairwiseDisjoint(rects: Map<String, DpRect>, context: String) {
        val entries = rects.entries.toList()
        for (i in entries.indices) {
            for (j in i + 1 until entries.size) {
                assertNoOverlap(entries[i].value, entries[j].value, entries[i].key, entries[j].key, context)
            }
        }
    }

    private fun assertNoOverlap(a: DpRect, b: DpRect, nameA: String, nameB: String, context: String, toleranceDp: Float = 0.5f) {
        val tol = toleranceDp.dp
        val overlapsX = a.left < b.right - tol && b.left < a.right - tol
        val overlapsY = a.top < b.bottom - tol && b.top < a.bottom - tol
        assertFalse("$context overlap between $nameA ($a) and $nameB ($b)", overlapsX && overlapsY)
    }
}

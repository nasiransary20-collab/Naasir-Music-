package com.example

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.model.AppButtonStyleSettings
import com.example.model.ButtonShapeStyle
import com.example.model.ButtonSurfaceStyle
import com.example.model.Song
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.MiniPlayer
import com.example.ui.greenhive.GreenHiveMiniPlayer
import com.example.ui.neon.NeonMiniPlayer
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MiniPlayerLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testSong = Song(
        id = 77L,
        title = "Very Long Ultra High Fidelity Bollywood Remix Track Title That Scrolls",
        artist = "Very Long Artist Name Featuring Multiple Singers",
        album = "Studio Master",
        durationMs = 215000L,
        uri = Uri.EMPTY
    )

    private val customButtonStyle = AppButtonStyleSettings(
        isEnabled = true,
        presetId = "cyber_prism",
        shapeStyle = ButtonShapeStyle.CYBER_CUT,
        surfaceStyle = ButtonSurfaceStyle.NEON_OUTLINE,
        borderWidthDp = 2.6f,
        glowEnabled = true,
        glowIntensity = 0.9f
    )

    private fun assertButtonsSeparated(prevTag: String, playTag: String, nextTag: String) {
        composeRule.mainClock.advanceTimeBy(150L)
        val prev = composeRule.onNodeWithTag(prevTag).getUnclippedBoundsInRoot()
        val play = composeRule.onNodeWithTag(playTag).getUnclippedBoundsInRoot()
        val next = composeRule.onNodeWithTag(nextTag).getUnclippedBoundsInRoot()

        val prevToPlayGap = play.left - prev.right
        val playToNextGap = next.left - play.right
        assertTrue("Expected positive gap between prev (${prev.right}) and play (${play.left}), got $prevToPlayGap", prevToPlayGap >= 6.dp)
        assertTrue("Expected positive gap between play (${play.right}) and next (${next.left}), got $playToNextGap", playToNextGap >= 6.dp)
    }

    @Test
    fun `classic mini player buttons do not overlap with default button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(
                    LocalIsNeoLight provides false,
                    LocalAppButtonStyleSettings provides AppButtonStyleSettings()
                ) {
                    Box(modifier = Modifier.width(320.dp)) {
                        MiniPlayer(
                            currentSong = testSong,
                            isPlaying = true,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onSeekTo = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_prev_button", "mini_play_pause_button", "mini_next_button")
    }

    @Test
    fun `neo light mini player buttons do not overlap with custom button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(
                    LocalIsNeoLight provides true,
                    LocalAppButtonStyleSettings provides customButtonStyle
                ) {
                    Box(modifier = Modifier.width(320.dp)) {
                        MiniPlayer(
                            currentSong = testSong,
                            isPlaying = false,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onSeekTo = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_prev_button", "mini_play_pause_button", "mini_next_button")
    }

    @Test
    fun `neon mini player buttons do not overlap with default button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalAppButtonStyleSettings provides AppButtonStyleSettings()) {
                    Box(modifier = Modifier.width(320.dp)) {
                        NeonMiniPlayer(
                            currentSong = testSong,
                            isPlaying = true,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_player_prev", "mini_player_play_pause", "mini_player_next")
    }

    @Test
    fun `neon mini player buttons do not overlap with custom button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalAppButtonStyleSettings provides customButtonStyle) {
                    Box(modifier = Modifier.width(320.dp)) {
                        NeonMiniPlayer(
                            currentSong = testSong,
                            isPlaying = false,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_player_prev", "mini_player_play_pause", "mini_player_next")
    }

    @Test
    fun `green hive mini player buttons do not overlap with default button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalAppButtonStyleSettings provides AppButtonStyleSettings()) {
                    Box(modifier = Modifier.width(320.dp)) {
                        GreenHiveMiniPlayer(
                            currentSong = testSong,
                            isPlaying = true,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_player_prev", "mini_player_play_pause", "mini_player_next")
    }

    @Test
    fun `green hive mini player buttons do not overlap with custom button style`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalAppButtonStyleSettings provides customButtonStyle) {
                    Box(modifier = Modifier.width(320.dp)) {
                        GreenHiveMiniPlayer(
                            currentSong = testSong,
                            isPlaying = false,
                            progressMs = 45000L,
                            durationMs = 215000L,
                            onPlayPauseClick = {},
                            onPreviousClick = {},
                            onNextClick = {},
                            onExpandClick = {}
                        )
                    }
                }
            }
        }
        assertButtonsSeparated("mini_player_prev", "mini_player_play_pause", "mini_player_next")
    }
}

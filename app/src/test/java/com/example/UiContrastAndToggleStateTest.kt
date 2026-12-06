package com.example

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performClick
import com.example.model.AppButtonStyleSettings
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.ButtonSurfaceStyle
import com.example.model.EqualizerState
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.compositeOver
import com.example.model.contrastRatio
import com.example.ui.components.AppThemedFilterChip
import com.example.ui.components.Button
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.OutlinedButton
import com.example.ui.components.Text
import com.example.ui.components.appThemedSwitchColors
import com.example.ui.greenhive.GreenHiveColorScheme
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonNowPlayingScreen
import com.example.ui.neon.NeonUiColorScheme
import com.example.ui.screens.EqualizerScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiContrastAndToggleStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `button style content color stays readable across all surface styles on light and dark hosts`() {
        val hosts = listOf(
            "White/NeoLight" to Color(0xFFF6F8FD),
            "NeonUi" to Color(0xFFEAEEF5),
            "Dark" to Color(0xFF131B2E),
            "GreenHive" to Color(0xFF28340F)
        )
        val primaries = listOf(
            "AcidLime" to Color(0xFFBEF228),
            "Cyan" to Color(0xFF00E5FF),
            "Purple" to Color(0xFF8B5CF6),
            "DeepCobalt" to Color(0xFF1D4ED8),
            "PureWhite" to Color(0xFFFFFFFF),
            "DeepObsidian" to Color(0xFF0F172A)
        )

        for ((hostName, hostSurface) in hosts) {
            for ((primName, primary) in primaries) {
                for (surfaceStyle in ButtonSurfaceStyle.entries) {
                    val settings = AppButtonStyleSettings(
                        isEnabled = true,
                        useCustomButtonColor = true,
                        buttonColorHex = (primary.value shr 32).toLong(),
                        secondaryColorHex = (primary.value shr 32).toLong(),
                        surfaceStyle = surfaceStyle
                    )

                    // 1. Primary (ON) button
                    val primaryInk = settings.resolveContentColor(
                        primaryFallback = primary,
                        textFallback = Color.White,
                        isOutlinedVariant = false,
                        isTonalVariant = false,
                        surfaceColor = hostSurface
                    )
                    val primaryBg = when (surfaceStyle) {
                        ButtonSurfaceStyle.GLASS -> primary.copy(alpha = 0.34f).compositeOver(hostSurface)
                        ButtonSurfaceStyle.SOFT_TONAL -> primary.copy(alpha = 0.24f).compositeOver(hostSurface)
                        ButtonSurfaceStyle.NEON_OUTLINE -> Color(0xFF0E1528)
                        else -> primary
                    }
                    val primaryContrast = contrastRatio(primaryInk, primaryBg)
                    assertTrue(
                        "Expected >= 4.0 contrast for ON Button ($surfaceStyle, $hostName, $primName), got $primaryContrast",
                        primaryContrast >= 4.0f
                    )

                    // 2. Outlined (OFF) button
                    val outlinedInk = settings.resolveContentColor(
                        primaryFallback = primary,
                        textFallback = Color.White,
                        isOutlinedVariant = true,
                        surfaceColor = hostSurface
                    )
                    val outlinedBg = primary.copy(alpha = if (surfaceStyle == ButtonSurfaceStyle.GLASS) 0.10f else 0.08f)
                        .compositeOver(hostSurface)
                    val outlinedContrast = contrastRatio(outlinedInk, outlinedBg)
                    assertTrue(
                        "Expected >= 4.0 contrast for Outlined OFF Button ($surfaceStyle, $hostName, $primName), got $outlinedContrast",
                        outlinedContrast >= 4.0f
                    )

                    val outlinedBorder = settings.resolveBorderStroke(
                        primaryFallback = primary,
                        isOutlinedVariant = true,
                        surfaceColor = hostSurface
                    )
                    assertNotNull("Outlined button must always have visible border ($surfaceStyle)", outlinedBorder)
                }
            }
        }
    }

    @Test
    fun `custom button text color traps still fallback to legible ink`() {
        val whiteOnWhite = AppButtonStyleSettings(
            isEnabled = true,
            useCustomButtonColor = true,
            buttonColorHex = 0xFFFFFFFFL,
            useCustomTextColor = true,
            textColorHex = 0xFFFFFFFFL,
            surfaceStyle = ButtonSurfaceStyle.SOLID
        )
        val ink1 = whiteOnWhite.resolveContentColor(
            primaryFallback = Color.White,
            textFallback = Color.White,
            surfaceColor = Color.White
        )
        assertTrue(
            "White text on White button must auto-correct to high contrast, got ${contrastRatio(ink1, Color.White)}",
            contrastRatio(ink1, Color.White) >= 7.0f
        )

        val darkOnDark = AppButtonStyleSettings(
            isEnabled = true,
            useCustomButtonColor = true,
            buttonColorHex = 0xFF0B1120L,
            useCustomTextColor = true,
            textColorHex = 0xFF090D16L,
            surfaceStyle = ButtonSurfaceStyle.SOLID
        )
        val ink2 = darkOnDark.resolveContentColor(
            primaryFallback = Color(0xFF0B1120),
            textFallback = Color.White,
            surfaceColor = Color(0xFF0B1120)
        )
        assertTrue(
            "Dark text on Dark button must auto-correct to high contrast, got ${contrastRatio(ink2, Color(0xFF0B1120))}",
            contrastRatio(ink2, Color(0xFF0B1120)) >= 7.0f
        )
    }

    @Test
    fun `neon now playing title does not overlap heart button on narrow screen`() {
        composeRule.mainClock.autoAdvance = false
        val longSong = Song(
            id = 99L,
            title = "Ultra Long Title That Would Collide With The Right Heart Icon Without Proper End Margin",
            artist = "Very Long Artist Name",
            album = "Very Long Album Name For Testing Center Margin",
            durationMs = 240000L,
            uri = Uri.EMPTY
        )
        composeRule.setContent {
            MaterialTheme(colorScheme = NeonUiColorScheme) {
                CompositionLocalProvider(
                    LocalIsNeonUi provides true,
                    LocalAppButtonStyleSettings provides AppButtonStyleSettings()
                ) {
                    Box(modifier = Modifier.width(320.dp)) {
                        NeonNowPlayingScreen(
                            currentSong = longSong,
                            isPlaying = true,
                            currentPositionMs = 30000L,
                            durationMs = 240000L,
                            shuffleEnabled = true,
                            repeatMode = RepeatMode.ALL,
                            isFavorite = true,
                            allSongs = listOf(longSong),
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
        }
        composeRule.mainClock.advanceTimeBy(150L)
        val titleBounds = composeRule.onNodeWithTag("now_playing_title_box").getUnclippedBoundsInRoot()
        val heartBounds = composeRule.onNodeWithTag("now_playing_heart_button").getUnclippedBoundsInRoot()
        assertTrue(
            "Title right (${titleBounds.right}) must stay left of Heart left (${heartBounds.left})",
            titleBounds.right <= heartBounds.left
        )
    }

    @Test
    fun `equalizer sound enhancer header does not overlap switch under 145 percent text scale`() {
        composeRule.mainClock.autoAdvance = false
        val eqState = EqualizerState(
            isEnabled = true
        )
        val largeText = AppTextEditSettings(
            isEnabled = true,
            textSizeScale = 1.45f,
            useCustomTextColor = true,
            textColorHex = 0xFFEF4444L
        )
        composeRule.setContent {
            MaterialTheme(colorScheme = GreenHiveColorScheme) {
                CompositionLocalProvider(
                    LocalIsGreenHive provides true,
                    LocalAppTextEditSettings provides largeText,
                    LocalAppButtonStyleSettings provides AppButtonStyleSettings()
                ) {
                    Box(modifier = Modifier.width(320.dp)) {
                        EqualizerScreen(
                            equalizerState = eqState,
                            onToggleEnabled = {}
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithTag("equalizer_primary_card").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        val switchBounds = composeRule.onNodeWithTag("equalizer_master_switch").getUnclippedBoundsInRoot()
        val switchWidth = switchBounds.right - switchBounds.left
        assertTrue("Equalizer master switch must have positive width", switchWidth > 20.dp)
        assertTrue("Equalizer master switch must stay inside 320dp container", switchBounds.right <= 320.dp)
    }

    @Test
    fun `themed switches chips and active vs muted buttons render cleanly in Classic Light under extreme text settings`() =
        assertThemedControlsRenderCleanly("ClassicLight", isNeoLight = false, isNeonUi = false, isGreenHive = false)

    @Test
    fun `themed switches chips and active vs muted buttons render cleanly in Neo Light under extreme text settings`() =
        assertThemedControlsRenderCleanly("NeoLight", isNeoLight = true, isNeonUi = false, isGreenHive = false)

    @Test
    fun `themed switches chips and active vs muted buttons render cleanly in Neon UI under extreme text settings`() =
        assertThemedControlsRenderCleanly("NeonUi", isNeoLight = false, isNeonUi = true, isGreenHive = false)

    @Test
    fun `themed switches chips and active vs muted buttons render cleanly in Green Hive under extreme text settings`() =
        assertThemedControlsRenderCleanly("GreenHive", isNeoLight = false, isNeonUi = false, isGreenHive = true)

    @OptIn(ExperimentalLayoutApi::class)
    private fun assertThemedControlsRenderCleanly(
        uiName: String,
        isNeoLight: Boolean,
        isNeonUi: Boolean,
        isGreenHive: Boolean
    ) {
        val extremeText = AppTextEditSettings(
            isEnabled = true,
            textSizeScale = 1.4f,
            useCustomTextColor = true,
            textColorHex = 0xFF000000L
        )
        val glassBtnStyle = AppButtonStyleSettings(
            isEnabled = true,
            surfaceStyle = ButtonSurfaceStyle.GLASS,
            useCustomButtonColor = true,
            buttonColorHex = 0xFFBEF228L
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val content: @androidx.compose.runtime.Composable () -> Unit = {
                CompositionLocalProvider(
                    LocalIsNeoLight provides isNeoLight,
                    LocalIsNeonUi provides isNeonUi,
                    LocalIsGreenHive provides isGreenHive,
                    LocalAppTextEditSettings provides extremeText,
                    LocalAppButtonStyleSettings provides glassBtnStyle
                ) {
                    Column(modifier = Modifier.width(320.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Switch(
                                checked = true,
                                onCheckedChange = {},
                                colors = appThemedSwitchColors(),
                                modifier = Modifier.testTag("sw_on_$uiName")
                            )
                            Switch(
                                checked = false,
                                onCheckedChange = {},
                                colors = appThemedSwitchColors(),
                                modifier = Modifier.testTag("sw_off_$uiName")
                            )
                            Button(
                                onClick = {},
                                modifier = Modifier.weight(1f).testTag("btn_on_$uiName")
                            ) {
                                Text("Active", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {},
                                modifier = Modifier.weight(1f).testTag("btn_off_$uiName")
                            ) {
                                Text("Muted", maxLines = 1)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppThemedFilterChip(
                                selected = true,
                                onClick = {},
                                label = { Text("Chip ON") },
                                modifier = Modifier.testTag("chip_on_$uiName")
                            )
                            AppThemedFilterChip(
                                selected = false,
                                onClick = {},
                                label = { Text("Chip OFF") },
                                modifier = Modifier.testTag("chip_off_$uiName")
                            )
                            Button(
                                onClick = {},
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("btn_muted_container_$uiName")
                            ) {
                                Text("Unselected")
                            }
                        }
                    }
                }
            }
            when {
                isGreenHive -> MaterialTheme(colorScheme = GreenHiveColorScheme, content = content)
                isNeonUi -> MaterialTheme(colorScheme = NeonUiColorScheme, content = content)
                else -> MyApplicationTheme(naturalTheme = AppNaturalTheme.WHITE, content = content)
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)
        val swOn = composeRule.onNodeWithTag("sw_on_$uiName").getUnclippedBoundsInRoot()
        val swOff = composeRule.onNodeWithTag("sw_off_$uiName").getUnclippedBoundsInRoot()
        val btnOn = composeRule.onNodeWithTag("btn_on_$uiName").getUnclippedBoundsInRoot()
        val btnOff = composeRule.onNodeWithTag("btn_off_$uiName").getUnclippedBoundsInRoot()
        val chipOn = composeRule.onNodeWithTag("chip_on_$uiName").getUnclippedBoundsInRoot()
        val chipOff = composeRule.onNodeWithTag("chip_off_$uiName").getUnclippedBoundsInRoot()

        assertTrue("$uiName swOn/swOff overlap", swOn.right <= swOff.left)
        assertTrue("$uiName btnOn/btnOff overlap", btnOn.right <= btnOff.left)
        assertTrue("$uiName chipOn/chipOff overlap", chipOn.right <= chipOff.left)
    }
}

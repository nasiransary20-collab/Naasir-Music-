package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.model.NavPillSettings
import com.example.model.NavPillSpringStyle
import com.example.model.OrbitalWaveColor
import com.example.model.OrbitalWaveSettings
import com.example.model.OrbitalWaveStyle
import com.example.ui.components.LocalNavPillSettings
import com.example.ui.greenhive.GreenHiveBottomNavigationBar
import com.example.ui.greenhive.GreenHiveColorScheme
import com.example.ui.greenhive.GreenHiveOrbitalPlayWaveCanvas
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.screens.BarsNavigationNavPillSection
import com.example.ui.screens.PlayOrbitalWaveSubScreen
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
@Config(sdk = [34], qualifiers = "w411dp-h1800dp-xhdpi")
class VisualEffectsAndNavPillSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `PlayOrbitalWaveSubScreen exposes 5 wave colors and 5 wave styles and updates settings`() {
        composeRule.mainClock.autoAdvance = false
        var settings by mutableStateOf(OrbitalWaveSettings())

        composeRule.setContent {
            CompositionLocalProvider(LocalIsGreenHive provides true) {
                MaterialTheme(colorScheme = GreenHiveColorScheme) {
                    Column(
                        modifier = Modifier
                            .width(380.dp)
                            .fillMaxWidth()
                    ) {
                        PlayOrbitalWaveSubScreen(
                            settings = settings,
                            onUpdateSettings = { settings = it }
                        )
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("switch_orbital_wave_enabled").assertIsDisplayed()

        // Verify all 5 wave colors exist and clicking updates color
        assertEquals(5, OrbitalWaveColor.entries.size)
        OrbitalWaveColor.entries.forEach { color ->
            composeRule.onNodeWithTag("orbital_wave_color_${color.id}")
                .assertIsDisplayed()
                .performClick()
            composeRule.mainClock.advanceTimeBy(120L)
            assertEquals(color, settings.color)
        }

        // Verify all 5 wave styles exist and clicking updates style
        assertEquals(5, OrbitalWaveStyle.entries.size)
        OrbitalWaveStyle.entries.forEach { style ->
            composeRule.onNodeWithTag("orbital_wave_style_${style.id}")
                .assertIsDisplayed()
                .performClick()
            composeRule.mainClock.advanceTimeBy(120L)
            assertEquals(style, settings.style)
        }

        // Toggling master switch OFF hides color & style options cleanly
        composeRule.onNodeWithTag("switch_orbital_wave_enabled")
            .assertIsDisplayed()
            .performClick()
        composeRule.mainClock.advanceTimeBy(1000L)
        assertFalse(settings.enabled)
        composeRule.onNodeWithTag("orbital_wave_options_container").assertDoesNotExist()
    }

    @Test
    fun `GreenHiveOrbitalPlayWaveCanvas renders all 5 styles and 5 colors without error`() {
        composeRule.mainClock.autoAdvance = false
        var settings by mutableStateOf(OrbitalWaveSettings())

        composeRule.setContent {
            MaterialTheme(colorScheme = GreenHiveColorScheme) {
                GreenHiveOrbitalPlayWaveCanvas(
                    settings = settings,
                    isPlaying = true,
                    modifier = Modifier.size(134.dp)
                )
            }
        }

        OrbitalWaveStyle.entries.forEach { style ->
            OrbitalWaveColor.entries.forEach { color ->
                composeRule.runOnUiThread {
                    settings = OrbitalWaveSettings(enabled = true, style = style, color = color)
                    Snapshot.sendApplyNotifications()
                }
                composeRule.mainClock.advanceTimeBy(160L)
                composeRule.onNodeWithTag("green_hive_orbital_wave").assertIsDisplayed()
            }
        }

        composeRule.runOnUiThread {
            settings = settings.copy(enabled = false)
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.onNodeWithTag("green_hive_orbital_wave").assertIsDisplayed()
    }

    @Test
    fun `BarsNavigationNavPillSection reveals 5 spring physics styles only when ON and hides when OFF`() {
        composeRule.mainClock.autoAdvance = false
        var settings by mutableStateOf(NavPillSettings(enabled = false))

        composeRule.setContent {
            CompositionLocalProvider(LocalIsGreenHive provides true) {
                MaterialTheme(colorScheme = GreenHiveColorScheme) {
                    Column(
                        modifier = Modifier
                            .width(380.dp)
                            .fillMaxWidth()
                    ) {
                        BarsNavigationNavPillSection(
                            settings = settings,
                            onUpdateSettings = { settings = it }
                        )
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)
        // When OFF, 5 spring physics styles must NOT be shown
        composeRule.onNodeWithTag("nav_pill_spring_styles_container").assertDoesNotExist()

        // Turn ON switch -> all 5 styles (1 classic + 4 new) appear and are selectable
        composeRule.onNodeWithTag("switch_nav_pill_enabled").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        assertTrue(settings.enabled)
        composeRule.onNodeWithTag("nav_pill_spring_styles_container").assertIsDisplayed()

        assertEquals(5, NavPillSpringStyle.entries.size)
        NavPillSpringStyle.entries.forEach { style ->
            composeRule.onNodeWithTag("nav_pill_style_${style.id}")
                .assertIsDisplayed()
                .performClick()
            composeRule.mainClock.advanceTimeBy(120L)
            assertEquals(style, settings.style)
        }
    }

    @Test
    fun `DraggableNavGlowPill respects NavPillSettings enabled flag across bottom bar`() {
        composeRule.mainClock.autoAdvance = false
        var navPillSettings by mutableStateOf(NavPillSettings(enabled = true, style = NavPillSpringStyle.LIQUID_JELLY))
        var selectedTab by mutableStateOf(AppTab.ALL_SONGS)

        composeRule.setContent {
            CompositionLocalProvider(LocalNavPillSettings provides navPillSettings) {
                MaterialTheme(colorScheme = GreenHiveColorScheme) {
                    Box(modifier = Modifier.width(360.dp)) {
                        GreenHiveBottomNavigationBar(
                            selectedTab = selectedTab,
                            hasActiveAudioFx = false,
                            onSelectTab = { selectedTab = it }
                        )
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithTag("nav_glow_pill").assertIsDisplayed()

        // Turn OFF nav pill -> pill disappears, normal tab clicks still work
        composeRule.runOnUiThread {
            navPillSettings = navPillSettings.copy(enabled = false)
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithTag("nav_glow_pill").assertDoesNotExist()

        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        assertEquals(AppTab.SETTINGS, selectedTab)
    }
}

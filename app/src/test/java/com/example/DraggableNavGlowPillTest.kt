package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.example.viewmodel.AppTab
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.greenhive.GreenHiveBottomNavigationBar
import com.example.ui.greenhive.GreenHiveColorScheme
import com.example.ui.neon.NeonBottomNavigationBar
import com.example.ui.neon.NeonUiColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DraggableNavGlowPillTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Green Hive bottom nav displays glowing pill that drags smoothly and supports taps`() {
        composeRule.mainClock.autoAdvance = false
        var selectedTab by mutableStateOf(AppTab.ALL_SONGS)

        composeRule.setContent {
            MaterialTheme(colorScheme = GreenHiveColorScheme) {
                Box(modifier = Modifier.width(360.dp)) {
                    GreenHiveBottomNavigationBar(
                        selectedTab = selectedTab,
                        hasActiveAudioFx = true,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("nav_glow_pill").assertIsDisplayed()
        val initialPillBounds = composeRule.onNodeWithTag("nav_glow_pill").getUnclippedBoundsInRoot()

        // Horizontal drag across bottom bar towards Settings (right side)
        composeRule.onNodeWithTag("main_bottom_nav").performTouchInput {
            swipeRight(
                startX = width * 0.14f,
                endX = width * 0.88f,
                durationMillis = 350L
            )
        }
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(AppTab.SETTINGS, selectedTab)

        val draggedPillBounds = composeRule.onNodeWithTag("nav_glow_pill").getUnclippedBoundsInRoot()
        assertTrue(
            "Glowing pill should spring across to the right side after drag",
            draggedPillBounds.left > initialPillBounds.right
        )

        // Direct tap on Now Playing tab still works cleanly without interference
        composeRule.onNodeWithTag("nav_tab_now_playing").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(AppTab.NOW_PLAYING, selectedTab)

        val tappedPillBounds = composeRule.onNodeWithTag("nav_glow_pill").getUnclippedBoundsInRoot()
        assertTrue(
            "Glowing pill should spring back left to Now Playing tab",
            tappedPillBounds.left < draggedPillBounds.left && tappedPillBounds.left > initialPillBounds.left
        )
    }

    @Test
    fun `Neon UI bottom nav displays glowing pill that drags and taps across 4 tabs`() {
        composeRule.mainClock.autoAdvance = false
        var selectedTab by mutableStateOf(AppTab.SETTINGS)

        composeRule.setContent {
            MaterialTheme(colorScheme = NeonUiColorScheme) {
                Box(modifier = Modifier.width(360.dp)) {
                    NeonBottomNavigationBar(
                        selectedTab = selectedTab,
                        hasActiveAudioFx = false,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("nav_glow_pill").assertIsDisplayed()
        val settingsBounds = composeRule.onNodeWithTag("nav_glow_pill").getUnclippedBoundsInRoot()

        // Drag left from Settings to Library
        composeRule.onNodeWithTag("main_bottom_nav").performTouchInput {
            swipeLeft(
                startX = width * 0.88f,
                endX = width * 0.12f,
                durationMillis = 350L
            )
        }
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(AppTab.ALL_SONGS, selectedTab)

        val libraryBounds = composeRule.onNodeWithTag("nav_glow_pill").getUnclippedBoundsInRoot()
        assertTrue("Pill must slide left on drag", libraryBounds.right < settingsBounds.left)

        // Tap Equalizer tab
        composeRule.onNodeWithTag("nav_tab_equalizer").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(AppTab.EQUALIZER, selectedTab)
    }

    @Test
    fun `Material3 NavigationBar container supports spring draggable glowing pill and tab clicks`() {
        composeRule.mainClock.autoAdvance = false
        var selectedTab by mutableStateOf(AppTab.ALL_SONGS)

        composeRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    val tabs = remember {
                        listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS)
                    }
                    val idx = tabs.indexOf(selectedTab)
                    DraggableNavGlowPillContainer(
                        tabs = tabs,
                        selectedIndex = idx,
                        onSelectTab = { selectedTab = it },
                        pillGlowColor = MaterialTheme.colorScheme.primary,
                        horizontalPadding = 0.dp
                    ) { _ ->
                        NavigationBar(
                            containerColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .testTag("main_bottom_nav")
                        ) {
                            val colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
                            NavigationBarItem(
                                selected = selectedTab == AppTab.ALL_SONGS,
                                onClick = { selectedTab = AppTab.ALL_SONGS },
                                icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Library") },
                                label = { Text("Library") },
                                colors = colors,
                                modifier = Modifier.testTag("nav_tab_library")
                            )
                            NavigationBarItem(
                                selected = selectedTab == AppTab.NOW_PLAYING,
                                onClick = { selectedTab = AppTab.NOW_PLAYING },
                                icon = { Icon(Icons.Default.PlayCircle, contentDescription = "Now Playing") },
                                label = { Text("Now Playing") },
                                colors = colors,
                                modifier = Modifier.testTag("nav_tab_now_playing")
                            )
                            NavigationBarItem(
                                selected = selectedTab == AppTab.SPATIAL_3D,
                                onClick = { selectedTab = AppTab.SPATIAL_3D },
                                icon = { Icon(Icons.Default.SurroundSound, contentDescription = "3D Effects") },
                                label = { Text("3D Effects") },
                                colors = colors,
                                modifier = Modifier.testTag("nav_tab_spatial_3d")
                            )
                            NavigationBarItem(
                                selected = selectedTab == AppTab.SETTINGS,
                                onClick = { selectedTab = AppTab.SETTINGS },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") },
                                colors = colors,
                                modifier = Modifier.testTag("nav_tab_settings")
                            )
                        }
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("nav_glow_pill").assertIsDisplayed()

        // Drag from Library to 3D Effects / Settings
        composeRule.onNodeWithTag("main_bottom_nav").performTouchInput {
            swipeRight(
                startX = width * 0.12f,
                endX = width * 0.62f,
                durationMillis = 320L
            )
        }
        composeRule.mainClock.advanceTimeBy(600L)
        assertTrue(
            "Expected drag to land on SPATIAL_3D or SETTINGS, was $selectedTab",
            selectedTab == AppTab.SPATIAL_3D || selectedTab == AppTab.SETTINGS
        )

        // Tap Library tab
        composeRule.onNodeWithTag("nav_tab_library").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(AppTab.ALL_SONGS, selectedTab)
    }
}

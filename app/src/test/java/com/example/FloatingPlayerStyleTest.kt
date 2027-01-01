package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayerManager
import com.example.model.AppNaturalTheme
import com.example.model.FloatingLayoutStyle
import com.example.model.FloatingUiPreset
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FloatingPlayerStyleTest {

    @Test
    fun `ten distinct floating UI presets exist with unique ids`() {
        val presets = FloatingUiPreset.entries
        assertEquals(10, presets.size)
        assertEquals(10, presets.map { it.id }.toSet().size)
        assertEquals(10, presets.map { it.title }.toSet().size)
    }

    @Test
    fun `resolveFloatingPlayerAppearance matches Neon Ui, Green Hive, Neo Light, and Classic themes when synced`() {
        val lightPalette = getPaletteForPreset(AppNaturalTheme.WHITE)
        val darkPalette = getPaletteForPreset(AppNaturalTheme.DARK)

        val neon = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Neon Ui",
            naturalTheme = AppNaturalTheme.WHITE,
            themePalette = lightPalette
        )
        assertEquals(FloatingUiPreset.NEON_PRISM.id, neon.id)

        val hive = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Green Hive",
            naturalTheme = AppNaturalTheme.WHITE,
            themePalette = lightPalette
        )
        assertEquals(FloatingUiPreset.GREEN_HIVE.id, hive.id)

        val neo = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Neo Light",
            naturalTheme = AppNaturalTheme.WHITE,
            themePalette = lightPalette
        )
        assertEquals(FloatingUiPreset.NEO_LIGHT.id, neo.id)

        val classicDark = resolveFloatingPlayerAppearance(
            syncWithAppUi = true,
            selectedPreset = FloatingUiPreset.CYBER_FROST,
            albumArtStyle = "Classic Cover",
            naturalTheme = AppNaturalTheme.DARK,
            themePalette = darkPalette
        )
        assertEquals("classic_dark_auto", classicDark.id)
        assertFalse(classicDark.isLightSurface)

        val customPreset = resolveFloatingPlayerAppearance(
            syncWithAppUi = false,
            selectedPreset = FloatingUiPreset.ROYAL_GOLD,
            albumArtStyle = "Neon Ui",
            naturalTheme = AppNaturalTheme.WHITE,
            themePalette = lightPalette
        )
        assertEquals(FloatingUiPreset.ROYAL_GOLD.id, customPreset.id)
    }

    @Test
    fun `SettingsPreferencesManager persists floating sync toggles and presets without touching player state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)
        val player = AudioPlayerManager(context)

        assertTrue(prefs.loadFloatingSyncWithAppUi())
        assertTrue(prefs.loadFloatingSyncButtonStyle())

        prefs.saveFloatingSyncWithAppUi(false)
        prefs.saveFloatingSyncButtonStyle(true)
        prefs.saveFloatingUiPreset(FloatingUiPreset.SUNSET_SYNTHWAVE)

        assertFalse(prefs.loadFloatingSyncWithAppUi())
        assertTrue(prefs.loadFloatingSyncButtonStyle())
        assertEquals(FloatingUiPreset.SUNSET_SYNTHWAVE, prefs.loadFloatingUiPreset())
        assertEquals(0, player.getPlaylist().size)
    }

    @Test
    fun `three floating layout styles exist and persist properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)

        val layouts = FloatingLayoutStyle.entries
        assertEquals(3, layouts.size)
        assertEquals(FloatingLayoutStyle.TURNTABLE_VINYL, layouts[0])
        assertEquals(FloatingLayoutStyle.LIQUID_GLASS, layouts[1])
        assertEquals(FloatingLayoutStyle.SLATE_FLOATING, layouts[2])
        assertEquals("Turntable Vinyl", FloatingLayoutStyle.TURNTABLE_VINYL.title)
        assertEquals("Liquid Glass", FloatingLayoutStyle.LIQUID_GLASS.title)
        assertEquals("Slate Floating", FloatingLayoutStyle.SLATE_FLOATING.title)

        // Default is Turntable Vinyl
        assertEquals(FloatingLayoutStyle.TURNTABLE_VINYL, prefs.loadFloatingLayoutStyle())

        prefs.saveFloatingLayoutStyle(FloatingLayoutStyle.LIQUID_GLASS)
        assertEquals(FloatingLayoutStyle.LIQUID_GLASS, prefs.loadFloatingLayoutStyle())

        prefs.saveFloatingLayoutStyle(FloatingLayoutStyle.SLATE_FLOATING)
        assertEquals(FloatingLayoutStyle.SLATE_FLOATING, prefs.loadFloatingLayoutStyle())

        prefs.saveFloatingLayoutStyle(FloatingLayoutStyle.TURNTABLE_VINYL)
        assertEquals(FloatingLayoutStyle.TURNTABLE_VINYL, prefs.loadFloatingLayoutStyle())
        assertEquals(FloatingLayoutStyle.TURNTABLE_VINYL, FloatingLayoutStyle.fromId("unknown"))
    }

    @Test
    fun `floating window resize scale persists and clamps within safe bounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferencesManager(context)

        assertEquals(1.0f, prefs.loadFloatingWindowScale(), 0.001f)

        prefs.saveFloatingWindowScale(1.22f)
        assertEquals(1.22f, prefs.loadFloatingWindowScale(), 0.001f)

        prefs.saveFloatingWindowScale(0.30f)
        assertEquals(0.78f, prefs.loadFloatingWindowScale(), 0.001f)

        prefs.saveFloatingWindowScale(2.50f)
        assertEquals(1.32f, prefs.loadFloatingWindowScale(), 0.001f)

        prefs.saveFloatingWindowScale(1.0f)
        assertEquals(1.0f, prefs.loadFloatingWindowScale(), 0.001f)
    }
}

package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.config.ToolbarLayoutMode
import com.example.core.preferences.BrowserPreferences
import com.example.core.preferences.PrefKeys
import com.example.core.preferences.PreferencesManager
import com.example.ui.browser.CollapsibleBottomDockHost
import com.example.ui.theme.AyushKhojTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiAndPreferencesFixTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `every settings and studio toggle key persists through PreferencesManager`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsManager = PreferencesManager(context)

        prefsManager.setBooleanFlag(PrefKeys.ADULT_PROTECTION, false)
        prefsManager.setBooleanFlag(PrefKeys.ADULT_SAFESEARCH, false)
        prefsManager.setBooleanFlag(PrefKeys.ASK_EXTERNAL_NAV, false)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_LONG_PRESS, false)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_IMAGE_DL, false)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_VIDEO_DL, false)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_NOTIFICATIONS, false)
        prefsManager.setBooleanFlag(PrefKeys.PRIVATE_STORAGE_ONLY, false)
        prefsManager.setBooleanFlag(PrefKeys.DYNAMIC_GRADIENT, false)
        prefsManager.setBooleanFlag(PrefKeys.VERTICAL_TAB_DRAWER, true)
        prefsManager.setBooleanFlag(PrefKeys.FORCE_HARDWARE_LOCKDOWN, false)
        prefsManager.setBooleanFlag(PrefKeys.AI_FILTER_BETA, false)

        val offState = prefsManager.preferencesFlow.first()
        assertFalse(offState.adultContentProtectionEnabled)
        assertFalse(offState.adultSafeSearchEnabled)
        assertFalse(offState.askBeforeExternalNavigation)
        assertFalse(offState.mediaLongPressMenuEnabled)
        assertFalse(offState.mediaImageDownloadEnabled)
        assertFalse(offState.mediaVideoDownloadEnabled)
        assertFalse(offState.mediaDownloadNotifications)
        assertFalse(offState.privateStorageDefaultOnly)
        assertFalse(offState.dynamicGradientEnabled)
        assertTrue(offState.verticalTabDrawerEnabled)
        assertFalse(offState.forceHardwareLockdownEnabled)
        assertFalse(offState.aiContentFilterBetaEnabled)

        prefsManager.setBooleanFlag(PrefKeys.ADULT_PROTECTION, true)
        prefsManager.setBooleanFlag(PrefKeys.ADULT_SAFESEARCH, true)
        prefsManager.setBooleanFlag(PrefKeys.ASK_EXTERNAL_NAV, true)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_LONG_PRESS, true)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_IMAGE_DL, true)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_VIDEO_DL, true)
        prefsManager.setBooleanFlag(PrefKeys.MEDIA_NOTIFICATIONS, true)
        prefsManager.setBooleanFlag(PrefKeys.PRIVATE_STORAGE_ONLY, true)
        prefsManager.setBooleanFlag(PrefKeys.DYNAMIC_GRADIENT, true)
        prefsManager.setBooleanFlag(PrefKeys.VERTICAL_TAB_DRAWER, false)
        prefsManager.setBooleanFlag(PrefKeys.FORCE_HARDWARE_LOCKDOWN, true)
        prefsManager.setBooleanFlag(PrefKeys.AI_FILTER_BETA, true)

        val onState = prefsManager.preferencesFlow.first()
        assertTrue(onState.adultContentProtectionEnabled)
        assertTrue(onState.adultSafeSearchEnabled)
        assertTrue(onState.askBeforeExternalNavigation)
        assertTrue(onState.mediaLongPressMenuEnabled)
        assertTrue(onState.mediaImageDownloadEnabled)
        assertTrue(onState.mediaVideoDownloadEnabled)
        assertTrue(onState.mediaDownloadNotifications)
        assertTrue(onState.privateStorageDefaultOnly)
        assertTrue(onState.dynamicGradientEnabled)
        assertFalse(onState.verticalTabDrawerEnabled)
        assertTrue(onState.forceHardwareLockdownEnabled)
        assertTrue(onState.aiContentFilterBetaEnabled)
    }

    @Test
    fun `atomic dock layout update switches between top and floating bottom cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsManager = PreferencesManager(context)

        prefsManager.update { prefs ->
            prefs[booleanPreferencesKey(PrefKeys.TOOLBAR_AT_TOP)] = true
            prefs[booleanPreferencesKey(PrefKeys.FLOATING_DOCK)] = false
        }
        val topState = prefsManager.preferencesFlow.first()
        assertTrue(topState.toolbarAtTop)
        assertFalse(topState.floatingBottomDock)

        prefsManager.update { prefs ->
            prefs[booleanPreferencesKey(PrefKeys.TOOLBAR_AT_TOP)] = false
            prefs[booleanPreferencesKey(PrefKeys.FLOATING_DOCK)] = true
            prefs[stringPreferencesKey(PrefKeys.TOOLBAR_LAYOUT)] = ToolbarLayoutMode.FLOATING_PILL.id
        }
        val floatState = prefsManager.preferencesFlow.first()
        assertFalse(floatState.toolbarAtTop)
        assertTrue(floatState.floatingBottomDock)
        assertEquals(ToolbarLayoutMode.FLOATING_PILL, floatState.toolbarLayoutMode)
    }

    @Test
    fun `bottom dock shows full bar on home, collapses to corner circle on web, and expands on tap`() {
        composeRule.setContent {
            AyushKhojTheme(preferences = BrowserPreferences(reducedMotion = true)) {
                var isHome by remember { mutableStateOf(true) }
                var expanded by remember { mutableStateOf(false) }
                CollapsibleBottomDockHost(
                    isHome = isHome,
                    isExpandedInWeb = expanded,
                    isToolbarHidden = false,
                    canGoBack = !isHome,
                    canGoForward = false,
                    tabCount = 3,
                    isGhost = false,
                    shieldEnabled = true,
                    floatingDock = true,
                    reducedMotion = true,
                    onExpandOrb = { expanded = true },
                    onCollapseDock = { expanded = false },
                    onBack = {},
                    onForward = {},
                    onHomeOrSearch = { isHome = false; expanded = false },
                    onQuickHome = { isHome = true; expanded = false },
                    onTabs = {},
                    onToggleShield = {},
                    onBurn = {},
                    onMenu = {}
                )
            }
        }

        // Initially on Home: full dock visible, corner orb absent
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_dock_fab").assertDoesNotExist()

        // Navigating to a site/search collapses dock to bottom-right circular orb
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithTag("floating_dock_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_menu").assertDoesNotExist()

        // Tapping circular orb expands back into full dock with Minimize button
        composeRule.onNodeWithTag("floating_dock_fab").performClick()
        composeRule.onNodeWithTag("nav_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("collapse_dock_button").assertIsDisplayed()

        // Tapping Minimize collapses it cleanly back into the circular corner orb
        composeRule.onNodeWithTag("collapse_dock_button").performClick()
        composeRule.onNodeWithTag("floating_dock_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_menu").assertDoesNotExist()
    }

    @Test
    fun `all 10 curated palettes enforce strict WCAG AA contrast on accent buttons`() {
        com.example.core.config.ThemePreset.entries.forEach { preset ->
            val accent = androidx.compose.ui.graphics.Color(preset.previewAccentHex)
            val onAccent = com.example.ui.theme.LuxuryPalettes.accessibleOnColor(accent)
            val ratio = com.example.ui.theme.LuxuryPalettes.contrastRatio(onAccent, accent)
            assertTrue("Contrast below WCAG AA (4.5:1) for ${preset.label}: $ratio", ratio >= 4.5f)
        }
    }

    @Test
    fun `theme preset alignment, home styles, and resetAppearanceToDefaults persist cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsManager = PreferencesManager(context)

        prefsManager.setThemePreset(com.example.core.config.ThemePreset.SOLAR_SAND)
        prefsManager.setHomeUiStyle(com.example.core.config.HomeUiStyle.BENTO_GRID)

        val custom = prefsManager.preferencesFlow.first()
        assertEquals(com.example.core.config.ThemePreset.SOLAR_SAND, custom.themePreset)
        assertEquals(com.example.core.config.ColorSurfaceMode.LIGHT, custom.colorSurfaceMode)
        assertEquals(com.example.core.config.HomeUiStyle.BENTO_GRID, custom.homeUiStyle)

        prefsManager.resetAppearanceToDefaults()
        val reset = prefsManager.preferencesFlow.first()
        assertEquals(com.example.core.config.ThemePreset.OBSIDIAN_PRO, reset.themePreset)
        assertEquals(com.example.core.config.HomeUiStyle.CLEAN_DISCOVERY, reset.homeUiStyle)
        assertEquals(com.example.core.config.ColorSurfaceMode.DARK, reset.colorSurfaceMode)
    }

    @Test
    fun `interactive mini preview renders all 6 home style presets cleanly`() {
        composeRule.setContent {
            var selectedStyle by remember { mutableStateOf(com.example.core.config.HomeUiStyle.CLEAN_DISCOVERY) }
            var selectedPalette by remember { mutableStateOf(com.example.core.config.ThemePreset.GUNMETAL_GOLD) }
            AyushKhojTheme(preferences = BrowserPreferences(homeUiStyle = selectedStyle, themePreset = selectedPalette, reducedMotion = true)) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.InteractiveHomeMiniPreview(
                        homeStyle = selectedStyle,
                        themePreset = selectedPalette
                    )
                    com.example.core.config.HomeUiStyle.entries.forEach { style ->
                        com.example.ui.components.HomeStylePresetCard(
                            style = style,
                            selected = style == selectedStyle,
                            onClick = { selectedStyle = style },
                            testTag = "test_style_${style.id}"
                        )
                    }
                    com.example.ui.components.ThemePaletteCard(
                        preset = com.example.core.config.ThemePreset.CREAMY_PORCELAIN,
                        selected = selectedPalette == com.example.core.config.ThemePreset.CREAMY_PORCELAIN,
                        onClick = { selectedPalette = com.example.core.config.ThemePreset.CREAMY_PORCELAIN },
                        testTag = "test_palette_creamy"
                    )
                }
            }
        }

        composeRule.onNodeWithTag("live_theme_mini_preview").assertIsDisplayed()
        com.example.core.config.HomeUiStyle.entries.forEach { style ->
            composeRule.onNodeWithTag("test_style_${style.id}").performClick()
            composeRule.onNodeWithTag("live_theme_mini_preview").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("test_palette_creamy").performClick()
        composeRule.onNodeWithTag("live_theme_mini_preview").assertIsDisplayed()
    }
}

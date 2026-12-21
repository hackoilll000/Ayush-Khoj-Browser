package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.config.WebsiteLockVisualState
import com.example.core.di.ServiceLocator
import com.example.core.preferences.PrefKeys
import com.example.privacy.AdultContentProtectionEngine
import com.example.privacy.PrivacyScripts
import com.example.privacy.StealthOnionController
import com.example.privacy.ThreatShieldEngine
import com.example.ui.browser.BrowserViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EndToEndBrowserStabilityTest {

    private lateinit var app: Application
    private lateinit var viewModel: BrowserViewModel

    private fun pumpMainUntil(timeoutMs: Long = 2_500L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(25))
            Thread.sleep(10L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        ServiceLocator.init(app)
        AdultContentProtectionEngine.clearHistory()
        ThreatShieldEngine.clearAllowances()
        runBlocking {
            ServiceLocator.preferences.resetDefaults()
            ServiceLocator.preferences.clearSearchHistory()
        }
        viewModel = BrowserViewModel(app)
        pumpMainUntil { viewModel.uiState.value.isBootReady }
    }

    @After
    fun tearDown() {
        runCatching {
            val method = BrowserViewModel::class.java.getDeclaredMethod("onCleared")
            method.isAccessible = true
            method.invoke(viewModel)
        }
        ThreatShieldEngine.clearAllowances()
        ServiceLocator.secureVault.clearAll()
    }

    @Test
    fun `normal search, url navigation, instant answer, and search history deletion work cleanly`() = runBlocking {
        viewModel.onOmniboxQueryChange("42 * 2")
        val calcState = viewModel.uiState.value
        assertNotNull("Expected instant calculator answer", calcState.instantAnswer)
        assertTrue(calcState.instantAnswer?.value?.contains("84") == true)

        viewModel.submitOmnibox("kotlin coroutines guide")
        pumpMainUntil {
            val hist = runBlocking { ServiceLocator.preferences.preferencesFlow.first().searchHistory }
            hist.any { it.equals("kotlin coroutines guide", ignoreCase = true) }
        }

        val afterSearch = viewModel.uiState.value
        val active = afterSearch.activeTab
        assertNotNull(active)
        assertFalse(active!!.isHome)
        assertFalse(active.isGhost)
        assertTrue(active.url.contains("kotlin"))

        val historyAfterSearch = ServiceLocator.preferences.preferencesFlow.first().searchHistory
        assertTrue(historyAfterSearch.any { it.equals("kotlin coroutines guide", ignoreCase = true) })

        // Test URL resolution and https upgrade
        viewModel.submitOmnibox("wikipedia.org")
        pumpMainUntil { viewModel.uiState.value.activeTab?.url?.startsWith("https://wikipedia.org") == true }
        assertTrue(viewModel.uiState.value.activeTab?.url?.startsWith("https://wikipedia.org") == true)

        // Single history delete + clear all
        viewModel.deleteSearchHistoryItem("kotlin coroutines guide")
        pumpMainUntil {
            val hist = runBlocking { ServiceLocator.preferences.preferencesFlow.first().searchHistory }
            hist.none { it.equals("kotlin coroutines guide", ignoreCase = true) }
        }
        assertFalse(
            ServiceLocator.preferences.preferencesFlow.first().searchHistory
                .any { it.equals("kotlin coroutines guide", ignoreCase = true) }
        )
    }

    @Test
    fun `ghost mode search runs cleanly without leaking search history and supports tab switching`() = runBlocking {
        viewModel.submitOmnibox("normal query alpha")
        pumpMainUntil {
            val hist = runBlocking { ServiceLocator.preferences.preferencesFlow.first().searchHistory }
            hist.any { it.contains("normal query alpha", ignoreCase = true) }
        }
        val normalTabId = viewModel.uiState.value.activeTabId

        // Switch into Ghost Mode
        viewModel.toggleGhostModeView(true)
        pumpMainUntil { viewModel.uiState.value.isGhostModeView }
        assertTrue(viewModel.uiState.value.isGhostModeView)
        val ghostTabId = viewModel.uiState.value.activeTabId
        assertTrue(viewModel.uiState.value.activeTab?.isGhost == true)

        // Perform searches & URL loads inside Ghost Mode
        viewModel.submitOmnibox("ghost stealth search")
        pumpMainUntil { viewModel.uiState.value.activeTab?.url?.contains("ghost") == true }
        val ghostTabAfterQuery = viewModel.uiState.value.activeTab
        assertNotNull(ghostTabAfterQuery)
        assertTrue(ghostTabAfterQuery!!.isGhost)
        assertFalse(ghostTabAfterQuery.isHome)
        assertTrue(ghostTabAfterQuery.url.contains("ghost"))

        viewModel.submitOmnibox("duckduckgo.com")
        pumpMainUntil { viewModel.uiState.value.activeTab?.url?.startsWith("https://duckduckgo.com") == true }
        assertTrue(viewModel.uiState.value.activeTab?.url?.startsWith("https://duckduckgo.com") == true)

        // Ghost query must NEVER be stored in persistent searchHistory
        val history = ServiceLocator.preferences.preferencesFlow.first().searchHistory
        assertFalse(history.any { it.contains("ghost stealth search", ignoreCase = true) })
        assertTrue(history.any { it.contains("normal query alpha", ignoreCase = true) })

        // Switch rapidly between Normal and Ghost tabs back and forth
        viewModel.toggleGhostModeView(false)
        pumpMainUntil { !viewModel.uiState.value.isGhostModeView }
        assertFalse(viewModel.uiState.value.isGhostModeView)
        assertEquals(normalTabId, viewModel.uiState.value.activeTabId)

        viewModel.toggleGhostModeView(true)
        pumpMainUntil { viewModel.uiState.value.isGhostModeView }
        assertTrue(viewModel.uiState.value.isGhostModeView)
        assertEquals(ghostTabId, viewModel.uiState.value.activeTabId)

        viewModel.clearAllSearchHistory()
        pumpMainUntil {
            runBlocking { ServiceLocator.preferences.preferencesFlow.first().searchHistory.isEmpty() }
        }
        assertTrue(ServiceLocator.preferences.preferencesFlow.first().searchHistory.isEmpty())
    }

    @Test
    fun `stealth onion mode handles routing safely across normal and ghost searches`() = runBlocking {
        val clampedStatus = StealthOnionController.applyRouting(
            stealthEnabled = true,
            proxyType = "SOCKS5",
            proxyHost = "   ",
            proxyPort = 99999
        )
        assertTrue(clampedStatus.isStealthEnabled)
        assertEquals("127.0.0.1:65535", clampedStatus.proxyEndpoint)

        viewModel.toggleStealthOnionMode()
        pumpMainUntil { viewModel.uiState.value.stealthStatus.isStealthEnabled }
        assertTrue(viewModel.uiState.value.stealthStatus.isStealthEnabled)

        viewModel.toggleGhostModeView(true)
        viewModel.submitOmnibox("stealth ghost search")
        pumpMainUntil { viewModel.uiState.value.activeTab?.isHome == false }
        assertTrue(viewModel.uiState.value.activeTab?.isGhost == true)
        assertFalse(viewModel.uiState.value.activeTab?.isHome == true)

        val shieldJs = PrivacyScripts.STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT
        assertTrue(shieldJs.contains("__ayushStealthShieldInit"))
        assertTrue(shieldJs.contains("getHighEntropyValues"))
        assertTrue(shieldJs.contains("configurable: true"))

        val safeUrl = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
            rawUrl = "https://www.google.com/search?q=privacy",
            protectionEnabled = true,
            safeSearchEnabled = true,
            isGhost = true
        )
        assertTrue(safeUrl.contains("safe=active"))

        viewModel.toggleStealthOnionMode()
        pumpMainUntil { !viewModel.uiState.value.stealthStatus.isStealthEnabled }
        assertFalse(viewModel.uiState.value.stealthStatus.isStealthEnabled)
    }

    @Test
    fun `website lock, split screen, guardian pin, and burn session operate reliably`() = runBlocking {
        viewModel.navigateToUrl("https://example.org/article")
        pumpMainUntil { viewModel.uiState.value.activeTab?.url == "https://example.org/article" }

        // Website Lock toggle & unlock
        viewModel.toggleWebsiteLockOnActiveTab()
        assertEquals(WebsiteLockVisualState.LOCKED, viewModel.uiState.value.activeTab?.websiteLockVisualState)
        viewModel.unlockActiveTab()
        assertEquals(WebsiteLockVisualState.UNLOCKED, viewModel.uiState.value.activeTab?.websiteLockVisualState)

        // Split screen toggle on & off
        viewModel.toggleSplitScreen()
        assertTrue(viewModel.uiState.value.isSplitScreen)
        assertNotNull(viewModel.uiState.value.secondaryTab)
        viewModel.toggleSplitScreen()
        assertFalse(viewModel.uiState.value.isSplitScreen)

        // 18+ Guardian PIN gate (enable filter first since Default mode starts OFF)
        viewModel.togglePref(PrefKeys.ADULT_PROTECTION, true)
        pumpMainUntil { runBlocking { ServiceLocator.preferences.preferencesFlow.first().adultContentProtectionEnabled } }
        viewModel.setAdultGuardianPin("4321")
        pumpMainUntil { runBlocking { ServiceLocator.preferences.preferencesFlow.first().adultPinLockEnabled } }
        viewModel.toggleAdultProtection(enable = false, pinAttempt = null)
        assertTrue(viewModel.uiState.value.showAdultPinPrompt)

        viewModel.toggleAdultProtection(enable = false, pinAttempt = "0000")
        assertTrue(ServiceLocator.preferences.preferencesFlow.first().adultContentProtectionEnabled)

        viewModel.toggleAdultProtection(enable = false, pinAttempt = "4321")
        pumpMainUntil { runBlocking { !ServiceLocator.preferences.preferencesFlow.first().adultContentProtectionEnabled } }
        assertFalse(viewModel.uiState.value.showAdultPinPrompt)
        assertFalse(ServiceLocator.preferences.preferencesFlow.first().adultContentProtectionEnabled)
        viewModel.clearAdultGuardianPin()
        viewModel.togglePref(PrefKeys.ADULT_PROTECTION, false)
        pumpMainUntil { runBlocking { !ServiceLocator.preferences.preferencesFlow.first().adultContentProtectionEnabled } }

        // Burn Session resets active session cleanly
        viewModel.burnSession()
        pumpMainUntil(timeoutMs = 3_500L) {
            !viewModel.uiState.value.isBurning && viewModel.uiState.value.activeTab?.isHome == true
        }
        val afterBurn = viewModel.uiState.value
        assertFalse(afterBurn.isBurning)
        assertTrue(afterBurn.tabs.isNotEmpty())
        assertTrue(afterBurn.activeTab?.isHome == true)
    }

    @Test
    fun `all search engines handle hindi and special queries, malformed uris, and null console fields safely`() = runBlocking {
        val engines = com.example.data.local.DefaultSeeds.searchEngines()
        val testQueries = listOf(
            "आज का मौसम",
            "100% pure & fresh #test?a=1 \"quoted\"",
            "hello emoji 🔍🚀",
            "!ddg privacy"
        )

        for (engine in engines) {
            for (q in testQueries) {
                val url = com.example.engine.OmniboxIntelligence.buildSearchUrl(engine, q)
                assertTrue("Expected non-empty URL for ${engine.name}", url.startsWith("https://"))
                val safeUrl = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
                    rawUrl = url,
                    protectionEnabled = true,
                    safeSearchEnabled = true,
                    isGhost = false
                )
                assertTrue(safeUrl.startsWith("https://"))
            }
            // Exercise full ViewModel search path with every engine
            viewModel.searchWithEngine("आज का मौसम", engine)
            val active = viewModel.uiState.value.activeTab
            assertNotNull(active)
            assertFalse(active!!.isHome)
        }

        // Empty/missing %s template fallback
        val emptyTemplateEngine = engines.first().copy(searchUrlTemplate = "   ")
        val fallbackUrl = com.example.engine.OmniboxIntelligence.buildSearchUrl(emptyTemplateEngine, "test query")
        assertTrue(fallbackUrl.startsWith("https://www.google.com/search?q="))

        val noPlaceholderEngine = engines.first().copy(searchUrlTemplate = "https://example.org/search?q=")
        val appendedUrl = com.example.engine.OmniboxIntelligence.buildSearchUrl(noPlaceholderEngine, "test")
        assertEquals("https://example.org/search?q=test", appendedUrl)

        // Opaque / malformed URI must never throw in SafeSearch guard
        assertEquals(
            "about:blank",
            AdultContentProtectionEngine.applySafeSearchAndRestrictedMode("about:blank", true, true)
        )
        assertEquals(
            "mailto:user@example.com",
            AdultContentProtectionEngine.applySafeSearchAndRestrictedMode("mailto:user@example.com", true, true)
        )

        // Anti-fingerprint script must be idempotent across SPA navigations
        assertTrue(PrivacyScripts.ANTI_FINGERPRINT_SCRIPT.contains("__ayushAntiFpInit"))

        // Verify WebViewEngine.onConsoleMessage handles null sourceId and messageLevel safely
        val activeTabId = viewModel.uiState.value.activeTabId
        val engineInstance = viewModel.getOrCreateWebEngine(activeTabId, autoLoadInitialUrl = false)
        if (engineInstance != null) {
            val nullSourceMsg = android.webkit.ConsoleMessage("test log", null, 12, null)
            val handled = engineInstance.webView.webChromeClient?.onConsoleMessage(nullSourceMsg)
            assertEquals(true, handled)
        }
    }
}

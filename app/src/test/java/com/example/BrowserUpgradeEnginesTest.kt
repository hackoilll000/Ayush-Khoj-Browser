package com.example

import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import com.example.core.config.NetworkProfileMode
import com.example.core.config.WebsiteLockPolicy
import com.example.core.config.WebsiteLockVisualState
import com.example.core.network.NetworkOptimizationEngine
import com.example.core.preferences.BrowserPreferences
import com.example.data.local.BrowserDatabase
import com.example.data.repository.DownloadRepository
import com.example.downloads.DetectedMediaType
import com.example.downloads.DownloadEngine
import com.example.downloads.MediaDetectionEngine
import com.example.privacy.AdBlockerEngine
import com.example.privacy.AdultContentProtectionEngine
import com.example.privacy.NavigationDecision
import com.example.privacy.WebsiteLockController
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowserUpgradeEnginesTest {

    private lateinit var context: Context
    private lateinit var adBlocker: AdBlockerEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        adBlocker = AdBlockerEngine()
        AdultContentProtectionEngine.clearHistory()
    }

    @Test
    fun `default preferences keep 18plus optional while enforcing private-only downloads and popup protection`() {
        val prefs = BrowserPreferences()
        assertFalse(prefs.adultContentProtectionEnabled)
        assertFalse(prefs.adultSafeSearchEnabled)
        assertTrue(com.example.core.config.UserProfileMode.MINOR.isMinorLocked)
        assertTrue(com.example.core.config.UserProfileMode.SENIOR.isSeniorLike)
        assertTrue(prefs.privateStorageDefaultOnly)
        assertTrue(prefs.blockUnwantedPopups)
        assertTrue(prefs.blockSuspiciousRedirects)
        assertTrue(prefs.phishingProtectionEnabled)
    }

    @Test
    fun `website lock enforces strict origin blocks spoofing and supports allow once or tab`() {
        val controller = WebsiteLockController()
        val tabId = "tab-lock-1"
        val prefs = BrowserPreferences()

        val locked = controller.lockTab(tabId, "https://docs.example.com/start", WebsiteLockPolicy.STRICT_SAME_ORIGIN)
        assertNotNull(locked)
        assertEquals(WebsiteLockVisualState.LOCKED, locked?.visualState)

        // Same origin allowed
        assertEquals(
            NavigationDecision.Allow,
            controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", "https://docs.example.com:443/page2", true, false, false, prefs, adBlocker)
        )

        // Lookalike prefix spoofing blocked!
        val spoofRes = controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", "https://docs.example.com.attacker.com/login", true, false, false, prefs, adBlocker)
        assertTrue(spoofRes is NavigationDecision.BlockByWebsiteLock)

        // Scheme downgrade blocked!
        val downgradeRes = controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", "http://docs.example.com/page2", true, false, false, prefs, adBlocker)
        assertTrue(downgradeRes is NavigationDecision.BlockByWebsiteLock)

        // Visual state becomes LOCKED_BLOCKED_ATTEMPT
        assertEquals(WebsiteLockVisualState.LOCKED_BLOCKED_ATTEMPT, controller.getState(tabId).visualState)

        // Allow Once permits exactly ONE attempt to exact URL
        val onceTarget = "https://external.org/article?id=5"
        controller.allowOnce(tabId, onceTarget)
        assertEquals(
            NavigationDecision.Allow,
            controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", onceTarget, true, false, false, prefs, adBlocker)
        )
        assertTrue(
            controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", onceTarget, true, false, false, prefs, adBlocker) is NavigationDecision.BlockByWebsiteLock
        )

        // Allow for This Tab permits multiple visits to that origin
        controller.allowOriginForTab(tabId, "https://partner.io/home")
        assertEquals(
            NavigationDecision.Allow,
            controller.evaluateTopLevelNavigation(tabId, "https://docs.example.com/start", "https://partner.io/other", true, false, false, prefs, adBlocker)
        )

        // Cleanup removes lock state
        controller.removeTab(tabId)
        assertFalse(controller.getState(tabId).isLocked)
    }

    @Test
    fun `website lock handles idn punycode and registrable domain subdomains`() {
        val idnA = WebsiteLockController.parseNormalizedOrigin("https://münchen.de/info")
        val idnB = WebsiteLockController.parseNormalizedOrigin("https://xn--mnchen-3ya.de/about")
        assertNotNull(idnA)
        assertNotNull(idnB)
        assertTrue(WebsiteLockController.isOriginPermitted(idnA!!, idnB!!, WebsiteLockPolicy.STRICT_SAME_ORIGIN))

        assertEquals("bbc.co.uk", WebsiteLockController.extractRegistrableDomain("news.bbc.co.uk"))

        val ghRoot = WebsiteLockController.parseNormalizedOrigin("https://github.com")!!
        val ghSub = WebsiteLockController.parseNormalizedOrigin("https://gist.github.com")!!
        val unrelated = WebsiteLockController.parseNormalizedOrigin("https://evilgithub.com")!!
        assertTrue(WebsiteLockController.isOriginPermitted(ghRoot, ghSub, WebsiteLockPolicy.SAME_REGISTRABLE_DOMAIN))
        assertFalse(WebsiteLockController.isOriginPermitted(ghRoot, unrelated, WebsiteLockPolicy.SAME_REGISTRABLE_DOMAIN))
    }

    @Test
    fun `unsolicited popups and suspicious redirects are blocked even without website lock`() {
        val controller = WebsiteLockController()
        val prefs = BrowserPreferences()

        val popupRes = controller.evaluateTopLevelNavigation(
            tabId = "tab-open",
            currentUrl = "https://news.example.org/",
            destinationUrl = "https://promo-popup.xyz/offer",
            hasUserGesture = false,
            isRedirect = false,
            isNewWindowRequest = true,
            prefs = prefs,
            adBlocker = adBlocker
        )
        assertTrue(popupRes is NavigationDecision.BlockPopupOrRedirect)

        val redirectRes = controller.evaluateTopLevelNavigation(
            tabId = "tab-open",
            currentUrl = "https://news.example.org/",
            destinationUrl = "https://track.example.net/popunder?click=1",
            hasUserGesture = false,
            isRedirect = true,
            isNewWindowRequest = false,
            prefs = prefs,
            adBlocker = adBlocker
        )
        assertTrue(redirectRes is NavigationDecision.BlockPopupOrRedirect)
    }

    @Test
    fun `adult protection engine blocks explicit domains keywords and enforces safesearch`() {
        val blocked = AdultContentProtectionEngine.checkUrl("https://www.pornhub.com/watch", enabled = true)
        assertTrue(blocked.isBlocked)
        assertEquals("pornhub.com", blocked.domain)
        assertTrue(AdultContentProtectionEngine.getBlockedHistory().isNotEmpty())

        // Respects medical/encyclopedia whitelist
        val wiki = AdultContentProtectionEngine.checkUrl("https://en.wikipedia.org/wiki/Human_anatomy", enabled = true)
        assertFalse(wiki.isBlocked)

        // Disabled passes
        assertFalse(AdultContentProtectionEngine.checkUrl("https://www.pornhub.com/watch", enabled = false).isBlocked)

        // SafeSearch enforcement
        val gSafe = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
            "https://www.google.com/search?q=flowers",
            protectionEnabled = true,
            safeSearchEnabled = true
        )
        assertTrue(gSafe.contains("safe=active"))

        val ddgSafe = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
            "https://duckduckgo.com/?q=cats",
            protectionEnabled = true,
            safeSearchEnabled = true
        )
        assertTrue(ddgSafe.contains("kp=1"))
    }

    @Test
    fun `media detection parses highres candidates and honestly flags youtube and hls`() {
        val domJson = """
            {
              "found": true,
              "kind": "image",
              "url": "https://cdn.example.com/hero_2400.webp",
              "width": 2400,
              "height": 1600,
              "candidates": [
                {"url": "https://cdn.example.com/hero_2400.webp", "label": "High-Res Srcset", "mime": "image/webp", "w": 2400, "h": 1600}
              ]
            }
        """.trimIndent()
        val parsed = MediaDetectionEngine.parseInitialInfo(
            domJsonRaw = domJson,
            hitTestUrl = null,
            hitTestIsImage = true,
            currentPageUrl = "https://example.com/gallery"
        )
        assertNotNull(parsed)
        assertEquals(DetectedMediaType.IMAGE, parsed?.type)
        assertTrue(parsed?.isDownloadable == true)
        assertEquals(2400, parsed?.width)

        val ytVideo = MediaDetectionEngine.parseInitialInfo(
            domJsonRaw = """{"found":true,"kind":"video","url":"https://www.youtube.com/watch?v=abc"}""",
            hitTestUrl = null,
            hitTestIsImage = false,
            currentPageUrl = "https://www.youtube.com/watch?v=abc"
        )
        assertNotNull(ytVideo)
        assertFalse(ytVideo?.isDownloadable ?: true)
        assertFalse(ytVideo?.restrictionReason.isNullOrBlank())

        val hlsVideo = MediaDetectionEngine.parseInitialInfo(
            domJsonRaw = """{"found":true,"kind":"video","url":"https://stream.example.com/playlist.m3u8"}""",
            hitTestUrl = null,
            hitTestIsImage = false,
            currentPageUrl = "https://stream.example.com/live"
        )
        assertNotNull(hlsVideo)
        assertTrue(hlsVideo?.isSegmentedStream == true)
        assertFalse(hlsVideo?.isDownloadable ?: true)
    }

    @Test
    fun `download engine isolates files inside private filesDir and resolves collisions`() {
        val db = BrowserDatabase.getInstance(context)
        val engine = DownloadEngine(
            context = context,
            repository = DownloadRepository(db.downloadDao()),
            client = OkHttpClient(),
            preferencesProvider = { BrowserPreferences() }
        )

        val imageDir = engine.getPrivateCategoryDir("image")
        assertTrue(imageDir.canonicalPath.startsWith(context.filesDir.canonicalPath))
        assertTrue(imageDir.absolutePath.contains(DownloadEngine.PRIVATE_ROOT_DIR))

        val first = engine.resolveUniqueTargetFile(imageDir, "wallpaper.png")
        first.writeText("sample")
        val second = engine.resolveUniqueTargetFile(imageDir, "wallpaper.png")
        assertEquals("wallpaper (1).png", second.name)
        first.delete()
    }

    @Test
    fun `network optimization engine configures cache mode by profile and ghost mode`() {
        val net = NetworkOptimizationEngine(context) { BrowserPreferences() }
        val webView = WebView(context)
        net.applyProfileToWebSettings(webView.settings, isGhost = true, prefs = BrowserPreferences())
        assertEquals(WebSettings.LOAD_NO_CACHE, webView.settings.cacheMode)

        net.applyProfileToWebSettings(
            webView.settings,
            isGhost = false,
            prefs = BrowserPreferences(networkProfileMode = NetworkProfileMode.SPEED)
        )
        assertEquals(WebSettings.LOAD_CACHE_ELSE_NETWORK, webView.settings.cacheMode)

        net.applyProfileToWebSettings(
            webView.settings,
            isGhost = false,
            prefs = BrowserPreferences(networkProfileMode = NetworkProfileMode.STANDARD)
        )
        assertEquals(WebSettings.LOAD_DEFAULT, webView.settings.cacheMode)
    }

    @Test
    fun `adblocker classifies malicious hosts and imports rules`() {
        val engine = AdBlockerEngine()
        assertTrue(engine.isMaliciousHost("coinhive.com"))
        assertEquals("Malicious", engine.classifyBlockReason("coinhive.com"))
        assertTrue(engine.shouldBlock("https://doubleclick.net/ad.js", "doubleclick.net"))
        val added = engine.importFilterText("||ads.tracker-test.example^\n0.0.0.0 telemetry.test.org")
        assertEquals(2, added)
        assertTrue(engine.shouldBlock("https://ads.tracker-test.example/pixel.gif", "ads.tracker-test.example"))
    }

    @Test
    fun `hardware lockdown defaults on with khoj identity and safe ghost mode flags`() {
        val prefs = BrowserPreferences()
        assertTrue(prefs.forceHardwareLockdownEnabled)
        assertFalse(prefs.blockScreenshotsInGhost)

        assertEquals("खोज यूजर", com.example.privacy.PrivacyScripts.MASKED_IDENTITY_FULL_NAME)
        assertEquals("खोज", com.example.privacy.PrivacyScripts.MASKED_IDENTITY_SHORT_NAME)

        val lockJs = com.example.privacy.PrivacyScripts.FORCE_HARDWARE_AND_IDENTITY_LOCKDOWN_SCRIPT
        assertTrue(lockJs.contains("getUserMedia"))
        assertTrue(lockJs.contains("enumerateDevices"))
        assertTrue(lockJs.contains("geolocation"))
        assertTrue(lockJs.contains("खोज यूजर"))

        val ghostJs = com.example.privacy.PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT
        assertTrue(ghostJs.contains("__ayushGhostInit"))
        assertTrue(ghostJs.contains("configurable: true"))
    }

    @Test
    fun `omnibox search history codec encodes decodes and preserves order`() {
        val encoded = com.example.core.preferences.PreferencesManager.encodeSearchHistoryJson(
            listOf("YouTube", "Kotlin Compose", "  ")
        )
        val decoded = com.example.core.preferences.PreferencesManager.decodeSearchHistoryJson(encoded)
        assertEquals(listOf("YouTube", "Kotlin Compose"), decoded)
        assertEquals(emptyList<String>(), com.example.core.preferences.PreferencesManager.decodeSearchHistoryJson("invalid"))
    }
}

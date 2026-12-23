package com.example

import com.example.core.audio.BrowserSound
import com.example.core.audio.BrowserSoundEngine
import com.example.core.config.BrowserConfig
import com.example.core.config.HomeUiStyle
import com.example.core.config.SoundPack
import com.example.core.config.ThemePreset
import com.example.core.utils.BookmarkHtmlCodec
import com.example.data.local.DefaultSeeds
import com.example.data.local.entity.BookmarkEntity
import com.example.engine.OmniboxIntelligence
import com.example.engine.PageSummarizer
import com.example.engine.ResolvedOmniboxInput
import com.example.privacy.AdBlockerEngine
import com.example.privacy.AiContentFilter
import com.example.privacy.PrivacyScripts
import com.example.privacy.UrlTrackingStripper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AyushKhojAuditTest {

    @Test
    fun `config identity and enums are complete for v2_5`() {
        assertEquals("Ayush Khoj", BrowserConfig.APP_DISPLAY_NAME)
        assertEquals("2.5.1", BrowserConfig.VERSION_NAME)
        assertEquals(20, ThemePreset.entries.size)
        assertEquals(8, HomeUiStyle.entries.size)
        assertEquals(4, SoundPack.entries.size)
        assertEquals(ThemePreset.TITANIUM_SLATE, ThemePreset.fromId("titanium_slate"))
        assertEquals(ThemePreset.SOLAR_SAND, ThemePreset.fromId("solar_sand"))
        assertEquals(ThemePreset.CREAMY_PORCELAIN, ThemePreset.fromId("minimalist_porcelain"))
        assertEquals(ThemePreset.OBSIDIAN_PRO, ThemePreset.fromId("obsidian_slate"))
        assertEquals(HomeUiStyle.CLEAN_DISCOVERY, HomeUiStyle.fromId("unknown"))
        assertEquals(SoundPack.CRYSTAL, SoundPack.fromId("unknown"))
    }

    @Test
    fun `sound synthesizer generates non-empty PCM for every cue and active pack`() {
        val activePacks = SoundPack.entries.filter { it != SoundPack.OFF }
        assertTrue(activePacks.isNotEmpty())
        for (pack in activePacks) {
            for (cue in BrowserSound.entries) {
                val pcm = BrowserSoundEngine.synthesize(cue, pack)
                assertTrue("PCM empty for $pack / $cue", pcm.isNotEmpty())
            }
        }
        assertEquals(0, BrowserSoundEngine.synthesize(BrowserSound.TAP, SoundPack.OFF).size)
    }

    @Test
    fun `default search engines contain zero third-party browser brand clones`() {
        val engines = DefaultSeeds.searchEngines()
        assertTrue("Expected at least 20 search engines", engines.size >= 20)
        assertTrue(engines.none { it.name.contains("brave", ignoreCase = true) })
        assertTrue(engines.any { it.shortcutKeyword == "ddg" })
        assertTrue(engines.any { it.shortcutKeyword == "g" })
    }

    @Test
    fun `omnibox resolves urls, bang searches, and math instant answers`() {
        val engines = DefaultSeeds.searchEngines()
        val defaultEngine = engines.first { it.isDefaultNormal }

        val urlRes = OmniboxIntelligence.resolve("example.com/docs", engines, defaultEngine, httpsOnly = true)
        assertTrue(urlRes is ResolvedOmniboxInput.OpenUrl)
        assertEquals("https://example.com/docs", (urlRes as ResolvedOmniboxInput.OpenUrl).url)

        val bangRes = OmniboxIntelligence.resolve("!ddg kotlin coroutines", engines, defaultEngine, httpsOnly = true)
        assertTrue(bangRes is ResolvedOmniboxInput.Search)
        assertTrue((bangRes as ResolvedOmniboxInput.Search).resolvedUrl.contains("duckduckgo.com"))

        val math = OmniboxIntelligence.computeInstantAnswer("12 * 8")
        assertNotNull(math)
        assertEquals("96", math?.value)
    }

    @Test
    fun `url tracking stripper removes tracking params while preserving query`() {
        val dirty = "https://example.com/page?q=test&utm_source=ads&fbclid=123&gclid=456&page=2"
        val clean = UrlTrackingStripper.strip(dirty)
        assertFalse(clean.contains("utm_source"))
        assertFalse(clean.contains("fbclid"))
        assertFalse(clean.contains("gclid"))
        assertTrue(clean.contains("q=test"))
        assertTrue(clean.contains("page=2"))
    }

    @Test
    fun `ad blocker and ai content filter scripts are properly wired`() {
        val blocker = AdBlockerEngine()
        assertTrue(blocker.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "pagead2.googlesyndication.com"))
        blocker.setWhitelisted("pagead2.googlesyndication.com", true)
        assertFalse(blocker.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "pagead2.googlesyndication.com"))

        assertTrue(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT.contains("localStorage"))
        assertTrue(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT.contains("sendBeacon"))
        assertTrue(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT.contains("indexedDB"))
        assertTrue(PrivacyScripts.STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT.contains("RTCPeerConnection"))
        assertTrue(PrivacyScripts.STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT.contains("geolocation"))
        assertTrue(AiContentFilter.AI_SLOP_DOM_FILTER_SCRIPT.isNotBlank())
    }

    @Test
    fun `bookmark html codec round-trips cleanly`() {
        val sample = listOf(
            BookmarkEntity(title = "Example", url = "https://example.com"),
            BookmarkEntity(title = "Kotlin Docs", url = "https://kotlinlang.org/docs/home.html")
        )
        val html = BookmarkHtmlCodec.exportToHtml(sample)
        val parsed = BookmarkHtmlCodec.importFromHtml(html)
        assertEquals(2, parsed.size)
        assertEquals("https://example.com", parsed[0].url)
        assertEquals("Kotlin Docs", parsed[1].title)
    }

    @Test
    fun `page summarizer produces concise bullets`() {
        val paragraphs = listOf(
            "Android WebView renders modern web pages efficiently with hardware acceleration.",
            "Privacy shields block intrusive tracking scripts before network requests complete.",
            "Unified session storage keeps logins synchronized across search engine switches.",
            "Zero-Trace Ghost mode disables local persistence and blocks fingerprinting APIs."
        )
        val summary = PageSummarizer.summarize("Browser Privacy", paragraphs, maxBullets = 2)
        assertTrue(summary.isNotEmpty() && summary.size <= 2)
    }
}

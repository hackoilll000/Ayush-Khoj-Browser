package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.preferences.BrowserPreferences
import com.example.core.security.RuntimeIntegrityGuard
import com.example.privacy.AdBlockerEngine
import com.example.privacy.ThreatCategory
import com.example.privacy.ThreatShieldEngine
import com.example.ui.browser.HarmfulSitePromptState
import com.example.ui.panels.GitHubOtaUpdateDialog
import com.example.ui.panels.HarmfulSiteWarningDialog
import com.example.ui.theme.AyushKhojTheme
import com.example.update.GitHubOtaUpdater
import com.example.update.OtaCheckResult
import com.example.update.OtaDownloadProgress
import com.example.update.OtaReleaseCandidate
import com.example.update.SemVer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityAndOtaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var adBlocker: AdBlockerEngine

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        adBlocker = AdBlockerEngine()
        ThreatShieldEngine.clearAllowances()
    }

    @Test
    fun `ota updater enforces strict greater-than SemVer comparison and extracts apk asset`() {
        fun sampleReleaseJson(tag: String, shaNote: String = "SHA-256: abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789"): String = """
            {
              "tag_name": "$tag",
              "name": "Ayush Khoj $tag",
              "draft": false,
              "html_url": "https://github.com/hackoilll000/Ayush-Khoj-Browser/releases/tag/$tag",
              "body": "Security fixes & speed boost.\n$shaNote",
              "assets": [
                {
                  "name": "ayush-khoj-$tag.apk",
                  "state": "uploaded",
                  "size": 12456789,
                  "browser_download_url": "https://github.com/hackoilll000/Ayush-Khoj-Browser/releases/download/$tag/ayush-khoj-$tag.apk"
                }
              ]
            }
        """.trimIndent()

        // Newer version -> UpdateAvailable
        val newer = GitHubOtaUpdater.evaluateLatestReleaseJson(sampleReleaseJson("v2.5.0"), "2.4.0")
        assertTrue(newer is OtaCheckResult.UpdateAvailable)
        val candidate = (newer as OtaCheckResult.UpdateAvailable).candidate
        assertEquals(SemVer(2, 5, 0), candidate.remoteVersion)
        assertEquals("abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789", candidate.expectedSha256)
        assertTrue(candidate.apkDownloadUrl.endsWith(".apk"))

        // Equal version -> MUST return UpToDate (never pop-out)
        val equal = GitHubOtaUpdater.evaluateLatestReleaseJson(sampleReleaseJson("v2.4.0"), "2.4.0")
        assertTrue(equal is OtaCheckResult.UpToDate)

        // Older version -> MUST return UpToDate (never pop-out)
        val older = GitHubOtaUpdater.evaluateLatestReleaseJson(sampleReleaseJson("v2.3.9"), "2.4.0")
        assertTrue(older is OtaCheckResult.UpToDate)
    }

    @Test
    fun `runtime integrity guard decrypts AES-GCM creator identity and validates bundled assets`() {
        val sealed = RuntimeIntegrityGuard.sealAndVerifyCreatorIdentity()
        assertNotNull(sealed)
        assertEquals("Ayush Mondal", sealed?.creatorName)
        assertEquals("Class 9th", sealed?.creatorGrade)
        assertEquals("com.ayushkhoj.browser", sealed?.packageId)

        val result = RuntimeIntegrityGuard.verifyAppIntegrity(app)
        assertTrue("Expected integrity check to pass in bundled test environment: ${result.failureReason}", result.isVerified)
        assertNotNull(result.creatorIdentity)
    }

    @Test
    fun `threat shield flags phishing, punycode, raw IP, and dangerous binary downloads with one-shot allow`() {
        // 1. Safe site passes
        assertNull(ThreatShieldEngine.assessNavigationUrl("https://en.wikipedia.org/wiki/Main_Page", "en.wikipedia.org", adBlocker))

        // 2. Punycode homograph flagged
        val puny = ThreatShieldEngine.assessNavigationUrl("https://xn--pypal-4ve.com/signin", "xn--pypal-4ve.com", adBlocker)
        assertEquals(ThreatCategory.HOMOGRAPH_PUNYCODE, puny?.category)

        // 3. Raw IP URL flagged
        val rawIp = ThreatShieldEngine.assessNavigationUrl("http://198.51.100.42/verify", "198.51.100.42", adBlocker)
        assertEquals(ThreatCategory.OBFUSCATED_IP_URL, rawIp?.category)

        // 4. Localhost dev server allowed safely
        assertNull(ThreatShieldEngine.assessNavigationUrl("http://127.0.0.1:8080/", "127.0.0.1", adBlocker))

        // 5. Credential-in-URL flagged
        val credSpoof = ThreatShieldEngine.assessNavigationUrl("https://google.com@evil-phish.example/login", "evil-phish.example", adBlocker)
        assertEquals(ThreatCategory.CREDENTIAL_SPOOF, credSpoof?.category)

        // 6. Phishing / Crypto-drainer domain flagged
        val phish = ThreatShieldEngine.assessNavigationUrl("https://metamask-restore-wallet.io/", "metamask-restore-wallet.io", adBlocker)
        assertEquals(ThreatCategory.MALWARE_HOST, phish?.category)

        // 7. Silent HTTP .apk / .exe download flagged
        val dlThreat = ThreatShieldEngine.assessDownloadRequest(
            url = "http://cdn.bad-example.net/payload/installer.apk",
            mimeType = "application/vnd.android.package-archive",
            contentDisposition = "attachment; filename=\"installer.apk\"",
            adBlocker = adBlocker
        )
        assertNotNull(dlThreat)
        assertTrue(dlThreat!!.isDangerousDownload)

        // 8. One-shot Proceed Anyway bypasses once then re-arms
        ThreatShieldEngine.allowOnce("https://metamask-restore-wallet.io/", "metamask-restore-wallet.io")
        assertNull(ThreatShieldEngine.assessNavigationUrl("https://metamask-restore-wallet.io/", "metamask-restore-wallet.io", adBlocker))
        assertNotNull(ThreatShieldEngine.assessNavigationUrl("https://metamask-restore-wallet.io/", "metamask-restore-wallet.io", adBlocker))
    }

    @Test
    fun `trusted https app sources download without warning while spoofed and unknown sites still warn`() {
        // Trusted HTTPS APK sources (exact domain & legitimate subdomains) pass cleanly
        assertNull(
            ThreatShieldEngine.assessDownloadRequest(
                url = "https://github.com/hackoilll000/Ayush-Khoj-Browser/releases/download/v2.5.0/app.apk",
                mimeType = "application/vnd.android.package-archive",
                contentDisposition = "attachment; filename=\"app.apk\"",
                adBlocker = adBlocker
            )
        )
        assertNull(
            ThreatShieldEngine.assessDownloadRequest(
                url = "https://objects.githubusercontent.com/github-production-release-asset/12345/app.apk",
                mimeType = "application/vnd.android.package-archive",
                contentDisposition = "",
                adBlocker = adBlocker
            )
        )
        assertNull(
            ThreatShieldEngine.assessNavigationUrl(
                rawUrl = "https://f-droid.org/repo/org.example.app_1.apk",
                host = "f-droid.org",
                adBlocker = adBlocker
            )
        )
        assertNull(
            ThreatShieldEngine.assessDownloadRequest(
                url = "https://www.apkmirror.com/wp-content/themes/APKMirror/download.php?id=1",
                mimeType = "application/vnd.android.package-archive",
                contentDisposition = "attachment; filename=\"safe.apk\"",
                adBlocker = adBlocker
            )
        )
        // Ordinary HTTPS archive download from non-malicious host does not warn
        assertNull(
            ThreatShieldEngine.assessDownloadRequest(
                url = "https://example.org/files/assets.zip",
                mimeType = "application/zip",
                contentDisposition = "attachment; filename=\"assets.zip\"",
                adBlocker = adBlocker
            )
        )

        // Spoofed subdomain pretending to be GitHub MUST still warn
        val spoofed = ThreatShieldEngine.assessDownloadRequest(
            url = "https://github.com.evil-download.xyz/release/app.apk",
            mimeType = "application/vnd.android.package-archive",
            contentDisposition = "",
            adBlocker = adBlocker
        )
        assertNotNull(spoofed)
        assertTrue(spoofed!!.isDangerousDownload)

        // Unencrypted HTTP APK even on a known domain MUST still warn
        val httpGitHub = ThreatShieldEngine.assessDownloadRequest(
            url = "http://github.com/user/repo/releases/download/v1/app.apk",
            mimeType = "application/vnd.android.package-archive",
            contentDisposition = "",
            adBlocker = adBlocker
        )
        assertNotNull(httpGitHub)
        assertTrue(httpGitHub!!.isDangerousDownload)

        // Temporary user confirmation bypass lets sequential navigation + download checks pass
        val unknownUrl = "https://unknown-indie-dev.example/builds/tool.apk"
        assertNotNull(ThreatShieldEngine.assessNavigationUrl(unknownUrl, "unknown-indie-dev.example", adBlocker))
        ThreatShieldEngine.allowTemporarily(unknownUrl, "unknown-indie-dev.example")
        assertNull(ThreatShieldEngine.assessNavigationUrl(unknownUrl, "unknown-indie-dev.example", adBlocker))
        assertNull(
            ThreatShieldEngine.assessDownloadRequest(
                url = unknownUrl,
                mimeType = "application/vnd.android.package-archive",
                contentDisposition = "",
                adBlocker = adBlocker
            )
        )
    }

    @Test
    fun `harmful site modal renders exact copy and handles close and proceed actions`() {
        var closed = false
        var proceeded = false

        composeRule.setContent {
            AyushKhojTheme(preferences = BrowserPreferences(reducedMotion = true)) {
                HarmfulSiteWarningDialog(
                    prompt = HarmfulSitePromptState(
                        tabId = "tab-1",
                        url = "http://evil-example.xyz/dropper.apk",
                        domain = "evil-example.xyz",
                        reason = "Unencrypted HTTP executable dropper detected."
                    ),
                    onCloseSite = { closed = true },
                    onProceedAnyway = { proceeded = true }
                )
            }
        }

        composeRule.onNodeWithText("This website might be super harmful").assertIsDisplayed()
        composeRule.onNodeWithText("Do you want to proceed or close the site?").assertIsDisplayed()
        composeRule.onNodeWithTag("harmful_close_site_button").assertIsDisplayed().performClick()
        assertTrue(closed)
        assertFalse(proceeded)

        composeRule.onNodeWithTag("harmful_proceed_anyway_button").assertIsDisplayed().performClick()
        assertTrue(proceeded)
    }

    @Test
    fun `ota update dialog displays changelog, progress bar, and update buttons`() {
        var clickedUpdate = false
        var clickedLater = false
        val candidate = OtaReleaseCandidate(
            tagName = "v2.5.0",
            remoteVersion = SemVer(2, 5, 0),
            currentVersion = SemVer(2, 4, 0),
            releaseTitle = "Ayush Khoj v2.5.0",
            releaseNotes = "Stronger anti-phishing shield and faster WebView engine.",
            apkName = "AyushKhoj-v2.5.0.apk",
            apkDownloadUrl = "https://github.com/hackoilll000/Ayush-Khoj-Browser/releases/download/v2.5.0/app.apk",
            apkSizeBytes = 10_485_760L,
            expectedSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            htmlUrl = "https://github.com/hackoilll000/Ayush-Khoj-Browser/releases/tag/v2.5.0"
        )

        composeRule.setContent {
            AyushKhojTheme(preferences = BrowserPreferences(reducedMotion = true)) {
                GitHubOtaUpdateDialog(
                    candidate = candidate,
                    downloadProgress = OtaDownloadProgress(downloadedBytes = 5_242_880L, totalBytes = 10_485_760L, stageLabel = "Downloading v2.5.0…"),
                    errorMessage = null,
                    needsInstallPermission = false,
                    onUpdateNow = { clickedUpdate = true },
                    onOpenInstallPermission = {},
                    onLater = { clickedLater = true }
                )
            }
        }

        composeRule.onNodeWithTag("ota_dialog_title").assertIsDisplayed()
        composeRule.onNodeWithText("Downloading v2.5.0…").assertIsDisplayed()
        composeRule.onNodeWithTag("ota_update_now_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ota_update_later_button").assertIsDisplayed()
        assertFalse(clickedUpdate)
        assertFalse(clickedLater)
    }
}

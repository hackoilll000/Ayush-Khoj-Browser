package com.example.privacy

import java.net.URI
import java.util.concurrent.ConcurrentHashMap

enum class ThreatCategory(val label: String) {
    MALWARE_HOST("Known Malware / Crypto-Drainer"),
    PHISHING_DOMAIN("Suspected Phishing / Scam Site"),
    HOMOGRAPH_PUNYCODE("Deceptive Punycode / Homograph Domain"),
    OBFUSCATED_IP_URL("Suspicious Raw or Obfuscated IP URL"),
    CREDENTIAL_SPOOF("Credential-in-URL Phishing Pattern"),
    UNENCRYPTED_DANGEROUS_BINARY("Unencrypted HTTP Dangerous File Download"),
    DRIVE_BY_BINARY_DOWNLOAD("Potentially Harmful Executable / Dropper Download")
}

data class ThreatAssessment(
    val url: String,
    val host: String,
    val category: ThreatCategory,
    val reason: String,
    val isDangerousDownload: Boolean = false
)

/**
 * Real-Time Pre-Load Malicious Website, Phishing & Dangerous Download Interceptor.
 * Runs in O(1)/O(host labels) strictly on-device before WebView renders or downloads files.
 */
object ThreatShieldEngine {

    private val allowedOnceKeys = ConcurrentHashMap.newKeySet<String>()
    private val temporaryAllowedKeys = ConcurrentHashMap<String, Long>()

    private val dangerousExecutableExtensions = setOf(
        ".apk", ".exe", ".bat", ".scr", ".msi", ".cmd", ".vbs", ".pif", ".com", ".jar", ".sh", ".deb"
    )

    private val riskyDropperArchives = setOf(".zip", ".rar", ".7z", ".iso", ".img")

    /**
     * Trusted HTTPS software & APK distribution hosts.
     * Matched strictly by exact domain or proper `.domain` suffix so spoofs like
     * `github.com.evil.xyz` are NEVER treated as trusted.
     */
    private val trustedDownloadHosts = setOf(
        // GitHub & GitHub release asset CDNs
        "github.com", "githubusercontent.com", "githubassets.com",
        // Open-source Android & code hosting forges
        "f-droid.org", "izzysoft.de", "gitlab.com", "codeberg.org",
        "bitbucket.org", "sourceforge.net", "fossdroid.com", "gitea.com",
        // Reputable APK repositories & privacy browsers
        "apkmirror.com", "apkpure.com", "apkpure.net",
        "uptodown.com", "uptodown.net", "apkcombo.com", "aptoide.com",
        "divestos.org", "cromite.org", "obtainium.imranr.dev",
        // Official app stores & first-party software CDNs
        "play.google.com", "googleapis.com", "googleusercontent.com", "gvt1.com",
        "apps.apple.com", "amazon.com", "galaxystore.samsung.com", "samsungapps.com",
        "microsoft.com", "windowsupdate.com", "mozilla.org", "cloudflare.com",
        "archive.org"
    )

    private val extraPhishingAndDrainerHosts = setOf(
        "login-verify-account.com", "secure-update-billing.com", "paypal-security-verify.net",
        "appleid-unlock-alert.com", "amaz0n-support-claim.com", "microsoft-security-alert.win",
        "free-nitro-gift.ru", "metamask-restore-wallet.io", "claim-airdrop-bonus.xyz",
        "bank-kyc-update-now.in", "upi-cashback-reward.com", "walletconnect-verify-sync.com",
        "phantom-airdrop-claim.xyz", "support-coinbase-login.com", "binance-verify-kyc.net",
        "google-security-alert-verify.com", "whatsapp-web-verify-login.com", "crack-apk-mod-download.ru"
    )

    private val phishingUrlKeywords = listOf(
        "login-verify", "verify-wallet", "seed-phrase", "seedphrase", "metamask-restore",
        "walletconnect-sync", "claim-airdrop", "kyc-update", "account-suspended",
        "paypal-security", "appleid-unlock", "virus-detected-call", "free-nitro-gift",
        "system-cleaner-warning", "urgent-security-patch", "bank-kyc-update"
    )

    private val localSafeHosts = setOf("localhost", "127.0.0.1", "10.0.2.2", "::1", "[::1]")
    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val hexOrDwordHostRegex = Regex("""^(0x[0-9a-f]+|\d{7,11})$""", RegexOption.IGNORE_CASE)

    fun allowOnce(url: String, host: String = "") {
        val cleanUrl = url.trim().lowercase()
        if (cleanUrl.isNotEmpty()) allowedOnceKeys.add(cleanUrl)
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        if (cleanHost.isNotEmpty()) allowedOnceKeys.add("host:$cleanHost")
    }

    /**
     * Grants a short-lived bypass (default 20s) after an explicit user "Proceed Anyway" / "Download Anyway"
     * confirmation so sequential WebView checks (shouldInterceptRequest, shouldOverrideUrlLoading,
     * redirects, and DownloadListener) do not consume a one-shot token and re-block the user's choice.
     */
    fun allowTemporarily(url: String, host: String = "", ttlMs: Long = 20_000L) {
        val expiresAt = System.currentTimeMillis() + ttlMs
        val cleanUrl = url.trim().lowercase()
        if (cleanUrl.isNotEmpty()) temporaryAllowedKeys[cleanUrl] = expiresAt
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        if (cleanHost.isNotEmpty()) temporaryAllowedKeys["host:$cleanHost"] = expiresAt
    }

    private fun isTemporarilyAllowed(url: String, host: String): Boolean {
        val now = System.currentTimeMillis()
        val cleanUrl = url.trim().lowercase()
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        val urlExpiry = temporaryAllowedKeys[cleanUrl]
        if (urlExpiry != null) {
            if (urlExpiry > now) return true
            temporaryAllowedKeys.remove(cleanUrl, urlExpiry)
        }
        if (cleanHost.isNotEmpty()) {
            val hostKey = "host:$cleanHost"
            val hostExpiry = temporaryAllowedKeys[hostKey]
            if (hostExpiry != null) {
                if (hostExpiry > now) return true
                temporaryAllowedKeys.remove(hostKey, hostExpiry)
            }
        }
        return false
    }

    fun isExplicitlyAllowedOnce(url: String, host: String): Boolean {
        if (isTemporarilyAllowed(url, host)) return true
        val cleanUrl = url.trim().lowercase()
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        if (allowedOnceKeys.remove(cleanUrl)) {
            if (cleanHost.isNotEmpty()) allowedOnceKeys.remove("host:$cleanHost")
            return true
        }
        if (cleanHost.isNotEmpty() && allowedOnceKeys.remove("host:$cleanHost")) {
            return true
        }
        return false
    }

    fun clearAllowances() {
        allowedOnceKeys.clear()
        temporaryAllowedKeys.clear()
    }

    fun isTrustedDownloadHost(host: String): Boolean {
        val clean = host.trim().lowercase().removePrefix("www.").trimEnd('.')
        if (clean.isEmpty()) return false
        return trustedDownloadHosts.any { trusted ->
            clean == trusted || clean.endsWith(".$trusted")
        }
    }

    fun isLikelyDownloadUrl(
        url: String,
        mimeType: String = "",
        contentDisposition: String = ""
    ): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val lowerPath = (uri?.path ?: trimmed.substringBefore('?')).lowercase()
        val lowerMime = mimeType.lowercase()
        val lowerDisp = contentDisposition.lowercase()
        val allExts = dangerousExecutableExtensions + riskyDropperArchives
        return allExts.any { ext -> lowerPath.endsWith(ext) || lowerDisp.contains(ext) } ||
            lowerMime.contains("application/vnd.android.package-archive") ||
            lowerMime.contains("application/x-msdownload") ||
            lowerMime.contains("application/x-executable") ||
            lowerMime.contains("application/x-sh")
    }

    fun inferMimeTypeForUrl(url: String, providedMime: String = ""): String {
        val clean = providedMime.trim()
        if (clean.isNotBlank() && clean != "application/octet-stream") return clean
        val lowerPath = (runCatching { URI(url.trim()).path }.getOrNull() ?: url.substringBefore('?')).lowercase()
        return when {
            lowerPath.endsWith(".apk") -> "application/vnd.android.package-archive"
            lowerPath.endsWith(".zip") -> "application/zip"
            lowerPath.endsWith(".pdf") -> "application/pdf"
            else -> "application/octet-stream"
        }
    }

    fun assessNavigationUrl(
        rawUrl: String,
        host: String,
        adBlocker: AdBlockerEngine
    ): ThreatAssessment? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("about:") || trimmed.startsWith("data:")) {
            return null
        }

        val cleanHost = host.trim().lowercase().removePrefix("www.")
        val lowerUrl = trimmed.lowercase()
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val scheme = uri?.scheme?.lowercase().orEmpty()

        // Respect explicit user bypass (one-shot or active short-lived confirmation window)
        if (isExplicitlyAllowedOnce(trimmed, cleanHost)) {
            return null
        }

        // 1. Credential-in-URL phishing spoofing (e.g. https://accounts.google.com@evil.xyz)
        if (!uri?.rawUserInfo.isNullOrBlank()) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost.ifBlank { trimmed },
                category = ThreatCategory.CREDENTIAL_SPOOF,
                reason = "This URL embeds hidden login credentials before '@', a common domain-spoofing phishing trick."
            )
        }

        // 2. Punycode / Homograph lookalike international domain (`xn--...`)
        if (cleanHost.split('.').any { it.startsWith("xn--") }) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost,
                category = ThreatCategory.HOMOGRAPH_PUNYCODE,
                reason = "This site uses a Punycode (xn--) internationalized domain often used for visual brand impersonation."
            )
        }

        // 3. Raw IP or obfuscated integer/hex IP URL (excluding local dev)
        if (cleanHost.isNotEmpty() && cleanHost !in localSafeHosts && isRawOrObfuscatedIp(cleanHost)) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost,
                category = ThreatCategory.OBFUSCATED_IP_URL,
                reason = "Direct raw or obfuscated IP address navigation without a verified domain name."
            )
        }

        // 4. Offline hash-set phishing / crypto-drainer / malware blocklist
        if (cleanHost.isNotEmpty() && (adBlocker.isMaliciousHost(cleanHost) || matchesPhishingHostSet(cleanHost))) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost,
                category = ThreatCategory.MALWARE_HOST,
                reason = "Matched known phishing, crypto-drainer, or malware distribution domain."
            )
        }

        // 5. High-confidence phishing keywords in URL or subdomain
        val matchedKeyword = phishingUrlKeywords.firstOrNull { lowerUrl.contains(it) }
        if (matchedKeyword != null) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost.ifBlank { "unknown" },
                category = ThreatCategory.PHISHING_DOMAIN,
                reason = "URL matches deceptive credential-harvesting or scam pattern ('$matchedKeyword')."
            )
        }

        // 6. Direct navigation to executable packages or unencrypted HTTP archives
        val cleanPath = (uri?.path ?: lowerUrl.substringBefore('?')).lowercase()
        val dangerousExt = dangerousExecutableExtensions.firstOrNull { cleanPath.endsWith(it) }
        val isTrustedHttpsSource = scheme == "https" && (isTrustedDownloadHost(cleanHost) || cleanHost in localSafeHosts)
        if (dangerousExt != null && !isTrustedHttpsSource) {
            val isHttp = scheme == "http"
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost.ifBlank { "unknown" },
                category = if (isHttp) ThreatCategory.UNENCRYPTED_DANGEROUS_BINARY else ThreatCategory.DRIVE_BY_BINARY_DOWNLOAD,
                reason = if (isHttp) {
                    "Unencrypted HTTP request attempts to deliver an executable ('$dangerousExt') that could be tampered with."
                } else {
                    "This '$dangerousExt' file comes from an unverified website. Only download if you trust this source."
                },
                isDangerousDownload = true
            )
        }

        if (scheme == "http" && riskyDropperArchives.any { cleanPath.endsWith(it) }) {
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost.ifBlank { "unknown" },
                category = ThreatCategory.UNENCRYPTED_DANGEROUS_BINARY,
                reason = "Unencrypted HTTP archive download could be intercepted or contain malware.",
                isDangerousDownload = true
            )
        }

        return null
    }

    /**
     * Checks WebView `DownloadListener` triggers to warn on unverified or dangerous binary downloads
     * while allowing reputable HTTPS app sources (GitHub, F-Droid, APKMirror, Uptodown, etc.) seamlessly.
     */
    fun assessDownloadRequest(
        url: String,
        mimeType: String,
        contentDisposition: String,
        adBlocker: AdBlockerEngine
    ): ThreatAssessment? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val host = uri?.host.orEmpty().lowercase().removePrefix("www.")
        val scheme = uri?.scheme?.lowercase().orEmpty()

        // Respect explicit user bypass before any check consumes tokens
        if (isTemporarilyAllowed(trimmed, host)) return null

        // First run standard navigation checks (phishing host, raw IP, HTTP binary, etc.)
        val navThreat = assessNavigationUrl(trimmed, host, adBlocker)
        if (navThreat != null) return navThreat.copy(isDangerousDownload = true)

        // Allow clean HTTPS downloads from verified app/software distribution sources
        val isTrustedHttpsSource = scheme == "https" && (isTrustedDownloadHost(host) || host in localSafeHosts)
        if (isTrustedHttpsSource) return null

        val lowerMime = mimeType.lowercase()
        val lowerDisp = contentDisposition.lowercase()
        val lowerPath = (uri?.path ?: trimmed.substringBefore('?')).lowercase()

        val hasExecutableExt = dangerousExecutableExtensions.any { ext ->
            lowerPath.endsWith(ext) || lowerDisp.contains(ext)
        }
        val hasHttpRiskyArchive = scheme == "http" && riskyDropperArchives.any { ext ->
            lowerPath.endsWith(ext) || lowerDisp.contains(ext)
        }
        val hasExecutableMime = lowerMime.contains("application/vnd.android.package-archive") ||
            lowerMime.contains("application/x-msdownload") ||
            lowerMime.contains("application/x-executable") ||
            lowerMime.contains("application/x-sh") ||
            (scheme == "http" && lowerMime.contains("zip"))

        if ((hasExecutableExt || hasHttpRiskyArchive || hasExecutableMime) && !isExplicitlyAllowedOnce(trimmed, host)) {
            return ThreatAssessment(
                url = trimmed,
                host = host.ifBlank { "download source" },
                category = if (scheme == "http") {
                    ThreatCategory.UNENCRYPTED_DANGEROUS_BINARY
                } else {
                    ThreatCategory.DRIVE_BY_BINARY_DOWNLOAD
                },
                reason = if (scheme == "http") {
                    "This site attempted an unencrypted HTTP download of an installer or archive."
                } else {
                    "This app or executable comes from an unverified website. Only download it if you trust '${host.ifBlank { "this source" }}'."
                },
                isDangerousDownload = true
            )
        }
        return null
    }

    private fun matchesPhishingHostSet(cleanHost: String): Boolean {
        var candidate = cleanHost
        while (true) {
            if (extraPhishingAndDrainerHosts.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot >= candidate.length - 1) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    private fun isRawOrObfuscatedIp(host: String): Boolean {
        if (host.startsWith("[") && host.endsWith("]")) return true // IPv6 literal
        if (ipv4Regex.matches(host)) {
            // Confirm octets are 0..255
            val parts = host.split('.')
            if (parts.all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }) return true
        }
        // Hex or integer encoded IP like 0x7f000001 or 3232235777, or octal segments
        if (hexOrDwordHostRegex.matches(host)) return true
        if (host.contains(':') && !host.contains('/')) return true
        return false
    }
}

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

    private val dangerousExecutableExtensions = setOf(
        ".apk", ".exe", ".bat", ".scr", ".msi", ".cmd", ".vbs", ".pif", ".com", ".jar", ".sh", ".deb"
    )

    private val riskyDropperArchives = setOf(".zip", ".rar", ".7z", ".iso", ".img")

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
        val cleanHost = host.trim().lowercase()
        if (cleanHost.isNotEmpty()) allowedOnceKeys.add("host:$cleanHost")
    }

    fun isExplicitlyAllowedOnce(url: String, host: String): Boolean {
        val cleanUrl = url.trim().lowercase()
        val cleanHost = host.trim().lowercase()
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

        // Respect explicit one-shot "Proceed Anyway"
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

        // 6. Direct navigation to dangerous binaries or unencrypted HTTP archive droppers
        val cleanPath = (uri?.path ?: lowerUrl.substringBefore('?')).lowercase()
        val dangerousExt = dangerousExecutableExtensions.firstOrNull { cleanPath.endsWith(it) }
        if (dangerousExt != null) {
            val isHttp = scheme == "http"
            return ThreatAssessment(
                url = trimmed,
                host = cleanHost.ifBlank { "unknown" },
                category = if (isHttp) ThreatCategory.UNENCRYPTED_DANGEROUS_BINARY else ThreatCategory.DRIVE_BY_BINARY_DOWNLOAD,
                reason = if (isHttp) {
                    "Unencrypted HTTP request attempts to deliver a dangerous '$dangerousExt' executable."
                } else {
                    "This link points directly to an executable '$dangerousExt' installer package."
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
     * Checks WebView `DownloadListener` triggers to intercept dangerous binary or silent dropper downloads
     * before any payload is saved to storage.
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

        // First run standard navigation checks (phishing host, raw IP, HTTP binary, etc.)
        val navThreat = assessNavigationUrl(trimmed, host, adBlocker)
        if (navThreat != null) return navThreat.copy(isDangerousDownload = true)

        val lowerMime = mimeType.lowercase()
        val lowerDisp = contentDisposition.lowercase()
        val lowerPath = (uri?.path ?: trimmed.substringBefore('?')).lowercase()

        val hasRiskyExt = (dangerousExecutableExtensions + riskyDropperArchives).any { ext ->
            lowerPath.endsWith(ext) || lowerDisp.contains(ext)
        }
        val hasExecutableMime = lowerMime.contains("application/vnd.android.package-archive") ||
            lowerMime.contains("application/x-msdownload") ||
            lowerMime.contains("application/x-executable") ||
            lowerMime.contains("application/x-sh") ||
            (scheme == "http" && lowerMime.contains("zip"))

        if ((hasRiskyExt || hasExecutableMime) && !isExplicitlyAllowedOnce(trimmed, host)) {
            return ThreatAssessment(
                url = trimmed,
                host = host.ifBlank { "download source" },
                category = if (scheme == "http") {
                    ThreatCategory.UNENCRYPTED_DANGEROUS_BINARY
                } else {
                    ThreatCategory.DRIVE_BY_BINARY_DOWNLOAD
                },
                reason = if (scheme == "http") {
                    "This site attempted an unencrypted HTTP download of a potentially dangerous installer or archive."
                } else {
                    "This website triggered a download of an executable package (.apk/.exe/.bat/.scr) or archive."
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

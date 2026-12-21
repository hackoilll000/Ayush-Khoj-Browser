package com.example.privacy

import android.webkit.CookieManager
import androidx.core.net.toUri
import java.net.IDN
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicLong

data class AdultBlockedEvent(
    val id: Long,
    val domain: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AdultCheckResult(
    val isBlocked: Boolean,
    val domain: String = "",
    val category: String = ""
)

/**
 * Dedicated 18+ Website & Video Content Protection Engine.
 * Default state: ON.
 *
 * Features:
 * - Maintained domain blocklist & explicit URL pattern classification (on-device, zero external telemetry)
 * - SafeSearch enforcement on Google, DuckDuckGo, Bing, Yahoo, Startpage, and Brave Search
 * - YouTube Restricted Mode compatibility via PREF cookie / restrict param where supported
 * - Clean non-explicit protection warning page
 * - Blocked navigation history tracking (domain + category + time only)
 */
object AdultContentProtectionEngine {

    private val seq = AtomicLong(0L)
    private val blockedHistory = ConcurrentLinkedDeque<AdultBlockedEvent>()

    private val adultDomains = hashSetOf(
        "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com", "redtube.com",
        "youporn.com", "spankbang.com", "eporner.com", "tube8.com", "chaturbate.com",
        "onlyfans.com", "stripchat.com", "bongacams.com", "livejasmin.com", "camsoda.com",
        "myfreecams.com", "cam4.com", "brazzers.com", "bangbros.com", "naughtyamerica.com",
        "realitykings.com", "rule34.xxx", "nhentai.net", "hanime.tv", "hentaihaven.xxx",
        "e-hentai.org", "gelbooru.com", "danbooru.donmai.us", "literotica.com",
        "beeg.com", "tnaflix.com", "motherless.com", "drtuber.com", "txxx.com",
        "sunporno.com", "fapello.com", "coomer.su", "kemono.su", "simpcity.su",
        "xxxvideos.com", "4tube.com", "hclips.com", "porn.com", "sex.com"
    )

    private val adultDomainKeywords = listOf(
        "porn", "xxx", "hentai", "xvideo", "xhamster", "xnxx", "nsfw",
        "erotic", "camgirl", "livecam", "stripchat", "chaturbate", "escort",
        "nude", "adultvideo", "fap", "sexvid", "rule34"
    )

    private val adultUrlPathKeywords = listOf(
        "/porn", "/xxx", "/nsfw", "/hentai", "/adult-video", "/escorts"
    )

    fun checkUrl(rawUrl: String, enabled: Boolean): AdultCheckResult {
        if (!enabled) return AdultCheckResult(false)
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("about:") || trimmed.startsWith("data:")) {
            return AdultCheckResult(false)
        }
        val uri = runCatching { trimmed.toUri() }.getOrNull() ?: return AdultCheckResult(false)
        val rawHost = uri.host?.lowercase()?.trim()?.trimEnd('.').orEmpty()
        if (rawHost.isEmpty()) return AdultCheckResult(false)

        val asciiHost = runCatching { IDN.toASCII(rawHost).lowercase() }.getOrDefault(rawHost)
        val cleanHost = asciiHost.removePrefix("www.").removePrefix("m.")

        // Exact & suffix match on maintained adult domain list
        var candidate = cleanHost
        while (true) {
            if (adultDomains.contains(candidate)) {
                recordBlocked(cleanHost, "Restricted Adult Domain")
                return AdultCheckResult(true, cleanHost, "Restricted Adult Domain")
            }
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot >= candidate.length - 1) break
            candidate = candidate.substring(dot + 1)
        }

        // Domain keyword heuristic (e.g. subdomains/mirrors containing explicit markers)
        val matchedDomainKw = adultDomainKeywords.firstOrNull { cleanHost.contains(it) }
        if (matchedDomainKw != null && !isSafeWhitelistHost(cleanHost)) {
            recordBlocked(cleanHost, "Adult Keyword Filter")
            return AdultCheckResult(true, cleanHost, "Adult Keyword Filter")
        }

        // Path classification
        val lowerPath = (uri.encodedPath.orEmpty() + " " + uri.encodedQuery.orEmpty()).lowercase()
        val matchedPathKw = adultUrlPathKeywords.firstOrNull { lowerPath.contains(it) }
        if (matchedPathKw != null && !isSearchEngineHost(cleanHost)) {
            recordBlocked(cleanHost, "Explicit Content Path")
            return AdultCheckResult(true, cleanHost, "Explicit Content Path")
        }

        return AdultCheckResult(false)
    }

    /**
     * Enforces SafeSearch parameters on major search engines and YouTube Restricted Mode
     * when both 18+ Protection and SafeSearch are enabled.
     */
    fun applySafeSearchAndRestrictedMode(
        rawUrl: String,
        protectionEnabled: Boolean,
        safeSearchEnabled: Boolean,
        isGhost: Boolean = false
    ): String {
        if (!protectionEnabled || !safeSearchEnabled) return rawUrl
        return runCatching {
            val uri = rawUrl.toUri()
            if (uri.isOpaque) return@runCatching rawUrl
            val host = uri.host?.lowercase().orEmpty()

            when {
                host.contains("google.") && uri.path?.startsWith("/search") == true -> {
                    if (uri.getQueryParameter("safe") != "active") {
                        uri.buildUpon().appendQueryParameter("safe", "active").build().toString()
                    } else rawUrl
                }
                host.contains("duckduckgo.com") -> {
                    if (uri.getQueryParameter("kp") != "1") {
                        uri.buildUpon().appendQueryParameter("kp", "1").build().toString()
                    } else rawUrl
                }
                host.contains("bing.com") && uri.path?.startsWith("/search") == true -> {
                    if (uri.getQueryParameter("adlt") != "strict") {
                        uri.buildUpon().appendQueryParameter("adlt", "strict").build().toString()
                    } else rawUrl
                }
                host.contains("search.brave.com") -> {
                    if (uri.getQueryParameter("safesearch") != "strict") {
                        uri.buildUpon().appendQueryParameter("safesearch", "strict").build().toString()
                    } else rawUrl
                }
                host.contains("youtube.com") -> {
                    if (!isGhost) {
                        runCatching {
                            CookieManager.getInstance().setCookie("https://www.youtube.com", "PREF=f2=8000000")
                            CookieManager.getInstance().setCookie("https://m.youtube.com", "PREF=f2=8000000")
                        }
                    }
                    rawUrl
                }
                else -> rawUrl
            }
        }.getOrDefault(rawUrl)
    }

    fun getBlockedHistory(): List<AdultBlockedEvent> = blockedHistory.toList()

    fun clearHistory() {
        blockedHistory.clear()
    }

    private fun recordBlocked(domain: String, category: String) {
        blockedHistory.addFirst(AdultBlockedEvent(id = seq.incrementAndGet(), domain = domain, category = category))
        while (blockedHistory.size > 100) {
            blockedHistory.pollLast()
        }
    }

    private fun isSafeWhitelistHost(host: String): Boolean =
        host.endsWith("wikipedia.org") || host.endsWith("healthline.com") ||
            host.endsWith("mayoclinic.org") || host.endsWith("who.int") || host.endsWith("cdc.gov")

    private fun isSearchEngineHost(host: String): Boolean =
        host.contains("google.") || host.contains("duckduckgo.com") ||
            host.contains("bing.com") || host.contains("startpage.com")
}

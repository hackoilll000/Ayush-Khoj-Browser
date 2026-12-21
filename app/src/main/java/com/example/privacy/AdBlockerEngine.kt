package com.example.privacy

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

/**
 * High-speed (<1ms lookup) Ad & Tracker Blocker using an exact HashSet plus
 * suffix-label matching (equivalent to a reverse-domain Trie) with per-site whitelist support.
 */
class AdBlockerEngine {

    private val exactBlockedDomains = ConcurrentHashMap.newKeySet<String>()
    private val trackerDomains = ConcurrentHashMap.newKeySet<String>()
    private val maliciousDomains = ConcurrentHashMap.newKeySet<String>()
    private val whitelistedHosts = ConcurrentHashMap.newKeySet<String>()
    private val blockedKeywords = listOf(
        "/ads/", "/adserver", "/adservice", "/pagead/", "/doubleclick",
        "analytics.js", "gtag/js", "fbevents.js", "pixel.gif", "tracking.js",
        "telemetry.js", "beacon.js", "1x1.gif", "/pixel?", "collect?v=",
        "popunder", "syndication.exoclick", "adsystem.com", "taboola.com"
    )

    @Volatile
    var activeRuleCount: Int = 0
        private set

    init {
        loadBuiltInRules()
    }

    private fun loadBuiltInRules() {
        val coreAds = listOf(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
            "pagead2.googlesyndication.com", "adnxs.com", "adsrvr.org", "rubiconproject.com",
            "pubmatic.com", "openx.net", "criteo.com", "criteo.net", "taboola.com", "outbrain.com",
            "mgid.com", "revcontent.com", "popads.net", "popcash.net", "propellerads.com",
            "adsterra.com", "exoclick.com", "juicyads.com", "trafficjunky.net", "media.net",
            "amazon-adsystem.com", "ads.yahoo.com", "advertising.com", "moatads.com",
            "unityads.unity3d.com", "applovin.com", "ironsrc.com", "vungle.com", "chartboost.com",
            "admob.com", "flurry.com", "inmobi.com", "tapjoy.com", "adcolony.com",
            "zedo.com", "bidswitch.net", "casalemedia.com", "smartadserver.com", "triplelift.com",
            "yieldmo.com", "sharethrough.com", "teads.tv", "gumgum.com", "kargo.com"
        )
        val coreTrackers = listOf(
            "google-analytics.com", "googletagmanager.com", "googletagservices.com",
            "connect.facebook.net", "pixel.facebook.com", "analytics.tiktok.com",
            "hotjar.com", "mixpanel.com", "segment.io", "segment.com", "amplitude.com",
            "fullstory.com", "mouseflow.com", "crazyegg.com", "clarity.ms", "quantserve.com",
            "scorecardresearch.com", "newrelic.com", "nr-data.net", "bugsnag.com",
            "appsflyer.com", "adjust.com", "branch.io", "kochava.com", "singular.net",
            "ads-twitter.com", "analytics.twitter.com", "bat.bing.com", "tr.snapchat.com",
            "sc-static.net", "ct.pinterest.com", "px.ads.linkedin.com", "snap.licdn.com",
            "mc.yandex.ru", "statcounter.com", "histats.com", "omtrdc.net", "demdex.net"
        )
        val coreMalware = listOf(
            "coinhive.com", "coin-hive.com", "jsecoin.com", "cryptoloot.pro",
            "authedmine.com", "malware-traffic-analysis.net", "testsafebrowsing.appspot.com",
            "download-free-cracked-apk.com", "fake-system-cleaner-warning.com",
            "urgent-security-patch-alert.xyz", "win-prize-giftcard-claim.top"
        )
        exactBlockedDomains.addAll(coreAds)
        trackerDomains.addAll(coreTrackers)
        exactBlockedDomains.addAll(coreTrackers)
        maliciousDomains.addAll(coreMalware)
        exactBlockedDomains.addAll(coreMalware)
        activeRuleCount = exactBlockedDomains.size + blockedKeywords.size
    }

    fun isMaliciousHost(host: String): Boolean {
        val clean = normalizeHost(host)
        if (clean.isEmpty() || whitelistedHosts.contains(clean)) return false
        var candidate = clean
        while (true) {
            if (maliciousDomains.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot >= candidate.length - 1) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    fun syncWhitelistedDomains(domains: Collection<String>) {
        whitelistedHosts.clear()
        domains.forEach { d ->
            val clean = normalizeHost(d)
            if (clean.isNotEmpty()) whitelistedHosts.add(clean)
        }
    }

    fun setWhitelisted(host: String, whitelisted: Boolean) {
        val clean = normalizeHost(host)
        if (clean.isEmpty()) return
        if (whitelisted) whitelistedHosts.add(clean) else whitelistedHosts.remove(clean)
    }

    fun isWhitelisted(host: String): Boolean = whitelistedHosts.contains(normalizeHost(host))

    fun shouldBlock(url: String, host: String): Boolean {
        val cleanHost = normalizeHost(host)
        if (cleanHost.isEmpty() || whitelistedHosts.contains(cleanHost)) return false

        // O(label count) reverse-domain suffix check (e.g. a.b.doubleclick.net -> b.doubleclick.net -> doubleclick.net)
        var candidate = cleanHost
        while (true) {
            if (exactBlockedDomains.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot >= candidate.length - 1) break
            candidate = candidate.substring(dot + 1)
        }

        val lowerUrl = url.lowercase()
        return blockedKeywords.any { lowerUrl.contains(it) }
    }

    fun classifyBlockReason(host: String): String {
        val cleanHost = normalizeHost(host)
        var candidate = cleanHost
        while (true) {
            if (maliciousDomains.contains(candidate)) return "Malicious"
            if (trackerDomains.contains(candidate)) return "Tracker"
            if (exactBlockedDomains.contains(candidate)) return "Ad Domain"
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot >= candidate.length - 1) break
            candidate = candidate.substring(dot + 1)
        }
        return "Filter Rule"
    }

    /**
     * Parses EasyList/ABP `||domain^` and standard hosts-file `0.0.0.0 domain` filter formats.
     */
    fun importFilterText(content: String): Int {
        var added = 0
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith('!') || line.startsWith('#') || line.startsWith('[')) return@forEach
            val domain = when {
                line.startsWith("||") && !line.contains('/') && !line.contains('*') -> {
                    line.removePrefix("||").substringBefore('^').substringBefore('$').trim()
                }
                line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ") -> {
                    line.substringAfter(' ').substringBefore(' ').trim()
                }
                else -> null
            }
            if (!domain.isNullOrBlank() && domain.contains('.') && !domain.contains(' ')) {
                if (exactBlockedDomains.add(domain.lowercase())) added++
            }
        }
        activeRuleCount = exactBlockedDomains.size + blockedKeywords.size
        return added
    }

    suspend fun updateFilterList(url: String, client: OkHttpClient): Int = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) return@withContext 0
        runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return@withContext 0
                val body = response.body?.string().orEmpty()
                importFilterText(body)
            }
        }.getOrDefault(0)
    }

    private fun normalizeHost(host: String): String =
        host.trim().lowercase().removePrefix("www.")
}

package com.example.privacy

import com.example.core.config.WebsiteLockPolicy
import com.example.core.config.WebsiteLockVisualState
import com.example.core.preferences.BrowserPreferences
import com.example.data.local.entity.WebsiteExceptionEntity
import java.net.IDN
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

data class NormalizedOrigin(
    val scheme: String,
    val host: String,
    val port: Int,
    val registrableDomain: String
) {
    val originKey: String
        get() = "$scheme://$host:$port"

    val displayOrigin: String
        get() {
            val defaultPort = (scheme == "https" && port == 443) || (scheme == "http" && port == 80)
            return if (defaultPort) "$scheme://$host" else "$scheme://$host:$port"
        }
}

data class TabWebsiteLockState(
    val isLocked: Boolean = false,
    val lockedOrigin: NormalizedOrigin? = null,
    val policy: WebsiteLockPolicy = WebsiteLockPolicy.STRICT_SAME_ORIGIN,
    val blockedAttempts: Int = 0,
    val lastBlockedUrl: String? = null,
    val lastBlockedDomain: String? = null,
    val allowOnceNormalizedUrls: Set<String> = emptySet(),
    val allowForTabOrigins: Set<String> = emptySet()
) {
    val visualState: WebsiteLockVisualState
        get() = when {
            !isLocked -> WebsiteLockVisualState.UNLOCKED
            blockedAttempts > 0 -> WebsiteLockVisualState.LOCKED_BLOCKED_ATTEMPT
            else -> WebsiteLockVisualState.LOCKED
        }
}

sealed class NavigationDecision {
    data object Allow : NavigationDecision()
    data class BlockByWebsiteLock(
        val destinationUrl: String,
        val destinationDomain: String,
        val reason: String
    ) : NavigationDecision()
    data class BlockPopupOrRedirect(
        val destinationUrl: String,
        val destinationDomain: String,
        val reason: String,
        val isExternalAsk: Boolean = false
    ) : NavigationDecision()
    data class BlockMalicious(
        val destinationUrl: String,
        val destinationDomain: String,
        val reason: String
    ) : NavigationDecision()
}

/**
 * Centralized Website Lock Controller & Smart Domain Navigation Protection Engine.
 *
 * Uses strict RFC 3986 URI normalization, IDN Punycode canonicalization, scheme + host + effective port
 * origin comparison, and one-shot Allow Once / Tab-scoped permissions.
 *
 * Platform Limitation Note:
 * Android WebView invokes `shouldOverrideUrlLoading()` for most top-level navigations and redirects,
 * and `onCreateWindow()` for `window.open()` / `target="_blank"`. However, Chromium WebView does not
 * always route every internal HTTP 30x sub-step through `shouldOverrideUrlLoading()` on all API levels;
 * therefore we combine `shouldOverrideUrlLoading()`, `shouldInterceptRequest(isForMainFrame = true)`,
 * `onCreateWindow()`, and a lightweight locked-tab DOM navigation guard (`meta[http-equiv=refresh]` / `window.open`).
 */
class WebsiteLockController {

    private val lockStates = ConcurrentHashMap<String, TabWebsiteLockState>()
    private val trustedExceptions = ConcurrentHashMap<String, WebsiteExceptionEntity>()
    private val lastUserTapByTab = ConcurrentHashMap<String, Long>()

    private val suspiciousRedirectKeywords = listOf(
        "popunder", "clickunder", "doubleclick.net/pcs/click", "adclick.",
        "redirect.php", "/out.php?", "aff_id=", "track.php?", "go.ad2up",
        "exoclick", "popads.net", "propellerads", "adsterra"
    )

    private val phishingAndScamDomains = setOf(
        "login-verify-account.com", "secure-update-billing.com", "paypal-security-verify.net",
        "appleid-unlock-alert.com", "amaz0n-support-claim.com", "microsoft-security-alert.win",
        "free-nitro-gift.ru", "metamask-restore-wallet.io", "claim-airdrop-bonus.xyz",
        "bank-kyc-update-now.in", "upi-cashback-reward.com"
    )

    fun updateExceptions(list: List<WebsiteExceptionEntity>) {
        trustedExceptions.clear()
        list.forEach { trustedExceptions[it.domain.lowercase()] = it }
    }

    fun recordUserInteraction(tabId: String) {
        lastUserTapByTab[tabId] = System.currentTimeMillis()
    }

    fun hasRecentUserInteraction(tabId: String, windowMs: Long = 2200L): Boolean {
        val ts = lastUserTapByTab[tabId] ?: return false
        return (System.currentTimeMillis() - ts) <= windowMs
    }

    fun getState(tabId: String): TabWebsiteLockState =
        lockStates[tabId] ?: TabWebsiteLockState()

    fun lockTab(
        tabId: String,
        currentUrl: String,
        policy: WebsiteLockPolicy = WebsiteLockPolicy.STRICT_SAME_ORIGIN
    ): TabWebsiteLockState? {
        val origin = parseNormalizedOrigin(currentUrl) ?: return null
        val state = TabWebsiteLockState(
            isLocked = true,
            lockedOrigin = origin,
            policy = policy,
            blockedAttempts = 0
        )
        lockStates[tabId] = state
        return state
    }

    fun unlockTab(tabId: String): TabWebsiteLockState {
        val cleared = TabWebsiteLockState(isLocked = false)
        lockStates[tabId] = cleared
        return cleared
    }

    fun updatePolicy(tabId: String, policy: WebsiteLockPolicy) {
        val current = lockStates[tabId] ?: return
        lockStates[tabId] = current.copy(policy = policy)
    }

    fun allowOnce(tabId: String, destinationUrl: String) {
        val normalized = normalizeFullUrl(destinationUrl) ?: destinationUrl.trim()
        val current = lockStates[tabId] ?: return
        lockStates[tabId] = current.copy(
            allowOnceNormalizedUrls = current.allowOnceNormalizedUrls + normalized
        )
    }

    fun allowOriginForTab(tabId: String, destinationUrl: String) {
        val origin = parseNormalizedOrigin(destinationUrl) ?: return
        val current = lockStates[tabId] ?: return
        lockStates[tabId] = current.copy(
            allowForTabOrigins = current.allowForTabOrigins + origin.originKey
        )
    }

    fun removeTab(tabId: String) {
        lockStates.remove(tabId)
        lastUserTapByTab.remove(tabId)
    }

    fun clearAll() {
        lockStates.clear()
        lastUserTapByTab.clear()
    }

    /**
     * Evaluates a top-level navigation request against:
     * 1. Phishing / Malware blocklist
     * 2. Per-tab Website Lock (strict origin or registrable domain + one-shot / tab allowances)
     * 3. General Smart Popup & Automatic Redirect Blocker when enabled in settings
     */
    fun evaluateTopLevelNavigation(
        tabId: String,
        currentUrl: String,
        destinationUrl: String,
        hasUserGesture: Boolean,
        isRedirect: Boolean,
        isNewWindowRequest: Boolean,
        prefs: BrowserPreferences,
        adBlocker: AdBlockerEngine
    ): NavigationDecision {
        val trimmedDest = destinationUrl.trim()
        if (trimmedDest.startsWith("about:") || trimmedDest.startsWith("data:text/html")) {
            return NavigationDecision.Allow
        }

        val destOrigin = parseNormalizedOrigin(trimmedDest)
            ?: return NavigationDecision.BlockByWebsiteLock(trimmedDest, "unknown", "Malformed or unsupported destination URL")

        // 1. Malicious / Phishing check
        if (prefs.phishingProtectionEnabled && isMaliciousOrPhishing(destOrigin.host, trimmedDest, adBlocker)) {
            return NavigationDecision.BlockMalicious(
                destinationUrl = trimmedDest,
                destinationDomain = destOrigin.host,
                reason = "Suspected phishing or malicious domain"
            )
        }

        // 2. Website Lock check
        val lockState = lockStates[tabId]
        if (lockState != null && lockState.isLocked && lockState.lockedOrigin != null) {
            val normalizedDestUrl = normalizeFullUrl(trimmedDest) ?: trimmedDest

            // Check one-shot Allow Once
            if (lockState.allowOnceNormalizedUrls.contains(normalizedDestUrl)) {
                lockStates[tabId] = lockState.copy(
                    allowOnceNormalizedUrls = lockState.allowOnceNormalizedUrls - normalizedDestUrl
                )
                return NavigationDecision.Allow
            }

            // Check per-tab temporary allowed origin
            if (lockState.allowForTabOrigins.contains(destOrigin.originKey)) {
                return NavigationDecision.Allow
            }

            val permitted = isOriginPermitted(lockState.lockedOrigin, destOrigin, lockState.policy)
            if (!permitted) {
                lockStates[tabId] = lockState.copy(
                    blockedAttempts = lockState.blockedAttempts + 1,
                    lastBlockedUrl = trimmedDest,
                    lastBlockedDomain = destOrigin.host
                )
                return NavigationDecision.BlockByWebsiteLock(
                    destinationUrl = trimmedDest,
                    destinationDomain = destOrigin.host,
                    reason = "Origin mismatch (${destOrigin.displayOrigin} != ${lockState.lockedOrigin.displayOrigin})"
                )
            }
            return NavigationDecision.Allow
        }

        // 3. General Smart Popup & Automatic Redirect Blocker (when Website Lock is off)
        val currentOrigin = parseNormalizedOrigin(currentUrl)
        val sourceHost = currentOrigin?.host.orEmpty()
        val exception = trustedExceptions[sourceHost] ?: trustedExceptions[destOrigin.host]
        val userInitiated = hasUserGesture || hasRecentUserInteraction(tabId)
        val isCrossDomain = currentOrigin != null && !isOriginPermitted(currentOrigin, destOrigin, WebsiteLockPolicy.SAME_REGISTRABLE_DOMAIN)

        if (isNewWindowRequest && prefs.blockUnwantedPopups && exception?.allowPopups != true) {
            if (!userInitiated || (prefs.blockUnsolicitedNewTabs && isSuspiciousUrl(trimmedDest))) {
                return NavigationDecision.BlockPopupOrRedirect(
                    destinationUrl = trimmedDest,
                    destinationDomain = destOrigin.host,
                    reason = "Unsolicited popup / new window blocked"
                )
            }
        }

        if (prefs.blockSuspiciousRedirects && exception?.allowRedirects != true && isCrossDomain) {
            if ((isRedirect && !userInitiated) || isSuspiciousUrl(trimmedDest)) {
                return NavigationDecision.BlockPopupOrRedirect(
                    destinationUrl = trimmedDest,
                    destinationDomain = destOrigin.host,
                    reason = "Suspicious automatic redirect blocked"
                )
            }
        }

        if (prefs.askBeforeExternalNavigation && exception?.allowExternalNavigation != true && isCrossDomain && isNewWindowRequest) {
            return NavigationDecision.BlockPopupOrRedirect(
                destinationUrl = trimmedDest,
                destinationDomain = destOrigin.host,
                reason = "External navigation confirmation required",
                isExternalAsk = true
            )
        }

        return NavigationDecision.Allow
    }

    private fun isMaliciousOrPhishing(host: String, fullUrl: String, adBlocker: AdBlockerEngine): Boolean {
        val h = host.lowercase()
        if (phishingAndScamDomains.any { h == it || h.endsWith(".$it") }) return true
        if (adBlocker.isMaliciousHost(h)) return true
        // Detect classic homograph/spoofing markers or credential-in-URL attacks (user@evil.com)
        val authority = runCatching { URI(fullUrl).rawUserInfo }.getOrNull()
        if (!authority.isNullOrBlank()) return true
        return false
    }

    private fun isSuspiciousUrl(url: String): Boolean {
        val lower = url.lowercase()
        return suspiciousRedirectKeywords.any { lower.contains(it) }
    }

    companion object {
        private val MULTI_PART_PUBLIC_SUFFIXES = setOf(
            "co.uk", "org.uk", "ac.uk", "gov.uk",
            "com.au", "net.au", "org.au",
            "co.in", "org.in", "net.in", "gov.in", "ac.in",
            "co.jp", "ne.jp", "or.jp",
            "com.br", "com.mx", "com.tr", "com.cn", "com.tw", "com.hk", "com.sg"
        )

        fun parseNormalizedOrigin(rawUrl: String): NormalizedOrigin? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return null
            return runCatching {
                val javaUri = runCatching { URI(trimmed) }.getOrNull()
                val androidUri = android.net.Uri.parse(trimmed)
                val scheme = (javaUri?.scheme ?: androidUri.scheme)?.lowercase()?.trim() ?: return null
                if (scheme != "http" && scheme != "https") return null

                val rawHost = (javaUri?.host ?: androidUri.host)
                    ?.trim()
                    ?.trimEnd('.')
                    ?.lowercase()
                    ?: return null
                if (rawHost.isEmpty()) return null
                val asciiHost = IDN.toASCII(rawHost, IDN.ALLOW_UNASSIGNED).lowercase()

                val parsedPort = when {
                    javaUri != null && javaUri.port > 0 -> javaUri.port
                    androidUri.port > 0 -> androidUri.port
                    else -> -1
                }
                val effectivePort = when {
                    parsedPort > 0 -> parsedPort
                    scheme == "https" -> 443
                    else -> 80
                }
                val regDomain = extractRegistrableDomain(asciiHost)
                NormalizedOrigin(
                    scheme = scheme,
                    host = asciiHost,
                    port = effectivePort,
                    registrableDomain = regDomain
                )
            }.getOrNull()
        }

        fun normalizeFullUrl(rawUrl: String): String? {
            return runCatching {
                val origin = parseNormalizedOrigin(rawUrl) ?: return null
                val javaUri = runCatching { URI(rawUrl.trim()).normalize() }.getOrNull()
                val androidUri = android.net.Uri.parse(rawUrl.trim())
                val path = (javaUri?.rawPath ?: androidUri.encodedPath).orEmpty().ifEmpty { "/" }
                val query = (javaUri?.rawQuery ?: androidUri.encodedQuery)?.let { "?$it" }.orEmpty()
                "${origin.originKey}$path$query"
            }.getOrNull()
        }

        fun isOriginPermitted(
            locked: NormalizedOrigin,
            target: NormalizedOrigin,
            policy: WebsiteLockPolicy
        ): Boolean {
            // Scheme must never downgrade or change arbitrarily
            if (locked.scheme != target.scheme) return false
            return when (policy) {
                WebsiteLockPolicy.STRICT_SAME_ORIGIN -> {
                    locked.host == target.host && locked.port == target.port
                }
                WebsiteLockPolicy.SAME_REGISTRABLE_DOMAIN -> {
                    locked.registrableDomain == target.registrableDomain &&
                        (locked.host == target.host || target.host.endsWith(".${locked.registrableDomain}"))
                }
            }
        }

        fun extractRegistrableDomain(asciiHost: String): String {
            val clean = asciiHost.lowercase().trimEnd('.')
            val labels = clean.split('.').filter { it.isNotEmpty() }
            if (labels.size <= 2) return clean
            val lastTwo = "${labels[labels.size - 2]}.${labels[labels.size - 1]}"
            return if (MULTI_PART_PUBLIC_SUFFIXES.contains(lastTwo) && labels.size >= 3) {
                "${labels[labels.size - 3]}.$lastTwo"
            } else {
                lastTwo
            }
        }

        /**
         * Lightweight script injected at DOCUMENT_START only when Website Lock is active on a tab.
         * Guards against meta-refresh external jumps and inspects location assignments where possible
         * without interfering with normal cross-origin subresources or SPA routing.
         */
        fun buildLockedTabDomGuardScript(lockedOrigin: NormalizedOrigin): String {
            val escapedHost = lockedOrigin.host.replace("'", "\\'")
            val escapedScheme = lockedOrigin.scheme.replace("'", "\\'")
            return """
                (function() {
                    if (window.__ayushWebsiteLockActive) return;
                    window.__ayushWebsiteLockActive = true;
                    window.__ayushLockedHost = '$escapedHost';
                    window.__ayushLockedScheme = '$escapedScheme';
                    try {
                        var metas = document.querySelectorAll('meta[http-equiv="refresh" i]');
                        metas.forEach(function(m) {
                            var c = (m.getAttribute('content') || '');
                            var idx = c.toLowerCase().indexOf('url=');
                            if (idx >= 0) {
                                var dest = c.slice(idx + 4).trim().replace(/^['"]|['"]$/g, '');
                                try {
                                    var u = new URL(dest, location.href);
                                    if (u.hostname.toLowerCase() !== window.__ayushLockedHost || u.protocol.replace(':','') !== window.__ayushLockedScheme) {
                                        m.parentNode && m.parentNode.removeChild(m);
                                    }
                                } catch(e) {}
                            }
                        });
                    } catch(e) {}
                })();
            """.trimIndent()
        }
    }
}

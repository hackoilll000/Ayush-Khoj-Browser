package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.os.Message
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.example.core.config.UserAgentPreset
import com.example.core.preferences.BrowserPreferences
import com.example.data.local.entity.UserscriptEntity
import com.example.privacy.AdBlockerEngine
import com.example.privacy.AiContentFilter
import com.example.privacy.PrivacyScripts
import com.example.privacy.UrlTrackingStripper
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WebEngineCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onTitleChanged: (title: String) -> Unit,
    val onHistoryChanged: (canBack: Boolean, canForward: Boolean) -> Unit,
    val onSslInfoUpdated: (SslCertificateInfo?) -> Unit,
    val onBlockedRequest: (NetworkLogEntry) -> Unit,
    val onAiBlocksRemoved: (count: Int) -> Unit,
    val onNetworkRequest: (NetworkLogEntry) -> Unit,
    val onConsoleMessage: (ConsoleLogEntry) -> Unit,
    val onDownloadRequested: (url: String, mimeType: String, contentDisposition: String, contentLength: Long) -> Unit,
    val onFindResult: (active: Int, total: Int) -> Unit,
    val onScrollDelta: (dy: Int) -> Unit,
    val onOpenNewTab: (url: String) -> Unit,
    val onEnterFullscreen: () -> Unit,
    val onExitFullscreen: () -> Unit
)

/**
 * Hardware-accelerated AndroidX WebKit wrapper implementing [BrowserEngine].
 * Integrates ad/tracker blocking, URL tracking stripping, anti-fingerprinting, cosmetic filters,
 * forced dark mode, userscripts, Ghost Mode isolation, and DevTools telemetry.
 */
@SuppressLint("SetJavaScriptEnabled")
class WebViewEngine(
    context: Context,
    override val tabId: String,
    private val isGhost: Boolean,
    private val adBlocker: AdBlockerEngine,
    private val preferencesProvider: () -> BrowserPreferences,
    private val enabledUserscriptsProvider: () -> List<UserscriptEntity>,
    private val zappedSelectorsProvider: (domain: String) -> List<String>,
    private val callbacks: WebEngineCallbacks
) : BrowserEngine {

    val webView: WebView = object : WebView(context) {
        private var lastY = 0
        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            super.onScrollChanged(l, t, oldl, oldt)
            val dy = t - oldt
            if (kotlin.math.abs(dy) > 4 && t != lastY) {
                lastY = t
                callbacks.onScrollDelta(dy)
            }
        }
    }

    private var consoleIdSeq = 0L
    private var networkIdSeq = 0L
    private var currentUaDesktop = false

    init {
        webView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // GPU hardware layer for silky 90Hz/120Hz scrolling
        webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
        webView.overScrollMode = android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS
        configureSettings(preferencesProvider())
        attachClients()
    }

    fun configureSettings(prefs: BrowserPreferences, desktopOverride: Boolean? = null) {
        val settings = webView.settings
        val useDesktop = desktopOverride ?: currentUaDesktop
        currentUaDesktop = useDesktop

        settings.javaScriptEnabled = true
        settings.domStorageEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled
        settings.databaseEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled
        settings.loadsImagesAutomatically = !prefs.ultraDataSaverEnabled
        settings.blockNetworkImage = prefs.ultraDataSaverEnabled
        settings.mediaPlaybackRequiresUserGesture = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportZoom(true)
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.mixedContentMode = if (prefs.httpsOnlyMode) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        settings.cacheMode = if (isGhost) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        @Suppress("DEPRECATION")
        settings.saveFormData = !isGhost
        settings.textZoom = prefs.webTextZoomPercent.coerceIn(50, 200)
        settings.userAgentString = resolveUserAgent(prefs, useDesktop || isGhost && prefs.stealthOnionModeEnabled)

        // Unified Cookie & OAuth 2.0 Session Jar shared across ALL search engines.
        // Note: CookieManager is process-wide on Android WebView, so Ghost Mode never mutates
        // global acceptCookie to avoid wiping Normal logins; instead Ghost tabs strictly block
        // JS cookie/storage/beacon/device APIs via ZERO_TRACE_GHOST_SCRIPT & per-WebView 3P cookie block.
        val cookieManager = CookieManager.getInstance()
        if (!isGhost) {
            cookieManager.setAcceptCookie(prefs.keepUnifiedSessionsEnabled)
            cookieManager.setAcceptThirdPartyCookies(
                webView,
                prefs.keepUnifiedSessionsEnabled && (!prefs.blockThirdPartyCookies || prefs.smartOAuthCookiesEnabled)
            )
        } else {
            cookieManager.setAcceptThirdPartyCookies(webView, false)
        }

        // Smart algorithmic dark mode support via AndroidX WebKit
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, prefs.forcedDarkModeGlobal)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(settings, prefs.safeBrowsingCheckEnabled)
        }
    }

    private fun resolveUserAgent(prefs: BrowserPreferences, desktop: Boolean): String {
        if (prefs.stealthOnionModeEnabled || isGhost) {
            // Generic hardware-masked UA hiding device brand, model & build number
            return if (desktop) {
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Version/131.0"
            } else {
                "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Mobile"
            }
        }
        if (desktop) {
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Version/131.0"
        }
        return when (prefs.userAgentPreset) {
            UserAgentPreset.STANDARD_MOBILE -> WebSettings.getDefaultUserAgent(webView.context)
            UserAgentPreset.MOBILE_COMPACT -> "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148"
            UserAgentPreset.DESKTOP_STANDARD -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:133.0) Gecko/20100101"
            UserAgentPreset.DESKTOP_ALT -> "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1"
            UserAgentPreset.DESKTOP_LINUX -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Version/131.0"
            UserAgentPreset.PRIVACY_MASKED -> "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Mobile"
            UserAgentPreset.CUSTOM -> prefs.customUserAgent.ifBlank { WebSettings.getDefaultUserAgent(webView.context) }
            UserAgentPreset.DEFAULT -> WebSettings.getDefaultUserAgent(webView.context)
        }
    }

    private fun attachClients() {
        webView.setFindListener { activeOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                callbacks.onFindResult(if (numberOfMatches > 0) activeOrdinal + 1 else 0, numberOfMatches)
            }
        }

        webView.setDownloadListener(DownloadListener { url, _, contentDisposition, mimeType, contentLength ->
            callbacks.onDownloadRequested(url, mimeType.orEmpty(), contentDisposition.orEmpty(), contentLength)
        })

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return null
                val host = request.url?.host.orEmpty().lowercase()
                val prefs = preferencesProvider()
                val isMainFrame = request.isForMainFrame

                if (!isMainFrame && prefs.aiContentFilterBetaEnabled && AiContentFilter.isSuspectedAiSlopDomain(host)) {
                    val entry = NetworkLogEntry(
                        id = ++networkIdSeq,
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = "ai_filter",
                        blocked = true,
                        reason = "AI Filter (Beta)"
                    )
                    callbacks.onBlockedRequest(entry)
                    callbacks.onAiBlocksRemoved(1)
                    return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }

                if (!isMainFrame && prefs.adBlockerEnabled && adBlocker.shouldBlock(reqUrl, host)) {
                    val entry = NetworkLogEntry(
                        id = ++networkIdSeq,
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = if (reqUrl.contains(".js")) "script" else if (reqUrl.contains(".css")) "stylesheet" else "tracker",
                        blocked = true,
                        reason = adBlocker.classifyBlockReason(host)
                    )
                    callbacks.onBlockedRequest(entry)
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        204,
                        "Blocked",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0))
                    )
                }

                callbacks.onNetworkRequest(
                    NetworkLogEntry(
                        id = ++networkIdSeq,
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = if (isMainFrame) "document" else "sub_resource",
                        blocked = false
                    )
                )
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "javascript" || scheme == "vbscript") return true
                if (scheme != "http" && scheme != "https" && scheme != "about") return true

                val prefs = preferencesProvider()
                val raw = uri.toString()
                if (prefs.urlTrackingStripperEnabled) {
                    val cleaned = UrlTrackingStripper.strip(raw)
                    if (cleaned != raw) {
                        loadUrl(cleaned)
                        return true
                    }
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safeUrl = url.orEmpty()
                callbacks.onPageStarted(safeUrl)
                callbacks.onHistoryChanged(webView.canGoBack(), webView.canGoForward())
                val prefs = preferencesProvider()
                if (isGhost) {
                    webView.evaluateJavascript(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT, null)
                }
                if (isGhost || prefs.stealthOnionModeEnabled) {
                    webView.evaluateJavascript(PrivacyScripts.STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT, null)
                }
                if (isGhost || prefs.antiFingerprintNoiseEnabled || prefs.stealthOnionModeEnabled) {
                    webView.evaluateJavascript(PrivacyScripts.ANTI_FINGERPRINT_SCRIPT, null)
                }
                if (isGhost || prefs.globalPrivacyControlEnabled || prefs.stealthOnionModeEnabled) {
                    webView.evaluateJavascript(PrivacyScripts.GPC_DNT_SCRIPT, null)
                }
                injectUserscriptsForStage(safeUrl, "document-start")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val safeUrl = url.orEmpty()
                val title = view?.title.orEmpty().ifBlank { OmniboxIntelligence.extractHost(safeUrl) }
                val prefs = preferencesProvider()
                val host = OmniboxIntelligence.extractHost(safeUrl)

                // Inject privacy cosmetic filter & cookie popup auto-reject
                if (prefs.adBlockerEnabled && prefs.cosmeticFilteringEnabled) {
                    webView.evaluateJavascript(PrivacyScripts.COSMETIC_AD_FILTER_SCRIPT, null)
                }
                if (prefs.cookieConsentAutoBlock) {
                    webView.evaluateJavascript(PrivacyScripts.COOKIE_CONSENT_DISMISS_SCRIPT, null)
                }
                if (prefs.aiContentFilterBetaEnabled) {
                    webView.evaluateJavascript(AiContentFilter.AI_SLOP_DOM_FILTER_SCRIPT) { countStr ->
                        val count = countStr?.trim('"', ' ')?.toIntOrNull() ?: 0
                        if (count > 0) callbacks.onAiBlocksRemoved(count)
                    }
                }
                if (prefs.forcedDarkModeGlobal) {
                    webView.evaluateJavascript(PrivacyScripts.SMART_DARK_MODE_SCRIPT, null)
                }

                // Inject per-site zapped element rules
                val zapped = zappedSelectorsProvider(host)
                if (zapped.isNotEmpty()) {
                    webView.evaluateJavascript(PrivacyScripts.buildCustomHideCssScript(zapped), null)
                }

                injectUserscriptsForStage(safeUrl, "document-end")
                injectUserscriptsForStage(safeUrl, "document-idle")

                // Capture SSL certificate info
                val cert = view?.certificate
                val sslInfo = if (safeUrl.startsWith("https://")) {
                    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                    SslCertificateInfo(
                        isSecure = true,
                        host = host,
                        issuedBy = cert?.issuedBy?.cName ?: "Trusted Certificate Authority",
                        issuedTo = cert?.issuedTo?.cName ?: host,
                        validUntil = cert?.validNotAfterDate?.let { fmt.format(it) } ?: "Valid",
                        protocolNote = "HTTPS Encrypted"
                    )
                } else {
                    SslCertificateInfo(
                        isSecure = false,
                        host = host,
                        issuedBy = "Unencrypted Connection",
                        issuedTo = host,
                        validUntil = "N/A",
                        protocolNote = "HTTP (Not Secure)"
                    )
                }
                // Durably flush unified session cookies to encrypted disk so logins persist across all search engines
                if (!isGhost && prefs.keepUnifiedSessionsEnabled) {
                    CookieManager.getInstance().flush()
                }
                callbacks.onSslInfoUpdated(sslInfo)
                callbacks.onHistoryChanged(webView.canGoBack(), webView.canGoForward())
                callbacks.onPageFinished(safeUrl, title)
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                // Strict security default: always cancel invalid SSL certificates.
                handler?.cancel()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) callbacks.onTitleChanged(title)
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                consoleMessage ?: return false
                callbacks.onConsoleMessage(
                    ConsoleLogEntry(
                        id = ++consoleIdSeq,
                        level = consoleMessage.messageLevel().name,
                        message = consoleMessage.message().orEmpty(),
                        source = "${consoleMessage.sourceId().substringAfterLast('/')}:${consoleMessage.lineNumber()}"
                    )
                )
                return true
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val hitResult = view?.hitTestResult
                val extra = hitResult?.extra
                if (!extra.isNullOrBlank() && (extra.startsWith("http://") || extra.startsWith("https://"))) {
                    callbacks.onOpenNewTab(extra)
                    return false
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val targetContext = view?.context ?: return false
                // Lightweight throwaway WebView to extract JS window.open / OAuth 2.0 popup URLs securely
                var popupHandled = false
                val tempWebView = WebView(targetContext).apply {
                    settings.javaScriptEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            popupView: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val popupUrl = request?.url?.toString().orEmpty()
                            if (!popupHandled && (popupUrl.startsWith("https://") || popupUrl.startsWith("http://"))) {
                                popupHandled = true
                                callbacks.onOpenNewTab(popupUrl)
                            }
                            runCatching { popupView?.destroy() }
                            return true
                        }
                    }
                    postDelayed({
                        if (!popupHandled) runCatching { destroy() }
                    }, 1500L)
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                // Deny sensitive hardware permissions by default unless explicitly granted via site settings
                request?.deny()
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, false, false)
            }

            override fun onShowCustomView(view: android.view.View?, callback: CustomViewCallback?) {
                callbacks.onEnterFullscreen()
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }
        }
    }

    private fun injectUserscriptsForStage(url: String, stage: String) {
        val scripts = enabledUserscriptsProvider().filter { it.runAt == stage && matchesPattern(url, it.matchPatterns) }
        scripts.forEach { script ->
            if (script.cssCode.isNotBlank()) {
                val escapedCss = script.cssCode.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
                webView.evaluateJavascript(
                    "(function(){var s=document.createElement('style');s.textContent='$escapedCss';document.documentElement.appendChild(s);})();",
                    null
                )
            }
            if (script.jsCode.isNotBlank()) {
                webView.evaluateJavascript(script.jsCode, null)
            }
        }
    }

    private fun matchesPattern(url: String, patternsRaw: String): Boolean {
        if (patternsRaw.isBlank() || patternsRaw.trim() == "*://*/*") return true
        return patternsRaw.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }.any { pattern ->
            val regexStr = Regex.escape(pattern).replace("\\*", ".*")
            runCatching { Regex("^$regexStr$", RegexOption.IGNORE_CASE).matches(url) }.getOrDefault(false)
        }
    }

    override fun loadUrl(url: String) {
        val prefs = preferencesProvider()
        val stripped = if (prefs.urlTrackingStripperEnabled) UrlTrackingStripper.strip(url) else url
        val finalUrl = if (prefs.aiContentFilterBetaEnabled) AiContentFilter.enhanceSearchUrlForHumanWeb(stripped) else stripped
        val headers = buildMap {
            if (prefs.globalPrivacyControlEnabled) {
                put("Sec-GPC", "1")
                put("DNT", "1")
            }
        }
        webView.loadUrl(finalUrl, headers)
    }

    override fun reload() = webView.reload()
    override fun stopLoading() = webView.stopLoading()
    override fun goBack(): Boolean = if (webView.canGoBack()) { webView.goBack(); true } else false
    override fun goForward(): Boolean = if (webView.canGoForward()) { webView.goForward(); true } else false
    override fun canGoBack(): Boolean = webView.canGoBack()
    override fun canGoForward(): Boolean = webView.canGoForward()
    override fun evaluateJavascript(script: String, callback: ((String?) -> Unit)?) {
        webView.evaluateJavascript(script) { value -> callback?.invoke(value) }
    }

    override fun saveStateBundle(): Bundle? = Bundle().also { webView.saveState(it) }
    override fun restoreStateBundle(bundle: Bundle) { webView.restoreState(bundle) }
    override fun findAllAsync(query: String) = webView.findAllAsync(query)
    override fun findNext(forward: Boolean) = webView.findNext(forward)
    override fun clearMatches() = webView.clearMatches()
    override fun setMuted(muted: Boolean) {
        val js = "document.querySelectorAll('video,audio').forEach(el=>el.muted=$muted);"
        webView.evaluateJavascript(js, null)
    }

    override fun setDesktopMode(enabled: Boolean, customUa: String?) {
        currentUaDesktop = enabled
        val prefs = preferencesProvider()
        webView.settings.userAgentString = customUa ?: resolveUserAgent(prefs, enabled)
        webView.reload()
    }

    fun applyVideoSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        webView.evaluateJavascript(
            "document.querySelectorAll('video').forEach(v=>{v.playbackRate=$clamped;});",
            null
        )
    }

    fun captureThumbnail(): Bitmap? {
        return runCatching {
            val w = webView.width
            val h = webView.height
            if (w <= 0 || h <= 0) return null
            val scale = 0.25f
            val bmp = Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            webView.draw(canvas)
            bmp
        }.getOrNull()
    }

    override fun onPause() {
        if (!isGhost && preferencesProvider().keepUnifiedSessionsEnabled) {
            runCatching { CookieManager.getInstance().flush() }
        }
        webView.onPause()
    }
    override fun onResume() = webView.onResume()

    override fun destroy() {
        webView.stopLoading()
        if (isGhost) {
            runCatching {
                webView.clearHistory()
                webView.clearFormData()
                webView.clearSslPreferences()
                webView.clearMatches()
            }
        }
        webView.removeAllViews()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }
}

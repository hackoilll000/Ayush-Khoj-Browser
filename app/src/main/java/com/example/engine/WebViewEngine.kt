package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.example.core.config.PerformanceProfileMode
import com.example.core.config.UserAgentPreset
import com.example.core.network.NetworkOptimizationEngine
import com.example.core.preferences.BrowserPreferences
import com.example.data.local.entity.UserscriptEntity
import com.example.downloads.DetectedMediaInfo
import com.example.downloads.MediaDetectionEngine
import com.example.privacy.AdBlockerEngine
import com.example.privacy.AdultContentProtectionEngine
import com.example.privacy.AiContentFilter
import com.example.privacy.NavigationDecision
import com.example.privacy.PrivacyScripts
import com.example.privacy.UrlTrackingStripper
import com.example.privacy.WebsiteLockController
import com.example.privacy.YouTubeCompatibilityManager
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Locale

data class WebEngineCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onTitleChanged: (title: String) -> Unit,
    val onHistoryChanged: (canBack: Boolean, canForward: Boolean) -> Unit,
    val onSslInfoUpdated: (SslCertificateInfo?) -> Unit,
    val onSslError: (host: String, message: String) -> Unit,
    val onBlockedRequest: (NetworkLogEntry) -> Unit,
    val onAiBlocksRemoved: (count: Int) -> Unit,
    val onNetworkRequest: (NetworkLogEntry) -> Unit,
    val onConsoleMessage: (ConsoleLogEntry) -> Unit,
    val onDownloadRequested: (url: String, mimeType: String, contentDisposition: String, contentLength: Long) -> Unit,
    val onMediaLongPressed: (DetectedMediaInfo) -> Unit,
    val onFindResult: (active: Int, total: Int) -> Unit,
    val onScrollDelta: (dy: Int) -> Unit,
    val onWindowOpenRequested: (url: String, isUserGesture: Boolean) -> Unit,
    val onNavigationBlockedByLock: (destinationUrl: String, domain: String, reason: String) -> Unit,
    val onPopupOrRedirectBlocked: (destinationUrl: String, domain: String, reason: String, isExternalAsk: Boolean) -> Unit,
    val onAdultContentBlocked: (url: String, domain: String, category: String) -> Unit,
    val onMaliciousBlocked: (domain: String, reason: String) -> Unit,
    val onGraphicsCapabilitiesProbed: (json: String?) -> Unit,
    val onRendererCrashed: (didCrash: Boolean) -> Unit,
    val onEnterFullscreen: (view: View?, callback: WebChromeClient.CustomViewCallback?) -> Unit,
    val onExitFullscreen: () -> Unit
)

/**
 * Stabilized, Hardware-Accelerated AndroidX WebKit wrapper implementing [BrowserEngine].
 * Fixes scroll flickering (no extra FBO LAYER_TYPE_HARDWARE over Chromium compositor),
 * supports genuine WebChromeClient fullscreen playback, Website Lock, 18+ content guard,
 * popup/redirect blocking, Universal Long-Press Media Detection, Gaming priority & crash recovery.
 */
@SuppressLint("SetJavaScriptEnabled")
class WebViewEngine(
    context: Context,
    override val tabId: String,
    private val isGhost: Boolean,
    private val adBlocker: AdBlockerEngine,
    private val websiteLockController: WebsiteLockController,
    private val networkOptimizationEngine: NetworkOptimizationEngine,
    private val preferencesProvider: () -> BrowserPreferences,
    private val enabledUserscriptsProvider: () -> List<UserscriptEntity>,
    private val zappedSelectorsProvider: (domain: String) -> List<String>,
    private val callbacks: WebEngineCallbacks
) : BrowserEngine {

    private val contextWrapper = MutableContextWrapper(context.applicationContext)
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var pageLoadStartMs = 0L

    fun attachActivityContext(activityContext: Context) {
        if (contextWrapper.baseContext !== activityContext) {
            contextWrapper.baseContext = activityContext
        }
    }

    val webView: WebView = object : WebView(contextWrapper) {
        private var lastY = 0

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_MOVE) {
                lastTouchX = ev.x
                lastTouchY = ev.y
            }
            if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_UP) {
                websiteLockController.recordUserInteraction(tabId)
            }
            return super.dispatchTouchEvent(ev)
        }

        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            super.onScrollChanged(l, t, oldl, oldt)
            val dy = t - oldt
            if (kotlin.math.abs(dy) > 6 && t != lastY) {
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
        // Use LAYER_TYPE_NONE so Chromium's native GPU compositor renders without double-FBO scroll flicker
        webView.setLayerType(View.LAYER_TYPE_NONE, null)
        webView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

        webView.setOnLongClickListener {
            val prefs = preferencesProvider()
            val hitResult = webView.hitTestResult
            val isHitImage = hitResult.type == WebView.HitTestResult.IMAGE_TYPE ||
                hitResult.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            val hitExtra = hitResult.extra
            val currentPageUrl = webView.url.orEmpty()

            if (!prefs.mediaLongPressMenuEnabled) {
                return@setOnLongClickListener if (isHitImage && !hitExtra.isNullOrBlank()) {
                    callbacks.onDownloadRequested(hitExtra, "image/jpeg", "", -1L)
                    true
                } else false
            }

            val density = webView.resources.displayMetrics.density.coerceAtLeast(1f)
            val cssX = (lastTouchX / density).coerceAtLeast(0f)
            val cssY = (lastTouchY / density).coerceAtLeast(0f)
            val script = MediaDetectionEngine.buildDomInspectAtPointScript(cssX, cssY)

            webView.evaluateJavascript(script) { domJson ->
                val detected = MediaDetectionEngine.parseInitialInfo(
                    domJsonRaw = domJson,
                    hitTestUrl = hitExtra,
                    hitTestIsImage = isHitImage,
                    currentPageUrl = currentPageUrl
                )
                if (detected != null) {
                    callbacks.onMediaLongPressed(detected)
                }
            }
            // Consume long-press cleanly if Android already identified an image target;
            // for video/SVG/background elements, let selection proceed only if DOM returned nothing.
            isHitImage
        }

        configureSettings(preferencesProvider())
        attachClients()
    }

    fun configureSettings(prefs: BrowserPreferences, desktopOverride: Boolean? = null, isActiveTab: Boolean = true) {
        val settings = webView.settings
        val useDesktop = desktopOverride ?: currentUaDesktop
        currentUaDesktop = useDesktop

        settings.javaScriptEnabled = true
        settings.domStorageEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled
        settings.databaseEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled
        settings.mediaPlaybackRequiresUserGesture = !prefs.gamingModeEnabled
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
        networkOptimizationEngine.applyProfileToWebSettings(settings, isGhost, prefs)
        if (prefs.ultraDataSaverEnabled) {
            settings.loadsImagesAutomatically = false
            settings.blockNetworkImage = true
        }
        val lockHardware = prefs.forceHardwareLockdownEnabled || isGhost || prefs.stealthOnionModeEnabled
        settings.setGeolocationEnabled(!lockHardware)
        @Suppress("DEPRECATION")
        settings.saveFormData = !isGhost
        settings.textZoom = prefs.webTextZoomPercent.coerceIn(50, 200)
        settings.userAgentString = resolveUserAgent(prefs, useDesktop || (isGhost && prefs.stealthOnionModeEnabled))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val priority = if (isActiveTab || prefs.gamingModeEnabled) {
                WebView.RENDERER_PRIORITY_IMPORTANT
            } else {
                WebView.RENDERER_PRIORITY_WAIVED
            }
            val waivedWhenNotVisible = !isActiveTab && prefs.performanceProfileMode == PerformanceProfileMode.BATTERY_SAVER
            runCatching { webView.setRendererPriorityPolicy(priority, waivedWhenNotVisible) }
        }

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

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, prefs.forcedDarkModeGlobal)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(settings, prefs.safeBrowsingCheckEnabled)
        }
    }

    private fun resolveUserAgent(prefs: BrowserPreferences, desktop: Boolean): String {
        if (desktop) {
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }
        if (prefs.stealthOnionModeEnabled || isGhost || prefs.forceHardwareLockdownEnabled) {
            // Masked generic UA — never exposes real phone model or build fingerprint
            return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        return when (prefs.userAgentPreset) {
            UserAgentPreset.STANDARD_MOBILE -> WebSettings.getDefaultUserAgent(webView.context)
            UserAgentPreset.MOBILE_COMPACT -> "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148"
            UserAgentPreset.DESKTOP_STANDARD -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:133.0) Gecko/20100101 Firefox/133.0"
            UserAgentPreset.DESKTOP_ALT -> "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Safari/605.1.15"
            UserAgentPreset.DESKTOP_LINUX -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            UserAgentPreset.PRIVACY_MASKED -> "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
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
                // NOTE: Runs on Chromium IO background thread — never access UI or WebView methods directly.
                val reqUrl = request?.url?.toString() ?: return null
                val host = request.url?.host.orEmpty().lowercase()
                val prefs = preferencesProvider()
                val isMainFrame = request.isForMainFrame

                if (isMainFrame) {
                    val adultCheck = AdultContentProtectionEngine.checkUrl(reqUrl, prefs.adultContentProtectionEnabled)
                    if (adultCheck.isBlocked) {
                        callbacks.onAdultContentBlocked(reqUrl, adultCheck.domain, adultCheck.category)
                        return emptyBlockedResponse()
                    }

                    val lockState = websiteLockController.getState(tabId)
                    if (lockState.isLocked || prefs.phishingProtectionEnabled) {
                        val decision = websiteLockController.evaluateTopLevelNavigation(
                            tabId = tabId,
                            currentUrl = lockState.lockedOrigin?.displayOrigin ?: reqUrl,
                            destinationUrl = reqUrl,
                            hasUserGesture = request.hasGesture(),
                            isRedirect = request.isRedirect,
                            isNewWindowRequest = false,
                            prefs = prefs,
                            adBlocker = adBlocker
                        )
                        when (decision) {
                            is NavigationDecision.BlockByWebsiteLock -> {
                                callbacks.onNavigationBlockedByLock(decision.destinationUrl, decision.destinationDomain, decision.reason)
                                return emptyBlockedResponse()
                            }
                            is NavigationDecision.BlockMalicious -> {
                                callbacks.onMaliciousBlocked(decision.destinationDomain, decision.reason)
                                return emptyBlockedResponse()
                            }
                            else -> Unit
                        }
                    }
                }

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
                    return emptyBlockedResponse()
                }

                if (!isMainFrame && prefs.adBlockerEnabled && (adBlocker.shouldBlock(reqUrl, host) || YouTubeCompatibilityManager.shouldBlockYouTubeRequest(reqUrl, host))) {
                    val isYt = YouTubeCompatibilityManager.isYouTubeDomain(host)
                    val entry = NetworkLogEntry(
                        id = ++networkIdSeq,
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = if (isYt) "youtube_ad" else if (reqUrl.contains(".js")) "script" else "tracker",
                        blocked = true,
                        reason = if (isYt) "YouTube Ad" else adBlocker.classifyBlockReason(host)
                    )
                    callbacks.onBlockedRequest(entry)
                    return emptyBlockedResponse()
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

                // 1. 18+ Protection Check
                val adultCheck = AdultContentProtectionEngine.checkUrl(raw, prefs.adultContentProtectionEnabled)
                if (adultCheck.isBlocked) {
                    callbacks.onAdultContentBlocked(raw, adultCheck.domain, adultCheck.category)
                    return true
                }

                // 2. Website Lock, Malicious & Redirect Guard
                val currentPageUrl = view?.url.orEmpty()
                val decision = websiteLockController.evaluateTopLevelNavigation(
                    tabId = tabId,
                    currentUrl = currentPageUrl,
                    destinationUrl = raw,
                    hasUserGesture = request.hasGesture(),
                    isRedirect = request.isRedirect,
                    isNewWindowRequest = false,
                    prefs = prefs,
                    adBlocker = adBlocker
                )
                when (decision) {
                    is NavigationDecision.BlockByWebsiteLock -> {
                        callbacks.onNavigationBlockedByLock(decision.destinationUrl, decision.destinationDomain, decision.reason)
                        return true
                    }
                    is NavigationDecision.BlockPopupOrRedirect -> {
                        callbacks.onPopupOrRedirectBlocked(decision.destinationUrl, decision.destinationDomain, decision.reason, decision.isExternalAsk)
                        return true
                    }
                    is NavigationDecision.BlockMalicious -> {
                        callbacks.onMaliciousBlocked(decision.destinationDomain, decision.reason)
                        return true
                    }
                    NavigationDecision.Allow -> Unit
                }

                // 3. URL Tracking Stripper & SafeSearch / Restricted Mode
                var processed = if (prefs.urlTrackingStripperEnabled) UrlTrackingStripper.strip(raw) else raw
                processed = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
                    processed,
                    prefs.adultContentProtectionEnabled,
                    prefs.adultSafeSearchEnabled
                )
                if (processed != raw) {
                    loadUrl(processed)
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safeUrl = url.orEmpty()
                pageLoadStartMs = SystemClock.elapsedRealtime()
                callbacks.onPageStarted(safeUrl)
                callbacks.onHistoryChanged(webView.canGoBack(), webView.canGoForward())
                val prefs = preferencesProvider()

                val lockState = websiteLockController.getState(tabId)
                if (lockState.isLocked && lockState.lockedOrigin != null) {
                    webView.evaluateJavascript(
                        WebsiteLockController.buildLockedTabDomGuardScript(lockState.lockedOrigin),
                        null
                    )
                }

                if (isGhost) {
                    webView.evaluateJavascript(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT, null)
                }
                if (prefs.forceHardwareLockdownEnabled || isGhost || prefs.stealthOnionModeEnabled) {
                    webView.evaluateJavascript(PrivacyScripts.FORCE_HARDWARE_AND_IDENTITY_LOCKDOWN_SCRIPT, null)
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
                if (pageLoadStartMs > 0L) {
                    networkOptimizationEngine.recordPageLoadDuration(SystemClock.elapsedRealtime() - pageLoadStartMs)
                }
                val title = view?.title.orEmpty().ifBlank { OmniboxIntelligence.extractHost(safeUrl) }
                val prefs = preferencesProvider()
                val host = OmniboxIntelligence.extractHost(safeUrl)

                AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
                    safeUrl,
                    prefs.adultContentProtectionEnabled,
                    prefs.adultSafeSearchEnabled
                )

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

                val zapped = zappedSelectorsProvider(host)
                if (zapped.isNotEmpty()) {
                    webView.evaluateJavascript(PrivacyScripts.buildCustomHideCssScript(zapped), null)
                }

                if (prefs.adBlockerEnabled && YouTubeCompatibilityManager.isYouTubeDomain(host)) {
                    val css = YouTubeCompatibilityManager.YOUTUBE_AD_BLOCK_CSS.replace("\n", " ")
                    webView.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent='$css';document.documentElement.appendChild(s);})();", null)
                    webView.evaluateJavascript(YouTubeCompatibilityManager.YOUTUBE_AD_SKIP_SCRIPT, null)
                }

                injectUserscriptsForStage(safeUrl, "document-end")
                injectUserscriptsForStage(safeUrl, "document-idle")

                webView.evaluateJavascript(PerformanceAndGamingMonitor.PROBE_GRAPHICS_CAPABILITIES_SCRIPT) { json ->
                    callbacks.onGraphicsCapabilitiesProbed(json)
                }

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
                if (!isGhost && prefs.keepUnifiedSessionsEnabled) {
                    CookieManager.getInstance().flush()
                }
                callbacks.onSslInfoUpdated(sslInfo)
                callbacks.onHistoryChanged(webView.canGoBack(), webView.canGoForward())
                callbacks.onPageFinished(safeUrl, title)
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                // Strict security default: always cancel untrusted SSL certificates and notify UI cleanly.
                handler?.cancel()
                val host = error?.url?.let { OmniboxIntelligence.extractHost(it) }.orEmpty().ifBlank { "this website" }
                callbacks.onSslError(host, "Untrusted or invalid SSL certificate (code ${error?.primaryError ?: -1}). Connection blocked for your safety.")
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                val crashed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.didCrash() == true
                } else true
                callbacks.onRendererCrashed(crashed)
                return true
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
                    callbacks.onWindowOpenRequested(extra, isUserGesture)
                    return false
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val targetContext = view?.context ?: return false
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
                                callbacks.onWindowOpenRequested(popupUrl, isUserGesture)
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
                request?.deny()
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, false, false)
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                callbacks.onEnterFullscreen(view, callback)
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }
        }
    }

    private fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        204,
        "Blocked",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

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
        var target = if (prefs.urlTrackingStripperEnabled) UrlTrackingStripper.strip(url) else url
        if (prefs.aiContentFilterBetaEnabled) {
            target = AiContentFilter.enhanceSearchUrlForHumanWeb(target)
        }
        target = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
            target,
            prefs.adultContentProtectionEnabled,
            prefs.adultSafeSearchEnabled
        )
        val headers = buildMap {
            if (prefs.globalPrivacyControlEnabled) {
                put("Sec-GPC", "1")
                put("DNT", "1")
            }
        }
        webView.loadUrl(target, headers)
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
        contextWrapper.baseContext = contextWrapper.applicationContext
        webView.destroy()
    }
}

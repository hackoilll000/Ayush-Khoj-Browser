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
import androidx.core.graphics.createBitmap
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
import java.util.concurrent.atomic.AtomicLong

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
    val onMaliciousBlocked: (url: String, domain: String, reason: String, isDangerousDownload: Boolean, mimeType: String) -> Unit,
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
    private val callbacks: WebEngineCallbacks,
    private val shouldLogNetwork: () -> Boolean = { true },
    private val isLowRamDevice: Boolean = false
) : BrowserEngine {

    companion object {
        @Volatile
        private var cachedDefaultUserAgent: String? = null
    }

    private val appContext: Context = context.applicationContext ?: context
    private val contextWrapper = MutableContextWrapper(context)
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var pageLoadStartMs = 0L

    @Volatile
    private var isDestroyed = false

    @Volatile
    private var lastRedirectRewriteUrl: String? = null

    @Volatile
    private var hasProbedGraphics = false

    private var lastSettingsHash: Int = 0
    private var lastAppliedIsActive: Boolean? = null

    fun isEngineDestroyed(): Boolean = isDestroyed

    private fun containsWrapperCycle(candidate: Context): Boolean {
        var current: Context? = candidate
        var depth = 0
        while (current != null && depth < 32) {
            if (current === contextWrapper) return true
            current = if (current is android.content.ContextWrapper) current.baseContext else null
            depth++
        }
        return false
    }

    private fun unwrapActivity(context: Context): android.app.Activity? {
        var current: Context? = context
        var depth = 0
        while (current != null && depth < 32) {
            if (current is android.app.Activity) return current
            current = if (current is android.content.ContextWrapper) current.baseContext else null
            depth++
        }
        return null
    }

    fun attachActivityContext(activityContext: Context) {
        if (isDestroyed) return
        // Never allow assigning contextWrapper to itself or any wrapper containing it (prevents fatal StackOverflowError)
        if (containsWrapperCycle(activityContext)) return
        val incomingAct = unwrapActivity(activityContext)
        if (incomingAct != null && (incomingAct.isFinishing || incomingAct.isDestroyed)) return
        // Do not replace a live Activity context with a non-Activity Context
        val currentAct = contextWrapper.baseContext?.let { unwrapActivity(it) }
        if (incomingAct == null && currentAct != null && !currentAct.isFinishing && !currentAct.isDestroyed) return
        val target = incomingAct ?: activityContext
        if (contextWrapper.baseContext !== target) {
            runCatching { contextWrapper.baseContext = target }
        }
    }

    val webView: WebView = object : WebView(contextWrapper) {
        private var lastY = 0

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (isDestroyed) return false
            return runCatching {
                if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_MOVE) {
                    lastTouchX = ev.x
                    lastTouchY = ev.y
                }
                if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_UP) {
                    websiteLockController.recordUserInteraction(tabId)
                }
                super.dispatchTouchEvent(ev)
            }.getOrDefault(false)
        }

        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            runCatching {
                super.onScrollChanged(l, t, oldl, oldt)
                if (isDestroyed) return@runCatching
                val dy = t - oldt
                if (kotlin.math.abs(dy) > 6 && t != lastY) {
                    lastY = t
                    callbacks.onScrollDelta(dy)
                }
            }
        }
    }

    private val consoleIdSeq = AtomicLong(0L)
    private val networkIdSeq = AtomicLong(0L)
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
            if (isDestroyed) return@setOnLongClickListener false
            runCatching {
                val prefs = preferencesProvider()
                val hitResult = webView.hitTestResult
                val isHitImage = hitResult.type == WebView.HitTestResult.IMAGE_TYPE ||
                    hitResult.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                val hitExtra = hitResult.extra
                val currentPageUrl = webView.url.orEmpty()

                if (!prefs.mediaLongPressMenuEnabled) {
                    return@runCatching if (isHitImage && !hitExtra.isNullOrBlank()) {
                        callbacks.onDownloadRequested(hitExtra, "image/jpeg", "", -1L)
                        true
                    } else false
                }

                val density = webView.resources.displayMetrics.density.coerceAtLeast(1f)
                val cssX = (lastTouchX / density).coerceAtLeast(0f)
                val cssY = (lastTouchY / density).coerceAtLeast(0f)
                val script = MediaDetectionEngine.buildDomInspectAtPointScript(cssX, cssY)

                evaluateJavascript(script) { domJson ->
                    val detected = runCatching {
                        MediaDetectionEngine.parseInitialInfo(
                            domJsonRaw = domJson,
                            hitTestUrl = hitExtra,
                            hitTestIsImage = isHitImage,
                            currentPageUrl = currentPageUrl
                        )
                    }.getOrNull()
                    if (detected != null) {
                        callbacks.onMediaLongPressed(detected)
                    }
                }
                // Consume long-press cleanly if Android already identified an image target;
                // for video/SVG/background elements, let selection proceed only if DOM returned nothing.
                isHitImage
            }.getOrDefault(false)
        }

        configureSettings(preferencesProvider())
        attachClients()
    }

    fun configureSettings(prefs: BrowserPreferences, desktopOverride: Boolean? = null, isActiveTab: Boolean = true) {
        if (isDestroyed) return
        val useDesktop = desktopOverride ?: currentUaDesktop
        var configHash = useDesktop.hashCode()
        configHash = 31 * configHash + prefs.keepUnifiedSessionsEnabled.hashCode()
        configHash = 31 * configHash + prefs.gamingModeEnabled.hashCode()
        configHash = 31 * configHash + prefs.httpsOnlyMode.hashCode()
        configHash = 31 * configHash + prefs.networkProfileMode.hashCode()
        configHash = 31 * configHash + prefs.ultraDataSaverEnabled.hashCode()
        configHash = 31 * configHash + prefs.forceHardwareLockdownEnabled.hashCode()
        configHash = 31 * configHash + prefs.stealthOnionModeEnabled.hashCode()
        configHash = 31 * configHash + prefs.webTextZoomPercent
        configHash = 31 * configHash + prefs.userAgentPreset.hashCode()
        configHash = 31 * configHash + prefs.customUserAgent.hashCode()
        configHash = 31 * configHash + prefs.performanceProfileMode.hashCode()
        configHash = 31 * configHash + prefs.blockThirdPartyCookies.hashCode()
        configHash = 31 * configHash + prefs.smartOAuthCookiesEnabled.hashCode()
        configHash = 31 * configHash + prefs.forcedDarkModeGlobal.hashCode()
        configHash = 31 * configHash + prefs.safeBrowsingCheckEnabled.hashCode()

        if (configHash == lastSettingsHash && lastAppliedIsActive == isActiveTab) {
            return
        }
        lastSettingsHash = configHash
        lastAppliedIsActive = isActiveTab

        val settings = runCatching { webView.settings }.getOrNull() ?: return
        currentUaDesktop = useDesktop

        runCatching { settings.javaScriptEnabled = true }
        runCatching { settings.domStorageEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled }
        @Suppress("DEPRECATION")
        runCatching { settings.databaseEnabled = !isGhost && prefs.keepUnifiedSessionsEnabled }
        runCatching { settings.mediaPlaybackRequiresUserGesture = !prefs.gamingModeEnabled }
        runCatching { settings.builtInZoomControls = true }
        runCatching { settings.displayZoomControls = false }
        runCatching { settings.setSupportZoom(true) }
        runCatching { settings.useWideViewPort = true }
        runCatching { settings.loadWithOverviewMode = true }
        runCatching { settings.setSupportMultipleWindows(true) }
        runCatching { settings.javaScriptCanOpenWindowsAutomatically = false }
        runCatching { settings.allowFileAccess = false }
        runCatching { settings.allowContentAccess = false }
        runCatching {
            settings.mixedContentMode = if (prefs.httpsOnlyMode) {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
        }
        runCatching { networkOptimizationEngine.applyProfileToWebSettings(settings, isGhost, prefs) }
        if (prefs.ultraDataSaverEnabled) {
            runCatching {
                settings.loadsImagesAutomatically = false
                settings.blockNetworkImage = true
            }
        }
        val lockHardware = prefs.forceHardwareLockdownEnabled || isGhost || prefs.stealthOnionModeEnabled
        @Suppress("DEPRECATION")
        runCatching { settings.setGeolocationEnabled(!lockHardware) }
        @Suppress("DEPRECATION")
        runCatching { settings.saveFormData = !isGhost }
        runCatching { settings.textZoom = prefs.webTextZoomPercent.coerceIn(50, 200) }
        runCatching {
            val targetUa = resolveUserAgent(prefs, useDesktop || (isGhost && prefs.stealthOnionModeEnabled))
            if (settings.userAgentString != targetUa) {
                settings.userAgentString = targetUa
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val priority = if (isActiveTab || prefs.gamingModeEnabled) {
                WebView.RENDERER_PRIORITY_IMPORTANT
            } else {
                WebView.RENDERER_PRIORITY_WAIVED
            }
            val waivedWhenNotVisible = !isActiveTab && prefs.performanceProfileMode == PerformanceProfileMode.BATTERY_SAVER
            runCatching { webView.setRendererPriorityPolicy(priority, waivedWhenNotVisible) }
        }

        runCatching {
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
        }

        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, prefs.forcedDarkModeGlobal)
            }
        }
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
                WebSettingsCompat.setSafeBrowsingEnabled(settings, prefs.safeBrowsingCheckEnabled)
            }
        }
    }

    private fun resolveUserAgent(prefs: BrowserPreferences, desktop: Boolean): String {
        val fallbackMobileUa = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val defaultUa = cachedDefaultUserAgent ?: runCatching {
            WebSettings.getDefaultUserAgent(appContext)
        }.getOrDefault(fallbackMobileUa).also { cachedDefaultUserAgent = it }
        if (desktop) {
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }
        if (prefs.stealthOnionModeEnabled || isGhost || prefs.forceHardwareLockdownEnabled) {
            // Masked generic UA — never exposes real phone model or build fingerprint
            return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        return when (prefs.userAgentPreset) {
            UserAgentPreset.STANDARD_MOBILE -> defaultUa
            UserAgentPreset.MOBILE_COMPACT -> "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148"
            UserAgentPreset.DESKTOP_STANDARD -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:133.0) Gecko/20100101 Firefox/133.0"
            UserAgentPreset.DESKTOP_ALT -> "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Safari/605.1.15"
            UserAgentPreset.DESKTOP_LINUX -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            UserAgentPreset.PRIVACY_MASKED -> "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            UserAgentPreset.CUSTOM -> prefs.customUserAgent.ifBlank { defaultUa }
            UserAgentPreset.DEFAULT -> defaultUa
        }
    }

    private fun attachClients() {
        webView.setFindListener { activeOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                callbacks.onFindResult(if (numberOfMatches > 0) activeOrdinal + 1 else 0, numberOfMatches)
            }
        }

        webView.setDownloadListener(DownloadListener { url, _, contentDisposition, mimeType, contentLength ->
            if (isDestroyed) return@DownloadListener
            runCatching {
                val safeUrl = url.orEmpty()
                if (safeUrl.isBlank()) return@runCatching
                val prefs = preferencesProvider()
                val safeMime = mimeType.orEmpty()
                val safeDisp = contentDisposition.orEmpty()
                if (prefs.phishingProtectionEnabled) {
                    val downloadThreat = com.example.privacy.ThreatShieldEngine.assessDownloadRequest(
                        url = safeUrl,
                        mimeType = safeMime,
                        contentDisposition = safeDisp,
                        adBlocker = adBlocker
                    )
                    if (downloadThreat != null) {
                        val resolvedMime = com.example.privacy.ThreatShieldEngine.inferMimeTypeForUrl(safeUrl, safeMime)
                        webView.post { runCatching { webView.stopLoading() } }
                        callbacks.onMaliciousBlocked(safeUrl, downloadThreat.host, downloadThreat.reason, true, resolvedMime)
                        return@runCatching
                    }
                }
                callbacks.onDownloadRequested(safeUrl, safeMime, safeDisp, contentLength)
            }
        })

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? = runCatching {
                // NOTE: Runs on Chromium IO background thread — never access UI or WebView methods directly.
                if (isDestroyed) return@runCatching null
                val reqUrl = request?.url?.toString() ?: return@runCatching null
                val host = request.url?.host.orEmpty().lowercase()
                val prefs = preferencesProvider()
                val isMainFrame = request.isForMainFrame

                if (isMainFrame) {
                    val adultCheck = AdultContentProtectionEngine.checkUrl(reqUrl, prefs.adultContentProtectionEnabled)
                    if (adultCheck.isBlocked) {
                        callbacks.onAdultContentBlocked(reqUrl, adultCheck.domain, adultCheck.category)
                        return@runCatching emptyBlockedResponse()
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
                                return@runCatching emptyBlockedResponse()
                            }
                            is NavigationDecision.BlockMalicious -> {
                                val resolvedMime = if (decision.isDangerousDownload) {
                                    com.example.privacy.ThreatShieldEngine.inferMimeTypeForUrl(decision.destinationUrl)
                                } else ""
                                view?.post { runCatching { view.stopLoading() } }
                                callbacks.onMaliciousBlocked(
                                    decision.destinationUrl,
                                    decision.destinationDomain,
                                    decision.reason,
                                    decision.isDangerousDownload,
                                    resolvedMime
                                )
                                return@runCatching emptyBlockedResponse()
                            }
                            else -> Unit
                        }
                    }
                }

                if (!isMainFrame && prefs.aiContentFilterBetaEnabled && AiContentFilter.isSuspectedAiSlopDomain(host)) {
                    val entry = NetworkLogEntry(
                        id = networkIdSeq.incrementAndGet(),
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = "ai_filter",
                        blocked = true,
                        reason = "AI Filter (Beta)"
                    )
                    callbacks.onBlockedRequest(entry)
                    callbacks.onAiBlocksRemoved(1)
                    return@runCatching emptyBlockedResponse()
                }

                if (!isMainFrame && prefs.adBlockerEnabled && (adBlocker.shouldBlock(reqUrl, host) || YouTubeCompatibilityManager.shouldBlockYouTubeRequest(reqUrl, host))) {
                    val isYt = YouTubeCompatibilityManager.isYouTubeDomain(host)
                    val entry = NetworkLogEntry(
                        id = networkIdSeq.incrementAndGet(),
                        url = reqUrl,
                        host = host,
                        method = request.method ?: "GET",
                        resourceType = if (isYt) "youtube_ad" else if (reqUrl.contains(".js")) "script" else "tracker",
                        blocked = true,
                        reason = if (isYt) "YouTube Ad" else adBlocker.classifyBlockReason(host)
                    )
                    callbacks.onBlockedRequest(entry)
                    return@runCatching emptyBlockedResponse()
                }

                if (shouldLogNetwork()) {
                    callbacks.onNetworkRequest(
                        NetworkLogEntry(
                            id = networkIdSeq.incrementAndGet(),
                            url = reqUrl,
                            host = host,
                            method = request.method ?: "GET",
                            resourceType = if (isMainFrame) "document" else "sub_resource",
                            blocked = false
                        )
                    )
                }
                null
            }.getOrNull()

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                if (isDestroyed) return true
                return runCatching {
                    val uri = request?.url ?: return@runCatching false
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "javascript" || scheme == "vbscript") return@runCatching true
                    if (scheme != "http" && scheme != "https" && scheme != "about") return@runCatching true

                    val prefs = preferencesProvider()
                    val raw = uri.toString()

                    // 1. 18+ Protection Check
                    val adultCheck = AdultContentProtectionEngine.checkUrl(raw, prefs.adultContentProtectionEnabled)
                    if (adultCheck.isBlocked) {
                        callbacks.onAdultContentBlocked(raw, adultCheck.domain, adultCheck.category)
                        return@runCatching true
                    }

                    // 2. Website Lock, Malicious & Redirect Guard
                    val currentPageUrl = runCatching { view?.url }.getOrNull().orEmpty()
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
                            return@runCatching true
                        }
                        is NavigationDecision.BlockPopupOrRedirect -> {
                            callbacks.onPopupOrRedirectBlocked(decision.destinationUrl, decision.destinationDomain, decision.reason, decision.isExternalAsk)
                            return@runCatching true
                        }
                        is NavigationDecision.BlockMalicious -> {
                            val resolvedMime = if (decision.isDangerousDownload) {
                                com.example.privacy.ThreatShieldEngine.inferMimeTypeForUrl(decision.destinationUrl)
                            } else ""
                            runCatching { view?.stopLoading() }
                            callbacks.onMaliciousBlocked(
                                decision.destinationUrl,
                                decision.destinationDomain,
                                decision.reason,
                                decision.isDangerousDownload,
                                resolvedMime
                            )
                            return@runCatching true
                        }
                        NavigationDecision.Allow -> Unit
                    }

                    // 3. URL Tracking Stripper & SafeSearch / Restricted Mode (loop-guarded)
                    var processed = if (prefs.urlTrackingStripperEnabled) UrlTrackingStripper.strip(raw) else raw
                    processed = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
                        processed,
                        prefs.adultContentProtectionEnabled,
                        prefs.adultSafeSearchEnabled,
                        isGhost = isGhost
                    )
                    if (processed != raw && processed != lastRedirectRewriteUrl) {
                        lastRedirectRewriteUrl = processed
                        loadUrl(processed)
                        return@runCatching true
                    }
                    lastRedirectRewriteUrl = null
                    false
                }.getOrDefault(false)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (isDestroyed) return
                runCatching {
                    val safeUrl = url.orEmpty()
                    pageLoadStartMs = SystemClock.elapsedRealtime()
                    callbacks.onPageStarted(safeUrl)
                    callbacks.onHistoryChanged(canGoBack(), canGoForward())
                    val prefs = preferencesProvider()

                    val lockState = websiteLockController.getState(tabId)
                    if (lockState.isLocked && lockState.lockedOrigin != null) {
                        safeEvalJs(WebsiteLockController.buildLockedTabDomGuardScript(lockState.lockedOrigin))
                    }

                    if (isGhost) {
                        safeEvalJs(PrivacyScripts.ZERO_TRACE_GHOST_SCRIPT)
                    }
                    if (prefs.forceHardwareLockdownEnabled || isGhost || prefs.stealthOnionModeEnabled) {
                        safeEvalJs(PrivacyScripts.FORCE_HARDWARE_AND_IDENTITY_LOCKDOWN_SCRIPT)
                    }
                    if (isGhost || prefs.stealthOnionModeEnabled) {
                        safeEvalJs(PrivacyScripts.STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT)
                    }
                    if (isGhost || prefs.antiFingerprintNoiseEnabled || prefs.stealthOnionModeEnabled) {
                        safeEvalJs(PrivacyScripts.ANTI_FINGERPRINT_SCRIPT)
                    }
                    if (isGhost || prefs.globalPrivacyControlEnabled || prefs.stealthOnionModeEnabled) {
                        safeEvalJs(PrivacyScripts.GPC_DNT_SCRIPT)
                    }
                    injectUserscriptsForStage(safeUrl, "document-start")
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (isDestroyed) return
                runCatching {
                    val safeUrl = url.orEmpty()
                    lastRedirectRewriteUrl = null
                    if (pageLoadStartMs > 0L) {
                        networkOptimizationEngine.recordPageLoadDuration(SystemClock.elapsedRealtime() - pageLoadStartMs)
                    }
                    val host = OmniboxIntelligence.extractHost(safeUrl)
                    val title = runCatching { view?.title }.getOrNull().orEmpty().ifBlank { host }
                    val prefs = preferencesProvider()

                    if (prefs.adBlockerEnabled && prefs.cosmeticFilteringEnabled) {
                        safeEvalJs(PrivacyScripts.COSMETIC_AD_FILTER_SCRIPT)
                    }
                    if (prefs.cookieConsentAutoBlock) {
                        safeEvalJs(PrivacyScripts.COOKIE_CONSENT_DISMISS_SCRIPT)
                    }
                    if (prefs.aiContentFilterBetaEnabled) {
                        evaluateJavascript(AiContentFilter.AI_SLOP_DOM_FILTER_SCRIPT) { countStr ->
                            val count = countStr?.trim('"', ' ')?.toIntOrNull() ?: 0
                            if (count > 0) callbacks.onAiBlocksRemoved(count)
                        }
                    }
                    if (prefs.forcedDarkModeGlobal) {
                        safeEvalJs(PrivacyScripts.SMART_DARK_MODE_SCRIPT)
                    }

                    val zapped = zappedSelectorsProvider(host)
                    if (zapped.isNotEmpty()) {
                        safeEvalJs(PrivacyScripts.buildCustomHideCssScript(zapped))
                    }

                    if (prefs.adBlockerEnabled && YouTubeCompatibilityManager.isYouTubeDomain(host)) {
                        val css = YouTubeCompatibilityManager.YOUTUBE_AD_BLOCK_CSS.replace("\n", " ")
                        safeEvalJs("(function(){try{var root=document.documentElement;if(root){var s=document.createElement('style');s.textContent='$css';root.appendChild(s);}}catch(e){}})();")
                        safeEvalJs(YouTubeCompatibilityManager.YOUTUBE_AD_SKIP_SCRIPT)
                    }

                    injectUserscriptsForStage(safeUrl, "document-end")
                    injectUserscriptsForStage(safeUrl, "document-idle")

                    val cert = runCatching { view?.certificate }.getOrNull()
                    val sslInfo = runCatching {
                        if (safeUrl.startsWith("https://")) {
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
                    }.getOrNull()
                    if (!isGhost && prefs.keepUnifiedSessionsEnabled) {
                        runCatching { CookieManager.getInstance().flush() }
                    }
                    callbacks.onSslInfoUpdated(sslInfo)
                    callbacks.onHistoryChanged(canGoBack(), canGoForward())
                    callbacks.onPageFinished(safeUrl, title)
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                runCatching {
                    // Strict security default: always cancel untrusted SSL certificates and notify UI cleanly.
                    handler?.cancel()
                    val host = error?.url?.let { OmniboxIntelligence.extractHost(it) }.orEmpty().ifBlank { "this website" }
                    callbacks.onSslError(host, "Untrusted or invalid SSL certificate (code ${error?.primaryError ?: -1}). Connection blocked for your safety.")
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                val crashed = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        detail?.didCrash() == true
                    } else true
                }.getOrDefault(true)
                runCatching { callbacks.onRendererCrashed(crashed) }
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (!isDestroyed) runCatching { callbacks.onProgressChanged(newProgress.coerceIn(0, 100)) }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!isDestroyed && !title.isNullOrBlank()) runCatching { callbacks.onTitleChanged(title) }
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                if (isDestroyed || consoleMessage == null) return false
                if (!shouldLogNetwork()) return true
                return runCatching {
                    val safeSource = consoleMessage.sourceId().orEmpty().substringAfterLast('/')
                    val safeLevel = consoleMessage.messageLevel()?.name ?: "LOG"
                    val safeMessage = consoleMessage.message().orEmpty()
                    callbacks.onConsoleMessage(
                        ConsoleLogEntry(
                            id = consoleIdSeq.incrementAndGet(),
                            level = safeLevel,
                            message = safeMessage,
                            source = if (safeSource.isNotEmpty()) "$safeSource:${consoleMessage.lineNumber()}" else "inline:${consoleMessage.lineNumber()}"
                        )
                    )
                    true
                }.getOrDefault(true)
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                if (isDestroyed) return false
                return runCatching {
                    val hitResult = view?.hitTestResult
                    val extra = hitResult?.extra
                    if (!extra.isNullOrBlank() && (extra.startsWith("http://") || extra.startsWith("https://"))) {
                        callbacks.onWindowOpenRequested(extra, isUserGesture)
                        return@runCatching false
                    }
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return@runCatching false
                    val targetContext = contextWrapper.baseContext?.takeUnless { containsWrapperCycle(it) } ?: appContext
                    val act = unwrapActivity(targetContext)
                    if (act != null && (act.isFinishing || act.isDestroyed)) return@runCatching false
                    var popupHandled = false
                    val tempWebView = WebView(act ?: appContext).apply {
                        settings.javaScriptEnabled = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                popupView: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                runCatching {
                                    val popupUrl = request?.url?.toString().orEmpty()
                                    if (!popupHandled && (popupUrl.startsWith("https://") || popupUrl.startsWith("http://"))) {
                                        popupHandled = true
                                        callbacks.onWindowOpenRequested(popupUrl, isUserGesture)
                                    }
                                    popupView?.destroy()
                                }
                                return true
                            }
                        }
                        postDelayed({
                            if (!popupHandled) runCatching { destroy() }
                        }, 1500L)
                    }
                    transport.webView = tempWebView
                    resultMsg.sendToTarget()
                    true
                }.getOrDefault(false)
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                runCatching { request?.deny() }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                runCatching { callback?.invoke(origin, false, false) }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                runCatching { callbacks.onEnterFullscreen(view, callback) }
            }

            override fun onHideCustomView() {
                runCatching { callbacks.onExitFullscreen() }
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
        if (isDestroyed) return
        runCatching {
            val scripts = enabledUserscriptsProvider().filter { it.runAt == stage && matchesPattern(url, it.matchPatterns) }
            scripts.forEach { script ->
                if (script.cssCode.isNotBlank()) {
                    val escapedCss = script.cssCode.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
                    safeEvalJs("(function(){try{var r=document.documentElement;if(r){var s=document.createElement('style');s.textContent='$escapedCss';r.appendChild(s);}}catch(e){}})();")
                }
                if (script.jsCode.isNotBlank()) {
                    safeEvalJs(script.jsCode)
                }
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

    private fun safeEvalJs(script: String) {
        if (isDestroyed || script.isBlank()) return
        runCatching { webView.evaluateJavascript(script, null) }
    }

    override fun loadUrl(url: String) {
        if (isDestroyed) return
        runCatching {
            val prefs = preferencesProvider()
            var target = if (prefs.urlTrackingStripperEnabled) UrlTrackingStripper.strip(url) else url
            if (prefs.aiContentFilterBetaEnabled) {
                target = AiContentFilter.enhanceSearchUrlForHumanWeb(target)
            }
            target = AdultContentProtectionEngine.applySafeSearchAndRestrictedMode(
                target,
                prefs.adultContentProtectionEnabled,
                prefs.adultSafeSearchEnabled,
                isGhost = isGhost
            )
            val headers = if (prefs.globalPrivacyControlEnabled) {
                mapOf("Sec-GPC" to "1", "DNT" to "1")
            } else {
                emptyMap()
            }
            if (headers.isNotEmpty()) {
                runCatching { webView.loadUrl(target, headers) }
                    .onFailure { webView.loadUrl(target) }
            } else {
                webView.loadUrl(target)
            }
        }
    }

    override fun reload() { if (!isDestroyed) runCatching { webView.reload() } }
    override fun stopLoading() { if (!isDestroyed) runCatching { webView.stopLoading() } }
    override fun goBack(): Boolean = !isDestroyed && runCatching {
        if (webView.canGoBack()) { webView.goBack(); true } else false
    }.getOrDefault(false)

    override fun goForward(): Boolean = !isDestroyed && runCatching {
        if (webView.canGoForward()) { webView.goForward(); true } else false
    }.getOrDefault(false)

    override fun canGoBack(): Boolean = !isDestroyed && runCatching { webView.canGoBack() }.getOrDefault(false)
    override fun canGoForward(): Boolean = !isDestroyed && runCatching { webView.canGoForward() }.getOrDefault(false)
    override fun evaluateJavascript(script: String, callback: ((String?) -> Unit)?) {
        if (isDestroyed) return
        runCatching { webView.evaluateJavascript(script) { value -> callback?.invoke(value) } }
    }

    override fun saveStateBundle(): Bundle? = if (isDestroyed) null else runCatching { Bundle().also { webView.saveState(it) } }.getOrNull()
    override fun restoreStateBundle(bundle: Bundle) {
        if (!isDestroyed) runCatching { webView.restoreState(bundle) }
    }

    fun restoreStateWithFallback(bundle: Bundle, fallbackUrl: String) {
        if (isDestroyed) return
        val restored = runCatching { webView.restoreState(bundle) != null }.getOrDefault(false)
        if (!restored && fallbackUrl.isNotBlank()) {
            loadUrl(fallbackUrl)
        }
    }

    override fun findAllAsync(query: String) { if (!isDestroyed) runCatching { webView.findAllAsync(query) } }
    override fun findNext(forward: Boolean) { if (!isDestroyed) runCatching { webView.findNext(forward) } }
    override fun clearMatches() { if (!isDestroyed) runCatching { webView.clearMatches() } }
    override fun setMuted(muted: Boolean) {
        safeEvalJs("document.querySelectorAll('video,audio').forEach(el=>el.muted=$muted);")
    }

    override fun setDesktopMode(enabled: Boolean, customUa: String?) {
        if (isDestroyed) return
        currentUaDesktop = enabled
        val prefs = preferencesProvider()
        runCatching {
            webView.settings.userAgentString = customUa ?: resolveUserAgent(prefs, enabled)
            webView.reload()
        }
    }

    fun applyVideoSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        safeEvalJs("document.querySelectorAll('video').forEach(v=>{v.playbackRate=$clamped;});")
    }

    /**
     * Probes WebGL/WebGL2 capabilities lazily (only when opening the Performance Center)
     * so routine browsing does not spin up extra GPU/DRM contexts.
     */
    fun probeGraphicsCapabilities() {
        if (isDestroyed || hasProbedGraphics || isLowRamDevice) return
        val currentUrl = runCatching { webView.url.orEmpty() }.getOrDefault("")
        if (!currentUrl.startsWith("http")) return
        hasProbedGraphics = true
        evaluateJavascript(PerformanceAndGamingMonitor.PROBE_GRAPHICS_CAPABILITIES_SCRIPT) { json ->
            callbacks.onGraphicsCapabilitiesProbed(json)
        }
    }

    fun captureThumbnail(): Bitmap? {
        if (isDestroyed) return null
        return runCatching {
            val w = webView.width
            val h = webView.height
            if (w <= 0 || h <= 0) return null
            val scale = 0.25f
            val bmp = createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            webView.draw(canvas)
            bmp
        }.getOrNull()
    }

    override fun onPause() {
        if (isDestroyed) return
        if (!isGhost && preferencesProvider().keepUnifiedSessionsEnabled) {
            runCatching { CookieManager.getInstance().flush() }
        }
        runCatching { webView.onPause() }
    }

    override fun onResume() {
        if (isDestroyed) return
        runCatching {
            webView.onResume()
            webView.resumeTimers()
        }
    }

    override fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        runCatching { webView.stopLoading() }
        if (isGhost) {
            runCatching {
                webView.clearHistory()
                webView.clearFormData()
                webView.clearSslPreferences()
                webView.clearMatches()
            }
        }
        runCatching {
            webView.removeAllViews()
            (webView.parent as? ViewGroup)?.removeView(webView)
            contextWrapper.baseContext = appContext
            webView.destroy()
        }
    }
}

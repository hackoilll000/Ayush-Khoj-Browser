package com.example.engine

import android.graphics.Bitmap
import android.os.Bundle

/**
 * Core browser tab state tracked across Workspaces, Tab Switcher, and Sleeping Tabs hibernation.
 */
import com.example.core.config.WebsiteLockVisualState

data class BrowserTab(
    val id: String,
    val workspaceId: Long = 1L,
    val url: String = "",
    val title: String = "New Tab",
    val isHome: Boolean = true,
    val isGhost: Boolean = false,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isDarkModeOverride: Boolean? = null,
    val isReaderMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isPlayingMedia: Boolean = false,
    val isSleeping: Boolean = false,
    val blockedCount: Int = 0,
    val groupName: String? = null,
    val savedState: Bundle? = null,
    val thumbnail: Bitmap? = null,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val sslInfo: SslCertificateInfo? = null,
    val findInPageQuery: String = "",
    val findActiveMatch: Int = 0,
    val findTotalMatches: Int = 0,
    val mediaSpeed: Float = 1.0f,
    val websiteLockVisualState: WebsiteLockVisualState = WebsiteLockVisualState.UNLOCKED,
    val lockedOriginDisplay: String = "",
    val websiteLockBlockedCount: Int = 0,
    val adultBlockedDomain: String? = null,
    val adultBlockedCategory: String? = null,
    val sslErrorHost: String? = null,
    val sslErrorMessage: String? = null,
    val rendererCrashed: Boolean = false
)

data class SslCertificateInfo(
    val isSecure: Boolean,
    val host: String,
    val issuedBy: String,
    val issuedTo: String,
    val validUntil: String,
    val protocolNote: String = "TLS 1.3"
)

data class ConsoleLogEntry(
    val id: Long,
    val level: String,
    val message: String,
    val source: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class NetworkLogEntry(
    val id: Long,
    val url: String,
    val host: String,
    val method: String = "GET",
    val resourceType: String = "sub_resource",
    val blocked: Boolean,
    val reason: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val contentParagraphs: List<String>,
    val estimatedMinutes: Int
)

/**
 * Clean abstraction over the rendering engine so GeckoView can be plugged in later without rewriting UI.
 */
interface BrowserEngine {
    val tabId: String
    fun loadUrl(url: String)
    fun reload()
    fun stopLoading()
    fun goBack(): Boolean
    fun goForward(): Boolean
    fun canGoBack(): Boolean
    fun canGoForward(): Boolean
    fun evaluateJavascript(script: String, callback: ((String?) -> Unit)? = null)
    fun saveStateBundle(): Bundle?
    fun restoreStateBundle(bundle: Bundle)
    fun findAllAsync(query: String)
    fun findNext(forward: Boolean)
    fun clearMatches()
    fun setMuted(muted: Boolean)
    fun setDesktopMode(enabled: Boolean, customUa: String?)
    fun onPause()
    fun onResume()
    fun destroy()
}

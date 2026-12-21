package com.example.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.example.core.preferences.BrowserPreferences
import com.example.data.repository.BrowserRepositoryHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Instant session shredding ("Nuke / Burn") controller cleaning WebView state, cookies,
 * IndexedDB/WebStorage, HTTP cache, and optional history based on user preferences.
 */
object BurnVaultController {

    suspend fun burnSession(
        context: Context,
        prefs: BrowserPreferences,
        repositories: BrowserRepositoryHub,
        activeWebViews: List<WebView>
    ) {
        withContext(Dispatchers.Main) {
            if (prefs.burnCookies) {
                runCatching {
                    val cm = CookieManager.getInstance()
                    cm.removeAllCookies(null)
                    cm.flush()
                }
            }
            if (prefs.burnWebStorage) {
                runCatching {
                    WebStorage.getInstance().deleteAllData()
                }
            }
            activeWebViews.forEach { wv ->
                runCatching {
                    if (prefs.burnCache) wv.clearCache(true)
                    wv.clearHistory()
                    wv.clearFormData()
                }
            }
        }
        withContext(Dispatchers.IO) {
            if (prefs.burnCache) {
                runCatching { context.cacheDir.deleteRecursively() }
            }
            if (prefs.burnHistory) {
                runCatching { repositories.history.clearAll() }
            }
            runCatching { repositories.closedTabs.clearAll() }
        }
    }
}

package com.example.core.preferences

import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserFontPreset
import com.example.core.config.DohProvider
import com.example.core.config.HomeUiStyle
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarAction
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.config.UserAgentPreset

/**
 * Complete preference state powering Ayush Khoj Browser's Customization Studio,
 * Privacy Engine, Gestures, Media Engine, and Command Center.
 */
data class BrowserPreferences(
    // ---- Onboarding ----
    val hasCompletedOnboarding: Boolean = false,

    // ---- Theme & Visual Studio ----
    val themePreset: ThemePreset = ThemePreset.OBSIDIAN_PRO,
    val homeUiStyle: HomeUiStyle = HomeUiStyle.CLEAN_DISCOVERY,
    val accentHex: String = "auto",
    val cornerRadiusDp: Float = 22f,
    val glassOpacity: Float = 0.90f,
    val blurIntensity: Float = 22f,
    val fontPreset: BrowserFontPreset = BrowserFontPreset.PLUS_JAKARTA_SANS,
    val webTextZoomPercent: Int = 100,
    val floatingBottomDock: Boolean = true,
    val toolbarAtTop: Boolean = false,
    val spotlightGlowEnabled: Boolean = true,
    val monochromeEngineBadges: Boolean = false,
    val speedDialColumns: Int = 4,

    // ---- Layout & Toolbars ----
    val toolbarLayoutMode: ToolbarLayoutMode = ToolbarLayoutMode.FLOATING_PILL,
    val toolbarDensity: ToolbarDensity = ToolbarDensity.BALANCED,
    val autoHideToolbarsOnScroll: Boolean = true,
    val tabSwitcherStyle: TabSwitcherStyle = TabSwitcherStyle.CARD_GRID,
    val bottomToolbarSlots: List<ToolbarAction> = listOf(
        ToolbarAction.BACK,
        ToolbarAction.FORWARD,
        ToolbarAction.SEARCH,
        ToolbarAction.TABS,
        ToolbarAction.MENU
    ),
    val bottomToolbarLongPress: Map<ToolbarAction, ToolbarAction> = mapOf(
        ToolbarAction.BACK to ToolbarAction.BOOKMARKS,
        ToolbarAction.SEARCH to ToolbarAction.NEW_TAB,
        ToolbarAction.TABS to ToolbarAction.BURN
    ),

    // ---- Home Command Center ----
    val showHomeGreeting: Boolean = true,
    val greetingName: String = "",
    val showHomeClock: Boolean = false,
    val showPrivacyStatsBadge: Boolean = true,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.SOLID,
    val customWallpaperUri: String? = null,
    val wallpaperBlur: Float = 16f,
    val wallpaperDim: Float = 0.45f,

    // ---- Search & Omnibox ----
    val enableSearchSuggestions: Boolean = false,
    val showQuickSwitchEngineBar: Boolean = true,
    val showLocalAutocomplete: Boolean = true,
    val aiSearchMode: Boolean = false,

    // ---- Gestures ----
    val edgeSwipeNavigation: Boolean = true,
    val edgeSwipeSensitivity: Float = 0.5f,
    val pullToRefreshEnabled: Boolean = true,
    val pullDownToSearch: Boolean = true,
    val addressBarSwipeTabs: Boolean = true,
    val doubleTapToolbarAction: ToolbarAction = ToolbarAction.REFRESH,
    val shakeToBurnEnabled: Boolean = false,
    val volumeKeysScrollEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val soundPack: SoundPack = SoundPack.CRYSTAL,
    val soundVolume: Float = 0.55f,
    val ttsGuideEnabled: Boolean = false,

    // ---- Fortress Privacy & Security ----
    val adBlockerEnabled: Boolean = true,
    val cosmeticFilteringEnabled: Boolean = true,
    val cookieConsentAutoBlock: Boolean = true,
    val urlTrackingStripperEnabled: Boolean = true,
    val globalPrivacyControlEnabled: Boolean = true,
    val antiFingerprintNoiseEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = false,
    val keepUnifiedSessionsEnabled: Boolean = true,
    val smartOAuthCookiesEnabled: Boolean = true,
    val stealthOnionModeEnabled: Boolean = false,
    val httpsOnlyMode: Boolean = true,
    val safeBrowsingCheckEnabled: Boolean = true,
    val aiContentFilterBetaEnabled: Boolean = false,
    val totalAiBlocksRemoved: Long = 0L,
    val fastDnsPrefetchEnabled: Boolean = true,
    val userAgentPreset: UserAgentPreset = UserAgentPreset.STANDARD_MOBILE,
    val customUserAgent: String = "",
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val customDohEndpoint: String = "",
    val proxyEnabled: Boolean = false,
    val proxyType: String = "SOCKS5",
    val proxyHost: String = "127.0.0.1",
    val proxyPort: Int = 9050,
    val appLockEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val lockGhostTabsEnabled: Boolean = false,
    val appLockTimeoutSeconds: Int = 60,

    // ---- Local MCP Server (AI Agent Bridge) ----
    val mcpEnabled: Boolean = false,
    val mcpPort: Int = 8765,

    // ---- Burn Vault Configuration ----
    val burnTabs: Boolean = true,
    val burnCookies: Boolean = true,
    val burnCache: Boolean = true,
    val burnHistory: Boolean = false,
    val burnWebStorage: Boolean = true,

    // ---- Reading, Media & Performance ----
    val forcedDarkModeGlobal: Boolean = false,
    val readerFontFamily: String = "serif",
    val readerFontSizeSp: Float = 18f,
    val readerLineHeightMultiplier: Float = 1.6f,
    val readerTheme: String = "amoled",
    val backgroundMediaPlayback: Boolean = true,
    val autoPipOnHome: Boolean = true,
    val ultraDataSaverEnabled: Boolean = false,
    val maxLiveWebViews: Int = 3,
    val preloadNewTabWebView: Boolean = true,

    // ---- Cumulative Privacy Stats ----
    val totalAdsBlocked: Long = 0L,
    val totalTrackersKilled: Long = 0L,
    val totalBytesSaved: Long = 0L,
    val activeWorkspaceId: Long = 1L
) {
    val estimatedTimeSavedSeconds: Long
        get() = ((totalAdsBlocked * 0.08) + (totalTrackersKilled * 0.05)).toLong()
}

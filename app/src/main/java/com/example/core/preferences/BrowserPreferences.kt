package com.example.core.preferences

import com.example.core.config.AnimationSpeedPreset
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserFontPreset
import com.example.core.config.ButtonShapePreset
import com.example.core.config.ButtonStylePreset
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.DohProvider
import com.example.core.config.FontWeightMode
import com.example.core.config.HomeUiStyle
import com.example.core.config.NetworkProfileMode
import com.example.core.config.PerformanceProfileMode
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarAction
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.config.UiDensityMode
import com.example.core.config.UserAgentPreset
import com.example.core.config.UserProfileMode
import com.example.core.config.WebsiteLockPolicy

/**
 * Complete preference state powering Ayush Khoj Browser's Customization Studio,
 * Privacy Engine, Gestures, Media Engine, and Command Center.
 */
data class BrowserPreferences(
    // ---- Onboarding ----
    val hasCompletedOnboarding: Boolean = false,

    // ---- Theme & Visual Studio ----
    val themePreset: ThemePreset = ThemePreset.OBSIDIAN_PRO,
    val designStylePreset: DesignStylePreset = DesignStylePreset.GLASSMORPHISM,
    val colorSurfaceMode: ColorSurfaceMode = ColorSurfaceMode.DARK,
    val dynamicGradientEnabled: Boolean = true,
    val homeUiStyle: HomeUiStyle = HomeUiStyle.CLEAN_DISCOVERY,
    val accentHex: String = "auto",
    val cornerRadiusDp: Float = 22f,
    val glassOpacity: Float = 0.90f,
    val blurIntensity: Float = 22f,
    val fontPreset: BrowserFontPreset = BrowserFontPreset.PLUS_JAKARTA_SANS,
    val fontWeightMode: FontWeightMode = FontWeightMode.REGULAR,
    val letterSpacingSp: Float = 0.0f,
    val customFontPath: String? = null,
    val uiScale: Float = 1.0f,
    val uiDensityMode: UiDensityMode = UiDensityMode.COMFORTABLE,
    val animationSpeed: AnimationSpeedPreset = AnimationSpeedPreset.NORMAL_1X,
    val reducedMotion: Boolean = false,
    val verticalTabDrawerEnabled: Boolean = false,
    val userProfileMode: UserProfileMode = UserProfileMode.DEFAULT,
    val webTextZoomPercent: Int = 100,
    val floatingBottomDock: Boolean = true,
    val toolbarAtTop: Boolean = false,
    val spotlightGlowEnabled: Boolean = true,
    val monochromeEngineBadges: Boolean = false,
    val speedDialColumns: Int = 4,
    // ---- Buttons, Thumb Zone, Liquid Glass & AI Lining ----
    val buttonShapePreset: ButtonShapePreset = ButtonShapePreset.SQUIRCLE,
    val buttonStylePreset: ButtonStylePreset = ButtonStylePreset.FILLED,
    val buttonHeightDp: Int = 48,
    val thumbZoneAnchor: Boolean = true,
    val liquidGlassTopBar: Boolean = true,
    val floatingMediaPill: Boolean = true,
    val aiAccentLining: Boolean = true,
    val restrictedBlurOnly: Boolean = true,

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
    val searchHistory: List<String> = emptyList(),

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
    val forceHardwareLockdownEnabled: Boolean = true,
    val blockScreenshotsInGhost: Boolean = false,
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

    // ---- Performance Profile, Network & Gaming Engine ----
    val performanceProfileMode: PerformanceProfileMode = PerformanceProfileMode.BALANCED,
    val networkProfileMode: NetworkProfileMode = NetworkProfileMode.STANDARD,
    val gamingModeEnabled: Boolean = false,
    val dnsCacheEnabled: Boolean = true,

    // ---- 18+ Content Protection (OFF in Default mode; forced ON & locked in Minor mode) ----
    val adultContentProtectionEnabled: Boolean = false,
    val adultSafeSearchEnabled: Boolean = false,
    val adultPinLockEnabled: Boolean = false,
    val totalAdultBlocksCount: Long = 0L,

    // ---- Website Lock & Smart Navigation Protection ----
    val websiteLockDefaultPolicy: WebsiteLockPolicy = WebsiteLockPolicy.STRICT_SAME_ORIGIN,
    val blockUnwantedPopups: Boolean = true,
    val blockSuspiciousRedirects: Boolean = true,
    val askBeforeExternalNavigation: Boolean = false,
    val blockUnsolicitedNewTabs: Boolean = true,
    val phishingProtectionEnabled: Boolean = true,

    // ---- Universal Long-Press Media Download & Private In-App Storage ----
    val mediaLongPressMenuEnabled: Boolean = true,
    val mediaImageDownloadEnabled: Boolean = true,
    val mediaVideoDownloadEnabled: Boolean = true,
    val mediaGifDownloadEnabled: Boolean = true,
    val mediaShowPreview: Boolean = true,
    val mediaShowMetadata: Boolean = true,
    val mediaAskBeforeDownload: Boolean = true,
    val mediaAutoDownloadImages: Boolean = false,
    val mediaAutoDownloadVideos: Boolean = false,
    val mediaDownloadNotifications: Boolean = true,
    val privateStorageDefaultOnly: Boolean = true,
    val autoGalleryExport: Boolean = false,
    val autoPublicDownloadsExport: Boolean = false,
    val downloadRetentionDays: Int = 0,

    // ---- Cumulative Privacy Stats ----
    val totalAdsBlocked: Long = 0L,
    val totalTrackersKilled: Long = 0L,
    val totalBytesSaved: Long = 0L,
    val activeWorkspaceId: Long = 1L
) {
    val estimatedTimeSavedSeconds: Long
        get() = ((totalAdsBlocked * 0.08) + (totalTrackersKilled * 0.05)).toLong()
}

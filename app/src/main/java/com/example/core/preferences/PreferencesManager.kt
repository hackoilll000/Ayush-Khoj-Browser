package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserConfig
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = BrowserConfig.PREFERENCES_NAME
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val HOME_UI_STYLE = stringPreferencesKey("home_ui_style")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val WEB_TEXT_ZOOM = intPreferencesKey("web_text_zoom_percent")
        val FLOATING_DOCK = booleanPreferencesKey("floating_bottom_dock")
        val TOOLBAR_AT_TOP = booleanPreferencesKey("toolbar_at_top")
        val AI_SEARCH_MODE = booleanPreferencesKey("ai_search_mode")
        val MCP_ENABLED = booleanPreferencesKey("mcp_enabled")
        val MCP_PORT = intPreferencesKey("mcp_port")
        val SPOTLIGHT_GLOW = booleanPreferencesKey("spotlight_glow_enabled")
        val MONO_BADGES = booleanPreferencesKey("monochrome_engine_badges")
        val SPEED_DIAL_COLS = intPreferencesKey("speed_dial_columns")
        val AI_FILTER_BETA = booleanPreferencesKey("ai_content_filter_beta")
        val TOTAL_AI_BLOCKS = longPreferencesKey("total_ai_blocks_removed")
        val FAST_DNS_PREFETCH = booleanPreferencesKey("fast_dns_prefetch")

        val TOOLBAR_LAYOUT = stringPreferencesKey("toolbar_layout_mode")
        val TOOLBAR_DENSITY = stringPreferencesKey("toolbar_density")
        val AUTO_HIDE_TOOLBARS = booleanPreferencesKey("auto_hide_toolbars")
        val TAB_SWITCHER_STYLE = stringPreferencesKey("tab_switcher_style")
        val BOTTOM_SLOTS = stringPreferencesKey("bottom_toolbar_slots")

        val SHOW_GREETING = booleanPreferencesKey("show_home_greeting")
        val GREETING_NAME = stringPreferencesKey("greeting_name")
        val SHOW_CLOCK = booleanPreferencesKey("show_home_clock")
        val SHOW_STATS_BADGE = booleanPreferencesKey("show_privacy_stats_badge")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")

        val SEARCH_SUGGESTIONS = booleanPreferencesKey("enable_search_suggestions")
        val QUICK_ENGINE_BAR = booleanPreferencesKey("show_quick_engine_bar")
        val LOCAL_AUTOCOMPLETE = booleanPreferencesKey("show_local_autocomplete")

        val EDGE_SWIPE_NAV = booleanPreferencesKey("edge_swipe_nav")
        val EDGE_SWIPE_SENSITIVITY = floatPreferencesKey("edge_swipe_sensitivity")
        val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh")
        val PULL_DOWN_SEARCH = booleanPreferencesKey("pull_down_search")
        val ADDRESS_SWIPE_TABS = booleanPreferencesKey("address_swipe_tabs")
        val DOUBLE_TAP_TOOLBAR = stringPreferencesKey("double_tap_toolbar")
        val SHAKE_TO_BURN = booleanPreferencesKey("shake_to_burn")
        val VOLUME_SCROLL = booleanPreferencesKey("volume_scroll")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val TTS_GUIDE = booleanPreferencesKey("tts_guide_enabled")

        val AD_BLOCKER = booleanPreferencesKey("ad_blocker_enabled")
        val COSMETIC_FILTER = booleanPreferencesKey("cosmetic_filter_enabled")
        val COOKIE_AUTOBLOCK = booleanPreferencesKey("cookie_autoblock_enabled")
        val URL_STRIPPER = booleanPreferencesKey("url_stripper_enabled")
        val GPC_ENABLED = booleanPreferencesKey("gpc_enabled")
        val ANTI_FINGERPRINT = booleanPreferencesKey("anti_fingerprint_enabled")
        val BLOCK_3P_COOKIES = booleanPreferencesKey("block_3p_cookies")
        val UNIFIED_SESSIONS = booleanPreferencesKey("keep_unified_sessions")
        val SMART_OAUTH_COOKIES = booleanPreferencesKey("smart_oauth_cookies")
        val STEALTH_ONION_MODE = booleanPreferencesKey("stealth_onion_mode")
        val HTTPS_ONLY = booleanPreferencesKey("https_only_mode")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing_enabled")
        val UA_PRESET = stringPreferencesKey("ua_preset")
        val CUSTOM_UA = stringPreferencesKey("custom_ua")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val CUSTOM_DOH = stringPreferencesKey("custom_doh_endpoint")
        val PROXY_ENABLED = booleanPreferencesKey("proxy_enabled")
        val PROXY_TYPE = stringPreferencesKey("proxy_type")
        val PROXY_HOST = stringPreferencesKey("proxy_host")
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val LOCK_GHOST_TABS = booleanPreferencesKey("lock_ghost_tabs_enabled")
        val LOCK_TIMEOUT = intPreferencesKey("app_lock_timeout_sec")

        val BURN_TABS = booleanPreferencesKey("burn_tabs")
        val BURN_COOKIES = booleanPreferencesKey("burn_cookies")
        val BURN_CACHE = booleanPreferencesKey("burn_cache")
        val BURN_HISTORY = booleanPreferencesKey("burn_history")
        val BURN_STORAGE = booleanPreferencesKey("burn_storage")

        val FORCED_DARK = booleanPreferencesKey("forced_dark_global")
        val READER_FONT = stringPreferencesKey("reader_font_family")
        val READER_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_HEIGHT = floatPreferencesKey("reader_line_height")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val BG_MEDIA = booleanPreferencesKey("bg_media_playback")
        val AUTO_PIP = booleanPreferencesKey("auto_pip_on_home")
        val ULTRA_DATA_SAVER = booleanPreferencesKey("ultra_data_saver")
        val MAX_LIVE_WEBVIEWS = intPreferencesKey("max_live_webviews")
        val PRELOAD_WEBVIEW = booleanPreferencesKey("preload_new_tab_webview")

        val TOTAL_ADS_BLOCKED = longPreferencesKey("total_ads_blocked")
        val TOTAL_TRACKERS_KILLED = longPreferencesKey("total_trackers_killed")
        val TOTAL_BYTES_SAVED = longPreferencesKey("total_bytes_saved")
        val ACTIVE_WORKSPACE_ID = longPreferencesKey("active_workspace_id")
    }

    val preferencesFlow: Flow<BrowserPreferences> = context.browserDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val slotsRaw = prefs[Keys.BOTTOM_SLOTS]
            val parsedSlots = if (!slotsRaw.isNullOrBlank()) {
                slotsRaw.split(",").mapNotNull { id -> ToolbarAction.entries.firstOrNull { it.id == id } }
                    .ifEmpty { BrowserPreferences().bottomToolbarSlots }
            } else {
                BrowserPreferences().bottomToolbarSlots
            }

            BrowserPreferences(
                hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
                themePreset = prefs[Keys.THEME_PRESET]?.let(ThemePreset::fromId) ?: ThemePreset.OBSIDIAN_PRO,
                homeUiStyle = prefs[Keys.HOME_UI_STYLE]?.let(HomeUiStyle::fromId) ?: HomeUiStyle.CLEAN_DISCOVERY,
                accentHex = prefs[Keys.ACCENT_HEX] ?: "auto",
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22f,
                glassOpacity = prefs[Keys.GLASS_OPACITY] ?: 0.90f,
                blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 22f,
                fontPreset = prefs[Keys.FONT_PRESET]?.let(BrowserFontPreset::fromId) ?: BrowserFontPreset.PLUS_JAKARTA_SANS,
                webTextZoomPercent = prefs[Keys.WEB_TEXT_ZOOM] ?: 100,
                floatingBottomDock = prefs[Keys.FLOATING_DOCK] ?: true,
                toolbarAtTop = prefs[Keys.TOOLBAR_AT_TOP] ?: false,
                spotlightGlowEnabled = prefs[Keys.SPOTLIGHT_GLOW] ?: true,
                monochromeEngineBadges = prefs[Keys.MONO_BADGES] ?: false,
                speedDialColumns = (prefs[Keys.SPEED_DIAL_COLS] ?: 4).coerceIn(3, 5),
                aiContentFilterBetaEnabled = prefs[Keys.AI_FILTER_BETA] ?: false,
                totalAiBlocksRemoved = prefs[Keys.TOTAL_AI_BLOCKS] ?: 0L,
                fastDnsPrefetchEnabled = prefs[Keys.FAST_DNS_PREFETCH] ?: true,

                toolbarLayoutMode = prefs[Keys.TOOLBAR_LAYOUT]?.let(ToolbarLayoutMode::fromId) ?: ToolbarLayoutMode.FLOATING_PILL,
                toolbarDensity = prefs[Keys.TOOLBAR_DENSITY]?.let(ToolbarDensity::fromId) ?: ToolbarDensity.BALANCED,
                autoHideToolbarsOnScroll = prefs[Keys.AUTO_HIDE_TOOLBARS] ?: true,
                tabSwitcherStyle = prefs[Keys.TAB_SWITCHER_STYLE]?.let(TabSwitcherStyle::fromId) ?: TabSwitcherStyle.CARD_GRID,
                bottomToolbarSlots = parsedSlots,

                showHomeGreeting = prefs[Keys.SHOW_GREETING] ?: true,
                greetingName = prefs[Keys.GREETING_NAME] ?: "",
                showHomeClock = prefs[Keys.SHOW_CLOCK] ?: false,
                showPrivacyStatsBadge = prefs[Keys.SHOW_STATS_BADGE] ?: true,
                backgroundStyle = prefs[Keys.BACKGROUND_STYLE]?.let { id ->
                    BackgroundStyle.entries.firstOrNull { it.id == id }
                } ?: BackgroundStyle.SOLID,
                customWallpaperUri = prefs[Keys.WALLPAPER_URI],
                wallpaperBlur = prefs[Keys.WALLPAPER_BLUR] ?: 16f,
                wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.45f,

                enableSearchSuggestions = prefs[Keys.SEARCH_SUGGESTIONS] ?: false,
                showQuickSwitchEngineBar = prefs[Keys.QUICK_ENGINE_BAR] ?: true,
                showLocalAutocomplete = prefs[Keys.LOCAL_AUTOCOMPLETE] ?: true,
                aiSearchMode = prefs[Keys.AI_SEARCH_MODE] ?: false,

                edgeSwipeNavigation = prefs[Keys.EDGE_SWIPE_NAV] ?: true,
                edgeSwipeSensitivity = prefs[Keys.EDGE_SWIPE_SENSITIVITY] ?: 0.5f,
                pullToRefreshEnabled = prefs[Keys.PULL_TO_REFRESH] ?: true,
                pullDownToSearch = prefs[Keys.PULL_DOWN_SEARCH] ?: true,
                addressBarSwipeTabs = prefs[Keys.ADDRESS_SWIPE_TABS] ?: true,
                doubleTapToolbarAction = prefs[Keys.DOUBLE_TAP_TOOLBAR]?.let(ToolbarAction::fromId) ?: ToolbarAction.REFRESH,
                shakeToBurnEnabled = prefs[Keys.SHAKE_TO_BURN] ?: false,
                volumeKeysScrollEnabled = prefs[Keys.VOLUME_SCROLL] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
                soundPack = prefs[Keys.SOUND_PACK]?.let(SoundPack::fromId) ?: SoundPack.CRYSTAL,
                soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.55f).coerceIn(0f, 1f),
                ttsGuideEnabled = prefs[Keys.TTS_GUIDE] ?: false,

                adBlockerEnabled = prefs[Keys.AD_BLOCKER] ?: true,
                cosmeticFilteringEnabled = prefs[Keys.COSMETIC_FILTER] ?: true,
                cookieConsentAutoBlock = prefs[Keys.COOKIE_AUTOBLOCK] ?: true,
                urlTrackingStripperEnabled = prefs[Keys.URL_STRIPPER] ?: true,
                globalPrivacyControlEnabled = prefs[Keys.GPC_ENABLED] ?: true,
                antiFingerprintNoiseEnabled = prefs[Keys.ANTI_FINGERPRINT] ?: true,
                blockThirdPartyCookies = prefs[Keys.BLOCK_3P_COOKIES] ?: false,
                keepUnifiedSessionsEnabled = prefs[Keys.UNIFIED_SESSIONS] ?: true,
                smartOAuthCookiesEnabled = prefs[Keys.SMART_OAUTH_COOKIES] ?: true,
                stealthOnionModeEnabled = prefs[Keys.STEALTH_ONION_MODE] ?: false,
                httpsOnlyMode = prefs[Keys.HTTPS_ONLY] ?: true,
                safeBrowsingCheckEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
                userAgentPreset = prefs[Keys.UA_PRESET]?.let(UserAgentPreset::fromId) ?: UserAgentPreset.STANDARD_MOBILE,
                customUserAgent = prefs[Keys.CUSTOM_UA] ?: "",
                dohProvider = prefs[Keys.DOH_PROVIDER]?.let(DohProvider::fromId) ?: DohProvider.CLOUDFLARE,
                customDohEndpoint = prefs[Keys.CUSTOM_DOH] ?: "",
                proxyEnabled = prefs[Keys.PROXY_ENABLED] ?: false,
                proxyType = prefs[Keys.PROXY_TYPE] ?: "SOCKS5",
                proxyHost = prefs[Keys.PROXY_HOST] ?: "127.0.0.1",
                proxyPort = prefs[Keys.PROXY_PORT] ?: 9050,
                appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
                biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
                lockGhostTabsEnabled = prefs[Keys.LOCK_GHOST_TABS] ?: false,
                appLockTimeoutSeconds = prefs[Keys.LOCK_TIMEOUT] ?: 60,
                mcpEnabled = prefs[Keys.MCP_ENABLED] ?: false,
                mcpPort = (prefs[Keys.MCP_PORT] ?: 8765).coerceIn(1024, 65535),

                burnTabs = prefs[Keys.BURN_TABS] ?: true,
                burnCookies = prefs[Keys.BURN_COOKIES] ?: true,
                burnCache = prefs[Keys.BURN_CACHE] ?: true,
                burnHistory = prefs[Keys.BURN_HISTORY] ?: false,
                burnWebStorage = prefs[Keys.BURN_STORAGE] ?: true,

                forcedDarkModeGlobal = prefs[Keys.FORCED_DARK] ?: false,
                readerFontFamily = prefs[Keys.READER_FONT] ?: "serif",
                readerFontSizeSp = prefs[Keys.READER_SIZE] ?: 18f,
                readerLineHeightMultiplier = prefs[Keys.READER_LINE_HEIGHT] ?: 1.6f,
                readerTheme = prefs[Keys.READER_THEME] ?: "amoled",
                backgroundMediaPlayback = prefs[Keys.BG_MEDIA] ?: true,
                autoPipOnHome = prefs[Keys.AUTO_PIP] ?: true,
                ultraDataSaverEnabled = prefs[Keys.ULTRA_DATA_SAVER] ?: false,
                maxLiveWebViews = prefs[Keys.MAX_LIVE_WEBVIEWS] ?: 3,
                preloadNewTabWebView = prefs[Keys.PRELOAD_WEBVIEW] ?: true,

                totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
                totalTrackersKilled = prefs[Keys.TOTAL_TRACKERS_KILLED] ?: 0L,
                totalBytesSaved = prefs[Keys.TOTAL_BYTES_SAVED] ?: 0L,
                activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE_ID] ?: 1L
            )
        }

    suspend fun setThemePreset(preset: ThemePreset) = context.browserDataStore.edit {
        it[Keys.THEME_PRESET] = preset.id
    }

    suspend fun setHomeUiStyle(style: HomeUiStyle) = context.browserDataStore.edit {
        it[Keys.HOME_UI_STYLE] = style.id
    }

    suspend fun setSoundPack(pack: SoundPack) = context.browserDataStore.edit {
        it[Keys.SOUND_PACK] = pack.id
    }

    suspend fun setSoundVolume(vol: Float) = context.browserDataStore.edit {
        it[Keys.SOUND_VOLUME] = vol.coerceIn(0f, 1f)
    }

    suspend fun setAccentHex(hex: String) = context.browserDataStore.edit {
        it[Keys.ACCENT_HEX] = hex
    }

    suspend fun setCornerRadius(dp: Float) = context.browserDataStore.edit {
        it[Keys.CORNER_RADIUS] = dp.coerceIn(0f, 28f)
    }

    suspend fun setGlassOpacity(opacity: Float) = context.browserDataStore.edit {
        it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.2f, 1.0f)
    }

    suspend fun setBlurIntensity(blur: Float) = context.browserDataStore.edit {
        it[Keys.BLUR_INTENSITY] = blur.coerceIn(0f, 40f)
    }

    suspend fun setFontPreset(preset: BrowserFontPreset) = context.browserDataStore.edit {
        it[Keys.FONT_PRESET] = preset.id
    }

    suspend fun setWebTextZoom(percent: Int) = context.browserDataStore.edit {
        it[Keys.WEB_TEXT_ZOOM] = percent.coerceIn(50, 200)
    }

    suspend fun setToolbarLayout(mode: ToolbarLayoutMode) = context.browserDataStore.edit {
        it[Keys.TOOLBAR_LAYOUT] = mode.id
    }

    suspend fun setToolbarDensity(density: ToolbarDensity) = context.browserDataStore.edit {
        it[Keys.TOOLBAR_DENSITY] = density.id
    }

    suspend fun setBottomToolbarSlots(slots: List<ToolbarAction>) = context.browserDataStore.edit {
        it[Keys.BOTTOM_SLOTS] = slots.joinToString(",") { action -> action.id }
    }

    suspend fun setActiveWorkspace(workspaceId: Long) = context.browserDataStore.edit {
        it[Keys.ACTIVE_WORKSPACE_ID] = workspaceId
    }

    suspend fun recordBlockedMetrics(ads: Long = 0L, trackers: Long = 0L, bytesSaved: Long = 0L, aiBlocks: Long = 0L) {
        context.browserDataStore.edit {
            if (ads > 0) it[Keys.TOTAL_ADS_BLOCKED] = (it[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + ads
            if (trackers > 0) it[Keys.TOTAL_TRACKERS_KILLED] = (it[Keys.TOTAL_TRACKERS_KILLED] ?: 0L) + trackers
            if (bytesSaved > 0) it[Keys.TOTAL_BYTES_SAVED] = (it[Keys.TOTAL_BYTES_SAVED] ?: 0L) + bytesSaved
            if (aiBlocks > 0) it[Keys.TOTAL_AI_BLOCKS] = (it[Keys.TOTAL_AI_BLOCKS] ?: 0L) + aiBlocks
        }
    }

    suspend fun setOnboardingCompleted(done: Boolean) = context.browserDataStore.edit {
        it[Keys.ONBOARDING_DONE] = done
    }

    suspend fun setBooleanFlag(name: String, value: Boolean) = context.browserDataStore.edit {
        it[booleanPreferencesKey(name)] = value
    }

    suspend fun setStringValue(name: String, value: String) = context.browserDataStore.edit {
        it[stringPreferencesKey(name)] = value
    }

    suspend fun setIntValue(name: String, value: Int) = context.browserDataStore.edit {
        it[intPreferencesKey(name)] = value
    }

    suspend fun setFloatValue(name: String, value: Float) = context.browserDataStore.edit {
        it[floatPreferencesKey(name)] = value
    }

    suspend fun resetDefaults() = context.browserDataStore.edit { it.clear() }

    suspend fun update(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.browserDataStore.edit { mutable -> transform(mutable) }
    }
}

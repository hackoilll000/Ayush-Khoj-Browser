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
import com.example.core.config.AnimationSpeedPreset
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserConfig
import com.example.core.config.BrowserFontPreset
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.DohProvider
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = BrowserConfig.PREFERENCES_NAME
)

object PrefKeys {
    const val ONBOARDING_DONE = "has_completed_onboarding"
    const val THEME_PRESET = "theme_preset"
    const val HOME_UI_STYLE = "home_ui_style"
    const val ACCENT_HEX = "accent_hex"
    const val DYNAMIC_GRADIENT = "dynamic_gradient_enabled"
    const val CORNER_RADIUS = "corner_radius_dp"
    const val GLASS_OPACITY = "glass_opacity"
    const val BLUR_INTENSITY = "blur_intensity"
    const val FONT_PRESET = "font_preset"
    const val WEB_TEXT_ZOOM = "web_text_zoom_percent"
    const val FLOATING_DOCK = "floating_bottom_dock"
    const val TOOLBAR_AT_TOP = "toolbar_at_top"
    const val AI_SEARCH_MODE = "ai_search_mode"
    const val MCP_ENABLED = "mcp_enabled"
    const val MCP_PORT = "mcp_port"
    const val SPOTLIGHT_GLOW = "spotlight_glow_enabled"
    const val MONO_BADGES = "monochrome_engine_badges"
    const val SPEED_DIAL_COLS = "speed_dial_columns"
    const val AI_FILTER_BETA = "ai_content_filter_beta"
    const val TOTAL_AI_BLOCKS = "total_ai_blocks_removed"
    const val FAST_DNS_PREFETCH = "fast_dns_prefetch"

    const val TOOLBAR_LAYOUT = "toolbar_layout_mode"
    const val TOOLBAR_DENSITY = "toolbar_density"
    const val AUTO_HIDE_TOOLBARS = "auto_hide_toolbars"
    const val TAB_SWITCHER_STYLE = "tab_switcher_style"
    const val BOTTOM_SLOTS = "bottom_toolbar_slots"

    const val SHOW_GREETING = "show_home_greeting"
    const val GREETING_NAME = "greeting_name"
    const val SHOW_CLOCK = "show_home_clock"
    const val SHOW_STATS_BADGE = "show_privacy_stats_badge"
    const val BACKGROUND_STYLE = "background_style"
    const val WALLPAPER_URI = "custom_wallpaper_uri"
    const val WALLPAPER_BLUR = "wallpaper_blur"
    const val WALLPAPER_DIM = "wallpaper_dim"

    const val SEARCH_SUGGESTIONS = "enable_search_suggestions"
    const val QUICK_ENGINE_BAR = "show_quick_engine_bar"
    const val LOCAL_AUTOCOMPLETE = "show_local_autocomplete"
    const val SEARCH_HISTORY_JSON = "search_history_json"

    const val EDGE_SWIPE_NAV = "edge_swipe_nav"
    const val EDGE_SWIPE_SENSITIVITY = "edge_swipe_sensitivity"
    const val PULL_TO_REFRESH = "pull_to_refresh"
    const val PULL_DOWN_SEARCH = "pull_down_search"
    const val ADDRESS_SWIPE_TABS = "address_swipe_tabs"
    const val DOUBLE_TAP_TOOLBAR = "double_tap_toolbar"
    const val SHAKE_TO_BURN = "shake_to_burn"
    const val VOLUME_SCROLL = "volume_scroll"
    const val HAPTICS = "haptics_enabled"
    const val SOUND_EFFECTS = "sound_effects_enabled"
    const val SOUND_PACK = "sound_pack"
    const val SOUND_VOLUME = "sound_volume"
    const val TTS_GUIDE = "tts_guide_enabled"

    const val AD_BLOCKER = "ad_blocker_enabled"
    const val COSMETIC_FILTER = "cosmetic_filter_enabled"
    const val COOKIE_AUTOBLOCK = "cookie_autoblock_enabled"
    const val URL_STRIPPER = "url_stripper_enabled"
    const val GPC_ENABLED = "gpc_enabled"
    const val ANTI_FINGERPRINT = "anti_fingerprint_enabled"
    const val FORCE_HARDWARE_LOCKDOWN = "force_hardware_lockdown"
    const val BLOCK_SCREENSHOTS_IN_GHOST = "block_screenshots_in_ghost"
    const val BLOCK_3P_COOKIES = "block_3p_cookies"
    const val UNIFIED_SESSIONS = "keep_unified_sessions"
    const val SMART_OAUTH_COOKIES = "smart_oauth_cookies"
    const val STEALTH_ONION_MODE = "stealth_onion_mode"
    const val HTTPS_ONLY = "https_only_mode"
    const val SAFE_BROWSING = "safe_browsing_enabled"
    const val UA_PRESET = "ua_preset"
    const val CUSTOM_UA = "custom_ua"
    const val DOH_PROVIDER = "doh_provider"
    const val CUSTOM_DOH = "custom_doh_endpoint"
    const val PROXY_ENABLED = "proxy_enabled"
    const val PROXY_TYPE = "proxy_type"
    const val PROXY_HOST = "proxy_host"
    const val PROXY_PORT = "proxy_port"
    const val APP_LOCK = "app_lock_enabled"
    const val BIOMETRIC_LOCK = "biometric_lock_enabled"
    const val LOCK_GHOST_TABS = "lock_ghost_tabs_enabled"
    const val LOCK_TIMEOUT = "app_lock_timeout_sec"

    const val BURN_TABS = "burn_tabs"
    const val BURN_COOKIES = "burn_cookies"
    const val BURN_CACHE = "burn_cache"
    const val BURN_HISTORY = "burn_history"
    const val BURN_STORAGE = "burn_storage"

    const val FORCED_DARK = "forced_dark_global"
    const val READER_FONT = "reader_font_family"
    const val READER_SIZE = "reader_font_size"
    const val READER_LINE_HEIGHT = "reader_line_height"
    const val READER_THEME = "reader_theme"
    const val BG_MEDIA = "bg_media_playback"
    const val AUTO_PIP = "auto_pip_on_home"
    const val ULTRA_DATA_SAVER = "ultra_data_saver"
    const val MAX_LIVE_WEBVIEWS = "max_live_webviews"
    const val PRELOAD_WEBVIEW = "preload_new_tab_webview"

    const val TOTAL_ADS_BLOCKED = "total_ads_blocked"
    const val TOTAL_TRACKERS_KILLED = "total_trackers_killed"
    const val TOTAL_BYTES_SAVED = "total_bytes_saved"
    const val ACTIVE_WORKSPACE_ID = "active_workspace_id"

    const val DESIGN_STYLE_PRESET = "design_style_preset"
    const val COLOR_SURFACE_MODE = "color_surface_mode"
    const val UI_DENSITY_MODE = "ui_density_mode"
    const val ANIMATION_SPEED = "animation_speed"
    const val UI_SCALE = "ui_scale"
    const val REDUCED_MOTION = "reduced_motion"
    const val VERTICAL_TAB_DRAWER = "vertical_tab_drawer"
    const val USER_PROFILE_MODE = "user_profile_mode"
    const val CUSTOM_FONT_PATH = "custom_font_path"
    const val FONT_WEIGHT_MODE = "font_weight_mode"
    const val LETTER_SPACING_SP = "letter_spacing_sp"
    const val BUTTON_SHAPE_PRESET = "button_shape_preset"
    const val BUTTON_STYLE_PRESET = "button_style_preset"
    const val BUTTON_HEIGHT_DP = "button_height_dp"
    const val THUMB_ZONE_ANCHOR = "thumb_zone_anchor"
    const val LIQUID_GLASS_TOP_BAR = "liquid_glass_top_bar"
    const val FLOATING_MEDIA_PILL = "floating_media_pill"
    const val AI_ACCENT_LINING = "ai_accent_lining"
    const val RESTRICTED_BLUR_ONLY = "restricted_blur_only"

    const val PERFORMANCE_PROFILE = "performance_profile_mode"
    const val NETWORK_PROFILE = "network_profile_mode"
    const val GAMING_MODE = "gaming_mode_enabled"
    const val DNS_CACHE_ENABLED = "dns_cache_enabled"

    const val ADULT_PROTECTION = "adult_content_protection_enabled"
    const val ADULT_SAFESEARCH = "adult_safesearch_enabled"
    const val ADULT_PIN_LOCK = "adult_pin_lock_enabled"
    const val TOTAL_ADULT_BLOCKS = "total_adult_blocks_count"

    const val WEBSITE_LOCK_POLICY = "website_lock_default_policy"
    const val BLOCK_POPUPS = "block_unwanted_popups"
    const val BLOCK_REDIRECTS = "block_suspicious_redirects"
    const val ASK_EXTERNAL_NAV = "ask_before_external_navigation"
    const val BLOCK_UNSOLICITED_TABS = "block_unsolicited_new_tabs"
    const val PHISHING_PROTECTION = "phishing_protection_enabled"

    const val MEDIA_LONG_PRESS = "media_long_press_menu_enabled"
    const val MEDIA_IMAGE_DL = "media_image_download_enabled"
    const val MEDIA_VIDEO_DL = "media_video_download_enabled"
    const val MEDIA_GIF_DL = "media_gif_download_enabled"
    const val MEDIA_SHOW_PREVIEW = "media_show_preview"
    const val MEDIA_SHOW_METADATA = "media_show_metadata"
    const val MEDIA_ASK_BEFORE_DL = "media_ask_before_download"
    const val MEDIA_AUTO_IMAGES = "media_auto_download_images"
    const val MEDIA_AUTO_VIDEOS = "media_auto_download_videos"
    const val MEDIA_NOTIFICATIONS = "media_download_notifications"
    const val PRIVATE_STORAGE_ONLY = "private_storage_default_only"
    const val AUTO_GALLERY_EXPORT = "auto_gallery_export"
    const val AUTO_PUBLIC_DL_EXPORT = "auto_public_downloads_export"
    const val DOWNLOAD_RETENTION_DAYS = "download_retention_days"
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey(PrefKeys.ONBOARDING_DONE)
        val THEME_PRESET = stringPreferencesKey(PrefKeys.THEME_PRESET)
        val HOME_UI_STYLE = stringPreferencesKey(PrefKeys.HOME_UI_STYLE)
        val ACCENT_HEX = stringPreferencesKey(PrefKeys.ACCENT_HEX)
        val DYNAMIC_GRADIENT = booleanPreferencesKey(PrefKeys.DYNAMIC_GRADIENT)
        val CORNER_RADIUS = floatPreferencesKey(PrefKeys.CORNER_RADIUS)
        val GLASS_OPACITY = floatPreferencesKey(PrefKeys.GLASS_OPACITY)
        val BLUR_INTENSITY = floatPreferencesKey(PrefKeys.BLUR_INTENSITY)
        val FONT_PRESET = stringPreferencesKey(PrefKeys.FONT_PRESET)
        val WEB_TEXT_ZOOM = intPreferencesKey(PrefKeys.WEB_TEXT_ZOOM)
        val FLOATING_DOCK = booleanPreferencesKey(PrefKeys.FLOATING_DOCK)
        val TOOLBAR_AT_TOP = booleanPreferencesKey(PrefKeys.TOOLBAR_AT_TOP)
        val AI_SEARCH_MODE = booleanPreferencesKey(PrefKeys.AI_SEARCH_MODE)
        val MCP_ENABLED = booleanPreferencesKey(PrefKeys.MCP_ENABLED)
        val MCP_PORT = intPreferencesKey(PrefKeys.MCP_PORT)
        val SPOTLIGHT_GLOW = booleanPreferencesKey(PrefKeys.SPOTLIGHT_GLOW)
        val MONO_BADGES = booleanPreferencesKey(PrefKeys.MONO_BADGES)
        val SPEED_DIAL_COLS = intPreferencesKey(PrefKeys.SPEED_DIAL_COLS)
        val AI_FILTER_BETA = booleanPreferencesKey(PrefKeys.AI_FILTER_BETA)
        val TOTAL_AI_BLOCKS = longPreferencesKey(PrefKeys.TOTAL_AI_BLOCKS)
        val FAST_DNS_PREFETCH = booleanPreferencesKey(PrefKeys.FAST_DNS_PREFETCH)

        val TOOLBAR_LAYOUT = stringPreferencesKey(PrefKeys.TOOLBAR_LAYOUT)
        val TOOLBAR_DENSITY = stringPreferencesKey(PrefKeys.TOOLBAR_DENSITY)
        val AUTO_HIDE_TOOLBARS = booleanPreferencesKey(PrefKeys.AUTO_HIDE_TOOLBARS)
        val TAB_SWITCHER_STYLE = stringPreferencesKey(PrefKeys.TAB_SWITCHER_STYLE)
        val BOTTOM_SLOTS = stringPreferencesKey(PrefKeys.BOTTOM_SLOTS)

        val SHOW_GREETING = booleanPreferencesKey(PrefKeys.SHOW_GREETING)
        val GREETING_NAME = stringPreferencesKey(PrefKeys.GREETING_NAME)
        val SHOW_CLOCK = booleanPreferencesKey(PrefKeys.SHOW_CLOCK)
        val SHOW_STATS_BADGE = booleanPreferencesKey(PrefKeys.SHOW_STATS_BADGE)
        val BACKGROUND_STYLE = stringPreferencesKey(PrefKeys.BACKGROUND_STYLE)
        val WALLPAPER_URI = stringPreferencesKey(PrefKeys.WALLPAPER_URI)
        val WALLPAPER_BLUR = floatPreferencesKey(PrefKeys.WALLPAPER_BLUR)
        val WALLPAPER_DIM = floatPreferencesKey(PrefKeys.WALLPAPER_DIM)

        val SEARCH_SUGGESTIONS = booleanPreferencesKey(PrefKeys.SEARCH_SUGGESTIONS)
        val QUICK_ENGINE_BAR = booleanPreferencesKey(PrefKeys.QUICK_ENGINE_BAR)
        val LOCAL_AUTOCOMPLETE = booleanPreferencesKey(PrefKeys.LOCAL_AUTOCOMPLETE)
        val SEARCH_HISTORY_JSON = stringPreferencesKey(PrefKeys.SEARCH_HISTORY_JSON)

        val EDGE_SWIPE_NAV = booleanPreferencesKey(PrefKeys.EDGE_SWIPE_NAV)
        val EDGE_SWIPE_SENSITIVITY = floatPreferencesKey(PrefKeys.EDGE_SWIPE_SENSITIVITY)
        val PULL_TO_REFRESH = booleanPreferencesKey(PrefKeys.PULL_TO_REFRESH)
        val PULL_DOWN_SEARCH = booleanPreferencesKey(PrefKeys.PULL_DOWN_SEARCH)
        val ADDRESS_SWIPE_TABS = booleanPreferencesKey(PrefKeys.ADDRESS_SWIPE_TABS)
        val DOUBLE_TAP_TOOLBAR = stringPreferencesKey(PrefKeys.DOUBLE_TAP_TOOLBAR)
        val SHAKE_TO_BURN = booleanPreferencesKey(PrefKeys.SHAKE_TO_BURN)
        val VOLUME_SCROLL = booleanPreferencesKey(PrefKeys.VOLUME_SCROLL)
        val HAPTICS = booleanPreferencesKey(PrefKeys.HAPTICS)
        val SOUND_EFFECTS = booleanPreferencesKey(PrefKeys.SOUND_EFFECTS)
        val SOUND_PACK = stringPreferencesKey(PrefKeys.SOUND_PACK)
        val SOUND_VOLUME = floatPreferencesKey(PrefKeys.SOUND_VOLUME)
        val TTS_GUIDE = booleanPreferencesKey(PrefKeys.TTS_GUIDE)

        val AD_BLOCKER = booleanPreferencesKey(PrefKeys.AD_BLOCKER)
        val COSMETIC_FILTER = booleanPreferencesKey(PrefKeys.COSMETIC_FILTER)
        val COOKIE_AUTOBLOCK = booleanPreferencesKey(PrefKeys.COOKIE_AUTOBLOCK)
        val URL_STRIPPER = booleanPreferencesKey(PrefKeys.URL_STRIPPER)
        val GPC_ENABLED = booleanPreferencesKey(PrefKeys.GPC_ENABLED)
        val ANTI_FINGERPRINT = booleanPreferencesKey(PrefKeys.ANTI_FINGERPRINT)
        val FORCE_HARDWARE_LOCKDOWN = booleanPreferencesKey(PrefKeys.FORCE_HARDWARE_LOCKDOWN)
        val BLOCK_SCREENSHOTS_IN_GHOST = booleanPreferencesKey(PrefKeys.BLOCK_SCREENSHOTS_IN_GHOST)
        val BLOCK_3P_COOKIES = booleanPreferencesKey(PrefKeys.BLOCK_3P_COOKIES)
        val UNIFIED_SESSIONS = booleanPreferencesKey(PrefKeys.UNIFIED_SESSIONS)
        val SMART_OAUTH_COOKIES = booleanPreferencesKey(PrefKeys.SMART_OAUTH_COOKIES)
        val STEALTH_ONION_MODE = booleanPreferencesKey(PrefKeys.STEALTH_ONION_MODE)
        val HTTPS_ONLY = booleanPreferencesKey(PrefKeys.HTTPS_ONLY)
        val SAFE_BROWSING = booleanPreferencesKey(PrefKeys.SAFE_BROWSING)
        val UA_PRESET = stringPreferencesKey(PrefKeys.UA_PRESET)
        val CUSTOM_UA = stringPreferencesKey(PrefKeys.CUSTOM_UA)
        val DOH_PROVIDER = stringPreferencesKey(PrefKeys.DOH_PROVIDER)
        val CUSTOM_DOH = stringPreferencesKey(PrefKeys.CUSTOM_DOH)
        val PROXY_ENABLED = booleanPreferencesKey(PrefKeys.PROXY_ENABLED)
        val PROXY_TYPE = stringPreferencesKey(PrefKeys.PROXY_TYPE)
        val PROXY_HOST = stringPreferencesKey(PrefKeys.PROXY_HOST)
        val PROXY_PORT = intPreferencesKey(PrefKeys.PROXY_PORT)
        val APP_LOCK = booleanPreferencesKey(PrefKeys.APP_LOCK)
        val BIOMETRIC_LOCK = booleanPreferencesKey(PrefKeys.BIOMETRIC_LOCK)
        val LOCK_GHOST_TABS = booleanPreferencesKey(PrefKeys.LOCK_GHOST_TABS)
        val LOCK_TIMEOUT = intPreferencesKey(PrefKeys.LOCK_TIMEOUT)

        val BURN_TABS = booleanPreferencesKey(PrefKeys.BURN_TABS)
        val BURN_COOKIES = booleanPreferencesKey(PrefKeys.BURN_COOKIES)
        val BURN_CACHE = booleanPreferencesKey(PrefKeys.BURN_CACHE)
        val BURN_HISTORY = booleanPreferencesKey(PrefKeys.BURN_HISTORY)
        val BURN_STORAGE = booleanPreferencesKey(PrefKeys.BURN_STORAGE)

        val FORCED_DARK = booleanPreferencesKey(PrefKeys.FORCED_DARK)
        val READER_FONT = stringPreferencesKey(PrefKeys.READER_FONT)
        val READER_SIZE = floatPreferencesKey(PrefKeys.READER_SIZE)
        val READER_LINE_HEIGHT = floatPreferencesKey(PrefKeys.READER_LINE_HEIGHT)
        val READER_THEME = stringPreferencesKey(PrefKeys.READER_THEME)
        val BG_MEDIA = booleanPreferencesKey(PrefKeys.BG_MEDIA)
        val AUTO_PIP = booleanPreferencesKey(PrefKeys.AUTO_PIP)
        val ULTRA_DATA_SAVER = booleanPreferencesKey(PrefKeys.ULTRA_DATA_SAVER)
        val MAX_LIVE_WEBVIEWS = intPreferencesKey(PrefKeys.MAX_LIVE_WEBVIEWS)
        val PRELOAD_WEBVIEW = booleanPreferencesKey(PrefKeys.PRELOAD_WEBVIEW)

        val TOTAL_ADS_BLOCKED = longPreferencesKey(PrefKeys.TOTAL_ADS_BLOCKED)
        val TOTAL_TRACKERS_KILLED = longPreferencesKey(PrefKeys.TOTAL_TRACKERS_KILLED)
        val TOTAL_BYTES_SAVED = longPreferencesKey(PrefKeys.TOTAL_BYTES_SAVED)
        val ACTIVE_WORKSPACE_ID = longPreferencesKey(PrefKeys.ACTIVE_WORKSPACE_ID)

        // Visual Customization Studio extra keys
        val DESIGN_STYLE_PRESET = stringPreferencesKey(PrefKeys.DESIGN_STYLE_PRESET)
        val COLOR_SURFACE_MODE = stringPreferencesKey(PrefKeys.COLOR_SURFACE_MODE)
        val UI_DENSITY_MODE = stringPreferencesKey(PrefKeys.UI_DENSITY_MODE)
        val ANIMATION_SPEED = stringPreferencesKey(PrefKeys.ANIMATION_SPEED)
        val UI_SCALE = floatPreferencesKey(PrefKeys.UI_SCALE)
        val REDUCED_MOTION = booleanPreferencesKey(PrefKeys.REDUCED_MOTION)
        val VERTICAL_TAB_DRAWER = booleanPreferencesKey(PrefKeys.VERTICAL_TAB_DRAWER)
        val USER_PROFILE_MODE = stringPreferencesKey(PrefKeys.USER_PROFILE_MODE)
        val CUSTOM_FONT_PATH = stringPreferencesKey(PrefKeys.CUSTOM_FONT_PATH)
        val FONT_WEIGHT_MODE = stringPreferencesKey(PrefKeys.FONT_WEIGHT_MODE)
        val LETTER_SPACING_SP = floatPreferencesKey(PrefKeys.LETTER_SPACING_SP)
        val BUTTON_SHAPE_PRESET = stringPreferencesKey(PrefKeys.BUTTON_SHAPE_PRESET)
        val BUTTON_STYLE_PRESET = stringPreferencesKey(PrefKeys.BUTTON_STYLE_PRESET)
        val BUTTON_HEIGHT_DP = intPreferencesKey(PrefKeys.BUTTON_HEIGHT_DP)
        val THUMB_ZONE_ANCHOR = booleanPreferencesKey(PrefKeys.THUMB_ZONE_ANCHOR)
        val LIQUID_GLASS_TOP_BAR = booleanPreferencesKey(PrefKeys.LIQUID_GLASS_TOP_BAR)
        val FLOATING_MEDIA_PILL = booleanPreferencesKey(PrefKeys.FLOATING_MEDIA_PILL)
        val AI_ACCENT_LINING = booleanPreferencesKey(PrefKeys.AI_ACCENT_LINING)
        val RESTRICTED_BLUR_ONLY = booleanPreferencesKey(PrefKeys.RESTRICTED_BLUR_ONLY)

        // Performance, Network & Gaming
        val PERFORMANCE_PROFILE = stringPreferencesKey(PrefKeys.PERFORMANCE_PROFILE)
        val NETWORK_PROFILE = stringPreferencesKey(PrefKeys.NETWORK_PROFILE)
        val GAMING_MODE = booleanPreferencesKey(PrefKeys.GAMING_MODE)
        val DNS_CACHE_ENABLED = booleanPreferencesKey(PrefKeys.DNS_CACHE_ENABLED)

        // 18+ Content Protection
        val ADULT_PROTECTION = booleanPreferencesKey(PrefKeys.ADULT_PROTECTION)
        val ADULT_SAFESEARCH = booleanPreferencesKey(PrefKeys.ADULT_SAFESEARCH)
        val ADULT_PIN_LOCK = booleanPreferencesKey(PrefKeys.ADULT_PIN_LOCK)
        val TOTAL_ADULT_BLOCKS = longPreferencesKey(PrefKeys.TOTAL_ADULT_BLOCKS)

        // Website Lock & Navigation Protection
        val WEBSITE_LOCK_POLICY = stringPreferencesKey(PrefKeys.WEBSITE_LOCK_POLICY)
        val BLOCK_POPUPS = booleanPreferencesKey(PrefKeys.BLOCK_POPUPS)
        val BLOCK_REDIRECTS = booleanPreferencesKey(PrefKeys.BLOCK_REDIRECTS)
        val ASK_EXTERNAL_NAV = booleanPreferencesKey(PrefKeys.ASK_EXTERNAL_NAV)
        val BLOCK_UNSOLICITED_TABS = booleanPreferencesKey(PrefKeys.BLOCK_UNSOLICITED_TABS)
        val PHISHING_PROTECTION = booleanPreferencesKey(PrefKeys.PHISHING_PROTECTION)

        // Universal Long-Press Media Download & Private Storage
        val MEDIA_LONG_PRESS = booleanPreferencesKey(PrefKeys.MEDIA_LONG_PRESS)
        val MEDIA_IMAGE_DL = booleanPreferencesKey(PrefKeys.MEDIA_IMAGE_DL)
        val MEDIA_VIDEO_DL = booleanPreferencesKey(PrefKeys.MEDIA_VIDEO_DL)
        val MEDIA_GIF_DL = booleanPreferencesKey(PrefKeys.MEDIA_GIF_DL)
        val MEDIA_SHOW_PREVIEW = booleanPreferencesKey(PrefKeys.MEDIA_SHOW_PREVIEW)
        val MEDIA_SHOW_METADATA = booleanPreferencesKey(PrefKeys.MEDIA_SHOW_METADATA)
        val MEDIA_ASK_BEFORE_DL = booleanPreferencesKey(PrefKeys.MEDIA_ASK_BEFORE_DL)
        val MEDIA_AUTO_IMAGES = booleanPreferencesKey(PrefKeys.MEDIA_AUTO_IMAGES)
        val MEDIA_AUTO_VIDEOS = booleanPreferencesKey(PrefKeys.MEDIA_AUTO_VIDEOS)
        val MEDIA_NOTIFICATIONS = booleanPreferencesKey(PrefKeys.MEDIA_NOTIFICATIONS)
        val PRIVATE_STORAGE_ONLY = booleanPreferencesKey(PrefKeys.PRIVATE_STORAGE_ONLY)
        val AUTO_GALLERY_EXPORT = booleanPreferencesKey(PrefKeys.AUTO_GALLERY_EXPORT)
        val AUTO_PUBLIC_DL_EXPORT = booleanPreferencesKey(PrefKeys.AUTO_PUBLIC_DL_EXPORT)
        val DOWNLOAD_RETENTION_DAYS = intPreferencesKey(PrefKeys.DOWNLOAD_RETENTION_DAYS)
    }

    val preferencesFlow: Flow<BrowserPreferences> = context.browserDataStore.data
        .catch { emit(emptyPreferences()) }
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
                designStylePreset = prefs[Keys.DESIGN_STYLE_PRESET]?.let(DesignStylePreset::fromId) ?: DesignStylePreset.GLASSMORPHISM,
                colorSurfaceMode = prefs[Keys.COLOR_SURFACE_MODE]?.let(ColorSurfaceMode::fromId) ?: ColorSurfaceMode.DARK,
                homeUiStyle = prefs[Keys.HOME_UI_STYLE]?.let(HomeUiStyle::fromId) ?: HomeUiStyle.CLEAN_DISCOVERY,
                accentHex = prefs[Keys.ACCENT_HEX] ?: "auto",
                dynamicGradientEnabled = prefs[Keys.DYNAMIC_GRADIENT] ?: true,
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22f,
                glassOpacity = prefs[Keys.GLASS_OPACITY] ?: 0.90f,
                blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 22f,
                fontPreset = prefs[Keys.FONT_PRESET]?.let(BrowserFontPreset::fromId) ?: BrowserFontPreset.PLUS_JAKARTA_SANS,
                fontWeightMode = prefs[Keys.FONT_WEIGHT_MODE]?.let(com.example.core.config.FontWeightMode::fromId) ?: com.example.core.config.FontWeightMode.REGULAR,
                letterSpacingSp = (prefs[Keys.LETTER_SPACING_SP] ?: 0.0f).coerceIn(-0.4f, 1.2f),
                customFontPath = prefs[Keys.CUSTOM_FONT_PATH],
                uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
                uiDensityMode = prefs[Keys.UI_DENSITY_MODE]?.let(UiDensityMode::fromId) ?: UiDensityMode.COMFORTABLE,
                animationSpeed = prefs[Keys.ANIMATION_SPEED]?.let(AnimationSpeedPreset::fromId) ?: AnimationSpeedPreset.NORMAL_1X,
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                verticalTabDrawerEnabled = prefs[Keys.VERTICAL_TAB_DRAWER] ?: false,
                userProfileMode = prefs[Keys.USER_PROFILE_MODE]?.let(UserProfileMode::fromId) ?: UserProfileMode.DEFAULT,
                webTextZoomPercent = prefs[Keys.WEB_TEXT_ZOOM] ?: 100,
                floatingBottomDock = prefs[Keys.FLOATING_DOCK] ?: true,
                toolbarAtTop = prefs[Keys.TOOLBAR_AT_TOP] ?: false,
                spotlightGlowEnabled = prefs[Keys.SPOTLIGHT_GLOW] ?: true,
                monochromeEngineBadges = prefs[Keys.MONO_BADGES] ?: false,
                speedDialColumns = (prefs[Keys.SPEED_DIAL_COLS] ?: 4).coerceIn(3, 5),
                buttonShapePreset = prefs[Keys.BUTTON_SHAPE_PRESET]?.let(com.example.core.config.ButtonShapePreset::fromId) ?: com.example.core.config.ButtonShapePreset.SQUIRCLE,
                buttonStylePreset = prefs[Keys.BUTTON_STYLE_PRESET]?.let(com.example.core.config.ButtonStylePreset::fromId) ?: com.example.core.config.ButtonStylePreset.FILLED,
                buttonHeightDp = (prefs[Keys.BUTTON_HEIGHT_DP] ?: 48).coerceIn(48, 60),
                thumbZoneAnchor = prefs[Keys.THUMB_ZONE_ANCHOR] ?: true,
                liquidGlassTopBar = prefs[Keys.LIQUID_GLASS_TOP_BAR] ?: true,
                floatingMediaPill = prefs[Keys.FLOATING_MEDIA_PILL] ?: true,
                aiAccentLining = prefs[Keys.AI_ACCENT_LINING] ?: true,
                restrictedBlurOnly = prefs[Keys.RESTRICTED_BLUR_ONLY] ?: true,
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
                searchHistory = decodeSearchHistoryJson(prefs[Keys.SEARCH_HISTORY_JSON]),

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
                forceHardwareLockdownEnabled = prefs[Keys.FORCE_HARDWARE_LOCKDOWN] ?: true,
                blockScreenshotsInGhost = prefs[Keys.BLOCK_SCREENSHOTS_IN_GHOST] ?: false,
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

                performanceProfileMode = prefs[Keys.PERFORMANCE_PROFILE]?.let(PerformanceProfileMode::fromId) ?: PerformanceProfileMode.BALANCED,
                networkProfileMode = prefs[Keys.NETWORK_PROFILE]?.let(NetworkProfileMode::fromId) ?: NetworkProfileMode.STANDARD,
                gamingModeEnabled = prefs[Keys.GAMING_MODE] ?: false,
                dnsCacheEnabled = prefs[Keys.DNS_CACHE_ENABLED] ?: true,

                adultContentProtectionEnabled = prefs[Keys.ADULT_PROTECTION] ?: false,
                adultSafeSearchEnabled = prefs[Keys.ADULT_SAFESEARCH] ?: false,
                adultPinLockEnabled = prefs[Keys.ADULT_PIN_LOCK] ?: false,
                totalAdultBlocksCount = prefs[Keys.TOTAL_ADULT_BLOCKS] ?: 0L,

                websiteLockDefaultPolicy = prefs[Keys.WEBSITE_LOCK_POLICY]?.let(WebsiteLockPolicy::fromId) ?: WebsiteLockPolicy.STRICT_SAME_ORIGIN,
                blockUnwantedPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
                blockSuspiciousRedirects = prefs[Keys.BLOCK_REDIRECTS] ?: true,
                askBeforeExternalNavigation = prefs[Keys.ASK_EXTERNAL_NAV] ?: false,
                blockUnsolicitedNewTabs = prefs[Keys.BLOCK_UNSOLICITED_TABS] ?: true,
                phishingProtectionEnabled = prefs[Keys.PHISHING_PROTECTION] ?: true,

                mediaLongPressMenuEnabled = prefs[Keys.MEDIA_LONG_PRESS] ?: true,
                mediaImageDownloadEnabled = prefs[Keys.MEDIA_IMAGE_DL] ?: true,
                mediaVideoDownloadEnabled = prefs[Keys.MEDIA_VIDEO_DL] ?: true,
                mediaGifDownloadEnabled = prefs[Keys.MEDIA_GIF_DL] ?: true,
                mediaShowPreview = prefs[Keys.MEDIA_SHOW_PREVIEW] ?: true,
                mediaShowMetadata = prefs[Keys.MEDIA_SHOW_METADATA] ?: true,
                mediaAskBeforeDownload = prefs[Keys.MEDIA_ASK_BEFORE_DL] ?: true,
                mediaAutoDownloadImages = prefs[Keys.MEDIA_AUTO_IMAGES] ?: false,
                mediaAutoDownloadVideos = prefs[Keys.MEDIA_AUTO_VIDEOS] ?: false,
                mediaDownloadNotifications = prefs[Keys.MEDIA_NOTIFICATIONS] ?: true,
                privateStorageDefaultOnly = prefs[Keys.PRIVATE_STORAGE_ONLY] ?: true,
                autoGalleryExport = prefs[Keys.AUTO_GALLERY_EXPORT] ?: false,
                autoPublicDownloadsExport = prefs[Keys.AUTO_PUBLIC_DL_EXPORT] ?: false,
                downloadRetentionDays = prefs[Keys.DOWNLOAD_RETENTION_DAYS] ?: 0,

                totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
                totalTrackersKilled = prefs[Keys.TOTAL_TRACKERS_KILLED] ?: 0L,
                totalBytesSaved = prefs[Keys.TOTAL_BYTES_SAVED] ?: 0L,
                activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE_ID] ?: 1L
            )
        }

    suspend fun setThemePreset(preset: ThemePreset) = context.browserDataStore.edit {
        it[Keys.THEME_PRESET] = preset.id
        it[Keys.COLOR_SURFACE_MODE] = when {
            preset.isLight -> ColorSurfaceMode.LIGHT.id
            preset == ThemePreset.OLED_PITCH_BLACK -> ColorSurfaceMode.OLED_BLACK.id
            else -> ColorSurfaceMode.DARK.id
        }
        it[Keys.ACCENT_HEX] = "auto"
    }

    suspend fun setHomeUiStyle(style: HomeUiStyle) = context.browserDataStore.edit {
        it[Keys.HOME_UI_STYLE] = style.id
    }

    suspend fun resetAppearanceToDefaults() = context.browserDataStore.edit {
        it[Keys.THEME_PRESET] = ThemePreset.OBSIDIAN_PRO.id
        it[Keys.HOME_UI_STYLE] = HomeUiStyle.CLEAN_DISCOVERY.id
        it[Keys.DESIGN_STYLE_PRESET] = DesignStylePreset.GLASSMORPHISM.id
        it[Keys.COLOR_SURFACE_MODE] = ColorSurfaceMode.DARK.id
        it[Keys.ACCENT_HEX] = "auto"
        it[Keys.DYNAMIC_GRADIENT] = true
        it[Keys.CORNER_RADIUS] = 22f
        it[Keys.GLASS_OPACITY] = 0.90f
        it[Keys.BLUR_INTENSITY] = 22f
        it[Keys.FONT_PRESET] = BrowserFontPreset.PLUS_JAKARTA_SANS.id
        it[Keys.FONT_WEIGHT_MODE] = com.example.core.config.FontWeightMode.REGULAR.id
        it[Keys.LETTER_SPACING_SP] = 0.0f
        it[Keys.CUSTOM_FONT_PATH] = ""
        it[Keys.UI_SCALE] = 1.0f
        it[Keys.UI_DENSITY_MODE] = UiDensityMode.COMFORTABLE.id
        it[Keys.ANIMATION_SPEED] = AnimationSpeedPreset.NORMAL_1X.id
        it[Keys.REDUCED_MOTION] = false
        it[Keys.FLOATING_DOCK] = true
        it[Keys.TOOLBAR_AT_TOP] = false
        it[Keys.TOOLBAR_LAYOUT] = ToolbarLayoutMode.FLOATING_PILL.id
        it[Keys.TOOLBAR_DENSITY] = ToolbarDensity.BALANCED.id
        it[Keys.SPOTLIGHT_GLOW] = true
        it[Keys.MONO_BADGES] = false
        it[Keys.SPEED_DIAL_COLS] = 4
        it[Keys.BUTTON_SHAPE_PRESET] = com.example.core.config.ButtonShapePreset.SQUIRCLE.id
        it[Keys.BUTTON_STYLE_PRESET] = com.example.core.config.ButtonStylePreset.FILLED.id
        it[Keys.BUTTON_HEIGHT_DP] = 48
        it[Keys.THUMB_ZONE_ANCHOR] = true
        it[Keys.LIQUID_GLASS_TOP_BAR] = true
        it[Keys.FLOATING_MEDIA_PILL] = true
        it[Keys.AI_ACCENT_LINING] = true
        it[Keys.RESTRICTED_BLUR_ONLY] = true
        it[Keys.BACKGROUND_STYLE] = BackgroundStyle.SOLID.id
        it[Keys.WALLPAPER_URI] = ""
        it[Keys.WALLPAPER_BLUR] = 16f
        it[Keys.WALLPAPER_DIM] = 0.45f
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

    suspend fun recordBlockedMetrics(ads: Long = 0L, trackers: Long = 0L, bytesSaved: Long = 0L, aiBlocks: Long = 0L, adultBlocks: Long = 0L) {
        runCatching {
            context.browserDataStore.edit {
                if (ads > 0) it[Keys.TOTAL_ADS_BLOCKED] = (it[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + ads
                if (trackers > 0) it[Keys.TOTAL_TRACKERS_KILLED] = (it[Keys.TOTAL_TRACKERS_KILLED] ?: 0L) + trackers
                if (bytesSaved > 0) it[Keys.TOTAL_BYTES_SAVED] = (it[Keys.TOTAL_BYTES_SAVED] ?: 0L) + bytesSaved
                if (aiBlocks > 0) it[Keys.TOTAL_AI_BLOCKS] = (it[Keys.TOTAL_AI_BLOCKS] ?: 0L) + aiBlocks
                if (adultBlocks > 0) it[Keys.TOTAL_ADULT_BLOCKS] = (it[Keys.TOTAL_ADULT_BLOCKS] ?: 0L) + adultBlocks
            }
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

    suspend fun recordSearchHistoryQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        runCatching {
            context.browserDataStore.edit { prefs ->
                val current = decodeSearchHistoryJson(prefs[Keys.SEARCH_HISTORY_JSON])
                val updated = listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }
                prefs[Keys.SEARCH_HISTORY_JSON] = encodeSearchHistoryJson(updated.take(40))
            }
        }
    }

    suspend fun deleteSearchHistoryQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        runCatching {
            context.browserDataStore.edit { prefs ->
                val current = decodeSearchHistoryJson(prefs[Keys.SEARCH_HISTORY_JSON])
                val updated = current.filterNot { it.equals(clean, ignoreCase = true) }
                prefs[Keys.SEARCH_HISTORY_JSON] = encodeSearchHistoryJson(updated)
            }
        }
    }

    suspend fun clearSearchHistory() {
        runCatching {
            context.browserDataStore.edit { prefs ->
                prefs[Keys.SEARCH_HISTORY_JSON] = "[]"
            }
        }
    }

    suspend fun resetDefaults() = context.browserDataStore.edit { it.clear() }

    suspend fun update(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.browserDataStore.edit { mutable -> transform(mutable) }
    }

    companion object {
        fun decodeSearchHistoryJson(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeSearchHistoryJson(list: List<String>): String {
            val arr = JSONArray()
            list.forEach { item ->
                val clean = item.trim()
                if (clean.isNotEmpty()) arr.put(clean)
            }
            return arr.toString()
        }
    }
}

package com.example.core.config

/**
 * Single source of truth for Ayush Khoj Browser identity and engine constants.
 * Rename [APP_DISPLAY_NAME] or [CODE_NAME] here to rebrand throughout the app.
 */
object BrowserConfig {
    const val APP_DISPLAY_NAME = "Ayush Khoj"
    const val CODE_NAME = "AetherBrowse"
    const val PACKAGE_ID = "com.ayushkhoj.browser"
    const val REPO_NAME = "Ayush-Khoj-Browser"
    const val VERSION_NAME = "2.1.0"
    const val AUTHOR_NAME = "Ayush Mondal"
    const val AUTHOR_GRADE = "Class 9th"
    const val COPYRIGHT_NOTICE = "© 2026 Ayush Mondal. All Rights Reserved."
    const val NO_COPY_NOTICE = "Original work by Ayush Mondal. Do not copy, clone, or redistribute without written permission."
    const val AI_FILTER_BETA_TAG = "BETA TESTING"
    const val DEFAULT_HOME_URL = "about:aether-home"
    const val DEFAULT_USER_AGENT_TAG = "AyushKhoj/2.1"
    const val MAX_LIVE_WEBVIEWS = 3
    const val MAX_CLOSED_TABS_VAULT = 100
    const val DATABASE_NAME = "ayush_khoj_browser.db"
    const val PREFERENCES_NAME = "ayush_khoj_prefs"
    const val VAULT_PREFS_NAME = "ayush_khoj_secure_vault"
}

/**
 * Core architectural enums shared across data, engine, privacy, and UI layers.
 */
enum class ThemePreset(val id: String, val label: String, val isLight: Boolean, val previewBgHex: Long, val previewSurfaceHex: Long, val previewAccentHex: Long, val previewAccentEndHex: Long) {
    OBSIDIAN_PRO("obsidian_pro", "Obsidian Pro", false, 0xFF000000, 0xFF121214, 0xFF3B82F6, 0xFF60A5FA),
    TITANIUM_SLATE("titanium_slate", "Titanium Slate", false, 0xFF111318, 0xFF1C2029, 0xFFE2E8F0, 0xFF38BDF8),
    MIDNIGHT_AURORA("midnight_aurora", "Midnight Aurora", false, 0xFF0B0F19, 0xFF1A2235, 0xFF6366F1, 0xFFEC4899),
    MINIMALIST_PORCELAIN("minimalist_porcelain", "Minimalist Porcelain", true, 0xFFF8FAFC, 0xFFFFFFFF, 0xFF2563EB, 0xFF3B82F6),
    SOLAR_SAND("solar_sand", "Solar Sand", true, 0xFFFAF6F0, 0xFFFFFFFF, 0xFFC2410C, 0xFFEA580C),
    SAGE_CREAM("sage_cream", "Sage & Cream", true, 0xFFF4F1EA, 0xFFFFFFFF, 0xFF059669, 0xFF10B981),
    CYBER_AMBER("cyber_amber", "Cyber Amber", false, 0xFF0D0D0F, 0xFF18181B, 0xFFF59E0B, 0xFFFBBF24),
    NORD_FROST("nord_frost", "Nord Frost", false, 0xFF2E3440, 0xFF3B4252, 0xFF88C0D0, 0xFF81A1C1);

    companion object {
        fun fromId(id: String): ThemePreset = entries.firstOrNull { it.id == id } ?: OBSIDIAN_PRO
    }
}

enum class HomeUiStyle(val id: String, val label: String, val subtitle: String) {
    CLEAN_DISCOVERY("clean_discovery", "Clean Discovery", "Airy classic search center & crisp shortcut grid"),
    GLASS_LUXURY("glass_luxury", "Glass Luxury", "Translucent aurora cards & soft radial glow"),
    MINIMAL_ZEN("minimal_zen", "Minimal Zen", "Quiet distraction-free focus & slim controls"),
    NEON_CYBER("neon_cyber", "Neon Cyber", "Sharp technical borders & high-contrast accents");

    companion object {
        fun fromId(id: String): HomeUiStyle = entries.firstOrNull { it.id == id } ?: CLEAN_DISCOVERY
    }
}

enum class SoundPack(val id: String, val label: String) {
    CRYSTAL("crystal", "Crystal"),
    MECHANICAL("mechanical", "Mechanical"),
    SOFT_ZEN("soft_zen", "Soft Zen"),
    OFF("off", "Silent");

    companion object {
        fun fromId(id: String): SoundPack = entries.firstOrNull { it.id == id } ?: CRYSTAL
    }
}

enum class ToolbarLayoutMode(val id: String, val label: String) {
    TOP_BAR("top_bar", "Top Bar"),
    BOTTOM_ERGONOMIC("bottom_ergonomic", "Bottom Ergonomic"),
    SPLIT_TOP_BOTTOM("split_top_bottom", "Split Top + Bottom"),
    UNIFIED_MINIMAL_BOTTOM("unified_minimal_bottom", "Unified Minimal"),
    FLOATING_PILL("floating_pill", "Floating Detached Pill");

    companion object {
        fun fromId(id: String): ToolbarLayoutMode = entries.firstOrNull { it.id == id } ?: FLOATING_PILL
    }
}

enum class ToolbarDensity(val id: String, val label: String, val heightDp: Int) {
    COMPACT("compact", "Compact", 48),
    BALANCED("balanced", "Balanced", 56),
    COMFORTABLE("comfortable", "Comfortable", 64);

    companion object {
        fun fromId(id: String): ToolbarDensity = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class TabSwitcherStyle(val id: String, val label: String) {
    CARD_GRID("card_grid", "Visual Grid"),
    VERTICAL_LIST("vertical_list", "Minimal List"),
    HORIZONTAL_CAROUSEL("horizontal_carousel", "Stacked Carousel"),
    BOTTOM_STRIP("bottom_strip", "Compact Strip");

    companion object {
        fun fromId(id: String): TabSwitcherStyle = entries.firstOrNull { it.id == id } ?: CARD_GRID
    }
}

enum class BrowserFontPreset(val id: String, val label: String) {
    PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans"),
    INTER("inter", "Inter"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk"),
    PLAYFAIR_SERIF("playfair", "Playfair Serif"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono");

    companion object {
        fun fromId(id: String): BrowserFontPreset = entries.firstOrNull { it.id == id } ?: PLUS_JAKARTA_SANS
    }
}

enum class ToolbarAction(val id: String, val label: String) {
    BACK("back", "Back"),
    FORWARD("forward", "Forward"),
    HOME("home", "Home"),
    TABS("tabs", "Tabs"),
    SEARCH("search", "Search"),
    NEW_TAB("new_tab", "New Tab"),
    REFRESH("refresh", "Refresh"),
    BOOKMARKS("bookmarks", "Bookmarks"),
    DOWNLOADS("downloads", "Downloads"),
    SHIELD("shield", "Shield"),
    DARK_MODE("dark_mode", "Dark Mode"),
    READER("reader", "Reader"),
    BURN("burn", "Burn"),
    MENU("menu", "Menu");

    companion object {
        fun fromId(id: String): ToolbarAction = entries.firstOrNull { it.id == id } ?: HOME
    }
}

enum class DohProvider(val id: String, val label: String, val endpointUrl: String) {
    SYSTEM("system", "System DNS", ""),
    CLOUDFLARE("cloudflare", "Cloudflare 1.1.1.1", "https://cloudflare-dns.com/dns-query"),
    QUAD9("quad9", "Quad9", "https://dns.quad9.net/dns-query"),
    ADGUARD("adguard", "AdGuard DNS", "https://dns.adguard-dns.com/dns-query"),
    CUSTOM("custom", "Custom Endpoint", "");

    companion object {
        fun fromId(id: String): DohProvider = entries.firstOrNull { it.id == id } ?: CLOUDFLARE
    }
}

enum class UserAgentPreset(val id: String, val label: String) {
    DEFAULT("default", "Device Default"),
    STANDARD_MOBILE("standard_mobile", "Mobile Standard"),
    MOBILE_COMPACT("mobile_compact", "Mobile Compact"),
    DESKTOP_STANDARD("desktop_standard", "Desktop Standard"),
    DESKTOP_ALT("desktop_alt", "Desktop Alternate"),
    DESKTOP_LINUX("desktop_linux", "Desktop Linux"),
    PRIVACY_MASKED("privacy_masked", "Stealth Masked"),
    CUSTOM("custom", "Custom UA");

    companion object {
        fun fromId(id: String): UserAgentPreset = entries.firstOrNull { it.id == id } ?: STANDARD_MOBILE
    }
}

enum class DownloadStatus(val id: String) {
    QUEUED("queued"),
    DOWNLOADING("downloading"),
    PAUSED("paused"),
    COMPLETED("completed"),
    FAILED("failed"),
    CANCELLED("cancelled");

    companion object {
        fun fromId(id: String): DownloadStatus = entries.firstOrNull { it.id == id } ?: QUEUED
    }
}

enum class DownloadCategory(val id: String, val label: String) {
    ALL("all", "All"),
    VIDEO("video", "Videos"),
    AUDIO("audio", "Audio"),
    IMAGE("image", "Images"),
    DOCUMENT("document", "Docs"),
    APK("apk", "APKs"),
    ARCHIVE("archive", "Archives"),
    OTHER("other", "Other")
}

enum class UserscriptRunAt(val id: String) {
    DOCUMENT_START("document-start"),
    DOCUMENT_END("document-end"),
    DOCUMENT_IDLE("document-idle")
}

enum class BackgroundStyle(val id: String, val label: String) {
    OBSIDIAN_MESH("obsidian_mesh", "Aurora Mesh"),
    SOLID("solid", "Solid Color"),
    CUSTOM_IMAGE("custom_image", "Gallery Wallpaper")
}

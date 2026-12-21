package com.example.core.config

/**
 * Single source of truth for Ayush Khoj Browser identity and engine constants.
 * Rename [APP_DISPLAY_NAME] or [CODE_NAME] here to rebrand throughout the app.
 */
object BrowserConfig {
    const val APP_DISPLAY_NAME = "Ayush Khoj"
    const val CODE_NAME = "AetherBrowse"
    const val PACKAGE_ID = "com.ayushkhoj.browser"
    const val GITHUB_OWNER = "hackoilll000"
    const val REPO_NAME = "Ayush-Khoj-Browser"
    const val GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/$GITHUB_OWNER/$REPO_NAME/releases/latest"
    const val VERSION_NAME = "2.5.0"
    const val AUTHOR_NAME = "Ayush Mondal"
    const val AUTHOR_GRADE = "Class 9th"
    const val COPYRIGHT_NOTICE = "© 2026 Ayush Mondal. All Rights Reserved."
    const val NO_COPY_NOTICE = "Original work by Ayush Mondal. Do not copy, clone, or redistribute without written permission."
    const val AI_FILTER_BETA_TAG = "BETA TESTING"
    const val DEFAULT_HOME_URL = "about:aether-home"
    const val DEFAULT_USER_AGENT_TAG = "AyushKhoj/2.5"
    const val MAX_LIVE_WEBVIEWS = 3
    const val MAX_CLOSED_TABS_VAULT = 100
    const val DATABASE_NAME = "ayush_khoj_browser.db"
    const val PREFERENCES_NAME = "ayush_khoj_prefs"
    const val VAULT_PREFS_NAME = "ayush_khoj_secure_vault"
}

/**
 * Core architectural enums shared across data, engine, privacy, and UI layers.
 */
enum class ThemePreset(
    val id: String,
    val label: String,
    val isLight: Boolean,
    val previewBgHex: Long,
    val previewSurfaceHex: Long,
    val previewAccentHex: Long,
    val previewAccentEndHex: Long
) {
    OBSIDIAN_PRO("obsidian_pro", "Obsidian Pro", false, 0xFF0A0D14, 0xFF131824, 0xFF3B82F6, 0xFF60A5FA),
    GUNMETAL_GOLD("gunmetal_gold", "Gunmetal & Gold", false, 0xFF0D0E12, 0xFF181B22, 0xFFEAB308, 0xFFFDE047),
    MIDNIGHT_AURORA("midnight_aurora", "Midnight Aurora", false, 0xFF070B19, 0xFF141C33, 0xFF8B5CF6, 0xFF22D3EE),
    NORD_FROST("nord_frost", "Nord Frost", false, 0xFF242933, 0xFF2E3440, 0xFF88C0D0, 0xFF81A1C1),
    CYBER_AMBER("cyber_amber", "Cyber Amber", false, 0xFF0B0B0D, 0xFF16161B, 0xFFF59E0B, 0xFFFBBF24),
    TITANIUM_SLATE("titanium_slate", "Titanium Slate", false, 0xFF12151C, 0xFF1E232E, 0xFFE2E8F0, 0xFF7DD3FC),
    CREAMY_PORCELAIN("creamy_porcelain", "Creamy Porcelain", true, 0xFFFAF8F5, 0xFFFFFFFF, 0xFF1D4ED8, 0xFF3B82F6),
    SOLAR_SAND("solar_sand", "Solar Sand", true, 0xFFFCF7EE, 0xFFFFFFFF, 0xFFC2410C, 0xFFEA580C),
    SAGE_CREAM("sage_cream", "Sage & Cream", true, 0xFFF4F6F0, 0xFFFFFFFF, 0xFF047857, 0xFF10B981),
    OLED_PITCH_BLACK("oled_pitch_black", "OLED Pitch Black", false, 0xFF000000, 0xFF0B0D12, 0xFF60A5FA, 0xFFA5C8FF);

    companion object {
        fun fromId(id: String): ThemePreset = when (id) {
            "minimalist_porcelain" -> CREAMY_PORCELAIN
            "obsidian_slate" -> OBSIDIAN_PRO
            else -> entries.firstOrNull { it.id == id } ?: OBSIDIAN_PRO
        }
    }
}

enum class HomeUiStyle(val id: String, val label: String, val subtitle: String) {
    CLEAN_DISCOVERY("clean_discovery", "Clean Discovery", "Spacious search bar & crisp 4×2 shortcuts"),
    GLASS_LUXURY("glass_luxury", "Glass Luxury", "Frosted aurora cards & specular borders"),
    MINIMAL_ZEN("minimal_zen", "Minimal Zen", "Centered focus pill & slim monochrome bar"),
    NEON_CYBER("neon_cyber", "Neon Cyber", "Sharp technical borders & mono telemetry"),
    BENTO_GRID("bento_grid", "Bento Grid", "Modular dashboard cards & live stats"),
    CLASSIC_COMPACT("classic_compact", "Classic Compact", "Bottom omnibox & dense one-hand dock");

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
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
    ACCESSIBILITY_WIDE("accessibility_wide", "Accessibility Wide");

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
    IMAGE("image", "Images"),
    VIDEO("video", "Videos"),
    GIF("gif", "GIFs"),
    AUDIO("audio", "Audio"),
    DOCUMENT("document", "Docs"),
    ARCHIVE("archive", "Archives"),
    APK("apk", "APKs"),
    OTHER("other", "Other")
}

enum class NetworkProfileMode(val id: String, val label: String, val description: String) {
    STANDARD("standard", "Standard", "Normal browsing behavior and caching"),
    SPEED("speed", "Speed Mode", "Aggressive connection reuse, DoH & cache prioritization"),
    DATA_SAVER("data_saver", "Data Saver", "Reduces background traffic, preloading & heavy media");

    companion object {
        fun fromId(id: String): NetworkProfileMode = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class PerformanceProfileMode(val id: String, val label: String, val subtitle: String) {
    BALANCED("balanced", "Balanced", "Adaptive performance & battery"),
    SPEED("speed", "Speed", "Fast DNS, aggressive caching & connection reuse"),
    GAMING("gaming", "Gaming", "Prioritizes active game tab, WebGL & touch responsiveness"),
    BATTERY_SAVER("battery_saver", "Battery Saver", "Minimizes background tabs & extra animations"),
    PRIVACY("privacy", "Privacy", "Maximum tracker, cookie & fingerprint shielding"),
    SAFE_BROWSING("safe_browsing", "Safe Browsing", "Strict navigation guard, HTTPS-first & phishing blocks");

    companion object {
        fun fromId(id: String): PerformanceProfileMode = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class WebsiteLockPolicy(val id: String, val label: String) {
    STRICT_SAME_ORIGIN("strict_same_origin", "Strict Same-Origin (scheme + host + port)"),
    SAME_REGISTRABLE_DOMAIN("same_registrable_domain", "Same Site Domain (allows subdomains)");

    companion object {
        fun fromId(id: String): WebsiteLockPolicy = entries.firstOrNull { it.id == id } ?: STRICT_SAME_ORIGIN
    }
}

enum class WebsiteLockVisualState {
    UNLOCKED,
    LOCKED,
    LOCKED_BLOCKED_ATTEMPT
}

enum class UserscriptRunAt(val id: String) {
    DOCUMENT_START("document-start"),
    DOCUMENT_END("document-end"),
    DOCUMENT_IDLE("document-idle")
}

enum class BackgroundStyle(val id: String, val label: String) {
    OBSIDIAN_MESH("obsidian_mesh", "Aurora Mesh"),
    SOLID("solid", "Solid Color"),
    CUSTOM_IMAGE("custom_image", "Gallery Wallpaper");

    companion object {
        fun fromId(id: String): BackgroundStyle = entries.firstOrNull { it.id == id } ?: OBSIDIAN_MESH
    }
}

enum class DesignStylePreset(val id: String, val label: String, val subtitle: String = "") {
    GLASSMORPHISM("glassmorphism", "Glassmorphism", "Frosted blur transparency"),
    MINIMAL_ZEN("minimal_zen", "Minimalist Zen", "Borderless clean layout"),
    MATERIAL_SOFT("material_soft", "Material Soft", "Dynamic soft UI"),
    NEOBRUTALISM("neobrutalism", "Neobrutalism", "Thick borders & hard shadows"),
    CYBERPUNK_TERMINAL("cyberpunk_terminal", "Cyberpunk Terminal", "Neon dark accents");

    companion object {
        fun fromId(id: String): DesignStylePreset = entries.firstOrNull { it.id == id } ?: GLASSMORPHISM
    }
}

enum class ColorSurfaceMode(val id: String, val label: String) {
    DYNAMIC("dynamic", "Dynamic Color"),
    OBSIDIAN("obsidian", "Obsidian Dark"),
    TITANIUM("titanium", "Titanium"),
    AURORA("aurora", "Midnight Aurora"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    OLED_BLACK("oled_black", "OLED Black"),
    AUTO_SYSTEM("auto_system", "Auto System");

    companion object {
        fun fromId(id: String): ColorSurfaceMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class UiDensityMode(val id: String, val label: String, val paddingScale: Float = 1.0f) {
    COMPACT("compact", "Compact", 0.75f),
    BALANCED("balanced", "Balanced", 1.0f),
    COMFORTABLE("comfortable", "Comfortable", 1.2f),
    SPACIOUS("spacious", "Spacious", 1.4f);

    companion object {
        fun fromId(id: String): UiDensityMode = entries.firstOrNull { it.id == id } ?: COMFORTABLE
    }
}

enum class AnimationSpeedPreset(val id: String, val label: String, val multiplier: Float, val durationFactor: Float = 1.0f) {
    INSTANT("instant", "Instant", 0f, 0f),
    FAST("fast", "Fast", 0.5f, 0.5f),
    NORMAL("normal", "Normal", 1.0f, 1.0f),
    NORMAL_1X("normal_1x", "Normal", 1.0f, 1.0f),
    CINEMATIC("cinematic", "Cinematic", 1.5f, 1.5f);

    companion object {
        fun fromId(id: String): AnimationSpeedPreset = entries.firstOrNull { it.id == id } ?: NORMAL_1X
    }
}

enum class UserProfileMode(val id: String, val label: String) {
    MINOR("minor", "Minor (Kids)"),
    STUDENT("student", "Student Mode"),
    ADULT("adult", "Adult"),
    OLDER("older", "Old / Senior"),
    SENIOR("senior", "Old / Senior"),
    DEFAULT("default", "Default");

    val isSeniorLike: Boolean
        get() = this == SENIOR || this == OLDER

    val isMinorLocked: Boolean
        get() = this == MINOR || this == STUDENT

    companion object {
        val selectableModes: List<UserProfileMode> = listOf(DEFAULT, MINOR, ADULT, SENIOR)

        fun fromId(id: String): UserProfileMode = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

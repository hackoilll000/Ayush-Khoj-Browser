package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Multi-threaded download queue record with chunk progress, categorization, and integrity hash.
 */
@Entity(
    tableName = "downloads",
    indices = [
        Index(value = ["status"]),
        Index(value = ["category"]),
        Index(value = ["createdAt"])
    ]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val url: String,
    val fileName: String,
    val mimeType: String = "application/octet-stream",
    val category: String = "other",
    val savePath: String = "",
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val supportsRange: Boolean = false,
    val threadCount: Int = 4,
    val status: String = "queued",
    val errorMessage: String? = null,
    val sha256Checksum: String? = null,
    val retryCount: Int = 0,
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = true,
    val mediaWidth: Int = 0,
    val mediaHeight: Int = 0,
    val sourcePageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

/**
 * Built-in and user-defined custom search engines supporting normal/ghost defaults and bangs.
 */
@Entity(
    tableName = "search_engines",
    indices = [Index(value = ["shortcutKeyword"], unique = true)]
)
data class SearchEngineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val searchUrlTemplate: String,
    val suggestUrlTemplate: String? = null,
    val shortcutKeyword: String,
    val bangCommand: String,
    val iconName: String = "search",
    val accentHex: String = "#60A5FA",
    val faviconUrl: String? = null,
    val isBuiltIn: Boolean = false,
    val isDefaultNormal: Boolean = false,
    val isDefaultGhost: Boolean = false,
    val isEnabledInQuickBar: Boolean = true,
    val sortOrder: Int = 0
)

/**
 * Tampermonkey/Violentmonkey-compatible Userscript & UserCSS entity.
 */
@Entity(tableName = "userscripts")
data class UserscriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val author: String = "Ayush Khoj",
    val version: String = "1.0.0",
    val description: String = "",
    val matchPatterns: String = "*://*/*",
    val includePatterns: String = "",
    val excludePatterns: String = "",
    val runAt: String = "document-end",
    val jsCode: String = "",
    val cssCode: String = "",
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Per-site granular privacy, permission, dark mode, desktop mode, and cosmetic zapper rules.
 */
@Entity(tableName = "site_permissions")
data class SitePermissionEntity(
    @PrimaryKey val domain: String,
    val javascriptEnabled: Boolean = true,
    val cookiesEnabled: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = false,
    val popupsEnabled: Boolean = false,
    val redirectsEnabled: Boolean = true,
    val cameraAllowed: Boolean = false,
    val microphoneAllowed: Boolean = false,
    val locationAllowed: Boolean = false,
    val clipboardAllowed: Boolean = false,
    val autoplayMediaAllowed: Boolean = false,
    val adBlockerEnabled: Boolean = true,
    val forcedDarkMode: Boolean? = null,
    val desktopMode: Boolean? = null,
    val cosmeticZappedSelectors: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Ad & tracker filter list subscriptions (EasyList, EasyPrivacy, Peter Lowe's, custom URLs).
 */
@Entity(
    tableName = "ad_filter_lists",
    indices = [Index(value = ["url"], unique = true)]
)
data class AdFilterListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val url: String,
    val category: String = "ads",
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val ruleCount: Int = 0,
    val lastUpdatedAt: Long = 0L
)

/**
 * Trusted domain exceptions for Popup Blocker, Redirect Protection, and External Navigation.
 */
@Entity(tableName = "website_exceptions")
data class WebsiteExceptionEntity(
    @PrimaryKey val domain: String,
    val allowPopups: Boolean = false,
    val allowRedirects: Boolean = false,
    val allowExternalNavigation: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)


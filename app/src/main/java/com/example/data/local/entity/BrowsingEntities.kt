package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Supports infinite nested bookmark folders via nullable [parentId] and Speed Dial pinning.
 */
@Entity(
    tableName = "bookmarks",
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["isSpeedDial"]),
        Index(value = ["url"])
    ]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String = "",
    val isFolder: Boolean = false,
    val parentId: Long? = null,
    val tags: String = "",
    val faviconUrl: String? = null,
    val iconColorHex: String = "#E2C799",
    val isSpeedDial: Boolean = false,
    val workspaceId: Long = 1L,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Normal-mode browsing history (Ghost Mode never writes to this table).
 */
@Entity(
    tableName = "history",
    indices = [
        Index(value = ["visitedAt"]),
        Index(value = ["domain"]),
        Index(value = ["url"])
    ]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String,
    val domain: String,
    val faviconUrl: String? = null,
    val visitedAt: Long = System.currentTimeMillis(),
    val visitCount: Int = 1
)

/**
 * Isolated tab spaces with custom icon, accent, and sort order.
 */
@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconName: String = "compass",
    val accentHex: String = "#E2C799",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Vault for undo-closed-tab and recently closed tabs restoration.
 */
@Entity(
    tableName = "closed_tabs",
    indices = [Index(value = ["closedAt"])]
)
data class ClosedTabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String,
    val workspaceId: Long = 1L,
    val isGhost: Boolean = false,
    val closedAt: Long = System.currentTimeMillis()
)

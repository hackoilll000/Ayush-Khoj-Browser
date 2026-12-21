package com.example.data.repository

import com.example.data.local.BrowserDatabase
import com.example.data.local.dao.AdFilterListDao
import com.example.data.local.dao.BookmarkDao
import com.example.data.local.dao.ClosedTabDao
import com.example.data.local.dao.DownloadDao
import com.example.data.local.dao.HistoryDao
import com.example.data.local.dao.SearchEngineDao
import com.example.data.local.dao.SitePermissionDao
import com.example.data.local.dao.UserscriptDao
import com.example.data.local.dao.WebsiteExceptionDao
import com.example.data.local.dao.WorkspaceDao
import com.example.data.local.entity.AdFilterListEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.ClosedTabEntity
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.HistoryEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.SitePermissionEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.local.entity.WebsiteExceptionEntity
import com.example.data.local.entity.WorkspaceEntity
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(private val dao: BookmarkDao) {
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()
    val speedDial: Flow<List<BookmarkEntity>> = dao.observeSpeedDial()
    fun byParent(parentId: Long?): Flow<List<BookmarkEntity>> = dao.observeByParent(parentId)
    fun search(query: String): Flow<List<BookmarkEntity>> = dao.searchBookmarks(query)
    suspend fun findByUrl(url: String): BookmarkEntity? = dao.findByUrl(url)
    suspend fun save(bookmark: BookmarkEntity): Long = dao.insert(bookmark)
    suspend fun update(bookmark: BookmarkEntity) = dao.update(bookmark)
    suspend fun deleteWithChildren(id: Long) = dao.deleteWithChildren(id)
    suspend fun clearAll() = dao.clearAll()
}

class HistoryRepository(private val dao: HistoryDao) {
    fun recent(limit: Int = 500): Flow<List<HistoryEntity>> = dao.observeRecent(limit)
    fun search(query: String): Flow<List<HistoryEntity>> = dao.searchHistory(query)
    suspend fun recordVisit(title: String, url: String, domain: String, faviconUrl: String? = null) {
        if (url.isBlank() || url.startsWith("about:")) return
        val existing = dao.findByUrl(url)
        if (existing != null) {
            dao.update(
                existing.copy(
                    title = title.ifBlank { existing.title },
                    visitedAt = System.currentTimeMillis(),
                    visitCount = existing.visitCount + 1,
                    faviconUrl = faviconUrl ?: existing.faviconUrl
                )
            )
        } else {
            dao.insert(HistoryEntity(title = title.ifBlank { domain }, url = url, domain = domain, faviconUrl = faviconUrl))
        }
    }
    suspend fun deleteById(id: Long) = dao.deleteById(id)
    suspend fun deleteByDomain(domain: String) = dao.deleteByDomain(domain)
    suspend fun deleteSince(timestamp: Long) = dao.deleteSince(timestamp)
    suspend fun clearAll() = dao.clearAll()
}

class WorkspaceRepository(private val dao: WorkspaceDao) {
    val workspaces: Flow<List<WorkspaceEntity>> = dao.observeAll()
    suspend fun getById(id: Long): WorkspaceEntity? = dao.getById(id)
    suspend fun save(workspace: WorkspaceEntity): Long = dao.insert(workspace)
    suspend fun update(workspace: WorkspaceEntity) = dao.update(workspace)
    suspend fun delete(id: Long) = dao.deleteNonDefault(id)
}

class ClosedTabRepository(private val dao: ClosedTabDao) {
    fun recent(limit: Int = 50): Flow<List<ClosedTabEntity>> = dao.observeRecent(limit)
    suspend fun push(title: String, url: String, workspaceId: Long, isGhost: Boolean) {
        if (isGhost || url.isBlank()) return
        dao.insert(ClosedTabEntity(title = title, url = url, workspaceId = workspaceId, isGhost = false))
    }
    suspend fun popLatest(): ClosedTabEntity? = dao.peekLatest()?.also { dao.deleteById(it.id) }
    suspend fun clearAll() = dao.clearAll()
}

class DownloadRepository(private val dao: DownloadDao) {
    val allDownloads: Flow<List<DownloadEntity>> = dao.observeAll()
    fun byCategory(category: String): Flow<List<DownloadEntity>> = dao.observeByCategory(category)
    suspend fun getById(id: Long): DownloadEntity? = dao.getById(id)
    suspend fun enqueue(download: DownloadEntity): Long = dao.insert(download)
    suspend fun updateProgress(id: Long, downloaded: Long, total: Long, status: String) =
        dao.updateProgress(id, downloaded, total, status)
    suspend fun updateStatus(id: Long, status: String, error: String? = null) =
        dao.updateStatus(id, status, error)
    suspend fun update(download: DownloadEntity) = dao.update(download)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun deleteMany(ids: List<Long>) = dao.deleteByIds(ids)
    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun renameFile(id: Long, newName: String, newPath: String) = dao.updateFileNameAndPath(id, newName, newPath)
    suspend fun clearCompleted() = dao.clearCompleted()
    suspend fun clearAll() = dao.clearAll()
}

class SearchEngineRepository(private val dao: SearchEngineDao) {
    val allEngines: Flow<List<SearchEngineEntity>> = dao.observeAll()
    val quickBarEngines: Flow<List<SearchEngineEntity>> = dao.observeQuickBar()
    val defaultNormal: Flow<SearchEngineEntity?> = dao.observeDefaultNormal()
    val defaultGhost: Flow<SearchEngineEntity?> = dao.observeDefaultGhost()
    suspend fun findByShortcut(shortcut: String): SearchEngineEntity? = dao.findByShortcut(shortcut.lowercase())
    suspend fun save(engine: SearchEngineEntity): Long = dao.insert(engine)
    suspend fun update(engine: SearchEngineEntity) = dao.update(engine)
    suspend fun delete(engine: SearchEngineEntity) = dao.delete(engine)
    suspend fun setDefaultNormal(id: Long) = dao.setDefaultNormal(id)
    suspend fun setDefaultGhost(id: Long) = dao.setDefaultGhost(id)
}

class UserscriptRepository(private val dao: UserscriptDao) {
    val allScripts: Flow<List<UserscriptEntity>> = dao.observeAll()
    val enabledScripts: Flow<List<UserscriptEntity>> = dao.observeEnabled()
    suspend fun save(script: UserscriptEntity): Long = dao.insert(script)
    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)
    suspend fun deleteCustom(id: Long) = dao.deleteCustom(id)
}

class SitePermissionRepository(private val dao: SitePermissionDao) {
    val allPermissions: Flow<List<SitePermissionEntity>> = dao.observeAll()
    fun observeForDomain(domain: String): Flow<SitePermissionEntity?> = dao.observeByDomain(domain)
    suspend fun getForDomain(domain: String): SitePermissionEntity? = dao.getByDomain(domain)
    suspend fun upsert(permission: SitePermissionEntity) = dao.upsert(permission)
    suspend fun deleteForDomain(domain: String) = dao.deleteByDomain(domain)
    suspend fun clearAll() = dao.clearAll()
}

class AdFilterListRepository(private val dao: AdFilterListDao) {
    val allFilterLists: Flow<List<AdFilterListEntity>> = dao.observeAll()
    suspend fun save(list: AdFilterListEntity): Long = dao.insert(list)
    suspend fun update(list: AdFilterListEntity) = dao.update(list)
    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)
    suspend fun deleteCustom(id: Long) = dao.deleteCustom(id)
}

class WebsiteExceptionRepository(private val dao: WebsiteExceptionDao) {
    val allExceptions: Flow<List<WebsiteExceptionEntity>> = dao.observeAll()
    suspend fun getForDomain(domain: String): WebsiteExceptionEntity? = dao.getForDomain(domain)
    suspend fun upsert(exception: WebsiteExceptionEntity) = dao.upsert(exception)
    suspend fun deleteForDomain(domain: String) = dao.deleteByDomain(domain)
    suspend fun clearAll() = dao.clearAll()
}

class BrowserRepositoryHub(database: BrowserDatabase) {
    val bookmarks = BookmarkRepository(database.bookmarkDao())
    val history = HistoryRepository(database.historyDao())
    val workspaces = WorkspaceRepository(database.workspaceDao())
    val closedTabs = ClosedTabRepository(database.closedTabDao())
    val downloads = DownloadRepository(database.downloadDao())
    val searchEngines = SearchEngineRepository(database.searchEngineDao())
    val userscripts = UserscriptRepository(database.userscriptDao())
    val sitePermissions = SitePermissionRepository(database.sitePermissionDao())
    val adFilterLists = AdFilterListRepository(database.adFilterListDao())
    val websiteExceptions = WebsiteExceptionRepository(database.websiteExceptionDao())
}

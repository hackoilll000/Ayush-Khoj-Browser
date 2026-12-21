package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AdFilterListEntity
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.SitePermissionEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.local.entity.WebsiteExceptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE category = :category ORDER BY createdAt DESC")
    fun observeByCategory(category: String): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total, status = :status WHERE id = :id")
    suspend fun updateProgress(id: Long, downloaded: Long, total: Long, status: String)

    @Query("UPDATE downloads SET status = :status, errorMessage = :error WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, error: String? = null)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE downloads SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE downloads SET fileName = :newName, savePath = :newPath WHERE id = :id")
    suspend fun updateFileNameAndPath(id: Long, newName: String, newPath: String)

    @Query("DELETE FROM downloads WHERE status = 'completed'")
    suspend fun clearCompleted()

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface SearchEngineDao {
    @Query("SELECT * FROM search_engines ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<SearchEngineEntity>>

    @Query("SELECT * FROM search_engines WHERE isEnabledInQuickBar = 1 ORDER BY sortOrder ASC")
    fun observeQuickBar(): Flow<List<SearchEngineEntity>>

    @Query("SELECT * FROM search_engines WHERE isDefaultNormal = 1 LIMIT 1")
    fun observeDefaultNormal(): Flow<SearchEngineEntity?>

    @Query("SELECT * FROM search_engines WHERE isDefaultGhost = 1 LIMIT 1")
    fun observeDefaultGhost(): Flow<SearchEngineEntity?>

    @Query("SELECT * FROM search_engines WHERE bangCommand = :bang OR shortcutKeyword = :bang LIMIT 1")
    suspend fun findByShortcut(bang: String): SearchEngineEntity?

    @Query("SELECT COUNT(*) FROM search_engines")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(engine: SearchEngineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(engines: List<SearchEngineEntity>)

    @Update
    suspend fun update(engine: SearchEngineEntity)

    @Delete
    suspend fun delete(engine: SearchEngineEntity)

    @Query("UPDATE search_engines SET isDefaultNormal = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefaultNormal(id: Long)

    @Query("UPDATE search_engines SET isDefaultGhost = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefaultGhost(id: Long)
}

@Dao
interface UserscriptDao {
    @Query("SELECT * FROM userscripts ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<UserscriptEntity>>

    @Query("SELECT * FROM userscripts WHERE isEnabled = 1 ORDER BY runAt ASC")
    fun observeEnabled(): Flow<List<UserscriptEntity>>

    @Query("SELECT COUNT(*) FROM userscripts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(script: UserscriptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scripts: List<UserscriptEntity>)

    @Update
    suspend fun update(script: UserscriptEntity)

    @Query("UPDATE userscripts SET isEnabled = :enabled, updatedAt = :timestamp WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM userscripts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface SitePermissionDao {
    @Query("SELECT * FROM site_permissions ORDER BY domain ASC")
    fun observeAll(): Flow<List<SitePermissionEntity>>

    @Query("SELECT * FROM site_permissions WHERE domain = :domain LIMIT 1")
    fun observeByDomain(domain: String): Flow<SitePermissionEntity?>

    @Query("SELECT * FROM site_permissions WHERE domain = :domain LIMIT 1")
    suspend fun getByDomain(domain: String): SitePermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(permission: SitePermissionEntity)

    @Query("DELETE FROM site_permissions WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM site_permissions")
    suspend fun clearAll()
}

@Dao
interface AdFilterListDao {
    @Query("SELECT * FROM ad_filter_lists ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<AdFilterListEntity>>

    @Query("SELECT COUNT(*) FROM ad_filter_lists")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(filterList: AdFilterListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(filterLists: List<AdFilterListEntity>)

    @Update
    suspend fun update(filterList: AdFilterListEntity)

    @Query("UPDATE ad_filter_lists SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM ad_filter_lists WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface WebsiteExceptionDao {
    @Query("SELECT * FROM website_exceptions ORDER BY domain ASC")
    fun observeAll(): Flow<List<WebsiteExceptionEntity>>

    @Query("SELECT * FROM website_exceptions WHERE domain = :domain LIMIT 1")
    suspend fun getForDomain(domain: String): WebsiteExceptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(exception: WebsiteExceptionEntity)

    @Query("DELETE FROM website_exceptions WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM website_exceptions")
    suspend fun clearAll()
}

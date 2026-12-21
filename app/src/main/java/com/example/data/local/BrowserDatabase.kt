package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.config.BrowserConfig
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        WorkspaceEntity::class,
        ClosedTabEntity::class,
        DownloadEntity::class,
        SearchEngineEntity::class,
        UserscriptEntity::class,
        SitePermissionEntity::class,
        AdFilterListEntity::class,
        WebsiteExceptionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BrowserDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun closedTabDao(): ClosedTabDao
    abstract fun downloadDao(): DownloadDao
    abstract fun searchEngineDao(): SearchEngineDao
    abstract fun userscriptDao(): UserscriptDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun adFilterListDao(): AdFilterListDao
    abstract fun websiteExceptionDao(): WebsiteExceptionDao

    /**
     * Populates initial real presets lazily on IO dispatcher so cold start stays sub-300ms.
     */
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (workspaceDao().count() == 0) {
            workspaceDao().insertAll(DefaultSeeds.workspaces())
        }
        if (searchEngineDao().count() == 0) {
            searchEngineDao().insertAll(DefaultSeeds.searchEngines())
        } else {
            DefaultSeeds.searchEngines().forEach { engine ->
                if (searchEngineDao().findByShortcut(engine.shortcutKeyword) == null) {
                    searchEngineDao().insert(engine)
                }
            }
        }
        if (bookmarkDao().count() == 0) {
            bookmarkDao().insertAll(DefaultSeeds.speedDialBookmarks())
        }
        if (adFilterListDao().count() == 0) {
            adFilterListDao().insertAll(DefaultSeeds.adFilterLists())
        }
        if (userscriptDao().count() == 0) {
            userscriptDao().insertAll(DefaultSeeds.builtInUserscripts())
        }
    }

    companion object {
        @Volatile
        private var instance: BrowserDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE downloads ADD COLUMN mediaWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN mediaHeight INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN sourcePageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS website_exceptions (" +
                        "domain TEXT NOT NULL PRIMARY KEY, " +
                        "allowPopups INTEGER NOT NULL DEFAULT 0, " +
                        "allowRedirects INTEGER NOT NULL DEFAULT 0, " +
                        "allowExternalNavigation INTEGER NOT NULL DEFAULT 0, " +
                        "updatedAt INTEGER NOT NULL DEFAULT 0)"
                )
            }
        }

        fun getInstance(context: Context): BrowserDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrowserDatabase::class.java,
                    BrowserConfig.DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
    }
}

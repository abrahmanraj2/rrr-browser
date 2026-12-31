package com.nexa.multibrowser.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nexa.multibrowser.core.model.*

@Database(
    entities = [
        ProfileEntity::class,
        TabEntity::class,
        UserAgentPresetEntity::class,
        ProxyEntity::class,
        ShortcutEntity::class,
        BookmarkEntity::class,
        DownloadEntity::class,
        ExtensionEntity::class,
        ExtensionPermissionEntity::class,
        BrowserSettingEntity::class,
        AutomationTaskEntity::class,
        AutomationLogEntity::class,
        AddressHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun tabDao(): TabDao
    abstract fun userAgentDao(): UserAgentDao
    abstract fun proxyDao(): ProxyDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun downloadDao(): DownloadDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun extensionPermissionDao(): ExtensionPermissionDao
    abstract fun settingsDao(): SettingsDao
    abstract fun automationDao(): AutomationDao
    abstract fun addressHistoryDao(): AddressHistoryDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE profiles ADD COLUMN sessionState TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE profiles ADD COLUMN pageZoom INTEGER NOT NULL DEFAULT 100")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS address_history (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "profileId INTEGER NOT NULL, url TEXT NOT NULL, visitedAt INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_address_history_profileId_url " +
                        "ON address_history (profileId, url)"
                )
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "nexa_multi_browser.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
                .also { instance = it }
        }
    }
}

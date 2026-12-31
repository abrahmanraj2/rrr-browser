package com.nexa.multibrowser.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nexa.multibrowser.core.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: Int): ProfileEntity?

    @Query("SELECT * FROM profiles")
    suspend fun getAll(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Update suspend fun update(profile: ProfileEntity)
    @Delete suspend fun delete(profile: ProfileEntity)

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int
}

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs WHERE profileId = :profileId ORDER BY position, id")
    fun observeForProfile(profileId: Int): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs WHERE profileId = :profileId ORDER BY position DESC, id DESC LIMIT 1")
    suspend fun latest(profileId: Int): TabEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tab: TabEntity): Long

    @Query("DELETE FROM tabs WHERE profileId = :profileId")
    suspend fun clearProfile(profileId: Int)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface UserAgentDao {
    @Query("SELECT * FROM user_agent_presets ORDER BY isPreset DESC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<UserAgentPresetEntity>>

    @Query("SELECT * FROM user_agent_presets WHERE id = :id")
    suspend fun get(id: Int): UserAgentPresetEntity?

    @Query("SELECT * FROM user_agent_presets")
    suspend fun getAll(): List<UserAgentPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: UserAgentPresetEntity): Long

    @Update suspend fun update(preset: UserAgentPresetEntity)
    @Delete suspend fun delete(preset: UserAgentPresetEntity)
    @Query("SELECT COUNT(*) FROM user_agent_presets") suspend fun count(): Int
}

@Dao
interface ProxyDao {
    @Query("SELECT * FROM proxies ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ProxyEntity>>

    @Query("SELECT * FROM proxies WHERE id = :id") suspend fun get(id: Int): ProxyEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(proxy: ProxyEntity): Long
    @Update suspend fun update(proxy: ProxyEntity)
    @Delete suspend fun delete(proxy: ProxyEntity)
}

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY position, id")
    fun observeAll(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts WHERE profileId = :profileId ORDER BY position, id")
    fun observeForProfile(profileId: Int): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts")
    suspend fun getAll(): List<ShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(shortcut: ShortcutEntity): Long
    @Update suspend fun update(shortcut: ShortcutEntity)
    @Delete suspend fun delete(shortcut: ShortcutEntity)
    @Query("SELECT COUNT(*) FROM shortcuts") suspend fun count(): Int
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM shortcuts") suspend fun nextPosition(): Int
}

@Dao
interface AddressHistoryDao {
    @Query("SELECT * FROM address_history WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT 30")
    fun observeForProfile(profileId: Int): Flow<List<AddressHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entry: AddressHistoryEntity): Long
    @Delete suspend fun delete(entry: AddressHistoryEntity)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeForProfile(profileId: Int): Flow<List<BookmarkEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(bookmark: BookmarkEntity): Long
    @Delete suspend fun delete(bookmark: BookmarkEntity)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeForProfile(profileId: Int): Flow<List<DownloadEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(download: DownloadEntity): Long
    @Query("UPDATE downloads SET status = :status WHERE id = :id") suspend fun setStatus(id: Long, status: String)
    @Query("DELETE FROM downloads WHERE profileId = :profileId") suspend fun clearProfile(profileId: Int)
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<ExtensionEntity>>
    @Query("SELECT * FROM extensions WHERE profileId = :profileId") fun observeForProfile(profileId: Int): Flow<List<ExtensionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(extension: ExtensionEntity)
    @Delete suspend fun delete(extension: ExtensionEntity)
}

@Dao
interface ExtensionPermissionDao {
    @Query("SELECT * FROM extension_permissions WHERE extensionId = :extensionId") fun observeForExtension(extensionId: String): Flow<List<ExtensionPermissionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(permission: ExtensionPermissionEntity)
    @Query("DELETE FROM extension_permissions WHERE extensionId = :extensionId") suspend fun clearForExtension(extensionId: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM browser_settings") fun observeAll(): Flow<List<BrowserSettingEntity>>
    @Query("SELECT * FROM browser_settings WHERE key = :key") suspend fun get(key: String): BrowserSettingEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(setting: BrowserSettingEntity)
    @Query("DELETE FROM browser_settings WHERE key = :key") suspend fun delete(key: String)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_tasks ORDER BY createdAt DESC") fun observeTasks(): Flow<List<AutomationTaskEntity>>
    @Query("SELECT * FROM automation_logs ORDER BY createdAt DESC LIMIT 200") fun observeLogs(): Flow<List<AutomationLogEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTask(task: AutomationTaskEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertLog(log: AutomationLogEntity): Long
    @Query("UPDATE automation_tasks SET enabled = :enabled WHERE id = :id") suspend fun setEnabled(id: Long, enabled: Boolean)
    @Query("DELETE FROM automation_tasks WHERE id = :id") suspend fun deleteTask(id: Long)
    @Query("DELETE FROM automation_logs WHERE taskId = :taskId") suspend fun clearLogs(taskId: Long)
}

package com.nexa.multibrowser.core.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Application metadata only. Website cookies and web storage stay in WebView processes. */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val userAgentId: Int? = null,
    val languageTag: String = "en-US",
    val proxyId: Int? = null,
    val homepage: String = "https://www.google.com",
    val sessionState: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val pageZoom: Int = 100
)

@Entity(
    tableName = "tabs",
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profileId")]
)
data class TabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Int,
    val url: String,
    val title: String = "",
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_agent_presets")
data class UserAgentPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val userAgent: String,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "proxies")
data class ProxyEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String = "HTTP",
    val host: String,
    val port: Int,
    val encryptedUsername: String = "",
    val encryptedPassword: String = "",
    val enabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shortcuts",
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profileId"), Index("position")]
)
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val icon: String = "link",
    val profileId: Int = 1,
    val windowId: Int = 1,
    val position: Int = 0
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profileId")]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Int,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profileId")]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Int,
    val url: String,
    val fileName: String,
    val status: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "extensions")
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String = "",
    val enabled: Boolean = false,
    val profileId: Int = 1,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "extension_permissions",
    foreignKeys = [ForeignKey(
        entity = ExtensionEntity::class,
        parentColumns = ["id"],
        childColumns = ["extensionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("extensionId")]
)
data class ExtensionPermissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val extensionId: String,
    val permission: String,
    val granted: Boolean = false
)

@Entity(tableName = "browser_settings")
data class BrowserSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "address_history",
    indices = [Index(value = ["profileId", "url"], unique = true)]
)
data class AddressHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Int,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_tasks")
data class AutomationTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val input: String = "",
    val profileId: Int = 0,
    val enabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "automation_logs",
    indices = [Index("taskId"), Index("createdAt")]
)
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val profileId: Int,
    val status: String,
    val message: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

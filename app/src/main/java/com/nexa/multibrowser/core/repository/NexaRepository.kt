package com.nexa.multibrowser.core.repository

import android.content.Context
import com.nexa.multibrowser.core.browser.UrlUtil
import com.nexa.multibrowser.core.database.AppDatabase
import com.nexa.multibrowser.core.model.*
import com.nexa.multibrowser.core.network.ProxyTestResult
import com.nexa.multibrowser.core.network.ProxyTester
import com.nexa.multibrowser.core.security.KeystoreCrypto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NexaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.get(appContext)
    private val crypto = KeystoreCrypto()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seedLock = Mutex()

    val profiles: StateFlow<List<ProfileEntity>> = database.profileDao().observeAll()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val userAgents: StateFlow<List<UserAgentPresetEntity>> = database.userAgentDao().observeAll()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val shortcuts: StateFlow<List<ShortcutEntity>> = database.shortcutDao().observeAll()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val proxies: StateFlow<List<ProxyEntity>> = database.proxyDao().observeAll()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addressHistory(profileId: Int): kotlinx.coroutines.flow.Flow<List<AddressHistoryEntity>> =
        database.addressHistoryDao().observeForProfile(profileId)

    suspend fun recordVisit(profileId: Int, url: String) {
        if (!UrlUtil.isWebUrl(url)) return
        database.addressHistoryDao().upsert(
            AddressHistoryEntity(profileId = profileId, url = UrlUtil.normalizeUrl(url))
        )
    }

    suspend fun deleteAddressHistory(entry: AddressHistoryEntity) =
        database.addressHistoryDao().delete(entry)

    init {
        scope.launch { seedIfEmpty() }
    }

    private suspend fun seedIfEmpty() = seedLock.withLock {
        if (database.profileDao().count() == 0) {
            Defaults.profiles.forEach { database.profileDao().upsert(it) }
        }
        Defaults.profiles.forEach { profile ->
            if (database.profileDao().get(profile.id) == null) database.profileDao().upsert(profile)
        }
        // Presets are not user-deletable, so adding missing presets is safe on upgrade.
        val existingPresetNames = database.userAgentDao().getAll().map { it.name }.toSet()
        Defaults.userAgents.forEach { preset ->
            if (preset.name !in existingPresetNames) database.userAgentDao().upsert(preset)
        }
        if (database.shortcutDao().count() == 0) {
            Defaults.shortcuts.forEach { database.shortcutDao().upsert(it) }
        }
    }

    suspend fun getProfile(id: Int): ProfileEntity? = database.profileDao().get(id)

    suspend fun saveProfile(profile: ProfileEntity) {
        val existing = database.profileDao().get(profile.id)
        if (existing == null) database.profileDao().upsert(profile) else database.profileDao().update(profile)
    }

    suspend fun renameProfile(id: Int, name: String) {
        database.profileDao().get(id)?.let { database.profileDao().update(it.copy(name = name.trim())) }
    }

    suspend fun setProfileLanguage(id: Int, languageTag: String) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(languageTag = languageTag))
        }
    }

    suspend fun setProfileUserAgent(id: Int, userAgentId: Int?) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(userAgentId = userAgentId))
        }
    }

    suspend fun setProfileHomepage(id: Int, homepage: String) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(homepage = UrlUtil.normalizeUrl(homepage)))
        }
    }

    suspend fun setProfileProxy(id: Int, proxyId: Int?) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(proxyId = proxyId))
        }
    }

    suspend fun setProfileSessionState(id: Int, url: String) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(sessionState = url))
        }
    }

    suspend fun setProfilePageZoom(id: Int, percent: Int) {
        database.profileDao().get(id)?.let {
            database.profileDao().update(it.copy(pageZoom = percent.coerceIn(50, 200)))
        }
    }

    suspend fun setAllProfilesUserAgent(userAgentId: Int?) {
        database.profileDao().getAll().forEach {
            database.profileDao().update(it.copy(userAgentId = userAgentId))
        }
    }

    suspend fun setAllProfilesLanguage(languageTag: String) {
        database.profileDao().getAll().forEach {
            database.profileDao().update(it.copy(languageTag = languageTag))
        }
    }

    suspend fun setAllProfilesHomepage(homepage: String) {
        val normalized = UrlUtil.normalizeUrl(homepage)
        database.profileDao().getAll().forEach {
            database.profileDao().update(it.copy(homepage = normalized))
        }
    }

    suspend fun setAllProfilesPageZoom(percent: Int) {
        val zoom = percent.coerceIn(50, 200)
        database.profileDao().getAll().forEach {
            database.profileDao().update(it.copy(pageZoom = zoom))
        }
    }

    /** Copies configuration only. Cookies, passwords, tabs and web storage are never copied. */
    suspend fun cloneConfiguration(sourceId: Int, targetId: Int) {
        val source = database.profileDao().get(sourceId) ?: return
        database.profileDao().get(targetId)?.let { target ->
            database.profileDao().update(target.copy(
                userAgentId = source.userAgentId,
                languageTag = source.languageTag,
                proxyId = source.proxyId,
                homepage = source.homepage,
                pageZoom = source.pageZoom
            ))
        }
    }

    suspend fun saveShortcut(shortcut: ShortcutEntity) {
        val normalized = shortcut.copy(url = UrlUtil.normalizeUrl(shortcut.url))
        if (normalized.id == 0L) database.shortcutDao().upsert(normalized)
        else database.shortcutDao().update(normalized)
    }

    /**
     * Saves a shortcut to one or more profile/window combinations.
     * All is represented by the full lists, so every copy has a concrete Room row.
     */
    suspend fun saveShortcutScope(
        initial: ShortcutEntity?,
        name: String,
        url: String,
        profileIds: List<Int>,
        windowIds: List<Int>
    ) {
        val profiles = profileIds.filter { it in 1..4 }.distinct()
        val windows = windowIds.filter { it in 1..4 }.distinct()
        if (profiles.isEmpty() || windows.isEmpty()) return
        val normalizedUrl = UrlUtil.normalizeUrl(url)
        val normalizedName = name.trim()

        // Keep the ordinary edit path stable when no All option is selected.
        if (profiles.size == 1 && windows.size == 1) {
            val profileId = profiles.first()
            val windowId = windows.first()
            if (initial != null && initial.profileId == profileId && initial.windowId == windowId) {
                saveShortcut(initial.copy(name = normalizedName, url = normalizedUrl))
            } else if (initial == null) {
                saveShortcut(
                    ShortcutEntity(
                        name = normalizedName,
                        url = normalizedUrl,
                        profileId = profileId,
                        windowId = windowId
                    )
                )
            } else {
                database.shortcutDao().delete(initial)
                database.shortcutDao().upsert(
                    ShortcutEntity(
                        name = normalizedName,
                        url = normalizedUrl,
                        profileId = profileId,
                        windowId = windowId,
                        position = initial.position
                    )
                )
            }
            return
        }

        // An All edit replaces the edited row with one independent row per scope.
        initial?.let { database.shortcutDao().delete(it) }
        var position = initial?.position ?: database.shortcutDao().nextPosition()
        profiles.forEach { profileId ->
            windows.forEach { windowId ->
                database.shortcutDao().upsert(
                    ShortcutEntity(
                        name = normalizedName,
                        url = normalizedUrl,
                        profileId = profileId,
                        windowId = windowId,
                        position = position++
                    )
                )
            }
        }
    }

    suspend fun deleteShortcut(shortcut: ShortcutEntity) = database.shortcutDao().delete(shortcut)

    suspend fun saveUserAgent(preset: UserAgentPresetEntity) {
        if (preset.id == 0) database.userAgentDao().upsert(preset.copy(isPreset = false))
        else database.userAgentDao().update(preset)
    }

    suspend fun deleteUserAgent(preset: UserAgentPresetEntity) {
        if (!preset.isPreset) database.userAgentDao().delete(preset)
    }

    suspend fun saveProxy(
        id: Int,
        name: String,
        type: String,
        host: String,
        port: Int,
        username: String,
        password: String,
        enabled: Boolean
    ) {
        val existing = if (id == 0) null else database.proxyDao().get(id)
        val proxy = ProxyEntity(
            id = id,
            name = name.trim(),
            type = type.uppercase(),
            host = host.trim(),
            port = port,
            encryptedUsername = if (existing != null && username.isEmpty() && password.isEmpty()) existing.encryptedUsername else crypto.encrypt(username),
            encryptedPassword = if (existing != null && username.isEmpty() && password.isEmpty()) existing.encryptedPassword else crypto.encrypt(password),
            enabled = enabled,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        if (id == 0) database.proxyDao().upsert(proxy) else database.proxyDao().update(proxy)
    }

    suspend fun deleteProxy(proxy: ProxyEntity) = database.proxyDao().delete(proxy)

    suspend fun testSavedProxy(proxy: ProxyEntity): ProxyTestResult {
        val username = crypto.decrypt(proxy.encryptedUsername)
        val password = crypto.decrypt(proxy.encryptedPassword)
        return ProxyTester.test(proxy, username, password)
    }

    suspend fun putSetting(key: String, value: String) {
        database.settingsDao().put(BrowserSettingEntity(key, value))
    }

    suspend fun getSetting(key: String): String? = database.settingsDao().get(key)?.value
}

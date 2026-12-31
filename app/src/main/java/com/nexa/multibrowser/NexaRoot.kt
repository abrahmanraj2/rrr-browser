package com.nexa.multibrowser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.browser.ProfileProtocol
import com.nexa.multibrowser.core.browser.UrlUtil
import com.nexa.multibrowser.core.browser.HomeShortcut
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.feature.extensions.ExtensionsScreen
import com.nexa.multibrowser.feature.home.HomeScreen
import com.nexa.multibrowser.feature.settings.SettingsScreen
import com.nexa.multibrowser.feature.useragent.UserAgentScreen
import com.nexa.multibrowser.feature.workspace.WorkspaceScreen
import com.nexa.multibrowser.feature.workspace.WorkspaceUiState
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaMuted
import kotlinx.coroutines.launch

@Composable
fun NexaRoot() {
    val context = LocalContext.current
    val repository = remember { NexaRepository(context) }
    val controllers = remember { List(4) { index -> ProfileController(context, index + 1) } }
    val profiles by repository.profiles.collectAsState(initial = emptyList())
    val userAgents by repository.userAgents.collectAsState(initial = emptyList())
    val shortcuts by repository.shortcuts.collectAsState(initial = emptyList())
    val proxies by repository.proxies.collectAsState(initial = emptyList())
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val workspaceState = remember { mutableStateOf(WorkspaceUiState()) }
    val workspace by workspaceState
    val scope = rememberCoroutineScope()

    DisposableEffect(controllers) {
        controllers.forEach { controller ->
            controller.onUrlChanged = { url ->
                if (url == ProfileProtocol.APP_HOME_URL || UrlUtil.isWebUrl(url)) {
                    scope.launch { repository.setProfileSessionState(controller.profileId, url) }
                }
                if (UrlUtil.isWebUrl(url)) {
                    scope.launch { repository.recordVisit(controller.profileId, url) }
                }
            }
            controller.onHomeShortcut = { url, targetWindow ->
                val current = workspaceState.value
                val targetProfile = current.slots.getOrElse(targetWindow - 1) {
                    controller.profileId.coerceIn(1, 4)
                }
                controllers[targetProfile - 1].navigate(url)
                workspaceState.value = current.select(targetProfile)
                selectedTab = 1
            }
            controller.bind()
        }
        // Bind commands are queued until each profile service connects. Restore the
        // persisted page instead of unconditionally replacing it with generic Home.
        scope.launch {
            controllers.forEach { controller ->
                val savedUrl = repository.getProfile(controller.profileId)?.sessionState.orEmpty()
                when {
                    savedUrl == ProfileProtocol.APP_HOME_URL -> controller.restore(savedUrl)
                    UrlUtil.isWebUrl(savedUrl) -> controller.restore(savedUrl)
                    else -> controller.appHome()
                }
            }
        }
        onDispose {
            controllers.forEach {
                it.onUrlChanged = null
                it.onHomeShortcut = null
                it.unbind()
            }
        }
    }

    LaunchedEffect(controllers, shortcuts) {
        // One shortcut, however many legacy rows it is stored as, is shown
        // identically on every profile's Home page.
        val items = shortcuts
            .distinctBy { it.name to it.url }
            .map { HomeShortcut(it.name, it.url, it.windowId) }
        controllers.forEach { it.setHomeShortcuts(items) }
    }

    // Room is metadata; these commands configure only the matching process.
    LaunchedEffect(profiles, userAgents) {
        profiles.forEach { profile ->
            val controller = controllers[profile.id - 1]
            userAgents.firstOrNull { it.id == profile.userAgentId }?.let {
                controller.setUserAgent(it.userAgent)
            }
            controller.setLanguage(profile.languageTag)
            controller.setHomepage(profile.homepage)
            controller.setPageZoom(profile.pageZoom)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = NexaCard) {
                val items = listOf(
                    Triple("Home", Icons.Default.Home, 0),
                    Triple("Tabs", Icons.Default.List, 1),
                    Triple("Extensions", Icons.Default.Build, 2),
                    Triple("UA Agent", Icons.Default.Person, 3),
                    Triple("Settings", Icons.Default.Settings, 4)
                )
                items.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.third,
                        onClick = { selectedTab = item.third },
                        icon = { Icon(item.second, contentDescription = item.first) },
                        label = { Text(item.first, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NexaCyan,
                            selectedTextColor = NexaCyan,
                            unselectedIconColor = NexaMuted,
                            unselectedTextColor = NexaMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> HomeScreen(
                    profiles = profiles,
                    userAgents = userAgents,
                    shortcuts = shortcuts,
                    activeProfile = workspace.activeProfile,
                    repository = repository,
                    onNewWorkspace = {
                        controllers.forEach { it.appHome() }
                        workspaceState.value = WorkspaceUiState()
                        selectedTab = 1
                    },
                    onOpenSection = { selectedTab = it },
                    onOpenShortcut = { shortcut ->
                        // windowId is a grid slot; slots may have been swapped.
                        val targetProfile = workspace.slots.getOrElse(shortcut.windowId - 1) {
                            shortcut.profileId.coerceIn(1, 4)
                        }
                        controllers[targetProfile - 1].navigate(shortcut.url)
                        workspaceState.value = workspace.select(targetProfile)
                        selectedTab = 1
                    },
                    onSelectProfile = { workspaceState.value = workspace.select(it) }
                )
                1 -> WorkspaceScreen(
                    controllers = controllers,
                    profiles = profiles,
                    repository = repository,
                    state = workspace,
                    onStateChange = { workspaceState.value = it },
                    onOpenSection = { selectedTab = it },
                    onApplyZoomToAll = { zoom ->
                        scope.launch {
                            repository.setAllProfilesPageZoom(zoom)
                            controllers.forEach { it.setPageZoom(zoom) }
                        }
                    },
                    onPageZoomChanged = { profileId, zoom ->
                        scope.launch { repository.setProfilePageZoom(profileId, zoom) }
                    }
                )
                2 -> ExtensionsScreen(
                    onOpenStoreInTab = {
                        controllers[workspace.activeProfile - 1].navigate("https://chromewebstore.google.com/")
                        selectedTab = 1
                    }
                )
                3 -> UserAgentScreen(userAgents, profiles, controllers, repository)
                else -> SettingsScreen(profiles, proxies, controllers, repository)
            }
        }
    }
}

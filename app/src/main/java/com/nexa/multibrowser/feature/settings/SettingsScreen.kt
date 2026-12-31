package com.nexa.multibrowser.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.model.ProxyEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.feature.automation.AutomationPanel
import com.nexa.multibrowser.feature.language.LanguageManager
import com.nexa.multibrowser.feature.profiles.ProfileManager
import com.nexa.multibrowser.feature.proxy.ProxyManager

@Composable
fun SettingsScreen(
    profiles: List<ProfileEntity>,
    proxies: List<ProxyEntity>,
    controllers: List<ProfileController>,
    repository: NexaRepository
) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    val sections = listOf("Language", "Proxy", "Profiles", "Advanced", "Automation")
    Column(Modifier.fillMaxSize()) {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sections) { label ->
                val index = sections.indexOf(label)
                FilterChip(selected = section == index, onClick = { section = index }, label = { Text(label) })
            }
        }
        when (section) {
            0 -> LanguageManager(profiles, controllers, repository)
            1 -> ProxyManager(proxies, repository)
            2 -> ProfileManager(profiles, controllers, repository)
            3 -> AdvancedSettings(controllers)
            else -> AutomationPanel()
        }
    }
}

package com.nexa.multibrowser.feature.language

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaMuted
import kotlinx.coroutines.launch

@Composable
fun LanguageManager(
    profiles: List<ProfileEntity>,
    controllers: List<ProfileController>,
    repository: NexaRepository
) {
    var profileId by rememberSaveable { mutableIntStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf("en-US") }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val current = profiles.firstOrNull { it.id == profileId }
    LaunchedEffect(profileId, current?.languageTag) {
        if (profileId != 0) selectedTag = current?.languageTag ?: "en-US"
        savedMessage = null
    }
    val filtered = LanguageCatalog.filter {
        query.isBlank() || it.label.contains(query, true) || it.tag.contains(query, true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Language manager", style = MaterialTheme.typography.titleMedium)
            Text(
                "Select a profile, search a locale, then Save. WebView can override navigator language in JavaScript; a consistent Accept-Language request header requires the custom Chromium network engine.",
                color = NexaMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = profileId == 0, onClick = { profileId = 0 }, label = { Text("All") })
                (1..4).forEach { id -> FilterChip(selected = profileId == id, onClick = { profileId = id }, label = { Text("P0$id") }) }
            }
            Text(
                if (profileId == 0) "All profiles selected" else "Current: ${current?.languageTag ?: "en-US"}",
                color = NexaMuted
            )
        }
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search language or region") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = {
                scope.launch {
                    if (profileId == 0) {
                        repository.setAllProfilesLanguage(selectedTag)
                        controllers.forEach { it.setLanguage(selectedTag) }
                        savedMessage = "Saved for all four profiles"
                    } else {
                        repository.setProfileLanguage(profileId, selectedTag)
                        controllers[profileId - 1].setLanguage(selectedTag)
                        savedMessage = "Saved for P0$profileId"
                    }
                }
            }) { Text(if (profileId == 0) "Apply to all profiles" else "Save selection") }
            TextButton(onClick = {
                scope.launch {
                    repository.setAllProfilesLanguage(selectedTag)
                    controllers.forEach { it.setLanguage(selectedTag) }
                    savedMessage = "Saved for all four profiles"
                }
            }) { Text("Apply to all four") }
            savedMessage?.let { Text(it, color = NexaMuted) }
        }
        items(filtered, key = { it.tag }) { option ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { selectedTag = option.tag }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selectedTag == option.tag, onClick = { selectedTag = option.tag })
                Column(Modifier.weight(1f)) {
                    Text(option.label)
                    Text(option.tag, color = NexaMuted, style = MaterialTheme.typography.labelSmall)
                }
                if (current?.languageTag == option.tag) Text("CURRENT", color = NexaMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

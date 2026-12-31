package com.nexa.multibrowser.feature.profiles

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaMuted
import kotlinx.coroutines.launch

@Composable
fun ProfileManager(
    profiles: List<ProfileEntity>,
    controllers: List<ProfileController>,
    repository: NexaRepository
) {
    var editing by remember { mutableStateOf<ProfileEntity?>(null) }
    var cloneSource by remember { mutableStateOf<ProfileEntity?>(null) }
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Advanced profile manager", style = MaterialTheme.typography.titleMedium, color = NexaCyan)
            Text(
                "The workspace has four fixed engine slots. Rename and homepage settings are persistent. Configuration clone copies UA, language, proxy reference and homepage only—never cookies, passwords, tabs or website storage.",
                color = NexaMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        items(profiles, key = { it.id }) { profile ->
            Card(colors = CardDefaults.cardColors(containerColor = NexaCard), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("P0${profile.id} · ${profile.name}", style = MaterialTheme.typography.titleMedium)
                    Text("Language ${profile.languageTag} · homepage ${profile.homepage}", color = NexaMuted, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editing = profile }) { Text("Rename / homepage") }
                        TextButton(onClick = { cloneSource = profile }) { Text("Clone config → next") }
                    }
                }
            }
        }
    }
    if (editing != null) {
        ProfileEditorDialog(
            profile = editing!!,
            controllers = controllers,
            repository = repository,
            onDismiss = { editing = null }
        )
    }
    if (cloneSource != null) {
        val source = cloneSource!!
        val target = source.id % 4 + 1
        AlertDialog(
            onDismissRequest = { cloneSource = null },
            title = { Text("Clone P0${source.id} configuration?") },
            text = { Text("P0$target will receive configuration only. Authentication cookies, passwords, tabs and web storage will not be copied.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.cloneConfiguration(source.id, target) }
                    cloneSource = null
                }) { Text("Clone configuration") }
            },
            dismissButton = { TextButton(onClick = { cloneSource = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileEditorDialog(
    profile: ProfileEntity,
    controllers: List<ProfileController>,
    repository: NexaRepository,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var homepage by remember { mutableStateOf(profile.homepage) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("P0${profile.id} settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = homepage, onValueChange = { homepage = it }, label = { Text("Homepage URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = {
                    scope.launch {
                        repository.setAllProfilesHomepage(homepage)
                        controllers.forEach { it.setHomepage(homepage) }
                        onDismiss()
                    }
                }) { Text("Save homepage to all four") }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && homepage.isNotBlank(), onClick = {
                scope.launch {
                    repository.renameProfile(profile.id, name)
                    repository.setProfileHomepage(profile.id, homepage)
                    controllers[profile.id - 1].setHomepage(homepage)
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

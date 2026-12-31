package com.nexa.multibrowser.feature.useragent

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.model.UserAgentPresetEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaMuted
import kotlinx.coroutines.launch

@Composable
fun UserAgentScreen(
    userAgents: List<UserAgentPresetEntity>,
    profiles: List<ProfileEntity>,
    controllers: List<ProfileController>,
    repository: NexaRepository
) {
    var selectedProfile by rememberSaveable { mutableIntStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showImport by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<UserAgentPresetEntity?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val active = profiles.firstOrNull { it.id == selectedProfile }
    val filtered = userAgents.filter {
        query.isBlank() || it.name.contains(query, true) || it.userAgent.contains(query, true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("User Agent manager", style = MaterialTheme.typography.headlineSmall, color = NexaCyan)
            Text(
                "Labels and UA strings are separate. Changing a UA does not change hardware or guarantee a different device identity.",
                color = NexaMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search presets") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text("Assign to profile", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedProfile == 0, onClick = { selectedProfile = 0 }, label = { Text("All") })
                (1..4).forEach { id ->
                    FilterChip(
                        selected = selectedProfile == id,
                        onClick = { selectedProfile = id },
                        label = { Text("P0$id") }
                    )
                }
            }
            Text(
                if (selectedProfile == 0) "All profiles selected" else
                    "Current: ${active?.userAgentId?.let { id -> userAgents.firstOrNull { it.id == id }?.name } ?: "Engine default"}",
                color = NexaMuted
            )
        }
        item {
            Row {
                TextButton(onClick = {
                    editing = null
                    showEditor = true
                }) { Text("+ Add custom") }
                TextButton(onClick = { showImport = true }) { Text("Import") }
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(userAgents.joinToString("\n") { "${it.name}\t${it.userAgent}" }))
                }) { Text("Export") }
            }
        }
        items(filtered, key = { it.id }) { preset ->
            Card(colors = CardDefaults.cardColors(containerColor = NexaCard), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(preset.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (active?.userAgentId == preset.id) Text("ASSIGNED", color = NexaCyan, style = MaterialTheme.typography.labelSmall)
                    }
                    SelectionContainer {
                        Text(preset.userAgent, color = NexaMuted, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.End) {
                        if (!preset.isPreset) {
                            TextButton(onClick = {
                                editing = preset
                                showEditor = true
                            }) { Text("Edit") }
                            TextButton(onClick = { scope.launch { repository.deleteUserAgent(preset) } }) { Text("Delete") }
                        }
                        Button(onClick = {
                            scope.launch {
                                if (selectedProfile == 0) {
                                    repository.setAllProfilesUserAgent(preset.id)
                                    controllers.forEach { it.setUserAgent(preset.userAgent) }
                                } else {
                                    repository.setProfileUserAgent(selectedProfile, preset.id)
                                    controllers[selectedProfile - 1].setUserAgent(preset.userAgent)
                                }
                            }
                        }) {
                            Text(if (selectedProfile == 0) "Assign to all profiles" else "Assign P0$selectedProfile")
                        }
                        TextButton(onClick = {
                            scope.launch {
                                repository.setAllProfilesUserAgent(preset.id)
                                controllers.forEach { it.setUserAgent(preset.userAgent) }
                            }
                        }) { Text("Apply to all four") }
                    }
                }
            }
        }
    }

    if (showEditor) {
        UserAgentEditorDialog(
            initial = editing,
            repository = repository,
            onDismiss = { showEditor = false }
        )
    }
    if (showImport) {
        ImportUserAgentsDialog(repository = repository, onDismiss = { showImport = false })
    }
}

@Composable
private fun UserAgentEditorDialog(
    initial: UserAgentPresetEntity?,
    repository: NexaRepository,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var value by remember { mutableStateOf(initial?.userAgent.orEmpty()) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add custom User Agent" else "Edit User Agent") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Actual User-Agent string") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && value.isNotBlank(), onClick = {
                scope.launch {
                    repository.saveUserAgent(
                        (initial ?: UserAgentPresetEntity(name = "", userAgent = "")).copy(
                            name = name.trim(), userAgent = value.trim(), isPreset = false
                        )
                    )
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ImportUserAgentsDialog(repository: NexaRepository, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import User Agents") },
        text = {
            Column {
                Text("One entry per line: display name, Tab, actual User-Agent string.", color = NexaMuted)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    minLines = 5
                )
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = {
                scope.launch {
                    text.lines().forEach { line ->
                        val parts = line.split("\t", limit = 2)
                        if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                            repository.saveUserAgent(
                                UserAgentPresetEntity(name = parts[0].trim(), userAgent = parts[1].trim(), isPreset = false)
                            )
                        }
                    }
                    onDismiss()
                }
            }) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

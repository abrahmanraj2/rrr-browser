package com.nexa.multibrowser.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.BuildConfig
import com.nexa.multibrowser.R
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.model.ShortcutEntity
import com.nexa.multibrowser.core.model.UserAgentPresetEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCardLight
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaGreen
import com.nexa.multibrowser.ui.theme.NexaMuted
import com.nexa.multibrowser.ui.theme.NexaPurple
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    profiles: List<ProfileEntity>,
    userAgents: List<UserAgentPresetEntity>,
    shortcuts: List<ShortcutEntity>,
    activeProfile: Int,
    repository: NexaRepository,
    onNewWorkspace: () -> Unit,
    onOpenSection: (Int) -> Unit,
    onOpenShortcut: (ShortcutEntity) -> Unit,
    onSelectProfile: (Int) -> Unit
) {
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ShortcutEntity?>(null) }
    var editingGroup by remember { mutableStateOf<List<ShortcutEntity>?>(null) }
    val shortcutGroups = remember(shortcuts) { groupShortcuts(shortcuts) }
    val active = profiles.firstOrNull { it.id == activeProfile }
    val selectedUa = userAgents.firstOrNull { it.id == active?.userAgentId }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val density = androidx.compose.ui.platform.LocalDensity.current.density

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NexaCard), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        painterResource(R.drawable.ic_nexa),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = NexaCyan
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("RRR Browser", style = MaterialTheme.typography.headlineSmall)
                        Text("Version ${BuildConfig.VERSION_NAME} · four-profile WebView", color = NexaMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("AUTOMATION", color = NexaMuted, style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(NexaMuted, CircleShape))
                            Spacer(Modifier.width(4.dp))
                            Text("OFF", color = NexaMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onNewWorkspace, modifier = Modifier.weight(1f)) { Text("New Tab · 2×2") }
                OutlinedButton(onClick = { onOpenSection(3) }, modifier = Modifier.weight(1f)) { Text("UA Agent") }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Active profile", color = NexaMuted, modifier = Modifier.weight(1f))
                (1..4).forEach { id ->
                    FilterChip(
                        selected = activeProfile == id,
                        onClick = { onSelectProfile(id) },
                        label = { Text("P0$id") },
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NexaCardLight), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Environment information", style = MaterialTheme.typography.titleMedium, color = NexaCyan)
                    InfoRow("Current profile", "P0${activeProfile} · ${active?.name ?: "Loading"}")
                    InfoRow("Selected User Agent", selectedUa?.name ?: "Engine default")
                    InfoRow("Browser language", active?.languageTag ?: "en-US")
                    InfoRow("Resolution / DPR", "${configuration.screenWidthDp}dp × ${configuration.screenHeightDp}dp · $density")
                    InfoRow("Proxy status", "Not enforced by Android WebView")
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Quick shortcuts", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onOpenSection(0) }) { Text("Manage below") }
            }
        }
        items(shortcutGroups.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { group ->
                    ShortcutCard(group, Modifier.weight(1f), activeProfile, onOpenShortcut, {
                        if (group.size > 1) {
                            editingGroup = group
                        } else {
                            editing = group.first()
                            showEditor = true
                        }
                    })
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    editing = null
                    showEditor = true
                },
                colors = CardDefaults.cardColors(containerColor = NexaCardLight),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = NexaCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Shortcut", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showEditor) {
        ShortcutEditorDialog(
            initial = editing,
            repository = repository,
            onDismiss = { showEditor = false }
        )
    }
    editingGroup?.let { group ->
        GroupShortcutDialog(
            group = group,
            repository = repository,
            onDismiss = { editingGroup = null }
        )
    }
}

/**
 * One link saved as a shortcut from all 4 profiles' Home pages is one entry
 * per profile in Room (so each profile's own Home still shows it), but should
 * read as a single card here rather than four duplicates.
 */
private fun groupShortcuts(shortcuts: List<ShortcutEntity>): List<List<ShortcutEntity>> {
    val groups = mutableListOf<List<ShortcutEntity>>()
    shortcuts.groupBy { it.name to it.url }.forEach { (_, entities) ->
        val byProfile = entities.distinctBy { it.profileId }
        if (byProfile.map { it.profileId }.toSet() == setOf(1, 2, 3, 4)) {
            groups += byProfile.sortedBy { it.profileId }
        } else {
            entities.forEach { groups += listOf(it) }
        }
    }
    return groups
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = NexaMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ShortcutCard(
    group: List<ShortcutEntity>,
    modifier: Modifier,
    activeProfile: Int,
    onOpen: (ShortcutEntity) -> Unit,
    onEdit: () -> Unit
) {
    val shortcut = group.firstOrNull { it.profileId == activeProfile } ?: group.first()
    Card(
        modifier = modifier.height(92.dp).clickable { onOpen(shortcut) },
        colors = CardDefaults.cardColors(containerColor = NexaCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = NexaPurple, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(5.dp))
                Text(shortcut.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (group.size > 1) "All profiles" else "P0${shortcut.profileId} · W${shortcut.windowId}",
                    color = NexaMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit shortcut", modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Renaming or deleting a merged "all profiles" shortcut applies to every row in the group. */
@Composable
private fun GroupShortcutDialog(
    group: List<ShortcutEntity>,
    repository: NexaRepository,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(group.first().name) }
    var url by remember { mutableStateOf(group.first().url) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit shortcut (all profiles)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL or search") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "Saved on all 4 profiles' Home pages, each opening in its own tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaMuted
                )
                TextButton(onClick = {
                    scope.launch {
                        group.forEach { repository.deleteShortcut(it) }
                        onDismiss()
                    }
                }) { Text("Delete shortcut") }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && url.isNotBlank(), onClick = {
                scope.launch {
                    group.forEach { repository.saveShortcut(it.copy(name = name, url = url)) }
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ShortcutEditorDialog(
    initial: ShortcutEntity?,
    repository: NexaRepository,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url ?: "https://example.com/") }
    var profileId by remember { mutableStateOf(initial?.profileId ?: 1) }
    var windowId by remember { mutableStateOf(initial?.windowId ?: 1) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add shortcut" else "Edit shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL or search") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Open in profile")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    FilterChip(selected = profileId == 0, onClick = { profileId = 0 }, label = { Text("All") }, modifier = Modifier.padding(end = 4.dp))
                    (1..4).forEach { id -> FilterChip(selected = profileId == id, onClick = { profileId = id }, label = { Text("P0$id") }, modifier = Modifier.padding(end = 4.dp)) }
                }
                Text("Target window")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    FilterChip(selected = windowId == 0, onClick = { windowId = 0 }, label = { Text("All") }, modifier = Modifier.padding(end = 4.dp))
                    (1..4).forEach { id -> FilterChip(selected = windowId == id, onClick = { windowId = id }, label = { Text("W$id") }, modifier = Modifier.padding(end = 4.dp)) }
                }
                Text(
                    "All saves one shortcut for every selected profile/window combination.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaMuted
                )
                if (initial != null) {
                    TextButton(onClick = {
                        scope.launch {
                            repository.deleteShortcut(initial)
                            onDismiss()
                        }
                    }) { Text("Delete shortcut") }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && url.isNotBlank(), onClick = {
                scope.launch {
                    val profileIds = if (profileId == 0) (1..4).toList() else listOf(profileId)
                    val windowIds = if (windowId == 0) (1..4).toList() else listOf(windowId)
                    repository.saveShortcutScope(
                        initial = initial,
                        name = name,
                        url = url,
                        profileIds = profileIds,
                        windowIds = windowIds
                    )
                    onDismiss()
                }
            }) {
                Text(if (profileId == 0 || windowId == 0) "Save to all selected" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

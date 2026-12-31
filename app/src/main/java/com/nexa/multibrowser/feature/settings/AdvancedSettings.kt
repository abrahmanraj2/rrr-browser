package com.nexa.multibrowser.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.ui.theme.NexaMuted

@Composable
fun AdvancedSettings(controllers: List<ProfileController>) {
    var profileId by rememberSaveable { mutableIntStateOf(1) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmHistory by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Advanced browser settings", style = MaterialTheme.typography.titleMedium)
        Text("Dark navy theme · Google search · safe certificate errors are blocked", color = NexaMuted)
        Text("Target profile")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..4).forEach { id -> FilterChip(selected = profileId == id, onClick = { profileId = id }, label = { Text("P0$id") }) }
        }
        Button(onClick = { confirmClear = true }) { Text("Clear website data for P0$profileId") }
        OutlinedButton(onClick = { confirmHistory = true }) { Text("Clear history for P0$profileId") }
        Text(
            "These commands are sent only to the selected profile process. Full Chromium session restore, service-worker inspection and all-data time-range selection require the custom engine adapter.",
            color = NexaMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Text("Background suspension and memory optimization are handled by Android process lifecycle; no unfinished automation is started.", color = NexaMuted)
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear P0$profileId website data?") },
            text = { Text("This targets only P0$profileId and may sign out websites in that profile.") },
            confirmButton = { TextButton(onClick = { controllers[profileId - 1].clearWebsiteData(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }
    if (confirmHistory) {
        AlertDialog(
            onDismissRequest = { confirmHistory = false },
            title = { Text("Clear P0$profileId history?") },
            text = { Text("Clears the WebView history available through the Android API for this profile.") },
            confirmButton = { TextButton(onClick = { controllers[profileId - 1].clearHistory(); confirmHistory = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmHistory = false }) { Text("Cancel") } }
        )
    }
}

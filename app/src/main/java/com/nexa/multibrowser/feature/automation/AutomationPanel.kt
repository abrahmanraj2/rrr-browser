package com.nexa.multibrowser.feature.automation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.ui.theme.NexaMuted
import com.nexa.multibrowser.ui.theme.NexaPurple

@Composable
fun AutomationPanel() {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Automation architecture", style = MaterialTheme.typography.titleMedium, color = NexaPurple)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Automation OFF", style = MaterialTheme.typography.titleMedium)
                    Text("Architecture and Room entities only. Execution is intentionally unavailable.", color = NexaMuted)
                }
                Switch(checked = false, enabled = false, onCheckedChange = {})
            }
        }
        Text(
            "Planned later: shared task input, per-window controllers, scheduling, start/pause/resume/stop, task history, execution logs and manual approval. No CAPTCHA bypass, credential theft, unauthorized account creation, security evasion or platform abuse is implemented.",
            color = NexaMuted
        )
    }
}

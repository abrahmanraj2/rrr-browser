package com.nexa.multibrowser.feature.proxy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.model.ProxyEntity
import com.nexa.multibrowser.core.network.ProxyTestResult
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaMuted
import kotlinx.coroutines.launch

@Composable
fun ProxyManager(proxies: List<ProxyEntity>, repository: NexaRepository) {
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProxyEntity?>(null) }
    var result by remember { mutableStateOf<ProxyTestResult?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Proxy manager", style = MaterialTheme.typography.titleMedium, color = NexaCyan)
            Text(
                "Credentials are encrypted with Android Keystore AES/GCM. Test uses one explicit proxied connection and never falls back to a direct connection. Android WebView does not expose a reliable per-profile proxy API, so saving a proxy here does not route browser traffic.",
                color = NexaMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item { TextButton(onClick = { editing = null; showEditor = true }) { Text("+ Save new proxy") } }
        result?.let { item { Text(it.message, color = if (it.success) NexaCyan else MaterialTheme.colorScheme.error) } }
        items(proxies, key = { it.id }) { proxy ->
            Card(colors = CardDefaults.cardColors(containerColor = NexaCard), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(proxy.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(if (proxy.enabled) "ENABLED" else "DISABLED", color = NexaMuted, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${proxy.type} · ${proxy.host}:${proxy.port}", color = NexaMuted)
                    Row(horizontalArrangement = Arrangement.End) {
                        TextButton(enabled = !testing, onClick = {
                            testing = true
                            scope.launch {
                                try {
                                    result = repository.testSavedProxy(proxy)
                                } catch (error: Exception) {
                                    result = ProxyTestResult(false, error.message ?: "Proxy test failed")
                                } finally {
                                    testing = false
                                }
                            }
                        }) { Text(if (testing) "Testing…" else "Test connection") }
                        TextButton(onClick = { editing = proxy; showEditor = true }) { Text("Edit") }
                        TextButton(onClick = { scope.launch { repository.deleteProxy(proxy) } }) { Text("Delete") }
                    }
                }
            }
        }
    }
    if (showEditor) {
        ProxyEditorDialog(
            initial = editing,
            repository = repository,
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun ProxyEditorDialog(initial: ProxyEntity?, repository: NexaRepository, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: "HTTP") }
    var host by remember { mutableStateOf(initial?.host.orEmpty()) }
    var port by remember { mutableStateOf(initial?.port?.toString() ?: "8080") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(initial?.enabled ?: false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save proxy" else "Edit proxy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row {
                    listOf("HTTP", "HTTPS", "SOCKS5").forEach { option ->
                        FilterChip(selected = type == option, onClick = { type = option }, label = { Text(option) }, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = port, onValueChange = { port = it.filter { char -> char.isDigit() } }, label = { Text("Port") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username (blank keeps saved value on edit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Enabled", modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && host.isNotBlank() && port.toIntOrNull()?.let { it in 1..65535 } == true, onClick = {
                scope.launch {
                    repository.saveProxy(
                        id = initial?.id ?: 0,
                        name = name,
                        type = type,
                        host = host,
                        port = port.toInt(),
                        username = username,
                        password = password,
                        enabled = enabled
                    )
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

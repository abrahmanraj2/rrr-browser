package com.nexa.multibrowser.feature.extensions

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaMuted
import com.nexa.multibrowser.ui.theme.NexaPurple

/**
 * Honest extension entry points for the WebView spike.
 *
 * Opening the store and selecting a file are real Android actions. Neither action
 * installs or executes an extension: desktop Chrome WebExtension support requires
 * a custom Chromium engine, which is not present in this project.
 */
@Composable
fun ExtensionsScreen(onOpenStoreInTab: () -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("No extension is installed or enabled in this build.") }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        status = if (uri == null) {
            "No file selected. Nothing was installed."
        } else {
            "Selected ${uri.lastPathSegment ?: "file"}. Android WebView cannot execute this extension; nothing was installed."
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Extensions", style = MaterialTheme.typography.headlineSmall, color = NexaCyan)
        Card(colors = CardDefaults.cardColors(containerColor = NexaCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("WebView compatibility boundary", style = MaterialTheme.typography.titleMedium, color = NexaPurple)
                Text(
                    "Android WebView does not provide desktop Chrome WebExtension APIs. This build does not install, enable, or simulate extensions.",
                    color = NexaMuted
                )
                Text(
                    "chrome.tabs, chrome.cookies, webRequest, storage and background service workers require a custom extension-capable Chromium engine.",
                    color = NexaMuted
                )
            }
        }

        Text("Store entry points — navigation only", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onOpenStoreInTab) {
            Text("Open store in current tab")
        }
        Button(onClick = {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chromewebstore.google.com/"))
            try {
                context.startActivity(intent)
                status = "Chrome Web Store opened in an external browser. No extension was installed here."
            } catch (error: Exception) {
                status = "No external browser could open the store: ${error.message ?: "unknown error"}"
            }
        }) {
            Text("Open Chrome Web Store")
        }
        OutlinedButton(onClick = {
            filePicker.launch(arrayOf("*/*"))
        }) {
            Text("Choose extension file to inspect")
        }
        Text(
            status,
            color = NexaMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "The in-app button only navigates the selected WebView tab to the store page. A selected .crx/.zip file is not executed or copied into a profile. Genuine installation and per-tab extension execution require the future Chromium engine adapter described in docs/EXTENSION_COMPATIBILITY.md.",
            color = NexaMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

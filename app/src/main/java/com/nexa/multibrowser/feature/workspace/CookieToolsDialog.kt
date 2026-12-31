package com.nexa.multibrowser.feature.workspace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.browser.UrlUtil

/**
 * Cookie tools with an explicit one-tap copy action.
 *
 * The values are never revealed in the dialog. Copying still requires the user's
 * tap; it is not performed automatically when the dialog opens.
 */
@Composable
fun CookieToolsDialog(
    controller: ProfileController,
    url: String,
    onDismiss: () -> Unit
) {
    var importValue by remember { mutableStateOf("") }
    var copyStatus by remember { mutableStateOf<String?>(null) }
    var clearArmed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    fun copyCookies() {
        if (!UrlUtil.isWebUrl(url)) {
            copyStatus = "Open a web page before copying its cookies."
            return
        }
        copyStatus = "Reading cookies…"
        controller.requestCookies(url) { value ->
            if (value.isBlank()) {
                copyStatus = "No cookies were returned for this URL; clipboard unchanged."
            } else {
                clipboard.setText(AnnotatedString(value))
                copyStatus = "Cookies copied to the clipboard. Do not share authentication cookies."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cookie tools · P0${controller.profileId}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Copy cookies is one tap and does not reveal values on screen. Authentication cookies can grant account access; only copy them for your own authorized use.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                copyStatus?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = importValue,
                    onValueChange = { importValue = it },
                    label = { Text("Import name=value cookie") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = {
                    if (UrlUtil.isWebUrl(url) && importValue.isNotBlank()) {
                        controller.setCookie(url, importValue)
                        importValue = ""
                        copyStatus = "Cookie import requested for this profile."
                    }
                }) { Text("Import into this profile") }
                TextButton(onClick = {
                    if (!clearArmed) clearArmed = true
                    else {
                        controller.clearCookies()
                        clearArmed = false
                        onDismiss()
                    }
                }) {
                    Text(if (clearArmed) "Tap Clear again to confirm" else "Clear all cookies")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = ::copyCookies) { Text("Copy cookies") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

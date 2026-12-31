package com.nexa.multibrowser.feature.workspace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * Cookie tools for one profile: the current cookie string is loaded into a
 * visible, editable box. Copy copies the box's text; Import sends the box's
 * text back to this profile's cookie jar for the open page's URL.
 */
@Composable
fun CookieToolsDialog(
    controller: ProfileController,
    url: String,
    onDismiss: () -> Unit
) {
    var cookieText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var clearArmed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val isWebPage = UrlUtil.isWebUrl(url)

    fun load() {
        if (!isWebPage) {
            status = "Open a web page before loading its cookies."
            return
        }
        status = "Loading…"
        controller.requestCookies(url) { value ->
            cookieText = value
            status = if (value.isBlank()) "No cookies for this page yet." else null
        }
    }

    LaunchedEffect(url) { load() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cookie tools · P0${controller.profileId}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Shows this page's cookies for this profile. Edit the text, then Import to apply it, or Copy to copy it. Authentication cookies can grant account access; only use your own.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                status?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cookieText,
                    onValueChange = { cookieText = it },
                    label = { Text("Cookie (name=value; name2=value2)") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 220.dp)
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = ::load) { Text("Reload from page") }
                TextButton(onClick = {
                    if (isWebPage && cookieText.isNotBlank()) {
                        controller.setCookie(url, cookieText)
                        status = "Imported into this profile."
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
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(cookieText))
                status = "Copied to the clipboard."
            }) { Text("Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

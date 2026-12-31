package com.nexa.multibrowser.feature.workspace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.EditableField

/**
 * Explicit user-invoked custom page-field editor.
 *
 * This is intentionally separate from automatic login or CAPTCHA automation.
 * The renderer only supplies metadata after a tap; applying text is a separate
 * user action. Password values are not read from the page.
 */
@Composable
fun PageInputDialog(
    field: EditableField,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(field.key) { mutableStateOf(field.value) }
    val label = field.placeholder.ifBlank {
        field.name.ifBlank {
            field.id.ifBlank { field.inputType }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Page field editor") },
        text = {
            Column {
                Text(
                    "Custom editor for ${field.tagName.lowercase()} · ${field.inputType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = !field.isMultiline,
                    visualTransformation = if (field.isPassword) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (field.isPassword) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "The existing password was not read. Enter a replacement and tap Apply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(value) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

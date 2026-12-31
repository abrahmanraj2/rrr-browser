package com.nexa.multibrowser.feature.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexa.multibrowser.core.browser.ProfileController
import kotlin.math.roundToInt

@Composable
fun PageZoomDialog(
    controller: ProfileController,
    initialZoom: Int,
    onApplyAll: (Int) -> Unit,
    onZoomChanged: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    var zoom by remember(controller.profileId) { mutableFloatStateOf(initialZoom.coerceIn(50, 200).toFloat()) }
    val roundedZoom = zoom.roundToInt()
    fun updateZoom(value: Int) {
        val clamped = value.coerceIn(50, 200)
        zoom = clamped.toFloat()
        controller.setPageZoom(clamped)
        onZoomChanged(clamped)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Page size · P0${controller.profileId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zoom: $roundedZoom% · CSS page scaling", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = zoom,
                    onValueChange = {
                        zoom = it
                        controller.setPageZoom(it.roundToInt())
                    },
                    onValueChangeFinished = {
                        onZoomChanged(zoom.roundToInt().coerceIn(50, 200))
                    },
                    valueRange = 50f..200f,
                    steps = 29,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { updateZoom(roundedZoom - 10) }) { Text("−") }
                    TextButton(onClick = { updateZoom(100) }) { Text("Reset 100%") }
                    Button(onClick = { updateZoom(roundedZoom + 10) }) { Text("+") }
                }
                TextButton(onClick = {
                    onApplyAll(roundedZoom)
                    controller.setPageZoom(roundedZoom)
                }) { Text("Apply this size to all four profiles") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                updateZoom(roundedZoom)
                onDismiss()
            }) { Text("Done") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

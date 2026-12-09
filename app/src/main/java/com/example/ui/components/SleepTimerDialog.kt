package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.util.formatDuration
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepTimerDialog(
    remainingMs: Long?,
    targetClockLabel: String?,
    onStartMinutes: (Int, Boolean) -> Unit,
    onStartClockTime: (Int, Int, Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMinutes by remember { mutableIntStateOf(30) }
    var fadeOut by remember { mutableStateOf(true) }
    var useClockMode by remember { mutableStateOf(false) }

    val now = remember { Calendar.getInstance() }
    var targetHour by remember { mutableIntStateOf((now.get(Calendar.HOUR_OF_DAY) + 1) % 24) }
    var targetMinute by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (remainingMs != null && remainingMs > 0L) {
                    Text(
                        text = buildString {
                            append("Active: ")
                            append(formatDuration(remainingMs))
                            append(" remaining")
                            if (targetClockLabel != null) append(" (until $targetClockLabel)")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(
                        onClick = { onCancelTimer(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Cancel Active Timer")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useClockMode,
                        onClick = { useClockMode = false },
                        label = { Text("Countdown") },
                    )
                    FilterChip(
                        selected = useClockMode,
                        onClick = { useClockMode = true },
                        label = { Text("Stop at Time") },
                    )
                }

                if (!useClockMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(10, 15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                label = { Text("${mins}m") },
                            )
                        }
                    }
                    Text("Duration: $selectedMinutes minutes", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = selectedMinutes.toFloat(),
                        onValueChange = { selectedMinutes = it.toInt().coerceIn(5, 180) },
                        valueRange = 5f..180f,
                    )
                } else {
                    Text(
                        text = String.format("Stop playback at %02d:%02d", targetHour, targetMinute),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("Hour: $targetHour", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = targetHour.toFloat(),
                        onValueChange = { targetHour = it.toInt().coerceIn(0, 23) },
                        valueRange = 0f..23f,
                    )
                    Text("Minute: $targetMinute", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = targetMinute.toFloat(),
                        onValueChange = { targetMinute = it.toInt().coerceIn(0, 59) },
                        valueRange = 0f..59f,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gradual Fade Out", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Softly lower volume during the final 15 seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = fadeOut, onCheckedChange = { fadeOut = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (useClockMode) {
                        onStartClockTime(targetHour, targetMinute, fadeOut)
                    } else {
                        onStartMinutes(selectedMinutes, fadeOut)
                    }
                    onDismiss()
                },
            ) {
                Text("Start Timer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

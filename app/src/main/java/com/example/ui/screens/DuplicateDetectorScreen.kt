package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.DuplicateUiState
import com.example.util.formatDuration
import com.example.util.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateDetectorScreen(
    state: DuplicateUiState,
    onBack: () -> Unit,
    onStartScan: () -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAllDuplicates: () -> Unit,
    onClearSelection: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDeleteIntentResult: (Boolean) -> Unit,
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        onDeleteIntentResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(state.pendingDeleteIntent) {
        state.pendingDeleteIntent?.let { pi ->
            deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Duplicate File Detector") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Exact SHA-256 Content Verification", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Scans file size, duration, and SHA-256 byte hash to guarantee two different songs with similar titles are never marked as duplicates. Files are never deleted automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onStartScan,
                            enabled = !state.isScanning,
                            modifier = Modifier.fillMaxWidth().testTag("dup_scan_btn"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isScanning) "Scanning Audio Files..." else "Scan for Exact Duplicates")
                        }
                        if (state.isScanning) {
                            val progress = if (state.progressTotal > 0) state.progressCurrent.toFloat() / state.progressTotal else 0f
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            Text("Verifying ${state.progressCurrent} of ${state.progressTotal} candidate files...", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(msg, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (state.groups.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${state.groups.size} Duplicate Group(s) • ${formatFileSize(state.totalRecoverableBytes)} recoverable",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onSelectAllDuplicates, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.SelectAll, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Select Extras")
                                }
                                OutlinedButton(onClick = onClearSelection, modifier = Modifier.weight(1f)) {
                                    Text("Clear (${state.selectedIds.size})")
                                }
                            }
                            if (state.selectedIds.isNotEmpty()) {
                                Button(
                                    onClick = { showConfirmDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete ${state.selectedIds.size} Selected (${formatFileSize(state.selectedBytes)})")
                                }
                            }
                        }
                    }
                }

                itemsIndexed(state.groups, key = { _, g -> g.hash }) { gIdx, group ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Group #${gIdx + 1} • ${group.songs.size} identical copies (${formatFileSize(group.fileSizeBytes)} each, ${formatDuration(group.durationMs)})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            group.songs.forEachIndexed { idx, song ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = song.id in state.selectedIds,
                                        onCheckedChange = { onToggleSelect(song.id) },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (idx == 0) "${song.title} (Suggested Keep)" else song.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = song.filePath.ifBlank { song.contentUri },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Permanent Deletion") },
            text = {
                Text("Delete ${state.selectedIds.size} duplicate audio file(s) (${formatFileSize(state.selectedBytes)})? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = { showConfirmDialog = false; onConfirmDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") }
            },
        )
    }
}

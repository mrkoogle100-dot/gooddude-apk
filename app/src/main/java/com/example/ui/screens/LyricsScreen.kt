package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalUserSettings
import com.example.ui.viewmodel.LyricsUiState
import com.example.util.formatDuration
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onBack: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleEdit: (Boolean) -> Unit,
    onUpdateEditorText: (String) -> Unit,
    onSaveEdited: () -> Unit,
    onToggleSyncMode: (Boolean) -> Unit,
    onSelectSyncLine: (Int) -> Unit,
    onStampLine: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onImportLyricsUri: (Uri) -> Unit,
    onSearchQueryChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val settings = LocalUserSettings.current
    val listState = rememberLazyListState()
    var fullScreen by remember { mutableStateOf(settings.lyricsFullScreenDefault) }
    var showSearch by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportLyricsUri)
    }

    val effectivePosition = positionMs + lyricsState.document.offsetMs
    val activeIndex = remember(lyricsState.document, effectivePosition) {
        if (!lyricsState.document.isSynced) -1
        else {
            lyricsState.document.lines.indexOfLast { line ->
                line.timestampMs != null && line.timestampMs <= effectivePosition
            }
        }
    }

    LaunchedEffect(activeIndex, settings.lyricsAutoScroll) {
        if (settings.lyricsAutoScroll && activeIndex >= 0 && !lyricsState.isEditing && !lyricsState.isSyncMode) {
            runCatching { listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0)) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!fullScreen) {
            TopAppBar(
                title = {
                    Column {
                        Text(lyricsState.song?.title ?: "Lyrics", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (lyricsState.document.isSynced) "Synced LRC (${lyricsState.document.offsetMs}ms)" else "Lyrics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search lyrics")
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("text/*", "*/*")) }) {
                        Icon(Icons.Filled.FileOpen, contentDescription = "Import .lrc or .txt lyrics")
                    }
                    IconButton(onClick = { onToggleEdit(!lyricsState.isEditing) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit lyrics")
                    }
                    if (lyricsState.document.lines.isNotEmpty()) {
                        IconButton(onClick = { onToggleSyncMode(!lyricsState.isSyncMode) }) {
                            Icon(Icons.Filled.Sync, contentDescription = "Manual timestamp sync")
                        }
                    }
                    IconButton(onClick = { fullScreen = true }) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen lyrics")
                    }
                },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = { fullScreen = false }) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit fullscreen")
                }
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = lyricsState.searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Search in lyrics") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        lyricsState.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        if (lyricsState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        when {
            lyricsState.song == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Play a song to view its lyrics.", style = MaterialTheme.typography.titleMedium)
                }
            }

            lyricsState.isEditing -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Edit or Paste Lyrics (supports [mm:ss.xx] LRC format)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = lyricsState.editorText,
                        onValueChange = onUpdateEditorText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        placeholder = { Text("[00:12.50]First lyric line...\n[00:17.20]Second lyric line...") },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onToggleEdit(false) }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Button(onClick = onSaveEdited, modifier = Modifier.weight(1f)) {
                            Text("Save Lyrics")
                        }
                    }
                }
            }

            lyricsState.isSyncMode -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Manual Sync Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Playback at ${formatDuration(positionMs)} • Line ${lyricsState.syncLineIndex + 1} of ${lyricsState.document.lines.size}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(onClick = { onStampLine(positionMs) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Timer, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Stamp Current Time & Next Line")
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(lyricsState.document.lines) { idx, line ->
                            val isSelected = idx == lyricsState.syncLineIndex
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSyncLine(idx) },
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(line.text, modifier = Modifier.weight(1f))
                                    Text(
                                        line.timestampMs?.let { formatDuration(it) } ?: "--:--",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            lyricsState.document.lines.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No Lyrics Found", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No embedded lyrics or matching .lrc file were found for \"${lyricsState.song.title}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = { onToggleEdit(true) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add / Paste Lyrics Manually")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/*", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Import .LRC or .TXT File")
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            val q = URLEncoder.encode("${lyricsState.song.title} ${lyricsState.song.artist} lyrics", "UTF-8")
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q")))
                        },
                    ) {
                        Text("Search Lyrics on Web")
                    }
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (lyricsState.document.isSynced && !fullScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sync Offset: ${lyricsState.document.offsetMs} ms", style = MaterialTheme.typography.labelMedium)
                            Row {
                                TextButton(onClick = { onAdjustOffset(-200L) }) { Text("-0.2s") }
                                TextButton(onClick = { onAdjustOffset(200L) }) { Text("+0.2s") }
                            }
                        }
                    }
                    val q = lyricsState.searchQuery.trim().lowercase()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        itemsIndexed(lyricsState.document.lines) { idx, line ->
                            val isActive = settings.lyricsHighlightLine && idx == activeIndex
                            val matchesSearch = q.isNotEmpty() && line.text.lowercase().contains(q)
                            Text(
                                text = line.text,
                                fontSize = (settings.lyricsFontSizeSp + if (isActive) 4 else 0).sp,
                                fontWeight = if (isActive || matchesSearch) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.primary
                                    matchesSearch -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = line.timestampMs != null) {
                                        line.timestampMs?.let { onSeekTo((it - lyricsState.document.offsetMs).coerceAtLeast(0L)) }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

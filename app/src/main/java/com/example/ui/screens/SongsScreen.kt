package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.data.model.SongFilterOption
import com.example.data.model.SongSortOption
import com.example.data.scanner.ScanProgress
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.SongGridCard
import com.example.ui.components.SongListRow

@Composable
fun SongsScreen(
    songs: List<Song>,
    currentSongId: Long?,
    isGrid: Boolean,
    sortOption: SongSortOption,
    filterOption: SongFilterOption,
    scanProgress: ScanProgress,
    playlists: List<PlaylistWithSongs>,
    onToggleGrid: (Boolean) -> Unit,
    onSelectSort: (SongSortOption) -> Unit,
    onSelectFilter: (SongFilterOption) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onPlayNext: (List<Song>) -> Unit,
    onAddToQueue: (List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onBatchFavorite: (List<Song>, Boolean) -> Unit,
    onBatchAddToPlaylist: (Long, List<Song>) -> Unit,
    onCreatePlaylistWithSongs: (String, List<Song>) -> Unit,
    onOpenSongMenu: (Song) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBatchPlaylistDialog by remember { mutableStateOf(false) }

    val selectedSongs = remember(songs, selectedIds) { songs.filter { it.id in selectedIds } }

    Column(modifier = modifier.fillMaxSize()) {
        // Header & Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Songs", style = MaterialTheme.typography.headlineMedium)
                Text("${songs.size} tracks • ${sortOption.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("songs_sort_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort songs")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SongSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label) },
                                onClick = { onSelectSort(opt); showSortMenu = false },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onToggleGrid(!isGrid) },
                    modifier = Modifier.testTag("songs_layout_btn"),
                ) {
                    Icon(
                        imageVector = if (isGrid) Icons.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = "Toggle list or grid view",
                    )
                }
                IconButton(onClick = onRescan, modifier = Modifier.testTag("songs_rescan_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Rescan library")
                }
            }
        }

        if (scanProgress.isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SongFilterOption.entries) { opt ->
                FilterChip(
                    selected = filterOption == opt,
                    onClick = { onSelectFilter(opt) },
                    label = { Text(opt.label) },
                )
            }
        }

        // Play All / Shuffle All or Batch Selection Toolbar
        if (selectionMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("${selectedIds.size} selected", style = MaterialTheme.typography.titleSmall)
                    Row {
                        IconButton(onClick = { selectedIds = songs.map { it.id }.toSet() }) {
                            Icon(Icons.Filled.SelectAll, contentDescription = "Select all")
                        }
                        IconButton(onClick = { onPlayNext(selectedSongs); selectionMode = false; selectedIds = emptySet() }) {
                            Icon(Icons.Filled.QueuePlayNext, contentDescription = "Play next")
                        }
                        IconButton(onClick = { onAddToQueue(selectedSongs); selectionMode = false; selectedIds = emptySet() }) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Add to queue")
                        }
                        IconButton(onClick = { showBatchPlaylistDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to playlist")
                        }
                        IconButton(onClick = { onBatchFavorite(selectedSongs, true); selectionMode = false; selectedIds = emptySet() }) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Favorite selected")
                        }
                        IconButton(onClick = { selectionMode = false; selectedIds = emptySet() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit selection")
                        }
                    }
                }
            }
        } else if (songs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlaySongs(songs, 0) },
                    modifier = Modifier.weight(1f).testTag("songs_play_all_btn"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play All")
                }
                OutlinedButton(
                    onClick = { onPlaySongs(songs.shuffled(), 0) },
                    modifier = Modifier.weight(1f).testTag("songs_shuffle_all_btn"),
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        if (songs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("No songs match this view", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onRescan) { Text("Rescan Device Audio") }
                }
            }
        } else if (isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(155.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(songs, key = { _, s -> s.id }) { idx, song ->
                    SongGridCard(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isSelectionMode = selectionMode,
                        isSelected = song.id in selectedIds,
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
                            } else {
                                onPlaySongs(songs, idx)
                            }
                        },
                        onLongClick = {
                            selectionMode = true
                            selectedIds = selectedIds + song.id
                        },
                        onMoreClick = { onOpenSongMenu(song) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(songs, key = { _, s -> s.id }) { idx, song ->
                    SongListRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isSelectionMode = selectionMode,
                        isSelected = song.id in selectedIds,
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
                            } else {
                                onPlaySongs(songs, idx)
                            }
                        },
                        onLongClick = {
                            selectionMode = true
                            selectedIds = selectedIds + song.id
                        },
                        onToggleFavorite = { onToggleFavorite(song) },
                        onMoreClick = { onOpenSongMenu(song) },
                    )
                }
            }
        }
    }

    if (showBatchPlaylistDialog) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showBatchPlaylistDialog = false },
            onSelectPlaylist = { id ->
                onBatchAddToPlaylist(id, selectedSongs)
                showBatchPlaylistDialog = false
                selectionMode = false
                selectedIds = emptySet()
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistWithSongs(name, selectedSongs)
                showBatchPlaylistDialog = false
                selectionMode = false
                selectedIds = emptySet()
            },
        )
    }
}

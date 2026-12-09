package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SongListRow
import com.example.util.formatDuration

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistWithSongs>,
    favoritesCount: Int,
    recentlyPlayedCount: Int,
    mostPlayedCount: Int,
    recentlyAddedCount: Int,
    topSongsCount: Int,
    onOpenPlaylist: (Long, String) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onRenamePlaylist: (Long, String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onImportM3u: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistWithSongs?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportM3u)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.padding(bottom = 76.dp).testTag("create_playlist_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create playlist")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Playlists", style = MaterialTheme.typography.headlineMedium)
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("audio/x-mpegurl", "*/*")) }) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Import M3U")
                    }
                }
            }

            item {
                Text("Smart Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            item { SmartPlaylistRow("Favorites", "$favoritesCount tracks", Icons.Filled.Favorite) { onOpenPlaylist(-1L, "FAVORITES") } }
            item { SmartPlaylistRow("Recently Played", "$recentlyPlayedCount tracks", Icons.Filled.History) { onOpenPlaylist(-1L, "RECENTLY_PLAYED") } }
            item { SmartPlaylistRow("Most Played", "$mostPlayedCount tracks", Icons.Filled.TrendingUp) { onOpenPlaylist(-1L, "MOST_PLAYED") } }
            item { SmartPlaylistRow("Recently Added", "$recentlyAddedCount tracks", Icons.Filled.LibraryAdd) { onOpenPlaylist(-1L, "RECENTLY_ADDED") } }
            item { SmartPlaylistRow("Top Songs", "$topSongsCount tracks", Icons.Filled.Star) { onOpenPlaylist(-1L, "TOP_SONGS") } }

            item {
                Text(
                    "Your Playlists (${playlists.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (playlists.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No Custom Playlists Yet", style = MaterialTheme.typography.titleMedium)
                            Text("Tap + to create a playlist or import an M3U playlist file.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(playlists, key = { it.playlist.id }) { pw ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlaylist(pw.playlist.id, "") },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(
                                artUri = pw.songs.firstOrNull()?.albumArtUri,
                                contentDescription = pw.playlist.name,
                                size = 56.dp,
                                fallbackRes = R.drawable.img_playlist_mix_art,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium)
                                if (pw.playlist.description.isNotBlank()) {
                                    Text(pw.playlist.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${pw.songs.size} tracks • ${formatDuration(pw.songs.sumOf { it.durationMs })}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = { editingPlaylist = pw }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename playlist")
                            }
                            IconButton(onClick = { onDeletePlaylist(pw.playlist.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete playlist")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditDialog(
            title = "Create Playlist",
            initialName = "",
            initialDesc = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc -> onCreatePlaylist(name, desc); showCreateDialog = false },
        )
    }

    editingPlaylist?.let { target ->
        PlaylistEditDialog(
            title = "Edit Playlist",
            initialName = target.playlist.name,
            initialDesc = target.playlist.description,
            onDismiss = { editingPlaylist = null },
            onConfirm = { name, desc -> onRenamePlaylist(target.playlist.id, name, desc); editingPlaylist = null },
        )
    }
}

@Composable
private fun SmartPlaylistRow(name: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlaylistEditDialog(
    title: String,
    initialName: String,
    initialDesc: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDesc) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") })
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim(), desc.trim()) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    title: String,
    description: String,
    songs: List<Song>,
    isEditable: Boolean,
    currentSongId: Long?,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onAddToQueue: (List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onOpenSongMenu: (Song) -> Unit,
    onRemoveSong: (Long) -> Unit,
    onReorderSongs: (List<Song>) -> Unit,
    onExportM3u: (Uri) -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        uri?.let(onExportM3u)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (isEditable && songs.isNotEmpty()) {
                    IconButton(onClick = { exportLauncher.launch("${title.replace(" ", "_")}.m3u") }) {
                        Icon(Icons.Filled.FileDownload, contentDescription = "Export M3U")
                    }
                }
                IconButton(onClick = { if (songs.isNotEmpty()) onAddToQueue(songs) }) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Add all to queue")
                }
            },
        )

        LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
            item {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (description.isNotBlank()) {
                        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "${songs.size} tracks • ${formatDuration(songs.sumOf { it.durationMs })}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { if (songs.isNotEmpty()) onPlaySongs(songs, 0) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        OutlinedButton(onClick = { if (songs.isNotEmpty()) onPlaySongs(songs.shuffled(), 0) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            itemsIndexed(songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SongListRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        onClick = { onPlaySongs(songs, idx) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        onMoreClick = { onOpenSongMenu(song) },
                        modifier = Modifier.weight(1f),
                    )
                    if (isEditable) {
                        if (idx > 0) {
                            IconButton(onClick = {
                                val mutable = songs.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx - 1, item)
                                onReorderSongs(mutable)
                            }) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                            }
                        }
                        if (idx < songs.lastIndex) {
                            IconButton(onClick = {
                                val mutable = songs.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx + 1, item)
                                onReorderSongs(mutable)
                            }) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                            }
                        }
                        IconButton(onClick = { onRemoveSong(song.id) }) {
                            Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Remove from playlist")
                        }
                    }
                }
            }
        }
    }
}

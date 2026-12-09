package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.util.AudioTechnicalInfo
import com.example.util.RingtoneResult
import com.example.util.formatDuration
import com.example.util.formatFileSize
import com.example.util.readAudioTechnicalInfo
import com.example.util.setSongAsRingtone
import com.example.util.shareAudioSong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsBottomSheet(
    song: Song,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistWithSong: (String) -> Unit,
    onSaveMetadata: (title: String, artist: String, album: String, genre: String) -> Unit,
    onFeedbackMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showEditTagsDialog by remember { mutableStateOf(false) }
    var showFileDetailsDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(artUri = song.albumArtUri, contentDescription = song.title, size = 56.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${song.artist} • ${song.album}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SheetActionItem(Icons.Filled.PlayArrow, "Play Now") { onPlayNow(); onDismiss() }
            SheetActionItem(Icons.Filled.QueuePlayNext, "Play Next") { onPlayNext(); onDismiss() }
            SheetActionItem(Icons.AutoMirrored.Filled.QueueMusic, "Add to Queue") { onAddToQueue(); onDismiss() }
            SheetActionItem(
                if (song.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (song.isFavorite) "Remove from Favorites" else "Add to Favorites",
            ) { onToggleFavorite(); onDismiss() }
            SheetActionItem(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to Playlist") { showPlaylistDialog = true }
            SheetActionItem(Icons.Filled.Edit, "Edit Song Metadata") { showEditTagsDialog = true }
            SheetActionItem(Icons.Filled.Info, "File Details & Audio Info") { showFileDetailsDialog = true }
            SheetActionItem(Icons.Filled.Share, "Share Audio File") {
                shareAudioSong(context, song)
                onDismiss()
            }
            SheetActionItem(Icons.Filled.NotificationsActive, "Set as Ringtone") {
                when (val res = setSongAsRingtone(context, song)) {
                    RingtoneResult.Success -> onFeedbackMessage("\"${song.title}\" set as default ringtone.")
                    RingtoneResult.NeedsWriteSettingsPermission -> onFeedbackMessage("Grant Modify System Settings permission, then try again.")
                    is RingtoneResult.Error -> onFeedbackMessage(res.message)
                }
                onDismiss()
            }
        }
    }

    if (showPlaylistDialog) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showPlaylistDialog = false },
            onSelectPlaylist = { id ->
                onAddToPlaylist(id)
                showPlaylistDialog = false
                onDismiss()
                onFeedbackMessage("Added to playlist.")
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistWithSong(name)
                showPlaylistDialog = false
                onDismiss()
                onFeedbackMessage("Created playlist \"$name\".")
            },
        )
    }

    if (showEditTagsDialog) {
        EditMetadataDialog(
            song = song,
            onDismiss = { showEditTagsDialog = false },
            onSave = { t, ar, al, g ->
                onSaveMetadata(t, ar, al, g)
                showEditTagsDialog = false
                onDismiss()
                onFeedbackMessage("Song metadata updated.")
            },
        )
    }

    if (showFileDetailsDialog) {
        SongInfoDialog(song = song, onDismiss = { showFileDetailsDialog = false })
    }
}

@Composable
private fun SheetActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (newName.isNotBlank()) {
                    TextButton(onClick = { onCreatePlaylist(newName.trim()) }) {
                        Text("Create & Add to \"$newName\"")
                    }
                }
                if (playlists.isNotEmpty()) {
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(playlists, key = { it.playlist.id }) { pw ->
                            ListItem(
                                headlineContent = { Text(pw.playlist.name) },
                                supportingContent = { Text("${pw.songs.size} tracks") },
                                modifier = Modifier.clickable { onSelectPlaylist(pw.playlist.id) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun EditMetadataDialog(
    song: Song,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    var album by remember { mutableStateOf(song.album) }
    var genre by remember { mutableStateOf(song.genre) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Metadata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true)
                OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title.ifBlank { song.title }, artist.ifBlank { song.artist }, album.ifBlank { song.album }, genre.ifBlank { song.genre }) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun SongInfoDialog(song: Song, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var techInfo by remember { mutableStateOf<AudioTechnicalInfo?>(null) }
    LaunchedEffect(song.id) {
        techInfo = readAudioTechnicalInfo(context, song)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Music & File Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Title", song.title)
                InfoRow("Artist", song.artist)
                InfoRow("Album", song.album)
                InfoRow("Genre", song.genre)
                InfoRow("Duration", formatDuration(song.durationMs))
                InfoRow("Format", "${song.formatLabel} (${song.mimeType.ifBlank { "audio" }})")
                InfoRow("File Size", formatFileSize(song.sizeBytes))
                techInfo?.bitrateKbps?.let { InfoRow("Bitrate", "$it kbps") }
                techInfo?.sampleRateHz?.let { InfoRow("Sample Rate", "$it Hz") }
                InfoRow("Play Count", song.playCount.toString())
                InfoRow("Location", song.filePath.ifBlank { song.contentUri })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

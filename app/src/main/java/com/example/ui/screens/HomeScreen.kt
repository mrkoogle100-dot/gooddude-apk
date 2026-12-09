package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Album
import com.example.data.model.LibraryStats
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.data.scanner.ScanProgress
import com.example.ui.components.ArtworkImage
import com.example.util.formatDuration
import com.example.util.formatFileSize
import java.util.Calendar

@Composable
fun HomeScreen(
    allSongs: List<Song>,
    recentlyPlayed: List<Song>,
    recentlyAdded: List<Song>,
    favorites: List<Song>,
    mostPlayed: List<Song>,
    albums: List<Album>,
    playlists: List<PlaylistWithSongs>,
    stats: LibraryStats,
    scanProgress: ScanProgress,
    currentSong: Song?,
    isPlaying: Boolean,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onResumeCurrent: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenQueue: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Late Night Vibes"
        }
    }

    val recentAlbums = remember(recentlyPlayed, albums) {
        val albumMap = albums.associateBy { it.id }
        recentlyPlayed.mapNotNull { albumMap[it.albumId] }.distinctBy { it.id }.take(10)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Welcome Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surface,
                            ),
                        ),
                    )
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${stats.totalSongs} offline tracks ready",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("home_search_btn"),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search library")
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_btn"),
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings")
                            }
                        }
                    }

                    // Quick Action Shortcuts
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            QuickShortcutChip(Icons.Filled.Shuffle, "Shuffle All") {
                                if (allSongs.isNotEmpty()) onPlaySongs(allSongs.shuffled(), 0)
                            }
                        }
                        item {
                            QuickShortcutChip(Icons.Filled.Equalizer, "Equalizer", onOpenEqualizer)
                        }
                        item {
                            QuickShortcutChip(Icons.Filled.Bedtime, "Sleep Timer", onOpenSleepTimer)
                        }
                        item {
                            QuickShortcutChip(Icons.AutoMirrored.Filled.QueueMusic, "Queue", onOpenQueue)
                        }
                        item {
                            QuickShortcutChip(Icons.Filled.ContentCopy, "Duplicates", onOpenDuplicates)
                        }
                        item {
                            QuickShortcutChip(Icons.Filled.History, "History", onOpenHistory)
                        }
                        item {
                            QuickShortcutChip(Icons.Filled.Refresh, "Rescan", onRescan)
                        }
                    }
                }
            }
        }

        if (scanProgress.isScanning) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(scanProgress.statusText, style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Empty State when no songs found
        if (allSongs.isEmpty() && !scanProgress.isScanning) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_library_art),
                            contentDescription = "No offline audio found",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                        Text("No Audio Files Found Yet", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Add MP3, FLAC, WAV, AAC, M4A, or OGG files to your device storage and tap Rescan Library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onRescan, modifier = Modifier.testTag("empty_rescan_btn")) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Rescan Library")
                        }
                    }
                }
            }
        }

        // Continue Listening Card
        if (currentSong != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenNowPlaying() },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(artUri = currentSong.albumArtUri, contentDescription = currentSong.title, size = 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPlaying) "NOW PLAYING" else "CONTINUE LISTENING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(currentSong.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(currentSong.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onResumeCurrent() },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Resume",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // Recently Played Carousel
        if (recentlyPlayed.isNotEmpty()) {
            item {
                SongCarouselSection(
                    title = "Recently Played",
                    songs = recentlyPlayed.take(15),
                    onSongClick = { idx -> onPlaySongs(recentlyPlayed, idx) },
                    onSeeAll = onOpenHistory,
                )
            }
        }

        // Recently Added Carousel
        if (recentlyAdded.isNotEmpty()) {
            item {
                SongCarouselSection(
                    title = "Recently Added",
                    songs = recentlyAdded.take(15),
                    onSongClick = { idx -> onPlaySongs(recentlyAdded, idx) },
                )
            }
        }

        // Favorite Songs Carousel
        if (favorites.isNotEmpty()) {
            item {
                SongCarouselSection(
                    title = "Favorite Songs",
                    songs = favorites.take(15),
                    onSongClick = { idx -> onPlaySongs(favorites, idx) },
                    onSeeAll = { onOpenPlaylist(-1L, "FAVORITES") },
                )
            }
        }

        // Most Played Songs
        if (mostPlayed.isNotEmpty()) {
            item {
                SongCarouselSection(
                    title = "Most Played",
                    songs = mostPlayed.take(15),
                    onSongClick = { idx -> onPlaySongs(mostPlayed, idx) },
                    onSeeAll = { onOpenPlaylist(-1L, "MOST_PLAYED") },
                )
            }
        }

        // Recently Played Albums
        if (recentAlbums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Recently Played Albums",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentAlbums, key = { it.id }) { album ->
                            Card(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clickable { onOpenAlbum(album) },
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    ArtworkImage(artUri = album.artUri, contentDescription = album.title, size = 122.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(album.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Access Playlists
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Playlists",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        QuickPlaylistTile("Favorites", "${favorites.size} tracks", Icons.Filled.Favorite) {
                            onOpenPlaylist(-1L, "FAVORITES")
                        }
                    }
                    item {
                        QuickPlaylistTile("Most Played", "${mostPlayed.size} tracks", Icons.Filled.PlayArrow) {
                            onOpenPlaylist(-1L, "MOST_PLAYED")
                        }
                    }
                    item {
                        QuickPlaylistTile("Recently Added", "${recentlyAdded.size} tracks", Icons.Filled.Refresh) {
                            onOpenPlaylist(-1L, "RECENTLY_ADDED")
                        }
                    }
                    items(playlists, key = { it.playlist.id }) { pw ->
                        QuickPlaylistTile(pw.playlist.name, "${pw.songs.size} tracks", Icons.AutoMirrored.Filled.QueueMusic) {
                            onOpenPlaylist(pw.playlist.id, "")
                        }
                    }
                }
            }
        }

        // Library Statistics Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Music Library Statistics", style = MaterialTheme.typography.titleLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatMetric("Songs", stats.totalSongs.toString())
                        StatMetric("Albums", stats.totalAlbums.toString())
                        StatMetric("Artists", stats.totalArtists.toString())
                        StatMetric("Folders", stats.totalFolders.toString())
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "Total Listening Time: ${formatDuration(stats.totalDurationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatFileSize(stats.totalSizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
    )
}

@Composable
private fun SongCarouselSection(
    title: String,
    songs: List<Song>,
    onSongClick: (Int) -> Unit,
    onSeeAll: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (onSeeAll != null) {
                TextButton(onClick = onSeeAll) { Text("See All") }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(songs, key = { _, song -> "${title}_${song.id}" }) { idx, song ->
                Card(
                    modifier = Modifier
                        .width(136.dp)
                        .clickable { onSongClick(idx) },
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        ArtworkImage(artUri = song.albumArtUri, contentDescription = song.title, size = 116.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPlaylistTile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.FolderItem
import com.example.data.model.GenreItem
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.ui.components.ArtworkImage
import com.example.ui.viewmodel.SearchResults

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    results: SearchResults,
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (PlaylistWithSongs) -> Unit,
    onOpenGenre: (GenreItem) -> Unit,
    onOpenFolder: (FolderItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search songs, artists, albums...") },
                    singleLine = true,
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear query")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("search_input"),
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (query.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onClearHistory) { Text("Clear History") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentSearches.forEach { term ->
                                AssistChip(
                                    onClick = { onQueryChange(term) },
                                    label = { Text(term) },
                                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            "Type to search across songs, artists, albums, playlists, genres, and folders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                if (results.songs.isNotEmpty()) {
                    item { SectionTitle("Songs (${results.songs.size})") }
                    itemsIndexed(results.songs.take(25), key = { _, s -> "s_${s.id}" }) { idx, song ->
                        ListItem(
                            headlineContent = { HighlightedText(song.title, query) },
                            supportingContent = { HighlightedText("${song.artist} • ${song.album}", query) },
                            leadingContent = { ArtworkImage(song.albumArtUri, song.title, size = 44.dp) },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onPlaySongs(results.songs, idx)
                            },
                        )
                    }
                }
                if (results.albums.isNotEmpty()) {
                    item { SectionTitle("Albums (${results.albums.size})") }
                    items(results.albums, key = { "al_${it.id}_${it.title}" }) { album ->
                        ListItem(
                            headlineContent = { HighlightedText(album.title, query) },
                            supportingContent = { Text("${album.artist} • ${album.songCount} songs") },
                            leadingContent = { ArtworkImage(album.artUri, album.title, size = 44.dp) },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onOpenAlbum(album)
                            },
                        )
                    }
                }
                if (results.artists.isNotEmpty()) {
                    item { SectionTitle("Artists (${results.artists.size})") }
                    items(results.artists, key = { "ar_${it.name}" }) { artist ->
                        ListItem(
                            headlineContent = { HighlightedText(artist.name, query) },
                            supportingContent = { Text("${artist.songCount} songs") },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onOpenArtist(artist)
                            },
                        )
                    }
                }
                if (results.playlists.isNotEmpty()) {
                    item { SectionTitle("Playlists (${results.playlists.size})") }
                    items(results.playlists, key = { "pl_${it.playlist.id}" }) { pl ->
                        ListItem(
                            headlineContent = { HighlightedText(pl.playlist.name, query) },
                            supportingContent = { Text("${pl.songs.size} tracks") },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onOpenPlaylist(pl)
                            },
                        )
                    }
                }
                if (results.genres.isNotEmpty()) {
                    item { SectionTitle("Genres (${results.genres.size})") }
                    items(results.genres, key = { "gn_${it.name}" }) { genre ->
                        ListItem(
                            headlineContent = { HighlightedText(genre.name, query) },
                            supportingContent = { Text("${genre.songCount} tracks") },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onOpenGenre(genre)
                            },
                        )
                    }
                }
                if (results.folders.isNotEmpty()) {
                    item { SectionTitle("Folders (${results.folders.size})") }
                    items(results.folders, key = { "fl_${it.path}" }) { folder ->
                        ListItem(
                            headlineContent = { HighlightedText(folder.name, query) },
                            supportingContent = { Text("${folder.songCount} tracks") },
                            modifier = Modifier.clickable {
                                onCommitQuery(query)
                                onOpenFolder(folder)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun HighlightedText(fullText: String, query: String) {
    val start = fullText.indexOf(query.trim(), ignoreCase = true)
    if (start < 0 || query.isBlank()) {
        Text(fullText)
    } else {
        val end = start + query.trim().length
        val primary = MaterialTheme.colorScheme.primary
        Text(
            buildAnnotatedString {
                append(fullText.substring(0, start))
                withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold)) {
                    append(fullText.substring(start, end))
                }
                append(fullText.substring(end))
            },
        )
    }
}

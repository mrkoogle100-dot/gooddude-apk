package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseWaveApp
import com.example.data.model.Album
import com.example.data.model.AlbumSortOption
import com.example.data.model.Artist
import com.example.data.model.FolderItem
import com.example.data.model.GenreItem
import com.example.data.model.LibraryStats
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.data.model.SongFilterOption
import com.example.data.model.SongSortOption
import com.example.data.prefs.UserSettings
import com.example.data.scanner.ScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResults(
    val query: String = "",
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<PlaylistWithSongs> = emptyList(),
    val genres: List<GenreItem> = emptyList(),
    val folders: List<FolderItem> = emptyList(),
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PulseWaveApp).container
    private val repo = container.musicRepository
    private val settingsRepo = container.settingsRepository

    val settings: StateFlow<UserSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val scanProgress: StateFlow<ScanProgress> = repo.scanProgress

    val allSongs: StateFlow<List<Song>> = repo.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = repo.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = repo.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderItem>> = repo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreItem>> = repo.genres
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithSongs>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Song>> = repo.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<Song>> = repo.recentlyPlayedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayed: StateFlow<List<Song>> = repo.mostPlayedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<Song>> = repo.recentlyAddedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryStats: StateFlow<LibraryStats> = repo.libraryStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryStats())

    private val _songSort = MutableStateFlow(SongSortOption.TITLE_ASC)
    val songSort: StateFlow<SongSortOption> = _songSort.asStateFlow()

    private val _songFilter = MutableStateFlow(SongFilterOption.ALL)
    val songFilter: StateFlow<SongFilterOption> = _songFilter.asStateFlow()

    private val _albumSort = MutableStateFlow(AlbumSortOption.TITLE_ASC)
    val albumSort: StateFlow<AlbumSortOption> = _albumSort.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val displayedSongs: StateFlow<List<Song>> = combine(allSongs, _songSort, _songFilter) { songs, sort, filter ->
        val filtered = when (filter) {
            SongFilterOption.ALL -> songs
            SongFilterOption.FAVORITES -> songs.filter { it.isFavorite }
            SongFilterOption.RECENTLY_ADDED -> songs.sortedByDescending { it.dateAddedSec }.take(50)
            SongFilterOption.MOST_PLAYED -> songs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
        }
        when (sort) {
            SongSortOption.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            SongSortOption.TITLE_DESC -> filtered.sortedByDescending { it.title.lowercase() }
            SongSortOption.RECENTLY_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
            SongSortOption.RECENTLY_PLAYED -> filtered.sortedByDescending { it.lastPlayedAt }
            SongSortOption.MOST_PLAYED -> filtered.sortedByDescending { it.playCount }
            SongSortOption.OLDEST_FIRST -> filtered.sortedBy { it.dateAddedSec }
            SongSortOption.LONGEST_FIRST -> filtered.sortedByDescending { it.durationMs }
            SongSortOption.SHORTEST_FIRST -> filtered.sortedBy { it.durationMs }
            SongSortOption.ARTIST -> filtered.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SongSortOption.ALBUM -> filtered.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }))
            SongSortOption.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sortedAlbums: StateFlow<List<Album>> = combine(albums, _albumSort) { list, sort ->
        when (sort) {
            AlbumSortOption.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
            AlbumSortOption.ARTIST_ASC -> list.sortedBy { it.artist.lowercase() }
            AlbumSortOption.SONG_COUNT -> list.sortedByDescending { it.songCount }
            AlbumSortOption.YEAR_DESC -> list.sortedByDescending { it.year }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<SearchResults> = combine(
        _searchQuery,
        allSongs,
        albums,
        artists,
        playlists,
        genres,
        folders,
    ) { array ->
        val q = (array[0] as String).trim()
        if (q.isEmpty()) return@combine SearchResults()
        val lq = q.lowercase()
        @Suppress("UNCHECKED_CAST")
        val sList = (array[1] as List<Song>).filter {
            it.title.lowercase().contains(lq) || it.artist.lowercase().contains(lq) || it.album.lowercase().contains(lq)
        }
        @Suppress("UNCHECKED_CAST")
        val alList = (array[2] as List<Album>).filter {
            it.title.lowercase().contains(lq) || it.artist.lowercase().contains(lq)
        }
        @Suppress("UNCHECKED_CAST")
        val arList = (array[3] as List<Artist>).filter { it.name.lowercase().contains(lq) }
        @Suppress("UNCHECKED_CAST")
        val pList = (array[4] as List<PlaylistWithSongs>).filter { it.playlist.name.lowercase().contains(lq) }
        @Suppress("UNCHECKED_CAST")
        val gList = (array[5] as List<GenreItem>).filter { it.name.lowercase().contains(lq) }
        @Suppress("UNCHECKED_CAST")
        val fList = (array[6] as List<FolderItem>).filter { it.name.lowercase().contains(lq) }
        SearchResults(q, sList, alList, arList, pList, gList, fList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResults())

    private var hasAutoScanned = false

    fun onPermissionGrantedAndReady() {
        viewModelScope.launch {
            val currentSettings = settingsRepo.settings.first()
            if (!hasAutoScanned && (currentSettings.autoScanOnLaunch || allSongs.value.isEmpty())) {
                hasAutoScanned = true
                repo.rescanLibrary(currentSettings)
            }
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            val currentSettings = settingsRepo.settings.first()
            repo.rescanLibrary(currentSettings)
        }
    }

    fun setSongSort(option: SongSortOption) { _songSort.value = option }
    fun setSongFilter(option: SongFilterOption) { _songFilter.value = option }
    fun setAlbumSort(option: AlbumSortOption) { _albumSort.value = option }

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun commitSearchQuery(query: String) {
        viewModelScope.launch { settingsRepo.addSearchQuery(query) }
    }
    fun clearSearchHistory() {
        viewModelScope.launch { settingsRepo.clearSearchHistory() }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { repo.toggleFavorite(song) }
    }

    fun setSongsFavorite(songs: List<Song>, favorite: Boolean) {
        viewModelScope.launch { songs.forEach { repo.setFavorite(it.id, favorite) } }
    }

    fun updateSongMetadata(song: Song, title: String, artist: String, album: String, genre: String) {
        viewModelScope.launch { repo.updateSongMetadata(song, title, artist, album, genre) }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearHistory() }
    }

    fun createPlaylist(name: String, description: String = "", songs: List<Song> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.createPlaylist(name, description, songs) }
    }

    fun renamePlaylist(id: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.renamePlaylist(id, name, description) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { repo.deletePlaylist(id) }
    }

    fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch { repo.addSongsToPlaylist(playlistId, songs) }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repo.removeSongFromPlaylist(playlistId, songId) }
    }

    fun reorderPlaylistSongs(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch { repo.reorderPlaylistSongs(playlistId, songs) }
    }

    fun importM3uPlaylist(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repo.importM3uPlaylist(uri))
        }
    }

    fun exportPlaylistM3u(uri: Uri, playlistId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repo.exportPlaylistM3u(uri, playlistId))
        }
    }
}

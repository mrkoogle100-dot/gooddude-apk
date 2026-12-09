package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.db.LyricsDao
import com.example.data.db.PlaylistDao
import com.example.data.db.SongDao
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.FolderItem
import com.example.data.model.GenreItem
import com.example.data.model.LibraryStats
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistSongCrossRef
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import com.example.data.prefs.UserSettings
import com.example.data.scanner.BackupManager
import com.example.data.scanner.DuplicateDetector
import com.example.data.scanner.MediaStoreScanner
import com.example.data.scanner.ScanProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val songDao: SongDao,
    private val playlistDao: PlaylistDao,
    val lyricsDao: LyricsDao,
    private val scanner: MediaStoreScanner,
    val duplicateDetector: DuplicateDetector,
    val backupManager: BackupManager,
) {
    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    val allSongs: Flow<List<Song>> = songDao.observeAllSongs()
    val favoriteSongs: Flow<List<Song>> = songDao.observeFavorites()
    val recentlyPlayedSongs: Flow<List<Song>> = songDao.observeRecentlyPlayed()
    val mostPlayedSongs: Flow<List<Song>> = songDao.observeMostPlayed()
    val recentlyAddedSongs: Flow<List<Song>> = songDao.observeRecentlyAdded()
    val playlists: Flow<List<PlaylistWithSongs>> = playlistDao.observePlaylistsWithSongs()

    val albums: Flow<List<Album>> = allSongs.map { songs ->
        songs.groupBy { it.albumId to it.album }
            .map { (key, list) ->
                val first = list.first()
                Album(
                    id = key.first,
                    title = key.second,
                    artist = first.artist,
                    artUri = first.albumArtUri,
                    songCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs },
                    year = list.maxOfOrNull { it.year } ?: 0,
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    val artists: Flow<List<Artist>> = allSongs.map { songs ->
        songs.groupBy { it.artist }
            .map { (name, list) ->
                Artist(
                    name = name,
                    songCount = list.size,
                    albumCount = list.map { it.albumId }.distinct().size,
                    artUri = list.first().albumArtUri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val folders: Flow<List<FolderItem>> = allSongs.map { songs ->
        songs.groupBy { it.folderPath }
            .map { (path, list) ->
                FolderItem(
                    path = path,
                    name = list.first().folderName,
                    songCount = list.size,
                    artUri = list.first().albumArtUri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val genres: Flow<List<GenreItem>> = allSongs.map { songs ->
        songs.groupBy { it.genre }
            .map { (name, list) ->
                GenreItem(
                    name = name,
                    songCount = list.size,
                    artUri = list.first().albumArtUri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val libraryStats: Flow<LibraryStats> = combine(
        allSongs,
        albums,
        artists,
        folders,
        playlists,
    ) { songs, albumList, artistList, folderList, playlistList ->
        LibraryStats(
            totalSongs = songs.size,
            totalAlbums = albumList.size,
            totalArtists = artistList.size,
            totalFolders = folderList.size,
            totalPlaylists = playlistList.size,
            totalDurationMs = songs.sumOf { it.durationMs },
            totalSizeBytes = songs.sumOf { it.sizeBytes },
        )
    }

    suspend fun rescanLibrary(settings: UserSettings): Int {
        _scanProgress.value = ScanProgress(isScanning = true, discoveredCount = 0, statusText = "Scanning audio storage...")
        return try {
            val existingMap = songDao.getAllSongsOnce().associateBy { it.id }
            val scanned = scanner.scanDeviceAudio(settings, existingMap) { count ->
                _scanProgress.value = ScanProgress(
                    isScanning = true,
                    discoveredCount = count,
                    statusText = "Found $count audio tracks...",
                )
            }
            val scannedIds = scanned.map { it.id }.toSet()
            val deletedIds = existingMap.keys.filter { it !in scannedIds }
            if (deletedIds.isNotEmpty()) {
                songDao.deleteByIds(deletedIds)
            }
            if (scanned.isNotEmpty()) {
                songDao.upsertSongs(scanned)
            }
            _scanProgress.value = ScanProgress(
                isScanning = false,
                discoveredCount = scanned.size,
                statusText = "Library up to date (${scanned.size} tracks)",
            )
            scanned.size
        } catch (t: Throwable) {
            _scanProgress.value = ScanProgress(
                isScanning = false,
                discoveredCount = 0,
                statusText = t.message ?: "Scan failed",
            )
            0
        }
    }

    suspend fun toggleFavorite(song: Song) {
        songDao.setFavorite(song.id, !song.isFavorite)
    }

    suspend fun setFavorite(songId: Long, favorite: Boolean) {
        songDao.setFavorite(songId, favorite)
    }

    suspend fun recordPlay(songId: Long) {
        val now = System.currentTimeMillis()
        songDao.incrementPlayCount(songId, now)
        songDao.insertHistoryEntry(PlaybackHistoryEntity(songId = songId, playedAt = now))
    }

    suspend fun clearHistory() {
        songDao.clearRecentlyPlayed()
        songDao.clearHistoryTable()
    }

    suspend fun updateSongMetadata(
        song: Song,
        title: String,
        artist: String,
        album: String,
        genre: String,
    ) = withContext(Dispatchers.IO) {
        songDao.updateMetadata(song.id, title, artist, album, genre)
        // Best-effort MediaStore tag update for owned files
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, artist)
                put(MediaStore.Audio.Media.ALBUM, album)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    put(MediaStore.Audio.Media.GENRE, genre)
                }
            }
            context.contentResolver.update(Uri.parse(song.contentUri), values, null, null)
        }
    }

    suspend fun removeSongsFromDb(songIds: List<Long>) {
        if (songIds.isNotEmpty()) {
            songDao.deleteByIds(songIds)
        }
    }

    suspend fun getAllSongsOnce(): List<Song> = songDao.getAllSongsOnce()

    suspend fun getSongById(id: Long): Song? = songDao.getSongById(id)

    suspend fun createPlaylist(name: String, description: String = "", initialSongs: List<Song> = emptyList()): Long {
        val id = playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
        if (initialSongs.isNotEmpty()) {
            val refs = initialSongs.mapIndexed { idx, song ->
                PlaylistSongCrossRef(playlistId = id, songId = song.id, position = idx)
            }
            playlistDao.insertCrossRefs(refs)
        }
        return id
    }

    suspend fun renamePlaylist(id: Long, name: String, description: String) {
        playlistDao.updatePlaylist(id, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(id: Long) {
        playlistDao.deletePlaylist(id)
    }

    suspend fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        var nextPos = playlistDao.getMaxPosition(playlistId) + 1
        val refs = songs.map { song ->
            PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, position = nextPos++)
        }
        playlistDao.insertCrossRefs(refs)
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongs: List<Song>) {
        playlistDao.clearPlaylistSongs(playlistId)
        val refs = orderedSongs.mapIndexed { index, song ->
            PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, position = index)
        }
        playlistDao.insertCrossRefs(refs)
    }

    suspend fun getOrderedPlaylistSongs(playlistId: Long, fallbackSongs: List<Song>): List<Song> {
        val refs = playlistDao.getCrossRefs(playlistId)
        val byId = fallbackSongs.associateBy { it.id }
        return refs.mapNotNull { byId[it.songId] }
    }

    suspend fun restoreBackup(uri: Uri): Pair<Int, Int> {
        val payload = backupManager.readBackupFromUri(uri) ?: return 0 to 0
        val songs = songDao.getAllSongsOnce()
        val byPath = songs.associateBy { it.filePath.ifBlank { it.contentUri } }
        var favRestored = 0
        payload.favoritePaths.forEach { path ->
            byPath[path]?.let {
                songDao.setFavorite(it.id, true)
                favRestored++
            }
        }
        var playlistsRestored = 0
        payload.playlists.forEach { bp ->
            val matchedSongs = bp.songPaths.mapNotNull { byPath[it] }
            createPlaylist(bp.name, bp.description, matchedSongs)
            playlistsRestored++
        }
        return favRestored to playlistsRestored
    }

    suspend fun importM3uPlaylist(uri: Uri): Boolean {
        val (name, paths) = backupManager.importPlaylistM3u(uri) ?: return false
        val songs = songDao.getAllSongsOnce()
        val byPath = songs.associateBy { it.filePath.ifBlank { it.contentUri } }
        val byFileName = songs.associateBy { it.filePath.substringAfterLast('/') }
        val matched = paths.mapNotNull { p -> byPath[p] ?: byFileName[p.substringAfterLast('/')] }
        createPlaylist(name, "Imported M3U playlist", matched)
        return true
    }

    suspend fun exportPlaylistM3u(uri: Uri, playlistId: Long): Boolean {
        val all = playlists.first()
        val found = all.firstOrNull { it.playlist.id == playlistId } ?: return false
        return backupManager.exportPlaylistM3u(uri, found)
    }
}

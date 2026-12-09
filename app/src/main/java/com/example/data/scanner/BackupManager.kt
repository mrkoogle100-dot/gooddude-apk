package com.example.data.scanner

import android.content.Context
import android.net.Uri
import com.example.data.model.PlaylistWithSongs
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPlaylist(
    val name: String,
    val description: String,
    val songPaths: List<String>,
)

@Serializable
data class LibraryBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val favoritePaths: List<String>,
    val playlists: List<BackupPlaylist>,
)

class BackupManager(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportBackupToUri(
        uri: Uri,
        songs: List<Song>,
        playlists: List<PlaylistWithSongs>,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val favoritePaths = songs.filter { it.isFavorite }.map { it.filePath.ifBlank { it.contentUri } }
            val backupPlaylists = playlists.map { pw ->
                BackupPlaylist(
                    name = pw.playlist.name,
                    description = pw.playlist.description,
                    songPaths = pw.songs.map { it.filePath.ifBlank { it.contentUri } },
                )
            }
            val payload = LibraryBackupPayload(
                favoritePaths = favoritePaths,
                playlists = backupPlaylists,
            )
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(json.encodeToString(payload))
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }

    suspend fun readBackupFromUri(uri: Uri): LibraryBackupPayload? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext null
            json.decodeFromString<LibraryBackupPayload>(raw)
        }.getOrNull()
    }

    suspend fun exportPlaylistM3u(uri: Uri, playlist: PlaylistWithSongs): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder("#EXTM3U\n")
            playlist.songs.forEach { song ->
                val sec = (song.durationMs / 1000L).coerceAtLeast(0L)
                sb.append("#EXTINF:$sec,${song.artist} - ${song.title}\n")
                sb.append(song.filePath.ifBlank { song.contentUri }).append("\n")
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(sb.toString()) }
                ?: return@withContext false
            true
        }.getOrDefault(false)
    }

    suspend fun importPlaylistM3u(uri: Uri): Pair<String, List<String>>? = withContext(Dispatchers.IO) {
        runCatching {
            val lines = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() }
                ?: return@withContext null
            val paths = lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
            val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "Imported Playlist" }
                ?: "Imported Playlist"
            name to paths
        }.getOrNull()
    }
}

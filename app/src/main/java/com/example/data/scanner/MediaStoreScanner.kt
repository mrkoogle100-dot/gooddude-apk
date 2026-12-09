package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.model.Song
import com.example.data.prefs.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScanProgress(
    val isScanning: Boolean = false,
    val discoveredCount: Int = 0,
    val statusText: String = "",
)

class MediaStoreScanner(private val context: Context) {

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf(
            "mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "wma", "aif", "aiff",
        )

        private val EXCLUDED_SYSTEM_PREFIXES = listOf(
            "/Android/data/",
            "/Android/obb/",
            "/Notifications/",
            "/Ringtones/",
            "/Alarms/",
            "/.cache/",
            "/WhatsApp/Media/WhatsApp Voice Notes/",
            "/WhatsApp/Media/WhatsApp Audio/Sent/",
        )
    }

    suspend fun scanDeviceAudio(
        settings: UserSettings,
        existingSongsById: Map<Long, Song>,
        onProgress: (Int) -> Unit = {},
    ): List<Song> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<Song>()
        val contentResolver = context.contentResolver

        val collectionUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val minDurationMs = settings.ignoreShortAudioSec.coerceAtLeast(0) * 1000L
        val minSizeBytes = settings.ignoreSmallFilesKb.coerceAtLeast(0) * 1024L

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        contentResolver.query(collectionUri, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else -1
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val duration = cursor.getLong(durationCol)
                val size = cursor.getLong(sizeCol)
                if (duration < minDurationMs || size < minSizeBytes) continue

                val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                val relativePath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                val mime = cursor.getString(mimeCol).orEmpty()
                val ext = filePath.substringAfterLast('.', "").lowercase()

                if (ext.isNotEmpty() && ext !in SUPPORTED_EXTENSIONS && !mime.startsWith("audio/")) {
                    continue
                }

                // Filter out hidden/cache/ringtone system folders unless explicitly included
                val effectivePath = filePath.ifBlank { relativePath }
                if (EXCLUDED_SYSTEM_PREFIXES.any { effectivePath.contains(it, ignoreCase = true) }) {
                    continue
                }

                val folderFile = if (filePath.isNotBlank()) File(filePath).parentFile else null
                val folderPath = folderFile?.absolutePath ?: relativePath.trimEnd('/').ifBlank { "Internal Storage" }
                val folderName = folderFile?.name
                    ?: relativePath.trimEnd('/').substringAfterLast('/').ifBlank { "Music" }

                // Storage filter checks
                val isPrimary = folderPath.contains("/emulated/0", ignoreCase = true) ||
                    relativePath.isNotBlank()
                if (!settings.scanInternalStorage && isPrimary) continue
                if (!settings.scanExternalStorage && !isPrimary) continue

                if (settings.excludedFolders.any { folderPath.equals(it, ignoreCase = true) }) continue
                if (settings.includedFolders.isNotEmpty() &&
                    settings.includedFolders.none { folderPath.startsWith(it, ignoreCase = true) }
                ) continue

                val albumId = cursor.getLong(albumIdCol)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id,
                ).toString()
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId,
                ).toString()

                val rawTitle = cursor.getString(titleCol).orEmpty().ifBlank {
                    File(filePath).nameWithoutExtension.ifBlank { "Unknown Track" }
                }
                val rawArtist = cursor.getString(artistCol).orEmpty().let {
                    if (it.isBlank() || it == "<unknown>") "Unknown Artist" else it
                }
                val rawAlbum = cursor.getString(albumCol).orEmpty().let {
                    if (it.isBlank() || it == "<unknown>") "Unknown Album" else it
                }
                val genre = if (genreCol >= 0) {
                    cursor.getString(genreCol).orEmpty().ifBlank { "Unknown" }
                } else {
                    "Unknown"
                }

                val existing = existingSongsById[id]
                discovered += Song(
                    id = id,
                    contentUri = contentUri,
                    title = rawTitle,
                    artist = rawArtist,
                    album = rawAlbum,
                    albumId = albumId,
                    albumArtUri = albumArtUri,
                    genre = genre,
                    trackNumber = cursor.getInt(trackCol) % 1000,
                    year = cursor.getInt(yearCol),
                    durationMs = duration,
                    sizeBytes = size,
                    dateAddedSec = cursor.getLong(dateAddedCol),
                    dateModifiedSec = cursor.getLong(dateModCol),
                    mimeType = mime,
                    folderPath = folderPath,
                    folderName = folderName,
                    filePath = filePath,
                    playCount = existing?.playCount ?: 0,
                    lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                    isFavorite = existing?.isFavorite ?: false,
                )
                if (discovered.size % 25 == 0) {
                    onProgress(discovered.size)
                }
            }
        }
        onProgress(discovered.size)
        discovered
    }
}

package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "songs")
data class Song(
    @PrimaryKey val id: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: String,
    val genre: String,
    val trackNumber: Int,
    val year: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val mimeType: String,
    val folderPath: String,
    val folderName: String,
    val filePath: String,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val isFavorite: Boolean = false,
) {
    val formatLabel: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) || filePath.endsWith(".wav", true) -> "WAV"
            mimeType.contains("opus", ignoreCase = true) || filePath.endsWith(".opus", true) -> "OPUS"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("aac", ignoreCase = true) -> "AAC"
            mimeType.contains("mp4", ignoreCase = true) || filePath.endsWith(".m4a", true) -> "M4A"
            mimeType.contains("wma", ignoreCase = true) || filePath.endsWith(".wma", true) -> "WMA"
            mimeType.contains("aiff", ignoreCase = true) || filePath.endsWith(".aif", true) || filePath.endsWith(".aiff", true) -> "AIFF"
            else -> "MP3"
        }
}

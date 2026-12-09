package com.example

import com.example.data.model.Song
import com.example.data.scanner.BackupPlaylist
import com.example.data.scanner.LibraryBackupPayload
import com.example.player.EqualizerController
import com.example.util.formatDuration
import com.example.util.formatFileSize
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("1:01:05", formatDuration(3_665_000L))
    }

    @Test
    fun formatFileSize_formatsKbMbGb() {
        assertEquals("512 KB", formatFileSize(512L * 1024L))
        assertEquals("4.5 MB", formatFileSize((4.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun songFormatLabel_detectsSupportedCodecs() {
        fun songWith(mime: String, path: String) = Song(
            id = 1L,
            contentUri = "",
            title = "Track",
            artist = "Artist",
            album = "Album",
            albumId = 1L,
            albumArtUri = "",
            genre = "Rock",
            trackNumber = 1,
            year = 2026,
            durationMs = 1000L,
            sizeBytes = 1024L,
            dateAddedSec = 1L,
            dateModifiedSec = 1L,
            mimeType = mime,
            folderPath = "/music",
            folderName = "music",
            filePath = path,
        )

        assertEquals("FLAC", songWith("audio/flac", "/music/a.flac").formatLabel)
        assertEquals("OPUS", songWith("audio/ogg", "/music/a.opus").formatLabel)
        assertEquals("M4A", songWith("audio/mp4", "/music/a.m4a").formatLabel)
        assertEquals("MP3", songWith("audio/mpeg", "/music/a.mp3").formatLabel)
    }

    @Test
    fun equalizerController_appliesPresetsAndClampsBands() {
        val eq = EqualizerController()
        val rock = eq.applyPreset("Rock")
        assertEquals(5, rock.size)
        assertTrue(rock.first() > 0)
        assertEquals("Rock", eq.state.value.selectedPreset)

        eq.setBandLevel(0, 99999)
        assertEquals(eq.state.value.maxLevelMb, eq.state.value.bandLevelsMb[0])
        assertEquals("Custom", eq.state.value.selectedPreset)
    }

    @Test
    fun backupPayload_roundTripSerialization() {
        val payload = LibraryBackupPayload(
            favoritePaths = listOf("/music/song1.flac", "/music/song2.mp3"),
            playlists = listOf(BackupPlaylist("Chill", "Evening mix", listOf("/music/song1.flac"))),
        )
        val encoded = Json.encodeToString(payload)
        val decoded = Json.decodeFromString<LibraryBackupPayload>(encoded)
        assertEquals(payload.favoritePaths, decoded.favoritePaths)
        assertEquals(payload.playlists.first().name, decoded.playlists.first().name)
    }
}

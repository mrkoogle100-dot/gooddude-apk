package com.example.data.model

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artUri: String,
    val songCount: Int,
    val totalDurationMs: Long,
    val year: Int,
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val artUri: String,
)

data class FolderItem(
    val path: String,
    val name: String,
    val songCount: Int,
    val artUri: String,
)

data class GenreItem(
    val name: String,
    val songCount: Int,
    val artUri: String,
)

data class LyricLine(
    val timestampMs: Long?,
    val text: String,
)

data class LyricsDocument(
    val songId: Long,
    val lines: List<LyricLine>,
    val source: LyricsSource,
    val offsetMs: Long = 0L,
) {
    val isSynced: Boolean
        get() = lines.any { it.timestampMs != null }

    val rawText: String
        get() = lines.joinToString("\n") { line ->
            val ts = line.timestampMs
            if (ts != null) {
                val mins = (ts / 60000).toString().padStart(2, '0')
                val secs = ((ts % 60000) / 1000).toString().padStart(2, '0')
                val cs = ((ts % 1000) / 10).toString().padStart(2, '0')
                "[$mins:$secs.$cs]${line.text}"
            } else {
                line.text
            }
        }
}

enum class LyricsSource {
    NONE,
    EMBEDDED,
    LRC_FILE,
    LOCAL_SAVED,
}

data class DuplicateGroup(
    val hash: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val songs: List<Song>,
) {
    val wastedBytes: Long
        get() = fileSizeBytes * (songs.size - 1).coerceAtLeast(0)
}

data class LibraryStats(
    val totalSongs: Int = 0,
    val totalAlbums: Int = 0,
    val totalArtists: Int = 0,
    val totalFolders: Int = 0,
    val totalPlaylists: Int = 0,
    val totalDurationMs: Long = 0L,
    val totalSizeBytes: Long = 0L,
)

enum class SongSortOption(val label: String) {
    TITLE_ASC("A to Z"),
    TITLE_DESC("Z to A"),
    RECENTLY_ADDED("Recently Added"),
    RECENTLY_PLAYED("Recently Played"),
    MOST_PLAYED("Most Played"),
    OLDEST_FIRST("Oldest First"),
    LONGEST_FIRST("Longest First"),
    SHORTEST_FIRST("Shortest First"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
}

enum class SongFilterOption(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played"),
}

enum class AlbumSortOption(val label: String) {
    TITLE_ASC("Title A-Z"),
    ARTIST_ASC("Artist"),
    SONG_COUNT("Most Songs"),
    YEAR_DESC("Newest"),
}

enum class VisualizerStyle(val label: String) {
    WAVEFORM("Waveform"),
    BARS("Bars"),
    CIRCULAR("Circular"),
    SPECTRUM("Spectrum"),
    MINIMAL_PULSE("Minimal Pulse"),
}

package com.example.data.model;

public class LibraryStats {
    public final int totalSongs;
    public final int totalAlbums;
    public final int totalArtists;
    public final int totalFolders;
    public final int totalPlaylists;
    public final long totalDurationMs;
    public final long totalSizeBytes;

    public LibraryStats() {
        this(0, 0, 0, 0, 0, 0L, 0L);
    }

    public LibraryStats(
            int totalSongs,
            int totalAlbums,
            int totalArtists,
            int totalFolders,
            int totalPlaylists,
            long totalDurationMs,
            long totalSizeBytes
    ) {
        this.totalSongs = totalSongs;
        this.totalAlbums = totalAlbums;
        this.totalArtists = totalArtists;
        this.totalFolders = totalFolders;
        this.totalPlaylists = totalPlaylists;
        this.totalDurationMs = totalDurationMs;
        this.totalSizeBytes = totalSizeBytes;
    }
}

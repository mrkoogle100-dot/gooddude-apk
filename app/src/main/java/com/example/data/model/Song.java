package com.example.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Locale;

@Entity(tableName = "songs")
public class Song {
    @PrimaryKey
    public final long id;
    @NonNull
    public final String contentUri;
    @NonNull
    public final String title;
    @NonNull
    public final String artist;
    @NonNull
    public final String album;
    public final long albumId;
    @NonNull
    public final String albumArtUri;
    @NonNull
    public final String genre;
    public final int trackNumber;
    public final int year;
    public final long durationMs;
    public final long sizeBytes;
    public final long dateAddedSec;
    public final long dateModifiedSec;
    @NonNull
    public final String mimeType;
    @NonNull
    public final String folderPath;
    @NonNull
    public final String folderName;
    @NonNull
    public final String filePath;
    public final int playCount;
    public final long lastPlayedAt;
    public final boolean isFavorite;

    public Song(
            long id,
            @NonNull String contentUri,
            @NonNull String title,
            @NonNull String artist,
            @NonNull String album,
            long albumId,
            @NonNull String albumArtUri,
            @NonNull String genre,
            int trackNumber,
            int year,
            long durationMs,
            long sizeBytes,
            long dateAddedSec,
            long dateModifiedSec,
            @NonNull String mimeType,
            @NonNull String folderPath,
            @NonNull String folderName,
            @NonNull String filePath,
            int playCount,
            long lastPlayedAt,
            boolean isFavorite
    ) {
        this.id = id;
        this.contentUri = contentUri;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.albumId = albumId;
        this.albumArtUri = albumArtUri;
        this.genre = genre;
        this.trackNumber = trackNumber;
        this.year = year;
        this.durationMs = durationMs;
        this.sizeBytes = sizeBytes;
        this.dateAddedSec = dateAddedSec;
        this.dateModifiedSec = dateModifiedSec;
        this.mimeType = mimeType;
        this.folderPath = folderPath;
        this.folderName = folderName;
        this.filePath = filePath;
        this.playCount = playCount;
        this.lastPlayedAt = lastPlayedAt;
        this.isFavorite = isFavorite;
    }

    @Ignore
    public Song withFavorite(boolean favorite) {
        return new Song(
                id, contentUri, title, artist, album, albumId, albumArtUri, genre,
                trackNumber, year, durationMs, sizeBytes, dateAddedSec, dateModifiedSec,
                mimeType, folderPath, folderName, filePath, playCount, lastPlayedAt, favorite
        );
    }

    @NonNull
    public String getFormatLabel() {
        String lowerMime = mimeType.toLowerCase(Locale.ROOT);
        String lowerPath = filePath.toLowerCase(Locale.ROOT);
        if (lowerMime.contains("flac") || lowerPath.endsWith(".flac")) return "FLAC";
        if (lowerMime.contains("wav") || lowerPath.endsWith(".wav")) return "WAV";
        if (lowerMime.contains("opus") || lowerPath.endsWith(".opus")) return "OPUS";
        if (lowerMime.contains("ogg") || lowerPath.endsWith(".ogg")) return "OGG";
        if (lowerMime.contains("aac") || lowerPath.endsWith(".aac")) return "AAC";
        if (lowerMime.contains("mp4") || lowerPath.endsWith(".m4a")) return "M4A";
        if (lowerMime.contains("wma") || lowerPath.endsWith(".wma")) return "WMA";
        if (lowerMime.contains("aiff") || lowerPath.endsWith(".aif") || lowerPath.endsWith(".aiff")) return "AIFF";
        return "MP3";
    }
}

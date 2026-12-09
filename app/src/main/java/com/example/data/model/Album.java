package com.example.data.model;

import androidx.annotation.NonNull;

public class Album {
    public final long id;
    @NonNull
    public final String title;
    @NonNull
    public final String artist;
    @NonNull
    public final String artUri;
    public final int songCount;
    public final long totalDurationMs;
    public final int year;

    public Album(long id, @NonNull String title, @NonNull String artist, @NonNull String artUri, int songCount, long totalDurationMs, int year) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.artUri = artUri;
        this.songCount = songCount;
        this.totalDurationMs = totalDurationMs;
        this.year = year;
    }
}

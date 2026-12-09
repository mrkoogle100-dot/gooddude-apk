package com.example.data.model;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

public class DuplicateGroup {
    @NonNull
    public final String hash;
    public final long fileSizeBytes;
    public final long durationMs;
    @NonNull
    public final List<Song> songs;

    public DuplicateGroup(@NonNull String hash, long fileSizeBytes, long durationMs, List<Song> songs) {
        this.hash = hash;
        this.fileSizeBytes = fileSizeBytes;
        this.durationMs = durationMs;
        this.songs = songs != null ? songs : Collections.emptyList();
    }

    public long getWastedBytes() {
        return fileSizeBytes * Math.max(0, songs.size() - 1);
    }
}

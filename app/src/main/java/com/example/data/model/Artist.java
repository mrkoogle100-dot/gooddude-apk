package com.example.data.model;

import androidx.annotation.NonNull;

public class Artist {
    @NonNull
    public final String name;
    public final int songCount;
    public final int albumCount;
    @NonNull
    public final String artUri;

    public Artist(@NonNull String name, int songCount, int albumCount, @NonNull String artUri) {
        this.name = name;
        this.songCount = songCount;
        this.albumCount = albumCount;
        this.artUri = artUri;
    }
}

package com.example.data.model;

import androidx.annotation.NonNull;

public class GenreItem {
    @NonNull
    public final String name;
    public final int songCount;
    @NonNull
    public final String artUri;

    public GenreItem(@NonNull String name, int songCount, @NonNull String artUri) {
        this.name = name;
        this.songCount = songCount;
        this.artUri = artUri;
    }
}

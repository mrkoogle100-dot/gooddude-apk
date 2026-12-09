package com.example.data.model;

import androidx.annotation.NonNull;

public class FolderItem {
    @NonNull
    public final String path;
    @NonNull
    public final String name;
    public final int songCount;
    @NonNull
    public final String artUri;

    public FolderItem(@NonNull String path, @NonNull String name, int songCount, @NonNull String artUri) {
        this.path = path;
        this.name = name;
        this.songCount = songCount;
        this.artUri = artUri;
    }
}

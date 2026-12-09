package com.example.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "playlists")
public class PlaylistEntity {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    @NonNull
    public final String name;
    @NonNull
    public final String description;
    public final long createdAt;

    public PlaylistEntity(long id, @NonNull String name, @NonNull String description, long createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
    }
}

package com.example.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_lyrics")
public class SavedLyricsEntity {
    @PrimaryKey
    public final long songId;
    @NonNull
    public final String rawLyrics;
    public final long offsetMs;
    public final long updatedAt;

    public SavedLyricsEntity(long songId, @NonNull String rawLyrics, long offsetMs, long updatedAt) {
        this.songId = songId;
        this.rawLyrics = rawLyrics;
        this.offsetMs = offsetMs;
        this.updatedAt = updatedAt;
    }
}

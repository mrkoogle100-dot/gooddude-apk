package com.example.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "playback_history")
public class PlaybackHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public final long entryId;
    public final long songId;
    public final long playedAt;

    public PlaybackHistoryEntity(long entryId, long songId, long playedAt) {
        this.entryId = entryId;
        this.songId = songId;
        this.playedAt = playedAt;
    }
}

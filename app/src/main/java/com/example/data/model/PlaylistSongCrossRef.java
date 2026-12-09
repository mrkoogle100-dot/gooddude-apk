package com.example.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
        tableName = "playlist_songs",
        primaryKeys = {"playlistId", "songId"},
        foreignKeys = {
                @ForeignKey(
                        entity = PlaylistEntity.class,
                        parentColumns = {"id"},
                        childColumns = {"playlistId"},
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {@Index("playlistId"), @Index("songId")}
)
public class PlaylistSongCrossRef {
    public final long playlistId;
    public final long songId;
    public final int position;
    public final long addedAt;

    public PlaylistSongCrossRef(long playlistId, long songId, int position, long addedAt) {
        this.playlistId = playlistId;
        this.songId = songId;
        this.position = position;
        this.addedAt = addedAt;
    }
}

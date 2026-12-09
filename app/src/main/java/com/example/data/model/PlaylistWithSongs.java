package com.example.data.model;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;

import java.util.Collections;
import java.util.List;

public class PlaylistWithSongs {
    @Embedded
    @NonNull
    public final PlaylistEntity playlist;

    @Relation(
            parentColumn = "id",
            entityColumn = "id",
            associateBy = @Junction(
                    value = PlaylistSongCrossRef.class,
                    parentColumn = "playlistId",
                    entityColumn = "songId"
            )
    )
    @NonNull
    public final List<Song> songs;

    public PlaylistWithSongs(@NonNull PlaylistEntity playlist, List<Song> songs) {
        this.playlist = playlist;
        this.songs = songs != null ? songs : Collections.emptyList();
    }
}

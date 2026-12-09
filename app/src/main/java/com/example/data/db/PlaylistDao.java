package com.example.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.example.data.model.PlaylistEntity;
import com.example.data.model.PlaylistSongCrossRef;
import com.example.data.model.PlaylistWithSongs;

import java.util.List;

@Dao
public interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    LiveData<List<PlaylistWithSongs>> observePlaylistsWithSongs();

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    List<PlaylistWithSongs> getPlaylistsWithSongsOnce();

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    List<PlaylistSongCrossRef> getCrossRefs(long playlistId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertPlaylist(PlaylistEntity playlist);

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :id")
    void updatePlaylist(long id, String name, String description);

    @Query("DELETE FROM playlists WHERE id = :id")
    void deletePlaylist(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCrossRefs(List<PlaylistSongCrossRef> crossRefs);

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    void removeSongFromPlaylist(long playlistId, long songId);

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    void clearPlaylistSongs(long playlistId);

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    int getMaxPosition(long playlistId);
}

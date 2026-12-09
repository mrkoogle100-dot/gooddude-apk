package com.example.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.data.model.PlaybackHistoryEntity;
import com.example.data.model.Song;

import java.util.List;

@Dao
public interface SongDao {
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    LiveData<List<Song>> observeAllSongs();

    @Query("SELECT * FROM songs")
    List<Song> getAllSongsOnce();

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    Song getSongById(long id);

    @Query("SELECT * FROM songs WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    LiveData<List<Song>> observeFavorites();

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 50")
    LiveData<List<Song>> observeRecentlyPlayed();

    @Query("SELECT * FROM songs WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedAt DESC LIMIT 50")
    LiveData<List<Song>> observeMostPlayed();

    @Query("SELECT * FROM songs ORDER BY dateAddedSec DESC LIMIT 50")
    LiveData<List<Song>> observeRecentlyAdded();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertSongs(List<Song> songs);

    @Query("DELETE FROM songs WHERE id IN (:ids)")
    void deleteByIds(List<Long> ids);

    @Query("UPDATE songs SET isFavorite = :favorite WHERE id = :songId")
    void setFavorite(long songId, boolean favorite);

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAt = :playedAt WHERE id = :songId")
    void incrementPlayCount(long songId, long playedAt);

    @Query("UPDATE songs SET title = :title, artist = :artist, album = :album, genre = :genre WHERE id = :songId")
    void updateMetadata(long songId, String title, String artist, String album, String genre);

    @Query("UPDATE songs SET lastPlayedAt = 0")
    void clearRecentlyPlayed();

    @Insert
    void insertHistoryEntry(PlaybackHistoryEntity entry);

    @Query("DELETE FROM playback_history")
    void clearHistoryTable();
}

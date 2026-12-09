package com.example.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.data.model.SavedLyricsEntity;

@Dao
public interface LyricsDao {
    @Query("SELECT * FROM saved_lyrics WHERE songId = :songId LIMIT 1")
    SavedLyricsEntity getLyrics(long songId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveLyrics(SavedLyricsEntity entity);

    @Query("UPDATE saved_lyrics SET offsetMs = :offsetMs WHERE songId = :songId")
    void updateOffset(long songId, long offsetMs);

    @Query("DELETE FROM saved_lyrics WHERE songId = :songId")
    void deleteLyrics(long songId);
}

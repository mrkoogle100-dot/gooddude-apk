package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SavedLyricsEntity

@Dao
interface LyricsDao {
    @Query("SELECT * FROM saved_lyrics WHERE songId = :songId LIMIT 1")
    suspend fun getLyrics(songId: Long): SavedLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(entity: SavedLyricsEntity)

    @Query("UPDATE saved_lyrics SET offsetMs = :offsetMs WHERE songId = :songId")
    suspend fun updateOffset(songId: Long, offsetMs: Long)

    @Query("DELETE FROM saved_lyrics WHERE songId = :songId")
    suspend fun deleteLyrics(songId: Long)
}

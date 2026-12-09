package com.example.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.data.model.PlaybackHistoryEntity;
import com.example.data.model.PlaylistEntity;
import com.example.data.model.PlaylistSongCrossRef;
import com.example.data.model.SavedLyricsEntity;
import com.example.data.model.Song;

@Database(
        entities = {
                Song.class,
                PlaylistEntity.class,
                PlaylistSongCrossRef.class,
                SavedLyricsEntity.class,
                PlaybackHistoryEntity.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AnniePlayerDatabase extends RoomDatabase {
    private static volatile AnniePlayerDatabase INSTANCE;

    public abstract SongDao songDao();
    public abstract PlaylistDao playlistDao();
    public abstract LyricsDao lyricsDao();

    public static AnniePlayerDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AnniePlayerDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AnniePlayerDatabase.class,
                                    "pulsewave.db"
                            )
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}

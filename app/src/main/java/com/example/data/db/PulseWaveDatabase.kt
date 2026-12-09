package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistSongCrossRef
import com.example.data.model.SavedLyricsEntity
import com.example.data.model.Song

@Database(
    entities = [
        Song::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        SavedLyricsEntity::class,
        PlaybackHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PulseWaveDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun lyricsDao(): LyricsDao

    companion object {
        @Volatile
        private var INSTANCE: PulseWaveDatabase? = null

        fun getInstance(context: Context): PulseWaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseWaveDatabase::class.java,
                    "pulsewave.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

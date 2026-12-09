package com.example;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;

import com.example.data.db.AnniePlayerDatabase;
import com.example.data.prefs.SettingsRepository;
import com.example.data.repository.MusicRepository;
import com.example.data.scanner.BackupManager;
import com.example.data.scanner.DuplicateDetector;
import com.example.data.scanner.LyricsLoader;
import com.example.data.scanner.MediaStoreScanner;
import com.example.player.EqualizerController;
import com.example.player.PlaybackManager;

public class AnniePlayerApp extends Application {

    public static class AppContainer {
        public final AnniePlayerDatabase database;
        public final SettingsRepository settingsRepository;
        public final MediaStoreScanner scanner;
        public final DuplicateDetector duplicateDetector;
        public final BackupManager backupManager;
        public final LyricsLoader lyricsLoader;
        public final MusicRepository musicRepository;
        public final EqualizerController equalizerController;
        public final PlaybackManager playbackManager;

        public AppContainer(@NonNull Context context) {
            Context appCtx = context.getApplicationContext();
            this.database = AnniePlayerDatabase.getInstance(appCtx);
            this.settingsRepository = new SettingsRepository(appCtx);
            this.scanner = new MediaStoreScanner(appCtx);
            this.duplicateDetector = new DuplicateDetector(appCtx);
            this.backupManager = new BackupManager(appCtx);
            this.lyricsLoader = new LyricsLoader(appCtx, database.lyricsDao());
            this.musicRepository = new MusicRepository(
                    appCtx,
                    database.songDao(),
                    database.playlistDao(),
                    database.lyricsDao(),
                    scanner,
                    duplicateDetector,
                    backupManager
            );
            this.equalizerController = new EqualizerController(settingsRepository);
            this.playbackManager = new PlaybackManager(appCtx, musicRepository, settingsRepository, equalizerController);
        }
    }

    public AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        container.playbackManager.initialize();
    }
}

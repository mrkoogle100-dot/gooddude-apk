package com.example.ui.viewmodel;

import android.app.Application;
import android.app.PendingIntent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.AnniePlayerApp;
import com.example.data.model.DuplicateGroup;
import com.example.data.model.Song;
import com.example.data.prefs.SettingsRepository;
import com.example.data.repository.MusicRepository;
import com.example.data.scanner.DuplicateDetector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ToolsViewModel extends AndroidViewModel {

    public static class DuplicateScanState {
        public final boolean scanning;
        public final int scannedCount;
        public final int totalCount;
        @NonNull public final List<DuplicateGroup> groups;
        public final long totalWastedBytes;
        @Nullable public final String message;

        public DuplicateScanState(
                boolean scanning,
                int scannedCount,
                int totalCount,
                @NonNull List<DuplicateGroup> groups,
                long totalWastedBytes,
                @Nullable String message
        ) {
            this.scanning = scanning;
            this.scannedCount = scannedCount;
            this.totalCount = totalCount;
            this.groups = groups;
            this.totalWastedBytes = totalWastedBytes;
            this.message = message;
        }
    }

    private final MusicRepository musicRepository;
    private final DuplicateDetector duplicateDetector;
    public final SettingsRepository settingsRepository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<DuplicateScanState> duplicateState = new MutableLiveData<>(
            new DuplicateScanState(false, 0, 0, Collections.emptyList(), 0L, null)
    );

    public ToolsViewModel(@NonNull Application application) {
        super(application);
        AnniePlayerApp app = (AnniePlayerApp) application;
        this.musicRepository = app.container.musicRepository;
        this.duplicateDetector = app.container.duplicateDetector;
        this.settingsRepository = app.container.settingsRepository;
    }

    public LiveData<DuplicateScanState> getDuplicateState() {
        return duplicateState;
    }

    public void scanDuplicates() {
        duplicateState.setValue(new DuplicateScanState(true, 0, 0, Collections.emptyList(), 0L, null));
        executor.execute(() -> {
            List<Song> songs = musicRepository.getAllSongsOnceSync();
            List<DuplicateGroup> groups = duplicateDetector.scanForDuplicates(songs, (cur, total) -> {
                DuplicateScanState prev = duplicateState.getValue();
                List<DuplicateGroup> prevGroups = prev != null ? prev.groups : Collections.emptyList();
                duplicateState.postValue(new DuplicateScanState(true, cur, total, prevGroups, 0L, null));
            });
            long wasted = 0L;
            for (DuplicateGroup g : groups) wasted += g.getWastedBytes();
            String msg = groups.isEmpty() ? "No duplicate audio files found." : ("Found " + groups.size() + " duplicate groups");
            duplicateState.postValue(new DuplicateScanState(false, songs.size(), songs.size(), groups, wasted, msg));
        });
    }

    @Nullable
    public PendingIntent createDeleteIntent(@NonNull List<Song> toDelete) {
        return duplicateDetector.createDeleteRequestPendingIntent(toDelete);
    }

    public void deleteLegacyAndRefresh(@NonNull List<Song> toDelete) {
        executor.execute(() -> {
            int deleted = duplicateDetector.deleteLegacySongs(toDelete);
            List<Long> ids = new ArrayList<>();
            for (Song s : toDelete) ids.add(s.id);
            musicRepository.removeSongsFromDb(ids);
            scanDuplicates();
            DuplicateScanState cur = duplicateState.getValue();
            if (cur != null) {
                duplicateState.postValue(new DuplicateScanState(false, cur.scannedCount, cur.totalCount, cur.groups, cur.totalWastedBytes, "Removed " + deleted + " duplicate tracks"));
            }
        });
    }

    public void markDeletedFromDb(@NonNull List<Song> deleted) {
        List<Long> ids = new ArrayList<>();
        for (Song s : deleted) ids.add(s.id);
        musicRepository.removeSongsFromDb(ids);
        scanDuplicates();
    }
}

package com.example.ui.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.AnniePlayerApp;
import com.example.data.model.LyricLine;
import com.example.data.model.LyricsDocument;
import com.example.data.model.LyricsSource;
import com.example.data.model.Song;
import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.UserSettings;
import com.example.data.scanner.LyricsLoader;
import com.example.player.EqualizerController;
import com.example.player.PlaybackManager;
import com.example.util.Formatters;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlayerViewModel extends AndroidViewModel {

    public final PlaybackManager playbackManager;
    public final EqualizerController equalizerController;
    public final LyricsLoader lyricsLoader;
    public final SettingsRepository settingsRepository;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<LyricsDocument> lyricsDocument = new MutableLiveData<>(
            new LyricsDocument(-1L, Collections.emptyList(), LyricsSource.NONE, 0L)
    );
    private final MutableLiveData<int[]> dynamicPalette = new MutableLiveData<>(null);
    private final MutableLiveData<Formatters.AudioTechnicalInfo> technicalInfo = new MutableLiveData<>(null);

    private long loadedForSongId = Long.MIN_VALUE;

    public PlayerViewModel(@NonNull Application application) {
        super(application);
        AnniePlayerApp app = (AnniePlayerApp) application;
        this.playbackManager = app.container.playbackManager;
        this.equalizerController = app.container.equalizerController;
        this.lyricsLoader = app.container.lyricsLoader;
        this.settingsRepository = app.container.settingsRepository;

        playbackManager.getUiState().observeForever(state -> {
            if (state != null && state.currentSong != null && state.currentSong.id != loadedForSongId) {
                loadedForSongId = state.currentSong.id;
                loadExtrasForSong(state.currentSong);
            } else if (state == null || state.currentSong == null) {
                loadedForSongId = Long.MIN_VALUE;
                lyricsDocument.setValue(new LyricsDocument(-1L, Collections.emptyList(), LyricsSource.NONE, 0L));
                dynamicPalette.setValue(null);
                technicalInfo.setValue(null);
            }
        });
    }

    private void loadExtrasForSong(@NonNull Song song) {
        bgExecutor.execute(() -> {
            UserSettings s = settingsRepository.getCurrentSettings();
            LyricsDocument doc = lyricsLoader.loadLyricsForSong(song, s.lyricsDefaultOffsetMs);
            lyricsDocument.postValue(doc);

            Formatters.AudioTechnicalInfo info = Formatters.readAudioTechnicalInfo(getApplication(), song);
            technicalInfo.postValue(info);

            if (s.dynamicArtworkColors) {
                int[] pal = Formatters.extractArtworkPalette(getApplication(), song);
                dynamicPalette.postValue(pal);
            } else {
                dynamicPalette.postValue(null);
            }
        });
    }

    public LiveData<PlaybackManager.PlaybackUiState> getPlaybackState() { return playbackManager.getUiState(); }
    public LiveData<EqualizerController.EqualizerUiState> getEqualizerState() { return equalizerController.getState(); }
    public LiveData<LyricsDocument> getLyricsDocument() { return lyricsDocument; }
    public LiveData<int[]> getDynamicPalette() { return dynamicPalette; }
    public LiveData<Formatters.AudioTechnicalInfo> getTechnicalInfo() { return technicalInfo; }

    public void playSongList(@NonNull List<Song> songs, int startIndex) { playbackManager.playSongList(songs, startIndex); }
    public void playExternalUri(@NonNull Uri uri, @NonNull String title) { playbackManager.playExternalUri(uri, title); }
    public void togglePlayPause() { playbackManager.togglePlayPause(); }
    public void next() { playbackManager.next(); }
    public void previous() { playbackManager.previous(); }
    public void seekTo(long posMs) { playbackManager.seekTo(posMs); }
    public void seekForward(int sec) { playbackManager.seekBySeconds(sec); }
    public void seekBackward(int sec) { playbackManager.seekBySeconds(-sec); }
    public void toggleShuffle() { playbackManager.toggleShuffle(); }
    public void cycleRepeat() { playbackManager.cycleRepeatMode(); }
    public void setSpeed(float speed) { playbackManager.setPlaybackSpeed(speed); }
    public void addNextInQueue(@NonNull Song song) { playbackManager.addNextInQueue(song); }
    public void addToQueue(@NonNull Song song) { playbackManager.addToQueue(song); }
    public void skipToQueueIndex(int idx) { playbackManager.skipToQueueIndex(idx); }
    public void removeQueueIndex(int idx) { playbackManager.removeQueueIndex(idx); }
    public void moveQueueItem(int from, int to) { playbackManager.moveQueueItem(from, to); }
    public void shuffleRemainingQueue() { playbackManager.shuffleRemainingQueue(); }
    public void clearQueue() { playbackManager.clearQueue(); }
    public void startSleepTimerMinutes(int min) { playbackManager.startSleepTimerMinutes(min); }
    public void startSleepTimerAtClock(int hour, int minute) { playbackManager.startSleepTimerAtClock(hour, minute); }
    public void clearPlaybackError() { playbackManager.clearError(); }

    public void saveCustomLyrics(long songId, @NonNull String rawText, long offsetMs) {
        bgExecutor.execute(() -> {
            lyricsLoader.saveCustomLyrics(songId, rawText, offsetMs);
            PlaybackManager.PlaybackUiState st = playbackManager.getUiState().getValue();
            if (st != null && st.currentSong != null && st.currentSong.id == songId) {
                lyricsDocument.postValue(lyricsLoader.loadLyricsForSong(st.currentSong, offsetMs));
            }
        });
    }

    public void updateLyricsOffset(long songId, long offsetMs) {
        bgExecutor.execute(() -> {
            LyricsDocument current = lyricsDocument.getValue();
            StringBuilder raw = new StringBuilder();
            if (current != null) {
                for (LyricLine l : current.lines) {
                    if (raw.length() > 0) raw.append('\n');
                    raw.append(l.text);
                }
            }
            lyricsLoader.updateOffset(songId, offsetMs, raw.toString());
            if (current != null && current.songId == songId) {
                lyricsDocument.postValue(new LyricsDocument(songId, current.lines, current.source, offsetMs));
            }
        });
    }

    public void importLyricsFromUri(long songId, @NonNull Uri uri) {
        bgExecutor.execute(() -> {
            String text = lyricsLoader.importLyricsFromUri(uri);
            if (text != null && !text.trim().isEmpty()) {
                LyricsDocument current = lyricsDocument.getValue();
                long offset = current != null ? current.offsetMs : 0L;
                lyricsLoader.saveCustomLyrics(songId, text, offset);
                PlaybackManager.PlaybackUiState st = playbackManager.getUiState().getValue();
                if (st != null && st.currentSong != null && st.currentSong.id == songId) {
                    lyricsDocument.postValue(lyricsLoader.loadLyricsForSong(st.currentSong, offset));
                }
            }
        });
    }

    public int findActiveLyricIndex(@Nullable LyricsDocument doc, long positionMs) {
        if (doc == null || !doc.isSynced()) return -1;
        long effective = positionMs + doc.offsetMs;
        int active = -1;
        for (int i = 0; i < doc.lines.size(); i++) {
            Long ts = doc.lines.get(i).timestampMs;
            if (ts != null && ts <= effective) active = i;
            else if (ts != null && ts > effective) break;
        }
        return active;
    }
}

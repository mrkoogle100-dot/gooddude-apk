package com.example.player;

import android.content.ComponentName;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;

import com.example.data.model.Song;
import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.UserSettings;
import com.example.data.repository.MusicRepository;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlaybackManager {

    public static class PlaybackUiState {
        @Nullable public final Song currentSong;
        @NonNull public final List<Song> queue;
        public final int currentIndex;
        public final boolean isPlaying;
        public final long positionMs;
        public final long durationMs;
        public final boolean shuffleEnabled;
        public final int repeatMode;
        public final float playbackSpeed;
        @Nullable public final Long sleepTimerRemainingMs;
        @Nullable public final String playbackError;

        public PlaybackUiState(
                @Nullable Song currentSong,
                @NonNull List<Song> queue,
                int currentIndex,
                boolean isPlaying,
                long positionMs,
                long durationMs,
                boolean shuffleEnabled,
                int repeatMode,
                float playbackSpeed,
                @Nullable Long sleepTimerRemainingMs,
                @Nullable String playbackError
        ) {
            this.currentSong = currentSong;
            this.queue = queue;
            this.currentIndex = currentIndex;
            this.isPlaying = isPlaying;
            this.positionMs = positionMs;
            this.durationMs = durationMs;
            this.shuffleEnabled = shuffleEnabled;
            this.repeatMode = repeatMode;
            this.playbackSpeed = playbackSpeed;
            this.sleepTimerRemainingMs = sleepTimerRemainingMs;
            this.playbackError = playbackError;
        }

        public PlaybackUiState copyWithPosition(long newPosMs, long newDurMs) {
            return new PlaybackUiState(currentSong, queue, currentIndex, isPlaying, newPosMs, newDurMs,
                    shuffleEnabled, repeatMode, playbackSpeed, sleepTimerRemainingMs, playbackError);
        }

        public PlaybackUiState copyWithSleep(@Nullable Long newSleepMs) {
            return new PlaybackUiState(currentSong, queue, currentIndex, isPlaying, positionMs, durationMs,
                    shuffleEnabled, repeatMode, playbackSpeed, newSleepMs, playbackError);
        }

        public PlaybackUiState copyWithError(@Nullable String newError) {
            return new PlaybackUiState(currentSong, queue, currentIndex, isPlaying, positionMs, durationMs,
                    shuffleEnabled, repeatMode, playbackSpeed, sleepTimerRemainingMs, newError);
        }
    }

    private final Context context;
    private final MusicRepository musicRepository;
    private final SettingsRepository settingsRepository;
    private final EqualizerController equalizerController;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<PlaybackUiState> uiState = new MutableLiveData<>(
            new PlaybackUiState(null, Collections.emptyList(), -1, false, 0L, 0L, false, Player.REPEAT_MODE_OFF, 1.0f, null, null)
    );

    private MediaController mediaController;
    private final List<Song> activeQueue = new ArrayList<>();
    private final Map<Long, Song> songLookup = new HashMap<>();
    private boolean restoredSessionAttempted = false;
    private long lastRecordedSongId = -1L;

    private long sleepDeadlineMs = -1L;
    private Runnable pendingActionAfterConnect;

    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            MediaController controller = mediaController;
            if (controller != null) {
                long pos = Math.max(0L, controller.getCurrentPosition());
                long rawDur = controller.getDuration();
                PlaybackUiState cur = uiState.getValue();
                long fallbackDur = (cur != null && cur.currentSong != null) ? cur.currentSong.durationMs : 0L;
                long dur = rawDur != C.TIME_UNSET && rawDur > 0L ? rawDur : fallbackDur;

                UserSettings settings = settingsRepository.getCurrentSettings();
                if (settings.crossfadeSeconds > 0 && dur > 0L && controller.isPlaying()) {
                    long fadeMs = settings.crossfadeSeconds * 1000L;
                    long remaining = dur - pos;
                    float vol = 1f;
                    if (inFade(remaining, fadeMs)) {
                        vol = Math.max(0.08f, Math.min(1f, (float) remaining / (float) fadeMs));
                    } else if (pos < fadeMs / 2L) {
                        vol = Math.max(0.25f, Math.min(1f, (float) pos / Math.max(1f, (float) (fadeMs / 2L))));
                    }
                    controller.setVolume(vol);
                } else {
                    controller.setVolume(1f);
                }

                if (cur != null) {
                    uiState.setValue(cur.copyWithPosition(pos, dur));
                }

                if (settings.rememberPosition && cur != null && cur.currentSong != null) {
                    saveSessionSnapshot(cur.currentSong.id, pos);
                }
            }
            mainHandler.postDelayed(this, 200L);
        }
    };

    private static boolean inFade(long remaining, long fadeMs) {
        return remaining > 0L && remaining < fadeMs;
    }

    private final Runnable sleepTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (sleepDeadlineMs <= 0L) return;
            long rem = sleepDeadlineMs - System.currentTimeMillis();
            if (rem <= 0L) {
                if (mediaController != null) {
                    mediaController.pause();
                    mediaController.setVolume(1f);
                }
                sleepDeadlineMs = -1L;
                PlaybackUiState cur = uiState.getValue();
                if (cur != null) uiState.setValue(cur.copyWithSleep(null));
                return;
            }
            if (rem < 15_000L && mediaController != null && mediaController.isPlaying()) {
                mediaController.setVolume(Math.max(0.05f, Math.min(1f, (float) rem / 15_000f)));
            }
            PlaybackUiState cur = uiState.getValue();
            if (cur != null) uiState.setValue(cur.copyWithSleep(rem));
            mainHandler.postDelayed(this, 1000L);
        }
    };

    public PlaybackManager(
            @NonNull Context context,
            @NonNull MusicRepository musicRepository,
            @NonNull SettingsRepository settingsRepository,
            @NonNull EqualizerController equalizerController
    ) {
        this.context = context.getApplicationContext();
        this.musicRepository = musicRepository;
        this.settingsRepository = settingsRepository;
        this.equalizerController = equalizerController;

        settingsRepository.getSettings().observeForever(settings -> {
            if (settings != null) applySettingsToController(settings);
        });
        musicRepository.allSongs.observeForever(songs -> {
            if (songs != null) syncSongCatalog(songs);
        });
    }

    @NonNull
    public LiveData<PlaybackUiState> getUiState() {
        return uiState;
    }

    public void initialize() {
        if (mediaController != null) return;
        if ("robolectric".equalsIgnoreCase(android.os.Build.FINGERPRINT)) return;
        SessionToken token = new SessionToken(context, new ComponentName(context, PlaybackService.class));
        ListenableFuture<MediaController> future = new MediaController.Builder(context, token).buildAsync();
        future.addListener(() -> {
            try {
                MediaController controller = future.get();
                mediaController = controller;
                controller.addListener(playerListener);
                applySettingsToController(settingsRepository.getCurrentSettings());
                syncStateFromController();
                mainHandler.removeCallbacks(tickerRunnable);
                mainHandler.post(tickerRunnable);

                if (pendingActionAfterConnect != null) {
                    Runnable action = pendingActionAfterConnect;
                    pendingActionAfterConnect = null;
                    action.run();
                } else {
                    musicRepository.getAllSongsOnce(songs -> mainHandler.post(() -> restoreLastSessionIfNeeded(songs)));
                }
            } catch (Throwable t) {
                PlaybackUiState cur = uiState.getValue();
                if (cur != null) uiState.postValue(cur.copyWithError(t.getMessage()));
            }
        }, ContextCompat.getMainExecutor(context));
    }

    private final Player.Listener playerListener = new Player.Listener() {
        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            syncStateFromController();
        }

        @Override
        public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
            syncStateFromController();
            if (mediaItem != null) {
                try {
                    long id = Long.parseLong(mediaItem.mediaId);
                    if (id > 0 && id != lastRecordedSongId) {
                        lastRecordedSongId = id;
                        musicRepository.recordPlay(id);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        @Override
        public void onTimelineChanged(@NonNull androidx.media3.common.Timeline timeline, int reason) {
            syncStateFromController();
        }

        @Override
        public void onShuffleModeEnabledChanged(boolean shuffleModeEnabled) {
            syncStateFromController();
        }

        @Override
        public void onRepeatModeChanged(int repeatMode) {
            syncStateFromController();
        }

        @Override
        public void onPlaybackParametersChanged(@NonNull PlaybackParameters playbackParameters) {
            syncStateFromController();
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            PlaybackUiState cur = uiState.getValue();
            if (cur != null) {
                uiState.setValue(cur.copyWithError("Unable to play audio: " + error.getLocalizedMessage()));
            }
        }
    };

    private void syncSongCatalog(@NonNull List<Song> songs) {
        for (Song s : songs) songLookup.put(s.id, s);
        for (int i = 0; i < activeQueue.size(); i++) {
            Song updated = songLookup.get(activeQueue.get(i).id);
            if (updated != null) activeQueue.set(i, updated);
        }
        syncStateFromController();
    }

    private void restoreLastSessionIfNeeded(@NonNull List<Song> librarySongs) {
        if (restoredSessionAttempted) return;
        restoredSessionAttempted = true;
        MediaController controller = mediaController;
        if (controller == null || controller.getMediaItemCount() > 0 || librarySongs.isEmpty()) return;

        UserSettings settings = settingsRepository.getCurrentSettings();
        if (!settings.resumeLastPlayback || settings.lastSongId <= 0L) return;

        Map<Long, Song> byId = new HashMap<>();
        for (Song s : librarySongs) {
            byId.put(s.id, s);
            songLookup.put(s.id, s);
        }

        List<Song> queueSongs = new ArrayList<>();
        for (Long qId : settings.lastQueueIds) {
            Song s = byId.get(qId);
            if (s != null) queueSongs.add(s);
        }
        if (queueSongs.isEmpty()) {
            Song single = byId.get(settings.lastSongId);
            if (single != null) queueSongs.add(single);
        }
        if (queueSongs.isEmpty()) return;

        int startIdx = 0;
        for (int i = 0; i < queueSongs.size(); i++) {
            if (queueSongs.get(i).id == settings.lastSongId) {
                startIdx = i;
                break;
            }
        }
        long startPos = settings.rememberPosition ? settings.lastPositionMs : 0L;

        activeQueue.clear();
        activeQueue.addAll(queueSongs);
        List<MediaItem> items = new ArrayList<>();
        for (Song s : queueSongs) {
            items.add(PlaybackService.songToMediaItem(s, settings.showNotificationArtwork));
        }
        controller.setMediaItems(items, startIdx, startPos);
        controller.prepare();
        controller.pause();
        syncStateFromController();
    }

    private void applySettingsToController(@NonNull UserSettings settings) {
        equalizerController.applySavedSettings(settings);
        MediaController controller = mediaController;
        if (controller == null) return;
        controller.setPlaybackParameters(new PlaybackParameters(settings.playbackSpeed));
        controller.setShuffleModeEnabled(settings.shuffleEnabled);
        controller.setRepeatMode(settings.repeatMode);
    }

    public void playSongList(@NonNull List<Song> songs, int startIndex) {
        if (songs.isEmpty()) return;
        int safeIndex = Math.max(0, Math.min(startIndex, songs.size() - 1));
        Runnable playRunnable = () -> {
            MediaController controller = mediaController;
            if (controller == null) return;
            for (Song s : songs) songLookup.put(s.id, s);
            activeQueue.clear();
            activeQueue.addAll(songs);
            boolean art = settingsRepository.getCurrentSettings().showNotificationArtwork;
            List<MediaItem> items = new ArrayList<>(songs.size());
            for (Song s : songs) items.add(PlaybackService.songToMediaItem(s, art));
            controller.setMediaItems(items, safeIndex, 0L);
            controller.prepare();
            controller.play();
            Song started = songs.get(safeIndex);
            lastRecordedSongId = started.id;
            musicRepository.recordPlay(started.id);
            saveSessionSnapshot(started.id, 0L);
            syncStateFromController();
        };
        if (mediaController == null) {
            pendingActionAfterConnect = playRunnable;
            initialize();
        } else {
            playRunnable.run();
        }
    }

    public void playExternalUri(@NonNull Uri uri, @NonNull String title) {
        Runnable runExternal = () -> {
            MediaController controller = mediaController;
            if (controller == null) return;
            Song temp = new Song(-Math.abs(uri.toString().hashCode()), uri.toString(), title, "External Audio",
                    "Device Audio", -1L, "", "Unknown", 0, 0, 0L, 0L, 0L, 0L, "audio/*", "", "External", "", 0, 0L, false);
            songLookup.put(temp.id, temp);
            activeQueue.clear();
            activeQueue.add(temp);
            MediaItem item = new MediaItem.Builder()
                    .setMediaId(String.valueOf(temp.id))
                    .setUri(uri)
                    .setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist("External Audio").build())
                    .build();
            controller.setMediaItems(Collections.singletonList(item), 0, 0L);
            controller.prepare();
            controller.play();
            syncStateFromController();
        };
        if (mediaController == null) {
            pendingActionAfterConnect = runExternal;
            initialize();
        } else {
            runExternal.run();
        }
    }

    public void togglePlayPause() {
        MediaController controller = mediaController;
        if (controller == null) {
            initialize();
            return;
        }
        if (controller.isPlaying()) controller.pause();
        else {
            if (controller.getPlaybackState() == Player.STATE_IDLE && controller.getMediaItemCount() > 0) {
                controller.prepare();
            }
            controller.play();
        }
    }

    public void next() {
        if (mediaController == null) return;
        if (mediaController.hasNextMediaItem()) {
            mediaController.seekToNextMediaItem();
        } else if (!activeQueue.isEmpty()) {
            mediaController.seekTo(0, 0L);
        }
        mediaController.play();
    }

    public void previous() {
        if (mediaController == null) return;
        if (mediaController.getCurrentPosition() > 3500L) {
            mediaController.seekTo(0L);
        } else if (mediaController.hasPreviousMediaItem()) {
            mediaController.seekToPreviousMediaItem();
        } else {
            mediaController.seekTo(0L);
        }
    }

    public void seekTo(long positionMs) {
        if (mediaController == null) return;
        mediaController.seekTo(Math.max(0L, positionMs));
        syncStateFromController();
    }

    public void seekBySeconds(int deltaSeconds) {
        if (mediaController == null) return;
        long dur = Math.max(0L, mediaController.getDuration());
        long target = mediaController.getCurrentPosition() + (deltaSeconds * 1000L);
        if (dur > 0L) target = Math.min(dur, target);
        seekTo(Math.max(0L, target));
    }

    public void toggleShuffle() {
        boolean next = !(mediaController != null ? mediaController.getShuffleModeEnabled() : settingsRepository.getCurrentSettings().shuffleEnabled);
        settingsRepository.setShuffle(next);
        if (mediaController != null) mediaController.setShuffleModeEnabled(next);
        syncStateFromController();
    }

    public void cycleRepeatMode() {
        int cur = mediaController != null ? mediaController.getRepeatMode() : settingsRepository.getCurrentSettings().repeatMode;
        int next;
        if (cur == Player.REPEAT_MODE_OFF) next = Player.REPEAT_MODE_ALL;
        else if (cur == Player.REPEAT_MODE_ALL) next = Player.REPEAT_MODE_ONE;
        else next = Player.REPEAT_MODE_OFF;
        settingsRepository.setRepeatMode(next);
        if (mediaController != null) mediaController.setRepeatMode(next);
        syncStateFromController();
    }

    public void setPlaybackSpeed(float speed) {
        float clamped = Math.max(0.5f, Math.min(2.0f, speed));
        settingsRepository.setPlaybackSpeed(clamped);
        if (mediaController != null) mediaController.setPlaybackParameters(new PlaybackParameters(clamped));
        syncStateFromController();
    }

    public void addNextInQueue(@NonNull Song song) {
        songLookup.put(song.id, song);
        MediaController controller = mediaController;
        if (controller == null || controller.getMediaItemCount() == 0) {
            playSongList(Collections.singletonList(song), 0);
            return;
        }
        int insertIndex = Math.min(controller.getCurrentMediaItemIndex() + 1, activeQueue.size());
        activeQueue.add(insertIndex, song);
        controller.addMediaItem(insertIndex, PlaybackService.songToMediaItem(song, settingsRepository.getCurrentSettings().showNotificationArtwork));
        syncStateFromController();
    }

    public void addToQueue(@NonNull Song song) {
        songLookup.put(song.id, song);
        MediaController controller = mediaController;
        if (controller == null || controller.getMediaItemCount() == 0) {
            playSongList(Collections.singletonList(song), 0);
            return;
        }
        activeQueue.add(song);
        controller.addMediaItem(PlaybackService.songToMediaItem(song, settingsRepository.getCurrentSettings().showNotificationArtwork));
        syncStateFromController();
    }

    public void skipToQueueIndex(int index) {
        if (mediaController == null || index < 0 || index >= mediaController.getMediaItemCount()) return;
        mediaController.seekTo(index, 0L);
        mediaController.play();
    }

    public void removeQueueIndex(int index) {
        if (mediaController == null || index < 0 || index >= activeQueue.size()) return;
        activeQueue.remove(index);
        mediaController.removeMediaItem(index);
        syncStateFromController();
    }

    public void moveQueueItem(int fromIndex, int toIndex) {
        if (mediaController == null) return;
        if (fromIndex < 0 || fromIndex >= activeQueue.size() || toIndex < 0 || toIndex >= activeQueue.size() || fromIndex == toIndex) return;
        Song moved = activeQueue.remove(fromIndex);
        activeQueue.add(toIndex, moved);
        mediaController.moveMediaItem(fromIndex, toIndex);
        syncStateFromController();
    }

    public void shuffleRemainingQueue() {
        MediaController controller = mediaController;
        if (controller == null || activeQueue.size() <= 1) return;
        int curIdx = controller.getCurrentMediaItemIndex();
        if (curIdx < 0 || curIdx >= activeQueue.size()) return;
        Song current = activeQueue.get(curIdx);
        List<Song> rest = new ArrayList<>();
        for (int i = 0; i < activeQueue.size(); i++) {
            if (i != curIdx) rest.add(activeQueue.get(i));
        }
        Collections.shuffle(rest);
        List<Song> reordered = new ArrayList<>();
        reordered.add(current);
        reordered.addAll(rest);

        long pos = controller.getCurrentPosition();
        boolean wasPlaying = controller.isPlaying();
        activeQueue.clear();
        activeQueue.addAll(reordered);

        boolean art = settingsRepository.getCurrentSettings().showNotificationArtwork;
        List<MediaItem> items = new ArrayList<>(reordered.size());
        for (Song s : reordered) items.add(PlaybackService.songToMediaItem(s, art));
        controller.setMediaItems(items, 0, pos);
        controller.prepare();
        if (wasPlaying) controller.play();
        syncStateFromController();
    }

    public void clearQueue() {
        activeQueue.clear();
        if (mediaController != null) {
            mediaController.stop();
            mediaController.clearMediaItems();
        }
        syncStateFromController();
    }

    public void startSleepTimerMinutes(int minutes) {
        mainHandler.removeCallbacks(sleepTickRunnable);
        if (minutes <= 0) {
            sleepDeadlineMs = -1L;
            if (mediaController != null) mediaController.setVolume(1f);
            PlaybackUiState cur = uiState.getValue();
            if (cur != null) uiState.setValue(cur.copyWithSleep(null));
            return;
        }
        sleepDeadlineMs = System.currentTimeMillis() + (minutes * 60_000L);
        mainHandler.post(sleepTickRunnable);
    }

    public void startSleepTimerAtClock(int hourOfDay, int minute) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar target = java.util.Calendar.getInstance();
        target.set(java.util.Calendar.HOUR_OF_DAY, hourOfDay);
        target.set(java.util.Calendar.MINUTE, minute);
        target.set(java.util.Calendar.SECOND, 0);
        if (target.getTimeInMillis() <= now.getTimeInMillis()) {
            target.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }
        long deltaMs = target.getTimeInMillis() - now.getTimeInMillis();
        mainHandler.removeCallbacks(sleepTickRunnable);
        sleepDeadlineMs = System.currentTimeMillis() + deltaMs;
        mainHandler.post(sleepTickRunnable);
    }

    public void clearError() {
        PlaybackUiState cur = uiState.getValue();
        if (cur != null && cur.playbackError != null) {
            uiState.setValue(cur.copyWithError(null));
        }
    }

    private void syncStateFromController() {
        MediaController controller = mediaController;
        if (controller == null) return;
        int count = controller.getMediaItemCount();
        int idx = controller.getCurrentMediaItemIndex();
        List<Song> resolvedQueue = new ArrayList<>();
        if (activeQueue.size() == count) {
            for (Song s : activeQueue) {
                Song fresh = songLookup.get(s.id);
                resolvedQueue.add(fresh != null ? fresh : s);
            }
        } else {
            for (int i = 0; i < count; i++) {
                MediaItem item = controller.getMediaItemAt(i);
                long id = 0L;
                try {
                    id = Long.parseLong(item.mediaId);
                } catch (NumberFormatException ignored) {
                }
                Song s = songLookup.get(id);
                if (s != null) resolvedQueue.add(s);
            }
        }
        Song currentSong = (idx >= 0 && idx < resolvedQueue.size()) ? resolvedQueue.get(idx) : null;
        long rawDur = controller.getDuration();
        long dur = (rawDur != C.TIME_UNSET && rawDur > 0L) ? rawDur : (currentSong != null ? currentSong.durationMs : 0L);
        long remSleep = sleepDeadlineMs > 0L ? Math.max(0L, sleepDeadlineMs - System.currentTimeMillis()) : -1L;

        PlaybackUiState prev = uiState.getValue();
        String err = prev != null ? prev.playbackError : null;
        uiState.setValue(new PlaybackUiState(
                currentSong,
                resolvedQueue,
                idx,
                controller.isPlaying(),
                Math.max(0L, controller.getCurrentPosition()),
                dur,
                controller.getShuffleModeEnabled(),
                controller.getRepeatMode(),
                controller.getPlaybackParameters().speed,
                remSleep > 0L ? remSleep : null,
                err
        ));
    }

    private void saveSessionSnapshot(long songId, long posMs) {
        List<Long> ids = new ArrayList<>(activeQueue.size());
        for (Song s : activeQueue) ids.add(s.id);
        settingsRepository.savePlaybackSession(songId, posMs, ids);
    }
}

package com.example.data.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SettingsRepository {
    private static final String PREF_NAME = "annieplayer_settings";

    private static final String KEY_THEME_ID = "theme_id";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_CUSTOM_ACCENT = "custom_accent";
    private static final String KEY_CUSTOM_BG = "custom_bg";
    private static final String KEY_CARD_STYLE = "card_style";
    private static final String KEY_CORNER_RADIUS = "corner_radius";
    private static final String KEY_FONT_SCALE = "font_scale";
    private static final String KEY_ARTWORK_SHAPE = "artwork_shape";
    private static final String KEY_ANIMATED_UI = "animated_ui";
    private static final String KEY_DYNAMIC_ART_COLORS = "dynamic_art_colors";
    private static final String KEY_VINYL_SPIN = "vinyl_spin";

    private static final String KEY_PLAYBACK_SPEED = "playback_speed";
    private static final String KEY_GAPLESS = "gapless";
    private static final String KEY_CROSSFADE_SEC = "crossfade_sec";
    private static final String KEY_RESUME_LAST = "resume_last";
    private static final String KEY_REMEMBER_POS = "remember_pos";
    private static final String KEY_AUDIO_FOCUS = "audio_focus";
    private static final String KEY_PAUSE_DISCONNECT = "pause_disconnect";
    private static final String KEY_RESUME_CONNECT = "resume_connect";
    private static final String KEY_SKIP_SILENCE = "skip_silence";
    private static final String KEY_SEEK_INTERVAL = "seek_interval";
    private static final String KEY_SHUFFLE = "shuffle";
    private static final String KEY_REPEAT_MODE = "repeat_mode";
    private static final String KEY_VOLUME_NORM = "volume_norm";

    private static final String KEY_EQ_ENABLED = "eq_enabled";
    private static final String KEY_EQ_PRESET = "eq_preset";
    private static final String KEY_EQ_BANDS = "eq_bands";
    private static final String KEY_BASS_BOOST = "bass_boost";
    private static final String KEY_VIRTUALIZER = "virtualizer";
    private static final String KEY_LOUDNESS_GAIN = "loudness_gain";
    private static final String KEY_AUDIO_BALANCE = "audio_balance";
    private static final String KEY_VISUALIZER_ENABLED = "visualizer_enabled";
    private static final String KEY_VISUALIZER_STYLE = "visualizer_style";

    private static final String KEY_AUTO_SCAN = "auto_scan";
    private static final String KEY_SCAN_INTERNAL = "scan_internal";
    private static final String KEY_SCAN_EXTERNAL = "scan_external";
    private static final String KEY_IGNORE_SHORT_SEC = "ignore_short_sec";
    private static final String KEY_IGNORE_SMALL_KB = "ignore_small_kb";
    private static final String KEY_EXCLUDED_FOLDERS = "excluded_folders";
    private static final String KEY_INCLUDED_FOLDERS = "included_folders";
    private static final String KEY_SONGS_GRID = "songs_grid";

    private static final String KEY_LYRICS_ENABLED = "lyrics_enabled";
    private static final String KEY_LYRICS_AUTO_SCROLL = "lyrics_auto_scroll";
    private static final String KEY_LYRICS_HIGHLIGHT = "lyrics_highlight";
    private static final String KEY_LYRICS_FONT_SIZE = "lyrics_font_size";
    private static final String KEY_LYRICS_OFFSET = "lyrics_offset";
    private static final String KEY_LYRICS_FULLSCREEN = "lyrics_fullscreen";

    private static final String KEY_NOTIF_SHOW = "notif_show";
    private static final String KEY_NOTIF_ART = "notif_art";
    private static final String KEY_NOTIF_LOCKSCREEN = "notif_lockscreen";

    private static final String KEY_LANG_CODE = "lang_code";
    private static final String KEY_HAPTIC = "haptic";
    private static final String KEY_KEEP_AWAKE = "keep_awake";
    private static final String KEY_STARTUP_TAB = "startup_tab";

    private static final String KEY_LAST_SONG_ID = "last_song_id";
    private static final String KEY_LAST_POS_MS = "last_pos_ms";
    private static final String KEY_LAST_QUEUE_IDS = "last_queue_ids";
    private static final String KEY_RECENT_SEARCHES = "recent_searches";

    private final SharedPreferences prefs;
    private final MutableLiveData<UserSettings> settingsLiveData = new MutableLiveData<>();

    public SettingsRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.settingsLiveData.setValue(readFromPrefs());
    }

    @NonNull
    public LiveData<UserSettings> getSettings() {
        return settingsLiveData;
    }

    @NonNull
    public UserSettings getCurrentSettings() {
        UserSettings value = settingsLiveData.getValue();
        return value != null ? value : readFromPrefs();
    }

    private UserSettings readFromPrefs() {
        UserSettings s = new UserSettings();
        s.themeId = parseEnum(prefs.getString(KEY_THEME_ID, null), AppThemeId.class, AppThemeId.SPOTIFY_EMERALD);
        s.themeMode = parseEnum(prefs.getString(KEY_THEME_MODE, null), ThemeMode.class, ThemeMode.DARK);
        s.customAccentColor = prefs.getInt(KEY_CUSTOM_ACCENT, 0xFF1ED760);
        s.customBackgroundColor = prefs.getInt(KEY_CUSTOM_BG, 0xFF121212);
        s.cardStyle = parseEnum(prefs.getString(KEY_CARD_STYLE, null), CardStyle.class, CardStyle.ELEVATED);
        s.cornerRadiusDp = prefs.getInt(KEY_CORNER_RADIUS, 8);
        s.fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f);
        s.artworkShape = parseEnum(prefs.getString(KEY_ARTWORK_SHAPE, null), ArtworkShape.class, ArtworkShape.ROUNDED);
        s.animatedUi = prefs.getBoolean(KEY_ANIMATED_UI, true);
        s.dynamicArtworkColors = prefs.getBoolean(KEY_DYNAMIC_ART_COLORS, true);
        s.vinylSpinningMode = prefs.getBoolean(KEY_VINYL_SPIN, false);

        s.playbackSpeed = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f);
        s.gaplessPlayback = prefs.getBoolean(KEY_GAPLESS, true);
        s.crossfadeSeconds = prefs.getInt(KEY_CROSSFADE_SEC, 0);
        s.resumeLastPlayback = prefs.getBoolean(KEY_RESUME_LAST, true);
        s.rememberPosition = prefs.getBoolean(KEY_REMEMBER_POS, true);
        s.audioFocusEnabled = prefs.getBoolean(KEY_AUDIO_FOCUS, true);
        s.pauseOnHeadphoneDisconnect = prefs.getBoolean(KEY_PAUSE_DISCONNECT, true);
        s.resumeOnHeadphoneConnect = prefs.getBoolean(KEY_RESUME_CONNECT, false);
        s.skipSilence = prefs.getBoolean(KEY_SKIP_SILENCE, false);
        s.seekIntervalSeconds = prefs.getInt(KEY_SEEK_INTERVAL, 10);
        s.shuffleEnabled = prefs.getBoolean(KEY_SHUFFLE, false);
        s.repeatMode = prefs.getInt(KEY_REPEAT_MODE, 0);
        s.volumeNormalization = prefs.getBoolean(KEY_VOLUME_NORM, false);

        s.eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false);
        s.eqPreset = prefs.getString(KEY_EQ_PRESET, "Normal");
        s.eqBandLevels = parseIntList(prefs.getString(KEY_EQ_BANDS, null));
        s.bassBoostStrength = prefs.getInt(KEY_BASS_BOOST, 0);
        s.virtualizerStrength = prefs.getInt(KEY_VIRTUALIZER, 0);
        s.loudnessGainMb = prefs.getInt(KEY_LOUDNESS_GAIN, 0);
        s.audioBalance = prefs.getFloat(KEY_AUDIO_BALANCE, 0f);
        s.visualizerEnabled = prefs.getBoolean(KEY_VISUALIZER_ENABLED, true);
        s.visualizerStyle = prefs.getString(KEY_VISUALIZER_STYLE, "WAVEFORM");

        s.autoScanOnLaunch = prefs.getBoolean(KEY_AUTO_SCAN, true);
        s.scanInternalStorage = prefs.getBoolean(KEY_SCAN_INTERNAL, true);
        s.scanExternalStorage = prefs.getBoolean(KEY_SCAN_EXTERNAL, true);
        s.ignoreShortAudioSec = prefs.getInt(KEY_IGNORE_SHORT_SEC, 15);
        s.ignoreSmallFilesKb = prefs.getInt(KEY_IGNORE_SMALL_KB, 50);
        s.excludedFolders = new HashSet<>(prefs.getStringSet(KEY_EXCLUDED_FOLDERS, Collections.emptySet()));
        s.includedFolders = new HashSet<>(prefs.getStringSet(KEY_INCLUDED_FOLDERS, Collections.emptySet()));
        s.songsGridView = prefs.getBoolean(KEY_SONGS_GRID, false);

        s.lyricsEnabled = prefs.getBoolean(KEY_LYRICS_ENABLED, true);
        s.lyricsAutoScroll = prefs.getBoolean(KEY_LYRICS_AUTO_SCROLL, true);
        s.lyricsHighlightLine = prefs.getBoolean(KEY_LYRICS_HIGHLIGHT, true);
        s.lyricsFontSizeSp = prefs.getInt(KEY_LYRICS_FONT_SIZE, 20);
        s.lyricsDefaultOffsetMs = prefs.getLong(KEY_LYRICS_OFFSET, 0L);
        s.lyricsFullScreenDefault = prefs.getBoolean(KEY_LYRICS_FULLSCREEN, false);

        s.showPlaybackNotification = prefs.getBoolean(KEY_NOTIF_SHOW, true);
        s.showNotificationArtwork = prefs.getBoolean(KEY_NOTIF_ART, true);
        s.showLockScreenControls = prefs.getBoolean(KEY_NOTIF_LOCKSCREEN, true);

        s.languageCode = prefs.getString(KEY_LANG_CODE, "en");
        s.hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true);
        s.keepScreenAwake = prefs.getBoolean(KEY_KEEP_AWAKE, false);
        s.startupTab = parseEnum(prefs.getString(KEY_STARTUP_TAB, null), StartupTab.class, StartupTab.HOME);

        s.lastSongId = prefs.getLong(KEY_LAST_SONG_ID, -1L);
        s.lastPositionMs = prefs.getLong(KEY_LAST_POS_MS, 0L);
        s.lastQueueIds = parseLongList(prefs.getString(KEY_LAST_QUEUE_IDS, null));
        s.recentSearches = parseSearches(prefs.getString(KEY_RECENT_SEARCHES, null));
        return s;
    }

    private void publish() {
        settingsLiveData.postValue(readFromPrefs());
    }

    public void setTheme(AppThemeId themeId) {
        prefs.edit()
                .putString(KEY_THEME_ID, themeId.name())
                .putString(KEY_THEME_MODE, themeId.isLight() ? ThemeMode.LIGHT.name() : ThemeMode.DARK.name())
                .apply();
        publish();
    }

    public void setThemeMode(ThemeMode mode) { prefs.edit().putString(KEY_THEME_MODE, mode.name()).apply(); publish(); }
    public void setCustomAccent(int argb) { prefs.edit().putInt(KEY_CUSTOM_ACCENT, argb).putString(KEY_THEME_ID, AppThemeId.CUSTOM.name()).apply(); publish(); }
    public void setCustomBackground(int argb) { prefs.edit().putInt(KEY_CUSTOM_BG, argb).putString(KEY_THEME_ID, AppThemeId.CUSTOM.name()).apply(); publish(); }
    public void setCardStyle(CardStyle style) { prefs.edit().putString(KEY_CARD_STYLE, style.name()).apply(); publish(); }
    public void setCornerRadius(int dp) { prefs.edit().putInt(KEY_CORNER_RADIUS, dp).apply(); publish(); }
    public void setFontScale(float scale) { prefs.edit().putFloat(KEY_FONT_SCALE, scale).apply(); publish(); }
    public void setArtworkShape(ArtworkShape shape) { prefs.edit().putString(KEY_ARTWORK_SHAPE, shape.name()).apply(); publish(); }
    public void setAnimatedUi(boolean enabled) { prefs.edit().putBoolean(KEY_ANIMATED_UI, enabled).apply(); publish(); }
    public void setDynamicArtworkColors(boolean enabled) { prefs.edit().putBoolean(KEY_DYNAMIC_ART_COLORS, enabled).apply(); publish(); }
    public void setVinylSpinningMode(boolean enabled) { prefs.edit().putBoolean(KEY_VINYL_SPIN, enabled).apply(); publish(); }

    public void setPlaybackSpeed(float speed) { prefs.edit().putFloat(KEY_PLAYBACK_SPEED, speed).apply(); publish(); }
    public void setGapless(boolean enabled) { prefs.edit().putBoolean(KEY_GAPLESS, enabled).apply(); publish(); }
    public void setCrossfadeSeconds(int sec) { prefs.edit().putInt(KEY_CROSSFADE_SEC, sec).apply(); publish(); }
    public void setResumeLastPlayback(boolean enabled) { prefs.edit().putBoolean(KEY_RESUME_LAST, enabled).apply(); publish(); }
    public void setRememberPosition(boolean enabled) { prefs.edit().putBoolean(KEY_REMEMBER_POS, enabled).apply(); publish(); }
    public void setAudioFocus(boolean enabled) { prefs.edit().putBoolean(KEY_AUDIO_FOCUS, enabled).apply(); publish(); }
    public void setPauseOnDisconnect(boolean enabled) { prefs.edit().putBoolean(KEY_PAUSE_DISCONNECT, enabled).apply(); publish(); }
    public void setResumeOnConnect(boolean enabled) { prefs.edit().putBoolean(KEY_RESUME_CONNECT, enabled).apply(); publish(); }
    public void setSkipSilence(boolean enabled) { prefs.edit().putBoolean(KEY_SKIP_SILENCE, enabled).apply(); publish(); }
    public void setSeekInterval(int sec) { prefs.edit().putInt(KEY_SEEK_INTERVAL, sec).apply(); publish(); }
    public void setShuffle(boolean enabled) { prefs.edit().putBoolean(KEY_SHUFFLE, enabled).apply(); publish(); }
    public void setRepeatMode(int mode) { prefs.edit().putInt(KEY_REPEAT_MODE, mode).apply(); publish(); }
    public void setVolumeNormalization(boolean enabled) { prefs.edit().putBoolean(KEY_VOLUME_NORM, enabled).apply(); publish(); }

    public void setEqEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_EQ_ENABLED, enabled).apply(); publish(); }
    public void setEqPresetAndBands(String preset, List<Integer> bands) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bands.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(bands.get(i));
        }
        prefs.edit().putString(KEY_EQ_PRESET, preset).putString(KEY_EQ_BANDS, sb.toString()).apply();
        publish();
    }
    public void setBassBoost(int strength) { prefs.edit().putInt(KEY_BASS_BOOST, strength).apply(); publish(); }
    public void setVirtualizer(int strength) { prefs.edit().putInt(KEY_VIRTUALIZER, strength).apply(); publish(); }
    public void setLoudnessGain(int gainMb) { prefs.edit().putInt(KEY_LOUDNESS_GAIN, gainMb).apply(); publish(); }
    public void setAudioBalance(float balance) { prefs.edit().putFloat(KEY_AUDIO_BALANCE, balance).apply(); publish(); }
    public void setVisualizerEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_VISUALIZER_ENABLED, enabled).apply(); publish(); }
    public void setVisualizerStyle(String style) { prefs.edit().putString(KEY_VISUALIZER_STYLE, style).apply(); publish(); }

    public void setAutoScan(boolean enabled) { prefs.edit().putBoolean(KEY_AUTO_SCAN, enabled).apply(); publish(); }
    public void setScanInternal(boolean enabled) { prefs.edit().putBoolean(KEY_SCAN_INTERNAL, enabled).apply(); publish(); }
    public void setScanExternal(boolean enabled) { prefs.edit().putBoolean(KEY_SCAN_EXTERNAL, enabled).apply(); publish(); }
    public void setIgnoreShortAudioSec(int sec) { prefs.edit().putInt(KEY_IGNORE_SHORT_SEC, sec).apply(); publish(); }
    public void setIgnoreSmallFilesKb(int kb) { prefs.edit().putInt(KEY_IGNORE_SMALL_KB, kb).apply(); publish(); }
    public void setExcludedFolders(Set<String> folders) { prefs.edit().putStringSet(KEY_EXCLUDED_FOLDERS, new HashSet<>(folders)).apply(); publish(); }
    public void setSongsGridView(boolean grid) { prefs.edit().putBoolean(KEY_SONGS_GRID, grid).apply(); publish(); }

    public void setLyricsEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_LYRICS_ENABLED, enabled).apply(); publish(); }
    public void setLyricsAutoScroll(boolean enabled) { prefs.edit().putBoolean(KEY_LYRICS_AUTO_SCROLL, enabled).apply(); publish(); }
    public void setLyricsHighlight(boolean enabled) { prefs.edit().putBoolean(KEY_LYRICS_HIGHLIGHT, enabled).apply(); publish(); }
    public void setLyricsFontSize(int sp) { prefs.edit().putInt(KEY_LYRICS_FONT_SIZE, sp).apply(); publish(); }
    public void setLyricsOffset(long offsetMs) { prefs.edit().putLong(KEY_LYRICS_OFFSET, offsetMs).apply(); publish(); }
    public void setLyricsFullScreen(boolean full) { prefs.edit().putBoolean(KEY_LYRICS_FULLSCREEN, full).apply(); publish(); }

    public void setShowPlaybackNotification(boolean show) { prefs.edit().putBoolean(KEY_NOTIF_SHOW, show).apply(); publish(); }
    public void setShowNotificationArtwork(boolean show) { prefs.edit().putBoolean(KEY_NOTIF_ART, show).apply(); publish(); }
    public void setShowLockScreenControls(boolean show) { prefs.edit().putBoolean(KEY_NOTIF_LOCKSCREEN, show).apply(); publish(); }

    public void setLanguageCode(String code) { prefs.edit().putString(KEY_LANG_CODE, code).apply(); publish(); }
    public void setHapticFeedback(boolean enabled) { prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply(); publish(); }
    public void setKeepScreenAwake(boolean enabled) { prefs.edit().putBoolean(KEY_KEEP_AWAKE, enabled).apply(); publish(); }
    public void setStartupTab(StartupTab tab) { prefs.edit().putString(KEY_STARTUP_TAB, tab.name()).apply(); publish(); }

    public void savePlaybackSession(long songId, long positionMs, List<Long> queueIds) {
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(300, queueIds.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(',');
            sb.append(queueIds.get(i));
        }
        prefs.edit()
                .putLong(KEY_LAST_SONG_ID, songId)
                .putLong(KEY_LAST_POS_MS, positionMs)
                .putString(KEY_LAST_QUEUE_IDS, sb.toString())
                .apply();
    }

    public void addSearchQuery(String query) {
        String cleaned = query != null ? query.trim() : "";
        if (cleaned.isEmpty()) return;
        List<String> current = new ArrayList<>(parseSearches(prefs.getString(KEY_RECENT_SEARCHES, null)));
        List<String> updated = new ArrayList<>();
        updated.add(cleaned);
        for (String s : current) {
            if (!s.equalsIgnoreCase(cleaned)) {
                updated.add(s);
            }
            if (updated.size() >= 15) break;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < updated.size(); i++) {
            if (i > 0) sb.append("||");
            sb.append(updated.get(i));
        }
        prefs.edit().putString(KEY_RECENT_SEARCHES, sb.toString()).apply();
        publish();
    }

    public void clearSearchHistory() {
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply();
        publish();
    }

    public void resetAllSettings() {
        prefs.edit().clear().apply();
        publish();
    }

    private static <T extends Enum<T>> T parseEnum(String val, Class<T> cls, T fallback) {
        if (val == null || val.isEmpty()) return fallback;
        try {
            return Enum.valueOf(cls, val);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static List<Integer> parseIntList(String raw) {
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        List<Integer> list = new ArrayList<>();
        for (String part : raw.split(",")) {
            try {
                list.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }

    private static List<Long> parseLongList(String raw) {
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        List<Long> list = new ArrayList<>();
        for (String part : raw.split(",")) {
            try {
                list.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }

    private static List<String> parseSearches(String raw) {
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        List<String> list = new ArrayList<>();
        for (String part : raw.split("\\|\\|")) {
            if (!part.trim().isEmpty()) list.add(part.trim());
        }
        return list;
    }
}

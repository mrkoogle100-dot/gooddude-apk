package com.example.data.prefs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserSettings {
    public AppThemeId themeId = AppThemeId.SPOTIFY_EMERALD;
    public ThemeMode themeMode = ThemeMode.DARK;
    public int customAccentColor = 0xFF1ED760;
    public int customBackgroundColor = 0xFF121212;
    public CardStyle cardStyle = CardStyle.ELEVATED;
    public int cornerRadiusDp = 8;
    public float fontScale = 1.0f;
    public ArtworkShape artworkShape = ArtworkShape.ROUNDED;
    public boolean animatedUi = true;
    public boolean dynamicArtworkColors = true;
    public boolean vinylSpinningMode = false;

    public float playbackSpeed = 1.0f;
    public boolean gaplessPlayback = true;
    public int crossfadeSeconds = 0;
    public boolean resumeLastPlayback = true;
    public boolean rememberPosition = true;
    public boolean audioFocusEnabled = true;
    public boolean pauseOnHeadphoneDisconnect = true;
    public boolean resumeOnHeadphoneConnect = false;
    public boolean skipSilence = false;
    public int seekIntervalSeconds = 10;
    public boolean shuffleEnabled = false;
    public int repeatMode = 0;
    public boolean volumeNormalization = false;

    public boolean eqEnabled = false;
    public String eqPreset = "Normal";
    public List<Integer> eqBandLevels = Collections.emptyList();
    public int bassBoostStrength = 0;
    public int virtualizerStrength = 0;
    public int loudnessGainMb = 0;
    public float audioBalance = 0f;
    public boolean visualizerEnabled = true;
    public String visualizerStyle = "WAVEFORM";

    public boolean autoScanOnLaunch = true;
    public boolean scanInternalStorage = true;
    public boolean scanExternalStorage = true;
    public int ignoreShortAudioSec = 15;
    public int ignoreSmallFilesKb = 50;
    public Set<String> excludedFolders = Collections.emptySet();
    public Set<String> includedFolders = Collections.emptySet();
    public boolean songsGridView = false;

    public boolean lyricsEnabled = true;
    public boolean lyricsAutoScroll = true;
    public boolean lyricsHighlightLine = true;
    public int lyricsFontSizeSp = 20;
    public long lyricsDefaultOffsetMs = 0L;
    public boolean lyricsFullScreenDefault = false;

    public boolean showPlaybackNotification = true;
    public boolean showNotificationArtwork = true;
    public boolean showLockScreenControls = true;

    public String languageCode = "en";
    public boolean hapticFeedback = true;
    public boolean keepScreenAwake = false;
    public StartupTab startupTab = StartupTab.HOME;

    public long lastSongId = -1L;
    public long lastPositionMs = 0L;
    public List<Long> lastQueueIds = Collections.emptyList();
    public List<String> recentSearches = Collections.emptyList();

    public UserSettings copy() {
        UserSettings s = new UserSettings();
        s.themeId = themeId;
        s.themeMode = themeMode;
        s.customAccentColor = customAccentColor;
        s.customBackgroundColor = customBackgroundColor;
        s.cardStyle = cardStyle;
        s.cornerRadiusDp = cornerRadiusDp;
        s.fontScale = fontScale;
        s.artworkShape = artworkShape;
        s.animatedUi = animatedUi;
        s.dynamicArtworkColors = dynamicArtworkColors;
        s.vinylSpinningMode = vinylSpinningMode;
        s.playbackSpeed = playbackSpeed;
        s.gaplessPlayback = gaplessPlayback;
        s.crossfadeSeconds = crossfadeSeconds;
        s.resumeLastPlayback = resumeLastPlayback;
        s.rememberPosition = rememberPosition;
        s.audioFocusEnabled = audioFocusEnabled;
        s.pauseOnHeadphoneDisconnect = pauseOnHeadphoneDisconnect;
        s.resumeOnHeadphoneConnect = resumeOnHeadphoneConnect;
        s.skipSilence = skipSilence;
        s.seekIntervalSeconds = seekIntervalSeconds;
        s.shuffleEnabled = shuffleEnabled;
        s.repeatMode = repeatMode;
        s.volumeNormalization = volumeNormalization;
        s.eqEnabled = eqEnabled;
        s.eqPreset = eqPreset;
        s.eqBandLevels = new ArrayList<>(eqBandLevels);
        s.bassBoostStrength = bassBoostStrength;
        s.virtualizerStrength = virtualizerStrength;
        s.loudnessGainMb = loudnessGainMb;
        s.audioBalance = audioBalance;
        s.visualizerEnabled = visualizerEnabled;
        s.visualizerStyle = visualizerStyle;
        s.autoScanOnLaunch = autoScanOnLaunch;
        s.scanInternalStorage = scanInternalStorage;
        s.scanExternalStorage = scanExternalStorage;
        s.ignoreShortAudioSec = ignoreShortAudioSec;
        s.ignoreSmallFilesKb = ignoreSmallFilesKb;
        s.excludedFolders = new HashSet<>(excludedFolders);
        s.includedFolders = new HashSet<>(includedFolders);
        s.songsGridView = songsGridView;
        s.lyricsEnabled = lyricsEnabled;
        s.lyricsAutoScroll = lyricsAutoScroll;
        s.lyricsHighlightLine = lyricsHighlightLine;
        s.lyricsFontSizeSp = lyricsFontSizeSp;
        s.lyricsDefaultOffsetMs = lyricsDefaultOffsetMs;
        s.lyricsFullScreenDefault = lyricsFullScreenDefault;
        s.showPlaybackNotification = showPlaybackNotification;
        s.showNotificationArtwork = showNotificationArtwork;
        s.showLockScreenControls = showLockScreenControls;
        s.languageCode = languageCode;
        s.hapticFeedback = hapticFeedback;
        s.keepScreenAwake = keepScreenAwake;
        s.startupTab = startupTab;
        s.lastSongId = lastSongId;
        s.lastPositionMs = lastPositionMs;
        s.lastQueueIds = new ArrayList<>(lastQueueIds);
        s.recentSearches = new ArrayList<>(recentSearches);
        return s;
    }

    public int getActiveAccentColor() {
        return themeId == AppThemeId.CUSTOM ? customAccentColor : themeId.accentArgb;
    }

    public int getActiveSecondaryColor() {
        return themeId.secondaryArgb;
    }

    public int getActiveBackgroundColor() {
        return themeId == AppThemeId.CUSTOM ? customBackgroundColor : themeId.bgArgb;
    }

    public boolean isDarkThemeActive() {
        return themeMode != ThemeMode.LIGHT && !themeId.isLight();
    }
}

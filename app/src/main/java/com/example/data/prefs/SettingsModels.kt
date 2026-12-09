package com.example.data.prefs

enum class AppThemeId(val displayName: String, val accentHex: Long, val bgHex: Long, val surfaceHex: Long) {
    PREMIUM_DARK("Premium Dark", 0xFF00E5FF, 0xFF0D0F18, 0xFF161926),
    AMOLED_BLACK("Pure AMOLED Black", 0xFF38BDF8, 0xFF000000, 0xFF0A0A0D),
    LIGHT_MINIMAL("Light Minimal", 0xFF006D77, 0xFFF7F8FA, 0xFFFFFFFF),
    MIDNIGHT_BLUE("Midnight Blue", 0xFF60A5FA, 0xFF091326, 0xFF10203D),
    PURPLE_GALAXY("Purple Galaxy", 0xFFC084FC, 0xFF120B24, 0xFF1D1238),
    OCEAN_BLUE("Ocean Blue", 0xFF2DD4BF, 0xFF071A23, 0xFF0E2936),
    EMERALD_GREEN("Emerald Green", 0xFF34D399, 0xFF071A13, 0xFF0E2920),
    SUNSET_ORANGE("Sunset Orange", 0xFFFB923C, 0xFF1C100B, 0xFF2B1912),
    ROSE_PINK("Rose Pink", 0xFFF472B6, 0xFF1B0C16, 0xFF2A1422),
    CUSTOM("Custom Theme", 0xFFFF6B6B, 0xFF111320, 0xFF1B1E30),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark"),
    LIGHT("Light"),
}

enum class ArtworkShape(val label: String, val cornerFraction: Float) {
    ROUNDED("Rounded", 0.14f),
    CIRCLE("Vinyl Circle", 0.50f),
    SHARP("Minimal Sharp", 0.04f),
}

enum class CardStyle(val label: String) {
    ELEVATED("Elevated"),
    OUTLINED("Outlined"),
    GLASS("Frosted"),
}

enum class StartupTab(val label: String) {
    HOME("Home"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists"),
}

data class UserSettings(
    // Appearance
    val themeId: AppThemeId = AppThemeId.PREMIUM_DARK,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val customAccentColor: Long = 0xFF00E5FF,
    val customBackgroundColor: Long = 0xFF0D0F18,
    val cardStyle: CardStyle = CardStyle.ELEVATED,
    val cornerRadiusDp: Int = 18,
    val fontScale: Float = 1.0f,
    val artworkShape: ArtworkShape = ArtworkShape.ROUNDED,
    val animatedUi: Boolean = true,
    val dynamicArtworkColors: Boolean = true,
    val vinylSpinningMode: Boolean = false,
    // Playback
    val playbackSpeed: Float = 1.0f,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val resumeLastPlayback: Boolean = true,
    val rememberPosition: Boolean = true,
    val audioFocusEnabled: Boolean = true,
    val pauseOnHeadphoneDisconnect: Boolean = true,
    val resumeOnHeadphoneConnect: Boolean = false,
    val skipSilence: Boolean = false,
    val seekIntervalSeconds: Int = 10,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0, // 0=OFF, 1=ALL, 2=ONE
    val volumeNormalization: Boolean = false,
    // Audio / EQ / Visualizer
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Normal",
    val eqBandLevels: List<Int> = emptyList(),
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0, // 0..1500
    val audioBalance: Float = 0f, // -1.0f left .. +1.0f right
    val visualizerEnabled: Boolean = true,
    val visualizerStyle: String = "WAVEFORM",
    // Library
    val autoScanOnLaunch: Boolean = true,
    val scanInternalStorage: Boolean = true,
    val scanExternalStorage: Boolean = true,
    val ignoreShortAudioSec: Int = 15,
    val ignoreSmallFilesKb: Int = 50,
    val excludedFolders: Set<String> = emptySet(),
    val includedFolders: Set<String> = emptySet(),
    val songsGridView: Boolean = false,
    // Lyrics
    val lyricsEnabled: Boolean = true,
    val lyricsAutoScroll: Boolean = true,
    val lyricsHighlightLine: Boolean = true,
    val lyricsFontSizeSp: Int = 20,
    val lyricsDefaultOffsetMs: Long = 0L,
    val lyricsFullScreenDefault: Boolean = false,
    // Notifications
    val showPlaybackNotification: Boolean = true,
    val showNotificationArtwork: Boolean = true,
    val showLockScreenControls: Boolean = true,
    // General
    val languageCode: String = "en",
    val hapticFeedback: Boolean = true,
    val keepScreenAwake: Boolean = false,
    val startupTab: StartupTab = StartupTab.HOME,
    // Session Restore
    val lastSongId: Long = -1L,
    val lastPositionMs: Long = 0L,
    val lastQueueIds: List<Long> = emptyList(),
    val recentSearches: List<String> = emptyList(),
)

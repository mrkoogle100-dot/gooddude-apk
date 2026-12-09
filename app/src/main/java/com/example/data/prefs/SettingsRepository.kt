package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsewave_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent")
        val CUSTOM_BG = longPreferencesKey("custom_bg")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ARTWORK_SHAPE = stringPreferencesKey("artwork_shape")
        val ANIMATED_UI = booleanPreferencesKey("animated_ui")
        val DYNAMIC_ART_COLORS = booleanPreferencesKey("dynamic_art_colors")
        val VINYL_SPIN = booleanPreferencesKey("vinyl_spin")

        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val GAPLESS = booleanPreferencesKey("gapless")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val RESUME_LAST = booleanPreferencesKey("resume_last")
        val REMEMBER_POS = booleanPreferencesKey("remember_pos")
        val AUDIO_FOCUS = booleanPreferencesKey("audio_focus")
        val PAUSE_DISCONNECT = booleanPreferencesKey("pause_disconnect")
        val RESUME_CONNECT = booleanPreferencesKey("resume_connect")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val SEEK_INTERVAL = intPreferencesKey("seek_interval")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val VOLUME_NORM = booleanPreferencesKey("volume_norm")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val LOUDNESS_GAIN = intPreferencesKey("loudness_gain")
        val AUDIO_BALANCE = floatPreferencesKey("audio_balance")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")

        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val SCAN_INTERNAL = booleanPreferencesKey("scan_internal")
        val SCAN_EXTERNAL = booleanPreferencesKey("scan_external")
        val IGNORE_SHORT_SEC = intPreferencesKey("ignore_short_sec")
        val IGNORE_SMALL_KB = intPreferencesKey("ignore_small_kb")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val INCLUDED_FOLDERS = stringSetPreferencesKey("included_folders")
        val SONGS_GRID = booleanPreferencesKey("songs_grid")

        val LYRICS_ENABLED = booleanPreferencesKey("lyrics_enabled")
        val LYRICS_AUTO_SCROLL = booleanPreferencesKey("lyrics_auto_scroll")
        val LYRICS_HIGHLIGHT = booleanPreferencesKey("lyrics_highlight")
        val LYRICS_FONT_SIZE = intPreferencesKey("lyrics_font_size")
        val LYRICS_OFFSET = longPreferencesKey("lyrics_offset")
        val LYRICS_FULLSCREEN = booleanPreferencesKey("lyrics_fullscreen")

        val NOTIF_SHOW = booleanPreferencesKey("notif_show")
        val NOTIF_ART = booleanPreferencesKey("notif_art")
        val NOTIF_LOCKSCREEN = booleanPreferencesKey("notif_lockscreen")

        val LANG_CODE = stringPreferencesKey("lang_code")
        val HAPTIC = booleanPreferencesKey("haptic")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val STARTUP_TAB = stringPreferencesKey("startup_tab")

        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POS_MS = longPreferencesKey("last_pos_ms")
        val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeId = prefs[Keys.THEME_ID]?.let { runCatching { AppThemeId.valueOf(it) }.getOrNull() }
                ?: AppThemeId.PREMIUM_DARK,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            customAccentColor = prefs[Keys.CUSTOM_ACCENT] ?: 0xFF00E5FF,
            customBackgroundColor = prefs[Keys.CUSTOM_BG] ?: 0xFF0D0F18,
            cardStyle = prefs[Keys.CARD_STYLE]?.let { runCatching { CardStyle.valueOf(it) }.getOrNull() }
                ?: CardStyle.ELEVATED,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 18,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            artworkShape = prefs[Keys.ARTWORK_SHAPE]?.let { runCatching { ArtworkShape.valueOf(it) }.getOrNull() }
                ?: ArtworkShape.ROUNDED,
            animatedUi = prefs[Keys.ANIMATED_UI] ?: true,
            dynamicArtworkColors = prefs[Keys.DYNAMIC_ART_COLORS] ?: true,
            vinylSpinningMode = prefs[Keys.VINYL_SPIN] ?: false,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 0,
            resumeLastPlayback = prefs[Keys.RESUME_LAST] ?: true,
            rememberPosition = prefs[Keys.REMEMBER_POS] ?: true,
            audioFocusEnabled = prefs[Keys.AUDIO_FOCUS] ?: true,
            pauseOnHeadphoneDisconnect = prefs[Keys.PAUSE_DISCONNECT] ?: true,
            resumeOnHeadphoneConnect = prefs[Keys.RESUME_CONNECT] ?: false,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            seekIntervalSeconds = prefs[Keys.SEEK_INTERVAL] ?: 10,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE] ?: 0,
            volumeNormalization = prefs[Keys.VOLUME_NORM] ?: false,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = prefs[Keys.EQ_PRESET] ?: "Normal",
            eqBandLevels = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.toIntOrNull() }
                ?: emptyList(),
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
            loudnessGainMb = prefs[Keys.LOUDNESS_GAIN] ?: 0,
            audioBalance = prefs[Keys.AUDIO_BALANCE] ?: 0f,
            visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: true,
            visualizerStyle = prefs[Keys.VISUALIZER_STYLE] ?: "WAVEFORM",
            autoScanOnLaunch = prefs[Keys.AUTO_SCAN] ?: true,
            scanInternalStorage = prefs[Keys.SCAN_INTERNAL] ?: true,
            scanExternalStorage = prefs[Keys.SCAN_EXTERNAL] ?: true,
            ignoreShortAudioSec = prefs[Keys.IGNORE_SHORT_SEC] ?: 15,
            ignoreSmallFilesKb = prefs[Keys.IGNORE_SMALL_KB] ?: 50,
            excludedFolders = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            includedFolders = prefs[Keys.INCLUDED_FOLDERS] ?: emptySet(),
            songsGridView = prefs[Keys.SONGS_GRID] ?: false,
            lyricsEnabled = prefs[Keys.LYRICS_ENABLED] ?: true,
            lyricsAutoScroll = prefs[Keys.LYRICS_AUTO_SCROLL] ?: true,
            lyricsHighlightLine = prefs[Keys.LYRICS_HIGHLIGHT] ?: true,
            lyricsFontSizeSp = prefs[Keys.LYRICS_FONT_SIZE] ?: 20,
            lyricsDefaultOffsetMs = prefs[Keys.LYRICS_OFFSET] ?: 0L,
            lyricsFullScreenDefault = prefs[Keys.LYRICS_FULLSCREEN] ?: false,
            showPlaybackNotification = prefs[Keys.NOTIF_SHOW] ?: true,
            showNotificationArtwork = prefs[Keys.NOTIF_ART] ?: true,
            showLockScreenControls = prefs[Keys.NOTIF_LOCKSCREEN] ?: true,
            languageCode = prefs[Keys.LANG_CODE] ?: "en",
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: false,
            startupTab = prefs[Keys.STARTUP_TAB]?.let { runCatching { StartupTab.valueOf(it) }.getOrNull() }
                ?: StartupTab.HOME,
            lastSongId = prefs[Keys.LAST_SONG_ID] ?: -1L,
            lastPositionMs = prefs[Keys.LAST_POS_MS] ?: 0L,
            lastQueueIds = prefs[Keys.LAST_QUEUE_IDS]
                ?.split(",")
                ?.mapNotNull { it.toLongOrNull() }
                ?: emptyList(),
            recentSearches = prefs[Keys.RECENT_SEARCHES]
                ?.split("||")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
        )
    }

    suspend fun update(transform: (MutablePreferencesBuilder) -> Unit) {
        context.dataStore.edit { prefs ->
            val builder = MutablePreferencesBuilder(prefs)
            transform(builder)
        }
    }

    suspend fun setTheme(themeId: AppThemeId) = context.dataStore.edit {
        it[Keys.THEME_ID] = themeId.name
        it[Keys.THEME_MODE] = if (themeId == AppThemeId.LIGHT_MINIMAL) ThemeMode.LIGHT.name else ThemeMode.DARK.name
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setCustomAccent(argb: Long) = context.dataStore.edit {
        it[Keys.CUSTOM_ACCENT] = argb
        it[Keys.THEME_ID] = AppThemeId.CUSTOM.name
    }

    suspend fun setCustomBackground(argb: Long) = context.dataStore.edit {
        it[Keys.CUSTOM_BG] = argb
        it[Keys.THEME_ID] = AppThemeId.CUSTOM.name
    }

    suspend fun setCardStyle(style: CardStyle) = context.dataStore.edit { it[Keys.CARD_STYLE] = style.name }
    suspend fun setCornerRadius(dp: Int) = context.dataStore.edit { it[Keys.CORNER_RADIUS] = dp }
    suspend fun setFontScale(scale: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = scale }
    suspend fun setArtworkShape(shape: ArtworkShape) = context.dataStore.edit { it[Keys.ARTWORK_SHAPE] = shape.name }
    suspend fun setAnimatedUi(enabled: Boolean) = context.dataStore.edit { it[Keys.ANIMATED_UI] = enabled }
    suspend fun setDynamicArtworkColors(enabled: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC_ART_COLORS] = enabled }
    suspend fun setVinylSpinningMode(enabled: Boolean) = context.dataStore.edit { it[Keys.VINYL_SPIN] = enabled }

    suspend fun setPlaybackSpeed(speed: Float) = context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    suspend fun setGapless(enabled: Boolean) = context.dataStore.edit { it[Keys.GAPLESS] = enabled }
    suspend fun setCrossfadeSeconds(sec: Int) = context.dataStore.edit { it[Keys.CROSSFADE_SEC] = sec }
    suspend fun setResumeLastPlayback(enabled: Boolean) = context.dataStore.edit { it[Keys.RESUME_LAST] = enabled }
    suspend fun setRememberPosition(enabled: Boolean) = context.dataStore.edit { it[Keys.REMEMBER_POS] = enabled }
    suspend fun setAudioFocus(enabled: Boolean) = context.dataStore.edit { it[Keys.AUDIO_FOCUS] = enabled }
    suspend fun setPauseOnDisconnect(enabled: Boolean) = context.dataStore.edit { it[Keys.PAUSE_DISCONNECT] = enabled }
    suspend fun setResumeOnConnect(enabled: Boolean) = context.dataStore.edit { it[Keys.RESUME_CONNECT] = enabled }
    suspend fun setSkipSilence(enabled: Boolean) = context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    suspend fun setSeekInterval(sec: Int) = context.dataStore.edit { it[Keys.SEEK_INTERVAL] = sec }
    suspend fun setShuffle(enabled: Boolean) = context.dataStore.edit { it[Keys.SHUFFLE] = enabled }
    suspend fun setRepeatMode(mode: Int) = context.dataStore.edit { it[Keys.REPEAT_MODE] = mode }
    suspend fun setVolumeNormalization(enabled: Boolean) = context.dataStore.edit { it[Keys.VOLUME_NORM] = enabled }

    suspend fun setEqEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    suspend fun setEqPresetAndBands(preset: String, bands: List<Int>) = context.dataStore.edit {
        it[Keys.EQ_PRESET] = preset
        it[Keys.EQ_BANDS] = bands.joinToString(",")
    }

    suspend fun setBassBoost(strength: Int) = context.dataStore.edit { it[Keys.BASS_BOOST] = strength }
    suspend fun setVirtualizer(strength: Int) = context.dataStore.edit { it[Keys.VIRTUALIZER] = strength }
    suspend fun setLoudnessGain(gainMb: Int) = context.dataStore.edit { it[Keys.LOUDNESS_GAIN] = gainMb }
    suspend fun setAudioBalance(balance: Float) = context.dataStore.edit { it[Keys.AUDIO_BALANCE] = balance }
    suspend fun setVisualizerEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.VISUALIZER_ENABLED] = enabled }
    suspend fun setVisualizerStyle(style: String) = context.dataStore.edit { it[Keys.VISUALIZER_STYLE] = style }

    suspend fun setAutoScan(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_SCAN] = enabled }
    suspend fun setScanInternal(enabled: Boolean) = context.dataStore.edit { it[Keys.SCAN_INTERNAL] = enabled }
    suspend fun setScanExternal(enabled: Boolean) = context.dataStore.edit { it[Keys.SCAN_EXTERNAL] = enabled }
    suspend fun setIgnoreShortAudioSec(sec: Int) = context.dataStore.edit { it[Keys.IGNORE_SHORT_SEC] = sec }
    suspend fun setIgnoreSmallFilesKb(kb: Int) = context.dataStore.edit { it[Keys.IGNORE_SMALL_KB] = kb }
    suspend fun setExcludedFolders(folders: Set<String>) = context.dataStore.edit { it[Keys.EXCLUDED_FOLDERS] = folders }
    suspend fun setIncludedFolders(folders: Set<String>) = context.dataStore.edit { it[Keys.INCLUDED_FOLDERS] = folders }
    suspend fun setSongsGridView(grid: Boolean) = context.dataStore.edit { it[Keys.SONGS_GRID] = grid }

    suspend fun setLyricsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.LYRICS_ENABLED] = enabled }
    suspend fun setLyricsAutoScroll(enabled: Boolean) = context.dataStore.edit { it[Keys.LYRICS_AUTO_SCROLL] = enabled }
    suspend fun setLyricsHighlight(enabled: Boolean) = context.dataStore.edit { it[Keys.LYRICS_HIGHLIGHT] = enabled }
    suspend fun setLyricsFontSize(sp: Int) = context.dataStore.edit { it[Keys.LYRICS_FONT_SIZE] = sp }
    suspend fun setLyricsOffset(offsetMs: Long) = context.dataStore.edit { it[Keys.LYRICS_OFFSET] = offsetMs }
    suspend fun setLyricsFullScreen(full: Boolean) = context.dataStore.edit { it[Keys.LYRICS_FULLSCREEN] = full }

    suspend fun setShowPlaybackNotification(show: Boolean) = context.dataStore.edit { it[Keys.NOTIF_SHOW] = show }
    suspend fun setShowNotificationArtwork(show: Boolean) = context.dataStore.edit { it[Keys.NOTIF_ART] = show }
    suspend fun setShowLockScreenControls(show: Boolean) = context.dataStore.edit { it[Keys.NOTIF_LOCKSCREEN] = show }

    suspend fun setLanguageCode(code: String) = context.dataStore.edit { it[Keys.LANG_CODE] = code }
    suspend fun setHapticFeedback(enabled: Boolean) = context.dataStore.edit { it[Keys.HAPTIC] = enabled }
    suspend fun setKeepScreenAwake(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    suspend fun setStartupTab(tab: StartupTab) = context.dataStore.edit { it[Keys.STARTUP_TAB] = tab.name }

    suspend fun savePlaybackSession(songId: Long, positionMs: Long, queueIds: List<Long>) {
        context.dataStore.edit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POS_MS] = positionMs
            it[Keys.LAST_QUEUE_IDS] = queueIds.take(300).joinToString(",")
        }
    }

    suspend fun addSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.split("||")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(cleaned) + current.filterNot { it.equals(cleaned, ignoreCase = true) }).take(15)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("||")
        }
    }

    suspend fun clearSearchHistory() = context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }

    suspend fun resetAllSettings() = context.dataStore.edit { it.clear() }

    class MutablePreferencesBuilder(private val prefs: androidx.datastore.preferences.core.MutablePreferences) {
        fun clear() = prefs.clear()
    }
}

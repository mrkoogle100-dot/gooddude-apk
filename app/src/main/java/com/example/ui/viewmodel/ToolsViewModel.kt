package com.example.ui.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseWaveApp
import com.example.data.model.DuplicateGroup
import com.example.data.model.LyricLine
import com.example.data.model.LyricsDocument
import com.example.data.model.LyricsSource
import com.example.data.model.Song
import com.example.data.prefs.AppThemeId
import com.example.data.prefs.ArtworkShape
import com.example.data.prefs.CardStyle
import com.example.data.prefs.StartupTab
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LyricsUiState(
    val song: Song? = null,
    val document: LyricsDocument = LyricsDocument(-1L, emptyList(), LyricsSource.NONE),
    val isLoading: Boolean = false,
    val isEditing: Boolean = false,
    val isSyncMode: Boolean = false,
    val editorText: String = "",
    val syncLineIndex: Int = 0,
    val searchQuery: String = "",
    val statusMessage: String? = null,
)

data class DuplicateUiState(
    val isScanning: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val groups: List<DuplicateGroup> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val hasScanned: Boolean = false,
    val statusMessage: String? = null,
    val pendingDeleteIntent: PendingIntent? = null,
    val pendingLegacySongs: List<Song> = emptyList(),
) {
    val totalRecoverableBytes: Long
        get() = groups.sumOf { it.wastedBytes }

    val selectedBytes: Long
        get() = groups.flatMap { it.songs }.filter { it.id in selectedIds }.sumOf { it.sizeBytes }
}

class ToolsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PulseWaveApp).container
    private val lyricsLoader = container.lyricsLoader
    private val repo = container.musicRepository
    private val duplicateDetector = container.duplicateDetector
    private val backupManager = container.backupManager
    val settingsRepository = container.settingsRepository

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _duplicateState = MutableStateFlow(DuplicateUiState())
    val duplicateState: StateFlow<DuplicateUiState> = _duplicateState.asStateFlow()

    private val _settingsBanner = MutableStateFlow<String?>(null)
    val settingsBanner: StateFlow<String?> = _settingsBanner.asStateFlow()

    // --- LYRICS ---
    fun loadLyricsForSong(song: Song?) {
        if (song == null) {
            _lyricsState.value = LyricsUiState()
            return
        }
        viewModelScope.launch {
            _lyricsState.update { it.copy(song = song, isLoading = true, isEditing = false, isSyncMode = false) }
            val defaultOffset = settingsRepository.settings.first().lyricsDefaultOffsetMs
            val doc = lyricsLoader.loadLyricsForSong(song, defaultOffset)
            _lyricsState.update {
                it.copy(
                    song = song,
                    document = doc,
                    editorText = doc.rawText,
                    isLoading = false,
                    syncLineIndex = 0,
                )
            }
        }
    }

    fun toggleLyricsEditor(editing: Boolean) {
        _lyricsState.update {
            it.copy(
                isEditing = editing,
                isSyncMode = false,
                editorText = if (editing && it.editorText.isBlank()) it.document.rawText else it.editorText,
            )
        }
    }

    fun updateLyricsEditorText(text: String) {
        _lyricsState.update { it.copy(editorText = text) }
    }

    fun saveEditedLyrics() {
        val state = _lyricsState.value
        val song = state.song ?: return
        viewModelScope.launch {
            lyricsLoader.saveCustomLyrics(song.id, state.editorText, state.document.offsetMs)
            val updated = lyricsLoader.loadLyricsForSong(song, state.document.offsetMs)
            _lyricsState.update {
                it.copy(
                    document = updated,
                    isEditing = false,
                    statusMessage = "Lyrics saved locally.",
                )
            }
        }
    }

    fun toggleSyncMode(enabled: Boolean) {
        _lyricsState.update {
            it.copy(isSyncMode = enabled, isEditing = false, syncLineIndex = 0)
        }
    }

    fun stampCurrentLineTimestamp(positionMs: Long) {
        val state = _lyricsState.value
        val song = state.song ?: return
        val lines = state.document.lines.toMutableList()
        val idx = state.syncLineIndex
        if (idx !in lines.indices) return
        lines[idx] = LyricLine(timestampMs = positionMs, text = lines[idx].text)
        val newDoc = state.document.copy(lines = lines, source = LyricsSource.LOCAL_SAVED)
        val nextIdx = (idx + 1).coerceAtMost(lines.lastIndex)
        _lyricsState.update { it.copy(document = newDoc, syncLineIndex = nextIdx, editorText = newDoc.rawText) }
        viewModelScope.launch {
            lyricsLoader.saveCustomLyrics(song.id, newDoc.rawText, newDoc.offsetMs)
        }
    }

    fun selectSyncLine(index: Int) {
        _lyricsState.update { it.copy(syncLineIndex = index.coerceAtLeast(0)) }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        val state = _lyricsState.value
        val song = state.song ?: return
        val newOffset = (state.document.offsetMs + deltaMs).coerceIn(-10_000L, 10_000L)
        val updatedDoc = state.document.copy(offsetMs = newOffset)
        _lyricsState.update { it.copy(document = updatedDoc) }
        viewModelScope.launch {
            lyricsLoader.updateOffset(song.id, newOffset, updatedDoc.rawText)
        }
    }

    fun importLyricsFromFile(uri: Uri) {
        val song = _lyricsState.value.song ?: return
        viewModelScope.launch {
            val raw = lyricsLoader.importLyricsFromUri(uri)
            if (raw.isNullOrBlank()) {
                _lyricsState.update { it.copy(statusMessage = "Could not read lyrics from selected file.") }
                return@launch
            }
            lyricsLoader.saveCustomLyrics(song.id, raw, _lyricsState.value.document.offsetMs)
            val doc = lyricsLoader.loadLyricsForSong(song, _lyricsState.value.document.offsetMs)
            _lyricsState.update {
                it.copy(document = doc, editorText = doc.rawText, statusMessage = "Imported lyrics successfully.")
            }
        }
    }

    fun setLyricsSearchQuery(q: String) {
        _lyricsState.update { it.copy(searchQuery = q) }
    }

    fun clearLyricsStatus() {
        _lyricsState.update { it.copy(statusMessage = null) }
    }

    // --- DUPLICATE DETECTOR ---
    fun scanForDuplicates() {
        viewModelScope.launch {
            _duplicateState.update {
                it.copy(isScanning = true, progressCurrent = 0, progressTotal = 0, statusMessage = null)
            }
            val songs = repo.getAllSongsOnce()
            val groups = duplicateDetector.scanForDuplicates(songs) { cur, tot ->
                _duplicateState.update { it.copy(progressCurrent = cur, progressTotal = tot) }
            }
            _duplicateState.update {
                it.copy(
                    isScanning = false,
                    groups = groups,
                    selectedIds = emptySet(),
                    hasScanned = true,
                    statusMessage = if (groups.isEmpty()) "No exact duplicate audio files found." else null,
                )
            }
        }
    }

    fun toggleDuplicateSelection(songId: Long) {
        _duplicateState.update { state ->
            val next = if (songId in state.selectedIds) state.selectedIds - songId else state.selectedIds + songId
            state.copy(selectedIds = next)
        }
    }

    fun selectAllDuplicatesKeepFirst() {
        _duplicateState.update { state ->
            val allExtras = state.groups.flatMap { group -> group.songs.drop(1).map { it.id } }.toSet()
            state.copy(selectedIds = allExtras)
        }
    }

    fun clearDuplicateSelection() {
        _duplicateState.update { it.copy(selectedIds = emptySet()) }
    }

    fun requestDeleteSelectedDuplicates() {
        val state = _duplicateState.value
        val toDelete = state.groups.flatMap { it.songs }.filter { it.id in state.selectedIds }
        if (toDelete.isEmpty()) return

        val pending = duplicateDetector.createDeleteRequestPendingIntent(toDelete)
        if (pending != null) {
            _duplicateState.update { it.copy(pendingDeleteIntent = pending, pendingLegacySongs = toDelete) }
        } else {
            viewModelScope.launch {
                val deleted = duplicateDetector.deleteLegacySongs(toDelete)
                finishDeletionCleanup(toDelete.map { it.id }, deleted)
            }
        }
    }

    fun onMediaStoreDeleteResult(granted: Boolean) {
        val state = _duplicateState.value
        val targets = state.pendingLegacySongs
        _duplicateState.update { it.copy(pendingDeleteIntent = null, pendingLegacySongs = emptyList()) }
        if (!granted) {
            _duplicateState.update { it.copy(statusMessage = "Deletion cancelled by user.") }
            return
        }
        viewModelScope.launch {
            finishDeletionCleanup(targets.map { it.id }, targets.size)
        }
    }

    private suspend fun finishDeletionCleanup(deletedIds: List<Long>, deletedCount: Int) {
        repo.removeSongsFromDb(deletedIds)
        val updatedGroups = _duplicateState.value.groups.mapNotNull { group ->
            val remaining = group.songs.filterNot { it.id in deletedIds }
            if (remaining.size > 1) group.copy(songs = remaining) else null
        }
        _duplicateState.update {
            it.copy(
                groups = updatedGroups,
                selectedIds = emptySet(),
                statusMessage = "Removed $deletedCount duplicate file(s) safely.",
            )
        }
    }

    fun clearDuplicateStatus() {
        _duplicateState.update { it.copy(statusMessage = null) }
    }

    // --- SETTINGS & BACKUP ---
    fun setTheme(id: AppThemeId) = viewModelScope.launch { settingsRepository.setTheme(id) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setCustomAccent(argb: Long) = viewModelScope.launch { settingsRepository.setCustomAccent(argb) }
    fun setCustomBackground(argb: Long) = viewModelScope.launch { settingsRepository.setCustomBackground(argb) }
    fun setCardStyle(style: CardStyle) = viewModelScope.launch { settingsRepository.setCardStyle(style) }
    fun setCornerRadius(dp: Int) = viewModelScope.launch { settingsRepository.setCornerRadius(dp) }
    fun setFontScale(scale: Float) = viewModelScope.launch { settingsRepository.setFontScale(scale) }
    fun setArtworkShape(shape: ArtworkShape) = viewModelScope.launch { settingsRepository.setArtworkShape(shape) }
    fun setAnimatedUi(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAnimatedUi(enabled) }
    fun setDynamicArtworkColors(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDynamicArtworkColors(enabled) }
    fun setVinylSpinningMode(enabled: Boolean) = viewModelScope.launch { settingsRepository.setVinylSpinningMode(enabled) }

    fun setGapless(enabled: Boolean) = viewModelScope.launch { settingsRepository.setGapless(enabled) }
    fun setCrossfade(sec: Int) = viewModelScope.launch { settingsRepository.setCrossfadeSeconds(sec) }
    fun setResumeLast(enabled: Boolean) = viewModelScope.launch { settingsRepository.setResumeLastPlayback(enabled) }
    fun setRememberPos(enabled: Boolean) = viewModelScope.launch { settingsRepository.setRememberPosition(enabled) }
    fun setAudioFocus(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAudioFocus(enabled) }
    fun setPauseDisconnect(enabled: Boolean) = viewModelScope.launch { settingsRepository.setPauseOnDisconnect(enabled) }
    fun setResumeConnect(enabled: Boolean) = viewModelScope.launch { settingsRepository.setResumeOnConnect(enabled) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSkipSilence(enabled) }
    fun setSeekInterval(sec: Int) = viewModelScope.launch { settingsRepository.setSeekInterval(sec) }
    fun setVolumeNorm(enabled: Boolean) = viewModelScope.launch { settingsRepository.setVolumeNormalization(enabled) }

    fun setVisualizerEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setVisualizerEnabled(enabled) }
    fun setVisualizerStyle(style: String) = viewModelScope.launch { settingsRepository.setVisualizerStyle(style) }

    fun setAutoScan(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoScan(enabled) }
    fun setScanInternal(enabled: Boolean) = viewModelScope.launch { settingsRepository.setScanInternal(enabled) }
    fun setScanExternal(enabled: Boolean) = viewModelScope.launch { settingsRepository.setScanExternal(enabled) }
    fun setIgnoreShortSec(sec: Int) = viewModelScope.launch { settingsRepository.setIgnoreShortAudioSec(sec) }
    fun setIgnoreSmallKb(kb: Int) = viewModelScope.launch { settingsRepository.setIgnoreSmallFilesKb(kb) }
    fun toggleExcludedFolder(path: String) = viewModelScope.launch {
        val current = settingsRepository.settings.first().excludedFolders
        val updated = if (path in current) current - path else current + path
        settingsRepository.setExcludedFolders(updated)
    }

    fun setLyricsEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setLyricsEnabled(enabled) }
    fun setLyricsAutoScroll(enabled: Boolean) = viewModelScope.launch { settingsRepository.setLyricsAutoScroll(enabled) }
    fun setLyricsHighlight(enabled: Boolean) = viewModelScope.launch { settingsRepository.setLyricsHighlight(enabled) }
    fun setLyricsFontSize(sp: Int) = viewModelScope.launch { settingsRepository.setLyricsFontSize(sp) }
    fun setLyricsDefaultOffset(ms: Long) = viewModelScope.launch { settingsRepository.setLyricsOffset(ms) }

    fun setShowNotification(show: Boolean) = viewModelScope.launch { settingsRepository.setShowPlaybackNotification(show) }
    fun setShowNotificationArt(show: Boolean) = viewModelScope.launch { settingsRepository.setShowNotificationArtwork(show) }
    fun setShowLockScreen(show: Boolean) = viewModelScope.launch { settingsRepository.setShowLockScreenControls(show) }

    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHapticFeedback(enabled) }
    fun setKeepScreenAwake(enabled: Boolean) = viewModelScope.launch { settingsRepository.setKeepScreenAwake(enabled) }
    fun setStartupTab(tab: StartupTab) = viewModelScope.launch { settingsRepository.setStartupTab(tab) }
    fun setLanguageCode(code: String) = viewModelScope.launch { settingsRepository.setLanguageCode(code) }

    fun setSongsGridView(grid: Boolean) = viewModelScope.launch { settingsRepository.setSongsGridView(grid) }

    fun exportLibraryBackup(uri: Uri) {
        viewModelScope.launch {
            val songs = repo.getAllSongsOnce()
            val pls = repo.playlists.first()
            val ok = backupManager.exportBackupToUri(uri, songs, pls)
            _settingsBanner.value = if (ok) "Library backup exported successfully." else "Backup export failed."
        }
    }

    fun restoreLibraryBackup(uri: Uri) {
        viewModelScope.launch {
            val (favs, pls) = repo.restoreBackup(uri)
            _settingsBanner.value = "Restored $favs favorite(s) and $pls playlist(s)."
        }
    }

    fun clearCache() {
        runCatching { getApplication<Application>().cacheDir.deleteRecursively() }
        _settingsBanner.value = "Artwork and temporary cache cleared."
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAllSettings()
            _settingsBanner.value = "All settings restored to defaults."
        }
    }

    fun clearSettingsBanner() { _settingsBanner.value = null }
}

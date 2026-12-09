package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseWaveApp
import com.example.data.model.Song
import com.example.player.EqualizerUiState
import com.example.player.PlaybackUiState
import com.example.util.extractArtworkPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PulseWaveApp).container
    private val playbackManager = container.playbackManager
    private val eqController = container.equalizerController
    private val settingsRepo = container.settingsRepository

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.uiState
    val equalizerState: StateFlow<EqualizerUiState> = eqController.state

    private val _dynamicColors = MutableStateFlow<Pair<Color, Color>?>(null)
    val dynamicColors: StateFlow<Pair<Color, Color>?> = _dynamicColors.asStateFlow()

    init {
        viewModelScope.launch {
            playbackState
                .distinctUntilChangedBy { it.currentSong?.id }
                .collect { state ->
                    val song = state.currentSong
                    if (song != null) {
                        _dynamicColors.value = extractArtworkPalette(getApplication(), song)
                    } else {
                        _dynamicColors.value = null
                    }
                }
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) = playbackManager.playSongs(songs, startIndex)
    fun playSong(song: Song) = playbackManager.playSong(song)
    fun togglePlayPause() = playbackManager.togglePlayPause()
    fun skipNext() = playbackManager.skipNext()
    fun skipPrevious() = playbackManager.skipPrevious()
    fun seekTo(ms: Long) = playbackManager.seekTo(ms)
    fun seekForward() = playbackManager.seekForward()
    fun seekBackward() = playbackManager.seekBackward()
    fun setPlaybackSpeed(speed: Float) = playbackManager.setPlaybackSpeed(speed)
    fun toggleShuffle() = playbackManager.toggleShuffle()
    fun cycleRepeatMode() = playbackManager.cycleRepeatMode()
    fun playNext(songs: List<Song>) = playbackManager.playNext(songs)
    fun addToQueue(songs: List<Song>) = playbackManager.addToQueue(songs)
    fun moveQueueItem(from: Int, to: Int) = playbackManager.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playbackManager.removeQueueItem(index)
    fun clearQueue() = playbackManager.clearQueue()
    fun shuffleQueue() = playbackManager.shuffleQueue()
    fun jumpToQueueIndex(index: Int) = playbackManager.jumpToQueueIndex(index)
    fun startSleepTimer(minutes: Int, fadeOut: Boolean) = playbackManager.startSleepTimer(minutes, fadeOut)
    fun startSleepTimerAtClock(hour: Int, minute: Int, fadeOut: Boolean) =
        playbackManager.startSleepTimerAtClock(hour, minute, fadeOut)
    fun cancelSleepTimer() = playbackManager.cancelSleepTimer()
    fun dismissError() = playbackManager.dismissError()

    // Equalizer controls
    fun setEqEnabled(enabled: Boolean) {
        eqController.setEnabled(enabled)
        viewModelScope.launch { settingsRepo.setEqEnabled(enabled) }
    }

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) {
        eqController.setBandLevel(bandIndex, levelMb)
        val state = eqController.state.value
        viewModelScope.launch { settingsRepo.setEqPresetAndBands(state.selectedPreset, state.bandLevelsMb) }
    }

    fun applyEqPreset(presetName: String) {
        val bands = eqController.applyPreset(presetName)
        viewModelScope.launch { settingsRepo.setEqPresetAndBands(presetName, bands) }
    }

    fun setBassBoost(strength: Int) {
        eqController.setBassBoost(strength)
        viewModelScope.launch { settingsRepo.setBassBoost(strength) }
    }

    fun setVirtualizer(strength: Int) {
        eqController.setVirtualizer(strength)
        viewModelScope.launch { settingsRepo.setVirtualizer(strength) }
    }

    fun setLoudnessGain(gainMb: Int) {
        eqController.setLoudnessGain(gainMb)
        viewModelScope.launch { settingsRepo.setLoudnessGain(gainMb) }
    }

    fun setAudioBalance(balance: Float) {
        container.balanceAudioProcessor.balance = balance
        eqController.setBalance(balance)
        viewModelScope.launch { settingsRepo.setAudioBalance(balance) }
    }
}

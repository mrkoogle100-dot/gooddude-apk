package com.example.player

import android.content.ComponentName
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.Song
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MusicRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerTargetLabel: String? = null,
    val sleepTimerFadeOut: Boolean = true,
    val errorMessage: String? = null,
    val isConnected: Boolean = false,
)

@OptIn(UnstableApi::class)
class PlaybackManager(
    private val context: Context,
    private val musicRepository: MusicRepository,
    private val settingsRepository: SettingsRepository,
    val equalizerController: EqualizerController,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sessionRestored = false
    private var lastRecordedSongId: Long = -1L
    private var songMapById: Map<Long, Song> = emptyMap()

    init {
        // Keep a live lookup map so favorite/metadata updates reflect on currentSong/queue immediately
        scope.launch {
            musicRepository.allSongs.collect { songs ->
                songMapById = songs.associateBy { it.id }
                _uiState.update { state ->
                    val refreshedQueue = state.queue.map { old -> songMapById[old.id] ?: old }
                    val refreshedCurrent = state.currentSong?.let { songMapById[it.id] ?: it }
                    state.copy(queue = refreshedQueue, currentSong = refreshedCurrent)
                }
            }
        }
        connect()
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                attachControllerListener(ctrl)
                _uiState.update { it.copy(isConnected = true) }
                scope.launch {
                    val settings = settingsRepository.settings.first()
                    ctrl.setPlaybackSpeed(settings.playbackSpeed)
                    ctrl.shuffleModeEnabled = settings.shuffleEnabled
                    ctrl.repeatMode = settings.repeatMode
                    _uiState.update {
                        it.copy(
                            playbackSpeed = settings.playbackSpeed,
                            shuffleEnabled = settings.shuffleEnabled,
                            repeatMode = settings.repeatMode,
                        )
                    }
                    syncFromController(ctrl)
                    if (!sessionRestored && ctrl.mediaItemCount == 0 && settings.resumeLastPlayback) {
                        restoreLastSession()
                    }
                }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun attachControllerListener(ctrl: MediaController) {
        ctrl.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startPositionTicker()
                } else {
                    stopPositionTicker()
                    saveSessionSnapshot()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromController(ctrl)
                val songId = mediaItem?.mediaId?.toLongOrNull() ?: -1L
                if (songId != -1L && songId != lastRecordedSongId) {
                    lastRecordedSongId = songId
                    scope.launch { musicRepository.recordPlay(songId) }
                }
                saveSessionSnapshot()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(ctrl)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val title = _uiState.value.currentSong?.title ?: "Audio file"
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        errorMessage = "Could not play \"$title\". The file may be missing or unsupported.",
                    )
                }
                if (ctrl.hasNextMediaItem()) {
                    ctrl.seekToNextMediaItem()
                    ctrl.prepare()
                }
            }
        })
    }

    private fun syncFromController(ctrl: MediaController) {
        val count = ctrl.mediaItemCount
        val currentIdx = if (count > 0) ctrl.currentMediaItemIndex.coerceIn(0, count - 1) else -1
        val queueSongs = buildList {
            for (i in 0 until count) {
                val id = ctrl.getMediaItemAt(i).mediaId.toLongOrNull()
                val found = id?.let { songMapById[it] } ?: _uiState.value.queue.firstOrNull { it.id == id }
                if (found != null) add(found)
            }
        }
        val currentSong = if (currentIdx in queueSongs.indices) queueSongs[currentIdx] else null
        val dur = ctrl.duration.takeIf { it > 0L } ?: currentSong?.durationMs ?: 0L
        _uiState.update {
            it.copy(
                queue = queueSongs,
                currentIndex = currentIdx,
                currentSong = currentSong,
                isPlaying = ctrl.isPlaying,
                positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
            )
        }
        if (ctrl.isPlaying) startPositionTicker()
    }

    suspend fun restoreLastSession() {
        if (sessionRestored) return
        sessionRestored = true
        val ctrl = controller ?: return
        val settings = settingsRepository.settings.first()
        val allSongs = musicRepository.getAllSongsOnce()
        if (allSongs.isEmpty()) return

        val byId = allSongs.associateBy { it.id }
        val restoredQueue = settings.lastQueueIds.mapNotNull { byId[it] }.ifEmpty {
            listOfNotNull(byId[settings.lastSongId])
        }
        if (restoredQueue.isEmpty()) return

        val startIdx = restoredQueue.indexOfFirst { it.id == settings.lastSongId }.coerceAtLeast(0)
        val pos = if (settings.rememberPosition) settings.lastPositionMs.coerceAtLeast(0L) else 0L
        _uiState.update {
            it.copy(
                queue = restoredQueue,
                currentIndex = startIdx,
                currentSong = restoredQueue[startIdx],
                positionMs = pos,
                durationMs = restoredQueue[startIdx].durationMs,
            )
        }
        ctrl.setMediaItems(restoredQueue.map { it.toMediaItem() }, startIdx, pos)
        ctrl.prepare()
        ctrl.pause()
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, songs.lastIndex)
        val ctrl = controller
        _uiState.update {
            it.copy(
                queue = songs,
                currentIndex = safeIdx,
                currentSong = songs[safeIdx],
                errorMessage = null,
            )
        }
        if (ctrl != null) {
            ctrl.volume = 1f
            ctrl.setMediaItems(songs.map { it.toMediaItem() }, safeIdx, 0L)
            ctrl.prepare()
            ctrl.play()
        } else {
            connect()
        }
        val targetId = songs[safeIdx].id
        if (targetId != lastRecordedSongId) {
            lastRecordedSongId = targetId
            scope.launch { musicRepository.recordPlay(targetId) }
        }
        saveSessionSnapshot()
    }

    fun playSong(song: Song) = playSongs(listOf(song), 0)

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.playbackState == Player.STATE_IDLE && ctrl.mediaItemCount > 0) {
                ctrl.prepare()
            }
            ctrl.volume = 1f
            ctrl.play()
        }
    }

    fun skipNext() {
        val ctrl = controller ?: return
        if (ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
            ctrl.play()
        } else if (ctrl.mediaItemCount > 0) {
            ctrl.seekToDefaultPosition(0)
            ctrl.play()
        }
    }

    fun skipPrevious() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3000L) {
            ctrl.seekTo(0L)
        } else if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
            ctrl.play()
        } else {
            ctrl.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = controller ?: return
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(0L))
        ctrl.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun seekForward() {
        scope.launch {
            val sec = settingsRepository.settings.first().seekIntervalSeconds
            seekTo(_uiState.value.positionMs + sec * 1000L)
        }
    }

    fun seekBackward() {
        scope.launch {
            val sec = settingsRepository.settings.first().seekIntervalSeconds
            seekTo(_uiState.value.positionMs - sec * 1000L)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        controller?.setPlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        scope.launch { settingsRepository.setPlaybackSpeed(clamped) }
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        controller?.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
        scope.launch { settingsRepository.setShuffle(next) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller?.repeatMode = next
        _uiState.update { it.copy(repeatMode = next) }
        scope.launch { settingsRepository.setRepeatMode(next) }
    }

    fun playNext(songs: List<Song>) {
        if (songs.isEmpty()) return
        val ctrl = controller ?: return
        if (ctrl.mediaItemCount == 0) {
            playSongs(songs, 0)
            return
        }
        val insertIdx = (ctrl.currentMediaItemIndex + 1).coerceAtMost(ctrl.mediaItemCount)
        ctrl.addMediaItems(insertIdx, songs.map { it.toMediaItem() })
        val updatedQueue = _uiState.value.queue.toMutableList().apply {
            addAll(insertIdx.coerceAtMost(size), songs)
        }
        _uiState.update { it.copy(queue = updatedQueue) }
        saveSessionSnapshot()
    }

    fun addToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        val ctrl = controller ?: return
        if (ctrl.mediaItemCount == 0) {
            playSongs(songs, 0)
            return
        }
        ctrl.addMediaItems(songs.map { it.toMediaItem() })
        _uiState.update { it.copy(queue = it.queue + songs) }
        saveSessionSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val ctrl = controller ?: return
        val queue = _uiState.value.queue
        if (fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) return
        ctrl.moveMediaItem(fromIndex, toIndex)
        val mutable = queue.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        _uiState.update { it.copy(queue = mutable, currentIndex = ctrl.currentMediaItemIndex) }
        saveSessionSnapshot()
    }

    fun removeQueueItem(index: Int) {
        val ctrl = controller ?: return
        val queue = _uiState.value.queue
        if (index !in queue.indices) return
        ctrl.removeMediaItem(index)
        val mutable = queue.toMutableList().apply { removeAt(index) }
        _uiState.update {
            it.copy(
                queue = mutable,
                currentIndex = if (mutable.isEmpty()) -1 else ctrl.currentMediaItemIndex,
                currentSong = if (mutable.isEmpty()) null else mutable.getOrNull(ctrl.currentMediaItemIndex),
            )
        }
        saveSessionSnapshot()
    }

    fun clearQueue() {
        controller?.clearMediaItems()
        _uiState.update {
            it.copy(queue = emptyList(), currentIndex = -1, currentSong = null, isPlaying = false, positionMs = 0L, durationMs = 0L)
        }
        saveSessionSnapshot()
    }

    fun shuffleQueue() {
        val state = _uiState.value
        if (state.queue.size <= 1) return
        val current = state.currentSong
        val remaining = state.queue.filter { it.id != current?.id }.shuffled()
        val newQueue = if (current != null) listOf(current) + remaining else remaining
        val ctrl = controller ?: return
        val currentPos = ctrl.currentPosition
        val wasPlaying = ctrl.isPlaying
        ctrl.setMediaItems(newQueue.map { it.toMediaItem() }, 0, currentPos)
        ctrl.prepare()
        if (wasPlaying) ctrl.play()
        _uiState.update { it.copy(queue = newQueue, currentIndex = 0) }
        saveSessionSnapshot()
    }

    fun jumpToQueueIndex(index: Int) {
        val ctrl = controller ?: return
        if (index !in 0 until ctrl.mediaItemCount) return
        ctrl.seekToDefaultPosition(index)
        ctrl.play()
    }

    fun startSleepTimer(minutes: Int, fadeOut: Boolean) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val durationMs = minutes * 60_000L
        launchSleepCountdown(durationMs, null, fadeOut)
    }

    fun startSleepTimerAtClock(hourOfDay: Int, minute: Int, fadeOut: Boolean) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val diffMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(1000L)
        val label = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
        launchSleepCountdown(diffMs, label, fadeOut)
    }

    private fun launchSleepCountdown(durationMs: Long, targetLabel: String?, fadeOut: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = scope.launch {
            var remaining = durationMs
            _uiState.update {
                it.copy(
                    sleepTimerRemainingMs = remaining,
                    sleepTimerTargetLabel = targetLabel,
                    sleepTimerFadeOut = fadeOut,
                )
            }
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                if (fadeOut && remaining in 1L..15_000L) {
                    controller?.volume = (remaining / 15_000f).coerceIn(0.05f, 1f)
                }
                _uiState.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            if (remaining <= 0L) {
                controller?.pause()
                controller?.volume = 1f
                _uiState.update {
                    it.copy(sleepTimerRemainingMs = null, sleepTimerTargetLabel = null)
                }
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        controller?.volume = 1f
        _uiState.update { it.copy(sleepTimerRemainingMs = null, sleepTimerTargetLabel = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            var ticks = 0
            while (isActive) {
                val ctrl = controller
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
                    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }

                    // Handle optional crossfade volume curve near end of track
                    val crossfadeSec = settingsRepository.settings.first().crossfadeSeconds
                    if (crossfadeSec > 0 && _uiState.value.sleepTimerRemainingMs == null && dur > crossfadeSec * 2000L) {
                        val fadeMs = crossfadeSec * 1000L
                        val rem = dur - pos
                        val targetVol = when {
                            pos < fadeMs -> (pos.toFloat() / fadeMs).coerceIn(0.1f, 1f)
                            rem < fadeMs -> (rem.toFloat() / fadeMs).coerceIn(0.1f, 1f)
                            else -> 1f
                        }
                        ctrl.volume = targetVol
                    }

                    ticks++
                    if (ticks % 25 == 0) {
                        saveSessionSnapshot()
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun saveSessionSnapshot() {
        val state = _uiState.value
        val currentId = state.currentSong?.id ?: return
        val queueIds = state.queue.map { it.id }
        scope.launch {
            settingsRepository.savePlaybackSession(currentId, state.positionMs, queueIds)
        }
    }

    fun release() {
        stopPositionTicker()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}

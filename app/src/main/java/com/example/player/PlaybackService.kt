package com.example.player

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.example.MainActivity
import com.example.PulseWaveApp
import com.example.data.model.Song
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@UnstableApi
class PlaybackService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var exoPlayer: ExoPlayer
    private var resumeOnHeadsetConnect = false

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_HEADSET_PLUG) {
                val state = intent.getIntExtra("state", -1)
                if (state == 1 && resumeOnHeadsetConnect && ::exoPlayer.isInitialized) {
                    if (!exoPlayer.isPlaying && exoPlayer.mediaItemCount > 0) {
                        exoPlayer.play()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as PulseWaveApp
        val container = app.container

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(container.balanceAudioProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                serviceScope.launch {
                    val settings = container.settingsRepository.settings.first()
                    container.equalizerController.attachToSession(
                        audioSessionId = audioSessionId,
                        savedEnabled = settings.eqEnabled,
                        savedPreset = settings.eqPreset,
                        savedBandLevels = settings.eqBandLevels,
                        savedBassBoost = settings.bassBoostStrength,
                        savedVirtualizer = settings.virtualizerStrength,
                        savedLoudnessMb = settings.loudnessGainMb,
                        savedBalance = settings.audioBalance,
                    )
                }
            }
        })

        // Observe live audio/playback settings
        serviceScope.launch {
            container.settingsRepository.settings.collect { settings ->
                exoPlayer.skipSilenceEnabled = settings.skipSilence
                exoPlayer.setHandleAudioBecomingNoisy(settings.pauseOnHeadphoneDisconnect)
                exoPlayer.setAudioAttributes(audioAttributes, settings.audioFocusEnabled)
                container.balanceAudioProcessor.balance = settings.audioBalance
                container.equalizerController.setBalance(settings.audioBalance)
                resumeOnHeadsetConnect = settings.resumeOnHeadphoneConnect
            }
        }

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1001,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, exoPlayer, LibraryCallback())
            .setSessionActivity(pendingIntent)
            .build()

        val filter = IntentFilter(Intent.ACTION_HEADSET_PLUG)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(headsetReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(headsetReceiver, filter)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(headsetReceiver) }
        val container = (application as PulseWaveApp).container
        container.equalizerController.releaseEffects()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId("root")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("PulseWave Library")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .build(),
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            val container = (application as PulseWaveApp).container
            serviceScope.launch(Dispatchers.IO) {
                val songs = container.musicRepository.getAllSongsOnce()
                val items = when (parentId) {
                    "root" -> listOf(
                        browsableItem("songs", "All Songs (${songs.size})"),
                        browsableItem("favorites", "Favorites"),
                    )
                    "songs" -> songs.drop(page * pageSize).take(pageSize).map { it.toMediaItem() }
                    "favorites" -> songs.filter { it.isFavorite }.drop(page * pageSize).take(pageSize).map { it.toMediaItem() }
                    else -> emptyList()
                }
                future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
            }
            return future
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            val container = (application as PulseWaveApp).container
            serviceScope.launch(Dispatchers.IO) {
                val settings = container.settingsRepository.settings.first()
                val songsById = container.musicRepository.getAllSongsOnce().associateBy { it.id }
                val queueSongs = settings.lastQueueIds.mapNotNull { songsById[it] }
                val targetList = if (queueSongs.isNotEmpty()) queueSongs else listOfNotNull(songsById[settings.lastSongId])
                if (targetList.isEmpty()) {
                    future.set(MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L))
                } else {
                    val startIndex = targetList.indexOfFirst { it.id == settings.lastSongId }.coerceAtLeast(0)
                    val items = targetList.map { it.toMediaItem() }
                    future.set(
                        MediaSession.MediaItemsWithStartPosition(
                            items,
                            startIndex,
                            if (settings.rememberPosition) settings.lastPositionMs else 0L,
                        ),
                    )
                }
            }
            return future
        }
    }

    private fun browsableItem(id: String, title: String): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS)
                    .build(),
            )
            .build()
    }
}

fun Song.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putLong("song_id", id)
        putLong("album_id", albumId)
    }
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(Uri.parse(contentUri))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setGenre(genre)
                .setTrackNumber(trackNumber)
                .setArtworkUri(Uri.parse(albumArtUri))
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setExtras(extras)
                .build(),
        )
        .build()
}

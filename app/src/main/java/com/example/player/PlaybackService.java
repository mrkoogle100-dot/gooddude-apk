package com.example.player;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import androidx.media3.session.LibraryResult;
import androidx.media3.session.MediaLibraryService;
import androidx.media3.session.MediaSession;

import com.example.AnniePlayerApp;
import com.example.MainActivity;
import com.example.data.model.Song;
import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.UserSettings;
import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.List;

@OptIn(markerClass = UnstableApi.class)
public class PlaybackService extends MediaLibraryService {

    private MediaLibrarySession mediaLibrarySession;
    private ExoPlayer player;
    private ChannelBalanceAudioProcessor channelBalanceProcessor;
    private BroadcastReceiver headsetReceiver;
    private volatile boolean initialHeadsetBroadcastSkipped = false;

    @Override
    public void onCreate() {
        super.onCreate();
        AnniePlayerApp app = (AnniePlayerApp) getApplication();
        SettingsRepository settingsRepo = app.container.settingsRepository;
        EqualizerController eqController = app.container.equalizerController;
        UserSettings settings = settingsRepo.getCurrentSettings();

        channelBalanceProcessor = new ChannelBalanceAudioProcessor();
        channelBalanceProcessor.setBalance(settings.audioBalance);
        eqController.setBalanceProcessor(channelBalanceProcessor);

        DefaultRenderersFactory renderersFactory = new DefaultRenderersFactory(this) {
            @Nullable
            @Override
            protected AudioSink buildAudioSink(
                    @NonNull Context context,
                    boolean enableFloatOutput,
                    boolean enableAudioTrackPlaybackParams
            ) {
                return new DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .setAudioProcessors(new AudioProcessor[]{channelBalanceProcessor})
                        .build();
            }
        };

        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build();

        player = new ExoPlayer.Builder(this, renderersFactory)
                .setAudioAttributes(audioAttributes, settings.audioFocusEnabled)
                .setHandleAudioBecomingNoisy(settings.pauseOnHeadphoneDisconnect)
                .setSkipSilenceEnabled(settings.skipSilence)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .build();

        player.setPlaybackParameters(new PlaybackParameters(settings.playbackSpeed));
        player.setPauseAtEndOfMediaItems(false);

        player.addListener(new Player.Listener() {
            @Override
            public void onAudioSessionIdChanged(int audioSessionId) {
                eqController.attachToAudioSession(audioSessionId);
            }
        });
        if (player.getAudioSessionId() != C.AUDIO_SESSION_ID_UNSET) {
            eqController.attachToAudioSession(player.getAudioSessionId());
        }

        Intent launchIntent = new Intent(this, MainActivity.class);
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent sessionActivity = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        MediaLibrarySession.Callback callback = new MediaLibrarySession.Callback() {
            @NonNull
            @Override
            public ListenableFuture<LibraryResult<MediaItem>> onGetLibraryRoot(
                    @NonNull MediaLibrarySession session,
                    @NonNull MediaSession.ControllerInfo browser,
                    @Nullable LibraryParams params
            ) {
                MediaItem root = new MediaItem.Builder()
                        .setMediaId("annieplayer_root")
                        .setMediaMetadata(new MediaMetadata.Builder()
                                .setTitle("AnniePlayer Library")
                                .setIsBrowsable(true)
                                .setIsPlayable(false)
                                .build())
                        .build();
                return Futures.immediateFuture(LibraryResult.ofItem(root, params));
            }

            @NonNull
            @Override
            public ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> onGetChildren(
                    @NonNull MediaLibrarySession session,
                    @NonNull MediaSession.ControllerInfo browser,
                    @NonNull String parentId,
                    int page,
                    int pageSize,
                    @Nullable LibraryParams params
            ) {
                return Futures.immediateFuture(LibraryResult.ofItemList(ImmutableList.of(), params));
            }

            @NonNull
            @Override
            public ListenableFuture<List<MediaItem>> onAddMediaItems(
                    @NonNull MediaSession mediaSession,
                    @NonNull MediaSession.ControllerInfo controller,
                    @NonNull List<MediaItem> mediaItems
            ) {
                return Futures.immediateFuture(mediaItems);
            }

            @NonNull
            @Override
            public ListenableFuture<MediaSession.MediaItemsWithStartPosition> onPlaybackResumption(
                    @NonNull MediaSession mediaSession,
                    @NonNull MediaSession.ControllerInfo controller
            ) {
                return Futures.immediateFailedFuture(new UnsupportedOperationException("No saved resumption state"));
            }
        };

        mediaLibrarySession = new MediaLibrarySession.Builder(this, player, callback)
                .setSessionActivity(sessionActivity)
                .build();

        registerHeadsetReceiver(settingsRepo);
    }

    private void registerHeadsetReceiver(@NonNull SettingsRepository settingsRepo) {
        headsetReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null) return;
                String action = intent.getAction();
                UserSettings current = settingsRepo.getCurrentSettings();
                if (Intent.ACTION_HEADSET_PLUG.equals(action)) {
                    if (!initialHeadsetBroadcastSkipped) {
                        initialHeadsetBroadcastSkipped = true;
                        return;
                    }
                    int state = intent.getIntExtra("state", -1);
                    if (state == 0 && current.pauseOnHeadphoneDisconnect && player != null && player.isPlaying()) {
                        player.pause();
                    } else if (state == 1 && current.resumeOnHeadphoneConnect && player != null && !player.isPlaying() && player.getMediaItemCount() > 0) {
                        player.play();
                    }
                } else if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(action)) {
                    if (current.pauseOnHeadphoneDisconnect && player != null && player.isPlaying()) {
                        player.pause();
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_HEADSET_PLUG);
        filter.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        registerReceiver(headsetReceiver, filter);
    }

    @Nullable
    @Override
    public MediaLibrarySession onGetSession(@NonNull MediaSession.ControllerInfo controllerInfo) {
        return mediaLibrarySession;
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        if (player == null || !player.getPlayWhenReady() || player.getMediaItemCount() == 0) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        if (headsetReceiver != null) {
            try {
                unregisterReceiver(headsetReceiver);
            } catch (Throwable ignored) {
            }
            headsetReceiver = null;
        }
        AnniePlayerApp app = (AnniePlayerApp) getApplication();
        if (app != null && app.container != null) {
            app.container.equalizerController.release();
        }
        if (mediaLibrarySession != null) {
            mediaLibrarySession.release();
            mediaLibrarySession = null;
        }
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }

    @NonNull
    public static MediaItem songToMediaItem(@NonNull Song song, boolean includeArtwork) {
        Bundle extras = new Bundle();
        extras.putLong("songId", song.id);
        extras.putString("albumArtUri", song.albumArtUri);
        extras.putString("filePath", song.filePath);

        MediaMetadata.Builder metaBuilder = new MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .setGenre(song.genre)
                .setTrackNumber(song.trackNumber > 0 ? song.trackNumber : null)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setExtras(extras);
        if (includeArtwork && !song.albumArtUri.trim().isEmpty()) {
            metaBuilder.setArtworkUri(Uri.parse(song.albumArtUri));
        }

        return new MediaItem.Builder()
                .setMediaId(String.valueOf(song.id))
                .setUri(Uri.parse(song.contentUri))
                .setMediaMetadata(metaBuilder.build())
                .build();
    }
}

package com.example.ui.fragment;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.Player;

import com.example.R;
import com.example.data.model.LyricLine;
import com.example.data.model.LyricsDocument;
import com.example.data.model.Song;
import com.example.data.model.VisualizerStyle;
import com.example.data.prefs.ArtworkShape;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentNowPlayingBinding;
import com.example.player.PlaybackManager;
import com.example.ui.AppNavigator;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;
import com.google.android.material.slider.Slider;

import java.util.Locale;

public class NowPlayingFragment extends Fragment {

    private FragmentNowPlayingBinding binding;
    private PlayerViewModel playerViewModel;
    private LibraryViewModel libraryViewModel;

    private boolean isDraggingSlider = false;
    private ObjectAnimator vinylAnimator;
    private Song currentSong;
    private LyricsDocument currentLyricsDoc;
    private UserSettings currentSettings = new UserSettings();
    private long lastLoadedArtworkSongId = Long.MIN_VALUE;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNowPlayingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.npBtnCollapse.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });
        binding.npBtnMore.setOnClickListener(v -> {
            if (currentSong != null && nav != null) nav.openSongOptions(currentSong);
        });
        binding.npBtnFavorite.setOnClickListener(v -> {
            if (currentSong != null) libraryViewModel.toggleFavorite(currentSong);
        });

        binding.npBtnPlayPause.setOnClickListener(v -> playerViewModel.togglePlayPause());
        binding.npBtnNext.setOnClickListener(v -> playerViewModel.next());
        binding.npBtnPrev.setOnClickListener(v -> playerViewModel.previous());
        binding.npBtnShuffle.setOnClickListener(v -> playerViewModel.toggleShuffle());
        binding.npBtnRepeat.setOnClickListener(v -> playerViewModel.cycleRepeat());

        binding.npBtnEq.setOnClickListener(v -> { if (nav != null) nav.openEqualizer(); });
        binding.npBtnLyrics.setOnClickListener(v -> { if (nav != null) nav.openLyrics(); });
        binding.npLyricsPreviewCard.setOnClickListener(v -> { if (nav != null) nav.openLyrics(); });
        binding.npBtnQueue.setOnClickListener(v -> { if (nav != null) nav.openQueue(); });
        binding.npBtnSleep.setOnClickListener(v -> { if (nav != null) nav.openSleepTimer(); });
        binding.npBtnShare.setOnClickListener(v -> {
            if (currentSong != null) Formatters.shareAudioSong(requireContext(), currentSong);
        });
        binding.npChipSpeed.setOnClickListener(this::showSpeedMenu);

        binding.npSeekSlider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                isDraggingSlider = true;
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                isDraggingSlider = false;
                playerViewModel.seekTo((long) slider.getValue());
            }
        });
        binding.npSeekSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                binding.npTimeCurrent.setText(Formatters.formatDuration((long) value));
            }
        });

        GestureDetector swipeDetector = new GestureDetector(requireContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) > 90 && Math.abs(velocityX) > 200) {
                    if (dx < 0) playerViewModel.next();
                    else playerViewModel.previous();
                    return true;
                }
                return false;
            }
        });
        binding.npArtworkCard.setOnTouchListener((v, event) -> {
            swipeDetector.onTouchEvent(event);
            return true;
        });

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            currentSettings = settings;
            applySettings(settings);
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), this::bindPlaybackState);
        playerViewModel.getTechnicalInfo().observe(getViewLifecycleOwner(), info -> {
            if (info == null) return;
            StringBuilder sb = new StringBuilder(info.codec);
            if (info.bitrateKbps != null) sb.append(" · ").append(info.bitrateKbps).append(" kbps");
            if (info.sampleRateHz != null) sb.append(" · ").append(info.sampleRateHz / 1000).append(" kHz");
            binding.npTechBadge.setText(sb.toString());
        });

        playerViewModel.getLyricsDocument().observe(getViewLifecycleOwner(), doc -> {
            currentLyricsDoc = doc;
            PlaybackManager.PlaybackUiState st = playerViewModel.getPlaybackState().getValue();
            updateLyricsPreview(st != null ? st.positionMs : 0L);
        });

        playerViewModel.getDynamicPalette().observe(getViewLifecycleOwner(), pal -> {
            if (currentSettings.dynamicArtworkColors && pal != null && pal.length >= 2) {
                int bg = ThemeHelper.resolveBackgroundColor(currentSettings);
                int topColor = ThemeHelper.darkenForSurface(pal[0], 0.20f);
                int midColor = ThemeHelper.darkenForSurface(pal[0], 0.65f);
                GradientDrawable gd = ThemeHelper.createThreeStopVerticalGradient(topColor, midColor, bg);
                binding.npVisualizer.setColors(pal[1], currentSettings.getActiveSecondaryColor());
                binding.nowPlayingRoot.setBackground(gd);
                binding.npLyricsPreviewCard.setCardBackgroundColor(ThemeHelper.darkenForSurface(pal[1], 0.42f));
            } else {
                binding.nowPlayingRoot.setBackgroundColor(ThemeHelper.resolveBackgroundColor(currentSettings));
                binding.npVisualizer.setColors(currentSettings.getActiveAccentColor(), currentSettings.getActiveSecondaryColor());
                binding.npLyricsPreviewCard.setCardBackgroundColor(0xFF242424);
            }
        });
    }

    private void applySettings(@NonNull UserSettings s) {
        float density = getResources().getDisplayMetrics().density;
        if (s.vinylSpinningMode || s.artworkShape == ArtworkShape.CIRCLE) {
            binding.npArtworkCard.setRadius(146f * density);
        } else if (s.artworkShape == ArtworkShape.SHARP) {
            binding.npArtworkCard.setRadius(4f * density);
        } else {
            binding.npArtworkCard.setRadius(10f * density);
        }

        binding.npVisualizer.setVisibility(s.visualizerEnabled ? View.VISIBLE : View.INVISIBLE);
        try {
            binding.npVisualizer.setVisualizerStyle(VisualizerStyle.valueOf(s.visualizerStyle));
        } catch (Throwable ignored) {
            binding.npVisualizer.setVisualizerStyle(VisualizerStyle.WAVEFORM);
        }
        binding.npVisualizer.setColors(s.getActiveAccentColor(), s.getActiveSecondaryColor());
        binding.npTitle.setTextColor(ThemeHelper.resolveTextPrimary(s));
        binding.npArtist.setTextColor(ThemeHelper.resolveTextSecondary(s));
        binding.npAlbumTop.setTextColor(ThemeHelper.resolveTextPrimary(s));
        updateVinylSpinState();
    }

    private void bindPlaybackState(@Nullable PlaybackManager.PlaybackUiState st) {
        if (st == null) return;
        currentSong = st.currentSong;

        if (currentSong != null) {
            binding.npTitle.setText(currentSong.title);
            binding.npArtist.setText(currentSong.artist);
            binding.npAlbumTop.setText(currentSong.album);
            if (lastLoadedArtworkSongId != currentSong.id) {
                lastLoadedArtworkSongId = currentSong.id;
                ThemeHelper.loadArtwork(binding.npArtwork, currentSong.albumArtUri, R.drawable.img_default_album_art);
            }
            binding.npBtnFavorite.setImageResource(currentSong.isFavorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
            int favDefault = currentSettings.isDarkThemeActive() ? 0xFFFFFFFF : ThemeHelper.resolveTextSecondary(currentSettings);
            binding.npBtnFavorite.setColorFilter(currentSong.isFavorite ? 0xFF1ED760 : favDefault);
        } else {
            binding.npTitle.setText("No Track Selected");
            binding.npArtist.setText("Pick any song from your library");
            binding.npAlbumTop.setText("AnniePlayer");
            binding.npArtwork.setImageResource(R.drawable.img_default_album_art);
        }

        long maxMs = Math.max(1000L, st.durationMs);
        binding.npSeekSlider.setValueTo((float) maxMs);
        if (!isDraggingSlider) {
            float pos = Math.max(0f, Math.min((float) maxMs, (float) st.positionMs));
            binding.npSeekSlider.setValue(pos);
            binding.npTimeCurrent.setText(Formatters.formatDuration(st.positionMs));
        }
        binding.npTimeTotal.setText(Formatters.formatDuration(st.durationMs));

        binding.npBtnPlayPause.setImageResource(st.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play_arrow);
        binding.npVisualizer.setPlaying(st.isPlaying);

        int accent = currentSettings.getActiveAccentColor();
        int secondary = ThemeHelper.resolveTextSecondary(currentSettings);
        binding.npBtnShuffle.setColorFilter(st.shuffleEnabled ? accent : secondary);
        if (st.repeatMode == Player.REPEAT_MODE_ONE) {
            binding.npBtnRepeat.setImageResource(R.drawable.ic_repeat_one);
            binding.npBtnRepeat.setColorFilter(accent);
        } else if (st.repeatMode == Player.REPEAT_MODE_ALL) {
            binding.npBtnRepeat.setImageResource(R.drawable.ic_repeat);
            binding.npBtnRepeat.setColorFilter(accent);
        } else {
            binding.npBtnRepeat.setImageResource(R.drawable.ic_repeat);
            binding.npBtnRepeat.setColorFilter(secondary);
        }

        binding.npChipSpeed.setText(String.format(Locale.US, "%.2gx", st.playbackSpeed));
        if (st.sleepTimerRemainingMs != null && st.sleepTimerRemainingMs > 0L) {
            binding.npSleepBadge.setVisibility(View.VISIBLE);
            binding.npSleepBadge.setText("Sleep " + Formatters.formatDuration(st.sleepTimerRemainingMs));
        } else {
            binding.npSleepBadge.setVisibility(View.GONE);
        }

        updateLyricsPreview(st.positionMs);
        updateVinylSpinState();
    }

    private void updateLyricsPreview(long positionMs) {
        if (binding == null) return;
        if (currentLyricsDoc == null || currentLyricsDoc.lines.isEmpty()) {
            binding.npLyricsPreviewText.setText("Tap to view or import synced lyrics for this track.");
            return;
        }
        int idx = Math.max(0, playerViewModel.findActiveLyricIndex(currentLyricsDoc, positionMs));
        StringBuilder sb = new StringBuilder();
        int end = Math.min(currentLyricsDoc.lines.size(), idx + 3);
        for (int i = idx; i < end; i++) {
            LyricLine line = currentLyricsDoc.lines.get(i);
            if (line.text != null && !line.text.trim().isEmpty()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line.text.trim());
            }
        }
        binding.npLyricsPreviewText.setText(sb.length() > 0 ? sb.toString() : "Tap to view lyrics.");
    }

    private void updateVinylSpinState() {
        PlaybackManager.PlaybackUiState st = playerViewModel.getPlaybackState().getValue();
        boolean shouldSpin = currentSettings.vinylSpinningMode && st != null && st.isPlaying;
        if (vinylAnimator == null) {
            vinylAnimator = ObjectAnimator.ofFloat(binding.npArtworkCard, View.ROTATION, 0f, 360f);
            vinylAnimator.setDuration(14000L);
            vinylAnimator.setRepeatCount(ObjectAnimator.INFINITE);
            vinylAnimator.setInterpolator(new LinearInterpolator());
        }
        if (shouldSpin) {
            if (!vinylAnimator.isStarted()) vinylAnimator.start();
            else if (vinylAnimator.isPaused()) vinylAnimator.resume();
        } else {
            if (vinylAnimator.isRunning()) vinylAnimator.pause();
            if (!currentSettings.vinylSpinningMode) {
                binding.npArtworkCard.setRotation(0f);
            }
        }
    }

    private void showSpeedMenu(View anchor) {
        float[] speeds = new float[]{0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f};
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        for (int i = 0; i < speeds.length; i++) {
            menu.getMenu().add(0, i, i, String.format(Locale.US, "%.2gx", speeds[i]));
        }
        menu.setOnMenuItemClickListener(item -> {
            playerViewModel.setSpeed(speeds[item.getItemId()]);
            return true;
        });
        menu.show();
    }

    @Override
    public void onDestroyView() {
        if (vinylAnimator != null) {
            vinylAnimator.cancel();
            vinylAnimator = null;
        }
        super.onDestroyView();
        binding = null;
    }
}

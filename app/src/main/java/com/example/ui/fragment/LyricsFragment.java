package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.model.LyricLine;
import com.example.data.model.LyricsDocument;
import com.example.data.model.LyricsSource;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentLyricsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.LyricsAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.ThemeHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;

public class LyricsFragment extends Fragment {

    private FragmentLyricsBinding binding;
    private PlayerViewModel playerViewModel;
    private LibraryViewModel libraryViewModel;
    private LyricsAdapter adapter;

    private LyricsDocument currentDoc;
    private long currentSongId = -1L;
    private boolean autoScroll = true;
    private int lastActiveIdx = -1;
    private boolean fullscreen = false;

    private final ActivityResultLauncher<String[]> importLrcLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null && currentSongId > 0) {
                    playerViewModel.importLyricsFromUri(currentSongId, uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLyricsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new LyricsAdapter((line, pos) -> {
            if (line.timestampMs != null) {
                long offset = currentDoc != null ? currentDoc.offsetMs : 0L;
                playerViewModel.seekTo(Math.max(0L, line.timestampMs - offset));
            }
        });
        binding.rvLyrics.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLyrics.setAdapter(adapter);

        binding.lyricsBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });
        binding.lyricsBtnImport.setOnClickListener(v -> importLrcLauncher.launch(new String[]{"text/*", "*/*"}));
        binding.lyricsEmptyImport.setOnClickListener(v -> importLrcLauncher.launch(new String[]{"text/*", "*/*"}));
        binding.lyricsBtnEdit.setOnClickListener(v -> showEditLyricsDialog());
        binding.lyricsEmptyPaste.setOnClickListener(v -> showEditLyricsDialog());

        binding.lyricsBtnFullscreen.setOnClickListener(v -> {
            fullscreen = !fullscreen;
            binding.lyricsSyncBar.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
        });

        binding.lyricsOffsetMinus.setOnClickListener(v -> adjustOffset(-500L));
        binding.lyricsOffsetPlus.setOnClickListener(v -> adjustOffset(500L));

        binding.lyricsBtnPlayPause.setOnClickListener(v -> playerViewModel.togglePlayPause());
        binding.lyricsBtnNext.setOnClickListener(v -> playerViewModel.next());
        binding.lyricsBtnPrev.setOnClickListener(v -> playerViewModel.previous());

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            autoScroll = settings.lyricsAutoScroll;
            adapter.setSettings(settings);
        });

        playerViewModel.getDynamicPalette().observe(getViewLifecycleOwner(), pal -> {
            if (pal != null && pal.length >= 1) {
                int top = ThemeHelper.darkenForSurface(pal[0], 0.18f);
                int bottom = ThemeHelper.darkenForSurface(pal[0], 0.56f);
                binding.lyricsRoot.setBackground(ThemeHelper.createVerticalGradient(top, bottom));
            } else {
                binding.lyricsRoot.setBackground(ThemeHelper.createVerticalGradient(0xFF204032, 0xFF10221A));
            }
        });

        playerViewModel.getLyricsDocument().observe(getViewLifecycleOwner(), doc -> {
            currentDoc = doc;
            if (doc == null || doc.lines.isEmpty()) {
                binding.lyricsEmptyContainer.setVisibility(View.VISIBLE);
                binding.rvLyrics.setVisibility(View.GONE);
                binding.lyricsSourceLabel.setText("No lyrics embedded or saved");
                adapter.submitLines(Collections.emptyList());
            } else {
                binding.lyricsEmptyContainer.setVisibility(View.GONE);
                binding.rvLyrics.setVisibility(View.VISIBLE);
                adapter.submitLines(doc.lines);
                binding.lyricsSourceLabel.setText(formatSource(doc.source) + (doc.isSynced() ? " · Tap line to seek" : ""));
                binding.lyricsOffsetLabel.setText("Sync: " + doc.offsetMs + " ms");
            }
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), st -> {
            if (st == null || st.currentSong == null) {
                currentSongId = -1L;
                binding.lyricsSongTitle.setText("Lyrics");
                binding.lyricsProgressBar.setProgress(0);
                binding.lyricsBtnPlayPause.setImageResource(R.drawable.ic_play_arrow);
                return;
            }
            currentSongId = st.currentSong.id;
            binding.lyricsSongTitle.setText(st.currentSong.title + " — " + st.currentSong.artist);
            binding.lyricsBtnPlayPause.setImageResource(st.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play_arrow);
            long dur = Math.max(1L, st.durationMs);
            int prog = (int) Math.min(1000L, Math.max(0L, (st.positionMs * 1000L) / dur));
            binding.lyricsProgressBar.setProgress(prog);

            int idx = playerViewModel.findActiveLyricIndex(currentDoc, st.positionMs);
            if (idx != lastActiveIdx) {
                lastActiveIdx = idx;
                adapter.setActiveIndex(idx);
                if (autoScroll && idx >= 0) {
                    binding.rvLyrics.smoothScrollToPosition(idx);
                }
            }
        });
    }

    private void adjustOffset(long deltaMs) {
        if (currentSongId <= 0 || currentDoc == null) return;
        playerViewModel.updateLyricsOffset(currentSongId, currentDoc.offsetMs + deltaMs);
    }

    private void showEditLyricsDialog() {
        if (currentSongId <= 0) return;
        EditText edit = new EditText(requireContext());
        edit.setMinLines(8);
        edit.setMaxLines(16);
        edit.setHint("[00:12.00] Paste LRC or plain lyrics here...");
        if (currentDoc != null && !currentDoc.lines.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (LyricLine l : currentDoc.lines) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(l.text);
            }
            edit.setText(sb.toString());
        }
        int pad = Math.round(18 * getResources().getDisplayMetrics().density);
        edit.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Track Lyrics")
                .setView(edit)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String txt = edit.getText() != null ? edit.getText().toString() : "";
                    long offset = currentDoc != null ? currentDoc.offsetMs : 0L;
                    playerViewModel.saveCustomLyrics(currentSongId, txt, offset);
                })
                .show();
    }

    private static String formatSource(LyricsSource source) {
        switch (source) {
            case LRC_FILE: return "Local .LRC File";
            case EMBEDDED: return "Embedded ID3 USLT";
            case LOCAL_SAVED: return "Saved Custom Lyrics";
            default: return "No Lyrics";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

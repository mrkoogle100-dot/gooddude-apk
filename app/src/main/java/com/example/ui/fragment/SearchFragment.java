package com.example.ui.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.data.model.GenreItem;
import com.example.data.model.Song;
import com.example.databinding.FragmentSearchBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.BrowseGenreAdapter;
import com.example.ui.adapter.SongAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.ThemeHelper;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SearchFragment extends Fragment {

    private FragmentSearchBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;
    private SongAdapter adapter;
    private BrowseGenreAdapter browseAdapter;
    private List<Song> allSongs = Collections.emptyList();
    private List<GenreItem> allGenres = Collections.emptyList();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new SongAdapter(new SongAdapter.Listener() {
            @Override
            public void onSongClick(Song song, int position, List<Song> currentList) {
                String q = binding.searchInput.getText() != null ? binding.searchInput.getText().toString().trim() : "";
                if (!q.isEmpty()) libraryViewModel.saveSearchQuery(q);
                playerViewModel.playSongList(currentList, position);
            }

            @Override
            public void onSongLongClick(Song song) {}

            @Override
            public void onFavoriteToggle(Song song) {
                libraryViewModel.toggleFavorite(song);
            }

            @Override
            public void onMoreOptions(Song song) {
                if (nav != null) nav.openSongOptions(song);
            }

            @Override
            public void onSelectionChanged(int selectedCount) {}
        });

        browseAdapter = new BrowseGenreAdapter(genre -> {
            if (nav != null) nav.openGenreDetail(genre.name);
        });
        binding.rvSearchBrowse.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvSearchBrowse.setAdapter(browseAdapter);

        binding.rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSearchResults.setAdapter(adapter);

        binding.searchBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });
        binding.searchClearHistory.setOnClickListener(v -> libraryViewModel.clearSearchHistory());
        binding.searchClearBtn.setOnClickListener(v -> {
            binding.searchInput.setText("");
            filterSongs("");
        });

        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterSongs(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String q = binding.searchInput.getText() != null ? binding.searchInput.getText().toString().trim() : "";
                if (!q.isEmpty()) libraryViewModel.saveSearchQuery(q);
                return true;
            }
            return false;
        });

        libraryViewModel.getAllSongs().observe(getViewLifecycleOwner(), songs -> {
            allSongs = songs != null ? songs : Collections.emptyList();
            String q = binding.searchInput.getText() != null ? binding.searchInput.getText().toString() : "";
            filterSongs(q);
        });

        libraryViewModel.getGenres().observe(getViewLifecycleOwner(), genres -> {
            allGenres = genres != null ? genres : Collections.emptyList();
            browseAdapter.submitItems(allGenres);
            String q = binding.searchInput.getText() != null ? binding.searchInput.getText().toString() : "";
            filterSongs(q);
        });

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            adapter.setSettings(settings);
            int primary = ThemeHelper.resolveTextPrimary(settings);
            int secondary = ThemeHelper.resolveTextSecondary(settings);
            binding.searchHeaderTitle.setTextColor(primary);
            binding.searchBackBtn.setColorFilter(primary);
            binding.searchBrowseTitle.setTextColor(primary);
            binding.searchEmptyLabel.setTextColor(secondary);

            binding.searchRecentChips.removeAllViews();
            if (settings.recentSearches.isEmpty()) {
                binding.searchRecentSection.setVisibility(View.GONE);
            } else {
                String curQ = binding.searchInput.getText() != null ? binding.searchInput.getText().toString().trim() : "";
                binding.searchRecentSection.setVisibility(curQ.isEmpty() ? View.VISIBLE : View.GONE);
                for (String q : settings.recentSearches) {
                    Chip chip = new Chip(requireContext());
                    chip.setText(q);
                    chip.setChipBackgroundColorResource(android.R.color.transparent);
                    chip.setChipStrokeWidth(0f);
                    chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(ThemeHelper.resolveElevatedSurfaceColor(settings)));
                    chip.setTextColor(primary);
                    chip.setOnClickListener(v -> {
                        binding.searchInput.setText(q);
                        binding.searchInput.setSelection(q.length());
                    });
                    binding.searchRecentChips.addView(chip);
                }
            }
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), st -> {
            long id = (st != null && st.currentSong != null) ? st.currentSong.id : -1L;
            adapter.setActiveSongId(id);
        });
    }

    private void filterSongs(@NonNull String rawQuery) {
        String trimmed = rawQuery.trim();
        binding.searchClearBtn.setVisibility(trimmed.isEmpty() ? View.GONE : View.VISIBLE);
        String q = trimmed.toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            adapter.submitList(Collections.emptyList());
            binding.rvSearchResults.setVisibility(View.GONE);
            boolean hasGenres = !allGenres.isEmpty();
            binding.searchBrowseSection.setVisibility(hasGenres ? View.VISIBLE : View.GONE);
            binding.searchEmptyLabel.setVisibility(hasGenres ? View.GONE : View.VISIBLE);
            if (!hasGenres) {
                binding.searchEmptyLabel.setText("Search songs by title, artist, album, or genre.");
            }
            boolean hasRecent = binding.searchRecentChips.getChildCount() > 0;
            binding.searchRecentSection.setVisibility(hasRecent ? View.VISIBLE : View.GONE);
            return;
        }
        binding.searchRecentSection.setVisibility(View.GONE);
        binding.searchBrowseSection.setVisibility(View.GONE);
        List<Song> matches = new ArrayList<>();
        for (Song s : allSongs) {
            if (s.title.toLowerCase(Locale.ROOT).contains(q)
                    || s.artist.toLowerCase(Locale.ROOT).contains(q)
                    || s.album.toLowerCase(Locale.ROOT).contains(q)
                    || s.genre.toLowerCase(Locale.ROOT).contains(q)) {
                matches.add(s);
            }
        }
        adapter.submitList(matches);
        binding.rvSearchResults.setVisibility(matches.isEmpty() ? View.GONE : View.VISIBLE);
        binding.searchEmptyLabel.setVisibility(matches.isEmpty() ? View.VISIBLE : View.GONE);
        if (matches.isEmpty()) {
            binding.searchEmptyLabel.setText("No matches for \"" + trimmed + "\"");
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

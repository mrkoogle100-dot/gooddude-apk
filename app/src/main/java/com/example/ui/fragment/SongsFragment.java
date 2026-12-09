package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.model.Song;
import com.example.data.model.SongFilterOption;
import com.example.data.model.SongSortOption;
import com.example.databinding.FragmentSongsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.SongAdapter;
import com.example.ui.dialog.PlaylistDialogs;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SongsFragment extends Fragment {

    private FragmentSongsBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;
    private SongAdapter adapter;
    private List<Song> currentList = Collections.emptyList();
    private boolean isGrid = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSongsBinding.inflate(inflater, container, false);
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
            public void onSongClick(Song song, int position, List<Song> list) {
                playerViewModel.playSongList(list, position);
            }

            @Override
            public void onSongLongClick(Song song) {
                binding.songsSelectionBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onFavoriteToggle(Song song) {
                libraryViewModel.toggleFavorite(song);
            }

            @Override
            public void onMoreOptions(Song song) {
                if (nav != null) nav.openSongOptions(song);
            }

            @Override
            public void onSelectionChanged(int selectedCount) {
                binding.songsSelectedCount.setText(selectedCount + " selected");
                if (selectedCount == 0 && !adapter.isSelectionMode()) {
                    binding.songsSelectionBar.setVisibility(View.GONE);
                }
            }
        });

        binding.rvSongs.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSongs.setAdapter(adapter);

        binding.btnSongsPlayAll.setOnClickListener(v -> {
            if (!currentList.isEmpty()) playerViewModel.playSongList(currentList, 0);
        });
        binding.btnSongsShuffle.setOnClickListener(v -> {
            if (!currentList.isEmpty()) {
                List<Song> copy = new ArrayList<>(currentList);
                Collections.shuffle(copy);
                playerViewModel.playSongList(copy, 0);
            }
        });
        binding.btnSongsSort.setOnClickListener(this::showSortMenu);
        binding.btnSongsViewToggle.setOnClickListener(v -> {
            isGrid = !isGrid;
            libraryViewModel.settingsRepository.setSongsGridView(isGrid);
            applyGridMode(isGrid);
        });

        binding.chipFilterAll.setOnClickListener(v -> libraryViewModel.setSongFilterOption(SongFilterOption.ALL));
        binding.chipFilterFavorites.setOnClickListener(v -> libraryViewModel.setSongFilterOption(SongFilterOption.FAVORITES));
        binding.chipFilterRecentAdded.setOnClickListener(v -> libraryViewModel.setSongFilterOption(SongFilterOption.RECENTLY_ADDED));
        binding.chipFilterMostPlayed.setOnClickListener(v -> libraryViewModel.setSongFilterOption(SongFilterOption.MOST_PLAYED));

        binding.btnMultiAddPlaylist.setOnClickListener(v -> {
            List<Song> selected = adapter.getSelectedSongs();
            if (!selected.isEmpty()) {
                PlaylistDialogs.showAddToPlaylistPicker(requireContext(), libraryViewModel, selected);
                adapter.setSelectionMode(false);
                binding.songsSelectionBar.setVisibility(View.GONE);
            }
        });
        binding.btnMultiClose.setOnClickListener(v -> {
            adapter.setSelectionMode(false);
            binding.songsSelectionBar.setVisibility(View.GONE);
        });

        libraryViewModel.getDisplayedSongs().observe(getViewLifecycleOwner(), songs -> {
            currentList = songs != null ? songs : Collections.emptyList();
            adapter.submitList(currentList);
            binding.songsEmptyLabel.setVisibility(currentList.isEmpty() ? View.VISIBLE : View.GONE);
        });

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            adapter.setSettings(settings);
            if (isGrid != settings.songsGridView) {
                isGrid = settings.songsGridView;
                applyGridMode(isGrid);
            }
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), st -> {
            long id = (st != null && st.currentSong != null) ? st.currentSong.id : -1L;
            adapter.setActiveSongId(id);
        });
    }

    private void applyGridMode(boolean grid) {
        binding.rvSongs.setLayoutManager(grid
                ? new GridLayoutManager(requireContext(), 2)
                : new LinearLayoutManager(requireContext()));
        adapter.setGridMode(grid);
        binding.btnSongsViewToggle.setImageResource(grid ? R.drawable.ic_list_view : R.drawable.ic_grid_view);
    }

    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        SongSortOption[] options = SongSortOption.values();
        for (int i = 0; i < options.length; i++) {
            popup.getMenu().add(0, i, i, options[i].label);
        }
        popup.setOnMenuItemClickListener(item -> {
            libraryViewModel.setSongSortOption(options[item.getItemId()]);
            return true;
        });
        popup.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

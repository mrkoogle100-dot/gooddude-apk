package com.example.ui.fragment;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.data.model.PlaylistWithSongs;
import com.example.databinding.FragmentPlaylistsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.PlaylistAdapter;
import com.example.ui.dialog.PlaylistDialogs;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.util.ThemeHelper;

import java.util.Collections;
import java.util.List;

public class PlaylistsFragment extends Fragment {

    private FragmentPlaylistsBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlaylistAdapter adapter;
    private long pendingExportPlaylistId = -1L;

    private final ActivityResultLauncher<String[]> importM3uLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) libraryViewModel.importM3u(uri);
            });

    private final ActivityResultLauncher<String> exportM3uLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("audio/x-mpegurl"), uri -> {
                if (uri != null && pendingExportPlaylistId > 0) {
                    libraryViewModel.exportPlaylistM3u(uri, pendingExportPlaylistId);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaylistsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new PlaylistAdapter(new PlaylistAdapter.Listener() {
            @Override
            public void onPlaylistClick(PlaylistWithSongs playlist) {
                if (nav != null) nav.openPlaylistDetail(playlist.playlist.id, playlist.playlist.name);
            }

            @Override
            public void onPlaylistMore(PlaylistWithSongs playlist, View anchor) {
                PopupMenu menu = new PopupMenu(requireContext(), anchor);
                menu.getMenu().add(0, 1, 1, "Rename");
                menu.getMenu().add(0, 2, 2, "Export M3U");
                menu.getMenu().add(0, 3, 3, "Delete");
                menu.setOnMenuItemClickListener(item -> {
                    int id = item.getItemId();
                    if (id == 1) {
                        PlaylistDialogs.showRenamePlaylistDialog(requireContext(), libraryViewModel, playlist);
                    } else if (id == 2) {
                        pendingExportPlaylistId = playlist.playlist.id;
                        exportM3uLauncher.launch(playlist.playlist.name.replaceAll("[^a-zA-Z0-9._-]", "_") + ".m3u");
                    } else if (id == 3) {
                        libraryViewModel.deletePlaylist(playlist.playlist.id);
                    }
                    return true;
                });
                menu.show();
            }
        });

        binding.rvPlaylists.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlaylists.setAdapter(adapter);

        binding.likedSongsRowCard.setOnClickListener(v -> {
            if (nav != null) nav.openCollection("favorites", "Liked Songs");
        });

        binding.fabCreatePlaylist.setOnClickListener(v ->
                PlaylistDialogs.showCreatePlaylistDialog(requireContext(), libraryViewModel, Collections.emptyList()));
        binding.btnImportM3u.setOnClickListener(v ->
                importM3uLauncher.launch(new String[]{"audio/x-mpegurl", "audio/mpegurl", "text/plain", "*/*"}));

        libraryViewModel.getFavoriteSongs().observe(getViewLifecycleOwner(), favs -> {
            int count = favs != null ? favs.size() : 0;
            binding.playlistsLikedCount.setText("Playlist · " + count + (count == 1 ? " song" : " songs"));
        });

        libraryViewModel.getPlaylists().observe(getViewLifecycleOwner(), playlists -> {
            List<PlaylistWithSongs> list = playlists != null ? playlists : Collections.emptyList();
            adapter.submitList(list);
            binding.playlistsCountLabel.setText(list.size() + (list.size() == 1 ? " Playlist" : " Playlists"));
            binding.playlistsEmptyLabel.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            adapter.setSettings(settings);
            ThemeHelper.styleBorderlessRow(binding.likedSongsRowCard);
            binding.likedSongsRowTitle.setTextColor(ThemeHelper.resolveTextPrimary(settings));
            int sec = ThemeHelper.resolveTextSecondary(settings);
            binding.playlistsLikedCount.setTextColor(sec);
            binding.playlistsCountLabel.setTextColor(sec);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

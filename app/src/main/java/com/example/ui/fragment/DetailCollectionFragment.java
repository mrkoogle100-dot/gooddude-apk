package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentDetailListBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.SongAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetailCollectionFragment extends Fragment {

    private static final String ARG_TYPE = "type";
    private static final String ARG_ID = "id";
    private static final String ARG_KEY = "key";
    private static final String ARG_TITLE = "title";

    public static DetailCollectionFragment newAlbum(long albumId, @NonNull String title) {
        return create("album", albumId, "", title);
    }

    public static DetailCollectionFragment newArtist(@NonNull String artistName) {
        return create("artist", -1L, artistName, artistName);
    }

    public static DetailCollectionFragment newPlaylist(long playlistId, @NonNull String title) {
        return create("playlist", playlistId, "", title);
    }

    public static DetailCollectionFragment newFolder(@NonNull String path, @NonNull String name) {
        return create("folder", -1L, path, name);
    }

    public static DetailCollectionFragment newGenre(@NonNull String genre) {
        return create("genre", -1L, genre, genre);
    }

    public static DetailCollectionFragment newCollection(@NonNull String mode, @NonNull String title) {
        return create(mode, -1L, mode, title);
    }

    private static DetailCollectionFragment create(String type, long id, String key, String title) {
        DetailCollectionFragment f = new DetailCollectionFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TYPE, type);
        b.putLong(ARG_ID, id);
        b.putString(ARG_KEY, key);
        b.putString(ARG_TITLE, title);
        f.setArguments(b);
        return f;
    }

    private FragmentDetailListBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;
    private SongAdapter adapter;
    private List<Song> currentSongs = Collections.emptyList();
    private UserSettings currentSettings = new UserSettings();
    private final ExecutorService paletteExecutor = Executors.newSingleThreadExecutor();
    private long lastPaletteSongId = Long.MIN_VALUE;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetailListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        Bundle args = getArguments() != null ? getArguments() : new Bundle();
        String type = args.getString(ARG_TYPE, "favorites");
        long id = args.getLong(ARG_ID, -1L);
        String key = args.getString(ARG_KEY, "");
        String title = args.getString(ARG_TITLE, "Collection");

        binding.detailTitle.setText(title);
        binding.detailBackBtn.setOnClickListener(v -> {
            if (nav != null) nav.navigateBack();
        });

        adapter = new SongAdapter(new SongAdapter.Listener() {
            @Override
            public void onSongClick(Song song, int position, List<Song> list) {
                playerViewModel.playSongList(list, position);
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

        binding.rvDetailSongs.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDetailSongs.setAdapter(adapter);

        binding.detailPlayAll.setOnClickListener(v -> {
            if (!currentSongs.isEmpty()) playerViewModel.playSongList(currentSongs, 0);
        });
        binding.detailShuffleAll.setOnClickListener(v -> {
            if (!currentSongs.isEmpty()) {
                List<Song> copy = new ArrayList<>(currentSongs);
                Collections.shuffle(copy);
                playerViewModel.playSongList(copy, 0);
            }
        });

        if ("history".equals(type)) {
            binding.detailExtraBtn.setVisibility(View.VISIBLE);
            binding.detailExtraBtn.setText("Clear");
            binding.detailExtraBtn.setOnClickListener(v -> libraryViewModel.clearHistory());
        }

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            currentSettings = settings;
            adapter.setSettings(settings);
            if (!settings.isDarkThemeActive()) {
                binding.detailTitle.setTextColor(ThemeHelper.resolveTextPrimary(settings));
                binding.detailSubtitle.setTextColor(ThemeHelper.resolveTextSecondary(settings));
                binding.detailBackBtn.setColorFilter(ThemeHelper.resolveTextPrimary(settings));
                binding.detailHeroContainer.setBackgroundColor(ThemeHelper.resolveBackgroundColor(settings));
            }
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), st -> {
            long curId = (st != null && st.currentSong != null) ? st.currentSong.id : -1L;
            adapter.setActiveSongId(curId);
        });

        switch (type) {
            case "playlist":
                libraryViewModel.getPlaylists().observe(getViewLifecycleOwner(), pls -> {
                    List<Song> found = Collections.emptyList();
                    if (pls != null) {
                        for (PlaylistWithSongs pw : pls) {
                            if (pw.playlist.id == id) {
                                found = pw.songs;
                                binding.detailTitle.setText(pw.playlist.name);
                                break;
                            }
                        }
                    }
                    bindSongs(found, R.drawable.img_playlist_mix_art);
                });
                break;
            case "favorites":
                libraryViewModel.getFavoriteSongs().observe(getViewLifecycleOwner(), songs ->
                        bindSongs(songs != null ? songs : Collections.emptyList(), R.drawable.img_default_album_art));
                break;
            case "history":
                libraryViewModel.getRecentlyPlayedSongs().observe(getViewLifecycleOwner(), songs ->
                        bindSongs(songs != null ? songs : Collections.emptyList(), R.drawable.img_default_album_art));
                break;
            case "recent_added":
                libraryViewModel.getRecentlyAddedSongs().observe(getViewLifecycleOwner(), songs ->
                        bindSongs(songs != null ? songs : Collections.emptyList(), R.drawable.img_default_album_art));
                break;
            case "most_played":
                libraryViewModel.getMostPlayedSongs().observe(getViewLifecycleOwner(), songs ->
                        bindSongs(songs != null ? songs : Collections.emptyList(), R.drawable.img_default_album_art));
                break;
            default:
                libraryViewModel.getAllSongs().observe(getViewLifecycleOwner(), all -> {
                    List<Song> list;
                    if ("album".equals(type)) list = libraryViewModel.filterSongsForAlbum(id, title);
                    else if ("artist".equals(type)) list = libraryViewModel.filterSongsForArtist(key);
                    else if ("folder".equals(type)) list = libraryViewModel.filterSongsForFolder(key);
                    else if ("genre".equals(type)) list = libraryViewModel.filterSongsForGenre(key);
                    else list = Collections.emptyList();
                    bindSongs(list, R.drawable.img_default_album_art);
                });
                break;
        }
    }

    private void bindSongs(@NonNull List<Song> songs, int fallbackArt) {
        currentSongs = songs;
        adapter.submitList(songs);
        binding.detailEmptyLabel.setVisibility(songs.isEmpty() ? View.VISIBLE : View.GONE);
        long totalDur = 0L;
        for (Song s : songs) totalDur += s.durationMs;
        binding.detailSubtitle.setText(songs.size() + (songs.size() == 1 ? " track · " : " tracks · ") + Formatters.formatDuration(totalDur));
        Song lead = songs.isEmpty() ? null : songs.get(0);
        String artUri = lead == null ? null : lead.albumArtUri;
        ThemeHelper.loadArtwork(binding.detailArt, artUri, fallbackArt);

        if (lead != null && currentSettings.isDarkThemeActive() && lead.id != lastPaletteSongId) {
            lastPaletteSongId = lead.id;
            final android.content.Context appCtx = requireContext().getApplicationContext();
            paletteExecutor.execute(() -> {
                int[] pal = Formatters.extractArtworkPalette(appCtx, lead);
                if (!isAdded() || binding == null) return;
                binding.detailHeroContainer.post(() -> {
                    if (binding == null) return;
                    int bg = ThemeHelper.resolveBackgroundColor(currentSettings);
                    if (pal != null && pal.length >= 1) {
                        int top = ThemeHelper.darkenForSurface(pal[0], 0.25f);
                        int mid = ThemeHelper.darkenForSurface(pal[0], 0.58f);
                        binding.detailHeroContainer.setBackground(ThemeHelper.createThreeStopVerticalGradient(top, mid, bg));
                    } else {
                        binding.detailHeroContainer.setBackgroundResource(R.drawable.bg_hero_gradient);
                    }
                });
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        paletteExecutor.shutdownNow();
    }
}

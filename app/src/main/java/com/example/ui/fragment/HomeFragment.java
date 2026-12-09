package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.model.Album;
import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentHomeBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.HorizontalCardAdapter;
import com.example.ui.adapter.QuickPickAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;

    private QuickPickAdapter quickPickAdapter;
    private HorizontalCardAdapter recentPlayedAdapter;
    private HorizontalCardAdapter recentAddedAdapter;
    private HorizontalCardAdapter favoritesAdapter;
    private HorizontalCardAdapter mostPlayedAdapter;
    private HorizontalCardAdapter albumsAdapter;
    private HorizontalCardAdapter playlistsAdapter;

    private List<Song> currentAllSongs = Collections.emptyList();
    private List<Song> currentRecentPlayed = Collections.emptyList();
    private List<Song> currentRecentAdded = Collections.emptyList();
    private List<Song> currentFavorites = Collections.emptyList();
    private List<Song> currentMostPlayed = Collections.emptyList();
    private List<Album> currentAlbums = Collections.emptyList();
    private List<PlaylistWithSongs> currentPlaylists = Collections.emptyList();
    private UserSettings currentSettings = new UserSettings();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.homeGreeting.setText(resolveGreeting());
        setupCarousels(nav);

        binding.homeSwipeRefresh.setOnRefreshListener(() -> libraryViewModel.scanLibrary());
        libraryViewModel.getScanProgress().observe(getViewLifecycleOwner(), sp -> {
            if (sp != null) binding.homeSwipeRefresh.setRefreshing(sp.isScanning);
        });

        binding.btnHomeShuffleAll.setOnClickListener(v -> {
            if (!currentAllSongs.isEmpty()) {
                List<Song> copy = new ArrayList<>(currentAllSongs);
                Collections.shuffle(copy);
                playerViewModel.playSongList(copy, 0);
            } else if (nav != null) {
                nav.showMessage("Scan your device audio first.");
            }
        });
        binding.btnHomeEmptyScan.setOnClickListener(v -> libraryViewModel.scanLibrary());

        binding.chipQuickAll.setOnClickListener(v -> binding.homeScroll.smoothScrollTo(0, 0));
        binding.chipQuickFavorites.setOnClickListener(v -> { if (nav != null) nav.openCollection("favorites", "Liked Songs"); });
        binding.chipQuickEq.setOnClickListener(v -> { if (nav != null) nav.openEqualizer(); });
        binding.chipQuickSleep.setOnClickListener(v -> { if (nav != null) nav.openSleepTimer(); });
        binding.chipQuickHistory.setOnClickListener(v -> { if (nav != null) nav.openCollection("history", "Recently Played & History"); });
        binding.chipQuickGenres.setOnClickListener(v -> { if (nav != null) nav.openGenres(); });

        binding.btnSeeAllRecentPlayed.setOnClickListener(v -> { if (nav != null) nav.openCollection("history", "Recently Played"); });
        binding.btnSeeAllRecentAdded.setOnClickListener(v -> { if (nav != null) nav.openCollection("recent_added", "Recently Added"); });
        binding.btnSeeAllFavorites.setOnClickListener(v -> { if (nav != null) nav.openCollection("favorites", "Liked Songs"); });
        binding.btnSeeAllMostPlayed.setOnClickListener(v -> { if (nav != null) nav.openCollection("most_played", "Most Played"); });

        observeData();
    }

    private void setupCarousels(@Nullable AppNavigator nav) {
        quickPickAdapter = new QuickPickAdapter(item -> {
            if (item.isLikedSpecial && nav != null) {
                nav.openCollection("favorites", "Liked Songs");
            } else if (item.payload instanceof Album && nav != null) {
                Album a = (Album) item.payload;
                nav.openAlbumDetail(a.id, a.title);
            } else if (item.payload instanceof PlaylistWithSongs && nav != null) {
                PlaylistWithSongs pw = (PlaylistWithSongs) item.payload;
                nav.openPlaylistDetail(pw.playlist.id, pw.playlist.name);
            } else if (item.payload instanceof Song) {
                Song song = (Song) item.payload;
                int idx = currentAllSongs.indexOf(song);
                if (idx >= 0) {
                    playerViewModel.playSongList(currentAllSongs, idx);
                } else {
                    playerViewModel.playSongList(Collections.singletonList(song), 0);
                }
            }
        });
        binding.rvHomeQuickGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvHomeQuickGrid.setAdapter(quickPickAdapter);

        recentPlayedAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (!currentRecentPlayed.isEmpty()) playerViewModel.playSongList(currentRecentPlayed, pos);
        });
        recentAddedAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (!currentRecentAdded.isEmpty()) playerViewModel.playSongList(currentRecentAdded, pos);
        });
        favoritesAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (!currentFavorites.isEmpty()) playerViewModel.playSongList(currentFavorites, pos);
        });
        mostPlayedAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (!currentMostPlayed.isEmpty()) playerViewModel.playSongList(currentMostPlayed, pos);
        });
        albumsAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (item.payload instanceof Album && nav != null) {
                Album a = (Album) item.payload;
                nav.openAlbumDetail(a.id, a.title);
            }
        });
        playlistsAdapter = new HorizontalCardAdapter((item, pos) -> {
            if (item.payload instanceof PlaylistWithSongs && nav != null) {
                PlaylistWithSongs pw = (PlaylistWithSongs) item.payload;
                nav.openPlaylistDetail(pw.playlist.id, pw.playlist.name);
            }
        });

        setupHorizontalRv(binding.rvHomeRecentPlayed, recentPlayedAdapter);
        setupHorizontalRv(binding.rvHomeRecentAdded, recentAddedAdapter);
        setupHorizontalRv(binding.rvHomeFavorites, favoritesAdapter);
        setupHorizontalRv(binding.rvHomeMostPlayed, mostPlayedAdapter);
        setupHorizontalRv(binding.rvHomeAlbums, albumsAdapter);
        setupHorizontalRv(binding.rvHomePlaylists, playlistsAdapter);
    }

    private void setupHorizontalRv(androidx.recyclerview.widget.RecyclerView rv, HorizontalCardAdapter adapter) {
        rv.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rv.setAdapter(adapter);
    }

    private void observeData() {
        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            currentSettings = settings;
            applyTheme(settings);
        });

        playerViewModel.getDynamicPalette().observe(getViewLifecycleOwner(), pal -> applyHeroGradient(pal));

        libraryViewModel.getAllSongs().observe(getViewLifecycleOwner(), songs -> {
            currentAllSongs = songs != null ? songs : Collections.emptyList();
            binding.homeEmptyState.setVisibility(currentAllSongs.isEmpty() ? View.VISIBLE : View.GONE);
            rebuildQuickPicks();
        });

        libraryViewModel.getLibraryStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats == null) return;
            binding.homeStatsLine.setText(stats.totalSongs + " tracks · " + stats.totalAlbums + " albums · " + stats.totalArtists + " artists");
            binding.homeStatsDetail.setText(
                    "Tracks: " + stats.totalSongs + "   Albums: " + stats.totalAlbums + "   Artists: " + stats.totalArtists
                            + "\nFolders: " + stats.totalFolders + "   Playlists: " + stats.totalPlaylists
                            + "\nTotal Listening Time: " + Formatters.formatDuration(stats.totalDurationMs)
                            + "   Size: " + Formatters.formatFileSize(stats.totalSizeBytes)
            );
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), state -> {
            if (state != null && state.currentSong != null) {
                binding.homeContinueCard.setVisibility(View.VISIBLE);
                binding.homeContinueTitle.setText(state.currentSong.title);
                binding.homeContinueArtist.setText(state.currentSong.artist + " · " + Formatters.formatDuration(state.positionMs));
                ThemeHelper.loadArtwork(binding.homeContinueArt, state.currentSong.albumArtUri, R.drawable.img_default_album_art);
                binding.homeContinuePlay.setImageResource(state.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play_arrow);
                binding.homeContinueCard.setOnClickListener(v -> {
                    if (requireActivity() instanceof AppNavigator) ((AppNavigator) requireActivity()).openNowPlaying();
                });
                binding.homeContinuePlay.setOnClickListener(v -> playerViewModel.togglePlayPause());
            } else {
                binding.homeContinueCard.setVisibility(View.GONE);
            }
        });

        libraryViewModel.getRecentlyPlayedSongs().observe(getViewLifecycleOwner(), songs -> {
            currentRecentPlayed = songs != null ? songs : Collections.emptyList();
            binding.homeSectionRecentPlayed.setVisibility(currentRecentPlayed.isEmpty() ? View.GONE : View.VISIBLE);
            recentPlayedAdapter.submitItems(mapSongs(currentRecentPlayed));
            rebuildQuickPicks();
        });

        libraryViewModel.getRecentlyAddedSongs().observe(getViewLifecycleOwner(), songs -> {
            currentRecentAdded = songs != null ? songs : Collections.emptyList();
            binding.homeSectionRecentAdded.setVisibility(currentRecentAdded.isEmpty() ? View.GONE : View.VISIBLE);
            recentAddedAdapter.submitItems(mapSongs(currentRecentAdded));
            rebuildQuickPicks();
        });

        libraryViewModel.getFavoriteSongs().observe(getViewLifecycleOwner(), songs -> {
            currentFavorites = songs != null ? songs : Collections.emptyList();
            binding.homeSectionFavorites.setVisibility(currentFavorites.isEmpty() ? View.GONE : View.VISIBLE);
            favoritesAdapter.submitItems(mapSongs(currentFavorites));
        });

        libraryViewModel.getMostPlayedSongs().observe(getViewLifecycleOwner(), songs -> {
            currentMostPlayed = songs != null ? songs : Collections.emptyList();
            binding.homeSectionMostPlayed.setVisibility(currentMostPlayed.isEmpty() ? View.GONE : View.VISIBLE);
            mostPlayedAdapter.submitItems(mapSongs(currentMostPlayed));
        });

        libraryViewModel.getAlbums().observe(getViewLifecycleOwner(), albums -> {
            currentAlbums = albums != null ? albums : Collections.emptyList();
            binding.homeSectionAlbums.setVisibility(currentAlbums.isEmpty() ? View.GONE : View.VISIBLE);
            List<HorizontalCardAdapter.CardItem> cards = new ArrayList<>();
            int limit = Math.min(12, currentAlbums.size());
            for (int i = 0; i < limit; i++) {
                Album a = currentAlbums.get(i);
                cards.add(new HorizontalCardAdapter.CardItem(a.title, a.artist + " · " + a.songCount + " tracks", a.artUri, R.drawable.img_default_album_art, a));
            }
            albumsAdapter.submitItems(cards);
            rebuildQuickPicks();
        });

        libraryViewModel.getPlaylists().observe(getViewLifecycleOwner(), playlists -> {
            currentPlaylists = playlists != null ? playlists : Collections.emptyList();
            binding.homeSectionPlaylists.setVisibility(currentPlaylists.isEmpty() ? View.GONE : View.VISIBLE);
            List<HorizontalCardAdapter.CardItem> cards = new ArrayList<>();
            for (PlaylistWithSongs pw : currentPlaylists) {
                String art = pw.songs.isEmpty() ? null : pw.songs.get(0).albumArtUri;
                cards.add(new HorizontalCardAdapter.CardItem(pw.playlist.name, pw.songs.size() + " tracks", art, R.drawable.img_playlist_mix_art, pw));
            }
            playlistsAdapter.submitItems(cards);
            rebuildQuickPicks();
        });
    }

    private void rebuildQuickPicks() {
        if (binding == null) return;
        if (currentAllSongs.isEmpty()) {
            binding.rvHomeQuickGrid.setVisibility(View.GONE);
            quickPickAdapter.submitItems(Collections.emptyList());
            return;
        }
        List<QuickPickAdapter.QuickPickItem> picks = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        picks.add(new QuickPickAdapter.QuickPickItem("Liked Songs", null, true, "favorites"));
        seen.add("liked songs");

        for (PlaylistWithSongs pw : currentPlaylists) {
            if (picks.size() >= 6) break;
            if (seen.add(pw.playlist.name.toLowerCase())) {
                String art = pw.songs.isEmpty() ? null : pw.songs.get(0).albumArtUri;
                picks.add(new QuickPickAdapter.QuickPickItem(pw.playlist.name, art, false, pw));
            }
        }
        for (Album a : currentAlbums) {
            if (picks.size() >= 6) break;
            if (seen.add(a.title.toLowerCase())) {
                picks.add(new QuickPickAdapter.QuickPickItem(a.title, a.artUri, false, a));
            }
        }
        for (Song s : currentRecentPlayed) {
            if (picks.size() >= 6) break;
            if (seen.add(s.title.toLowerCase())) {
                picks.add(new QuickPickAdapter.QuickPickItem(s.title, s.albumArtUri, false, s));
            }
        }
        for (Song s : currentRecentAdded) {
            if (picks.size() >= 6) break;
            if (seen.add(s.title.toLowerCase())) {
                picks.add(new QuickPickAdapter.QuickPickItem(s.title, s.albumArtUri, false, s));
            }
        }
        for (Song s : currentAllSongs) {
            if (picks.size() >= 6) break;
            if (seen.add(s.title.toLowerCase())) {
                picks.add(new QuickPickAdapter.QuickPickItem(s.title, s.albumArtUri, false, s));
            }
        }

        quickPickAdapter.submitItems(picks);
        binding.rvHomeQuickGrid.setVisibility(picks.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void applyHeroGradient(@Nullable int[] pal) {
        if (binding == null) return;
        int bg = ThemeHelper.resolveBackgroundColor(currentSettings);
        if (!currentSettings.isDarkThemeActive()) {
            binding.homeHeroGradientBox.setBackgroundColor(bg);
            return;
        }
        if (currentSettings.dynamicArtworkColors && pal != null && pal.length >= 1) {
            int top = ThemeHelper.darkenForSurface(pal[0], 0.45f);
            binding.homeHeroGradientBox.setBackground(ThemeHelper.createVerticalGradient(top, bg));
        } else {
            binding.homeHeroGradientBox.setBackgroundResource(R.drawable.bg_hero_gradient);
        }
    }

    private static String resolveGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) return "Good morning";
        if (hour >= 12 && hour < 17) return "Good afternoon";
        return "Good evening";
    }

    private void applyTheme(@NonNull UserSettings settings) {
        quickPickAdapter.setSettings(settings);
        recentPlayedAdapter.setSettings(settings);
        recentAddedAdapter.setSettings(settings);
        favoritesAdapter.setSettings(settings);
        mostPlayedAdapter.setSettings(settings);
        albumsAdapter.setSettings(settings);
        playlistsAdapter.setSettings(settings);

        ThemeHelper.styleCard(binding.homeContinueCard, settings, requireContext());
        ThemeHelper.styleCard(binding.homeStatsCard, settings, requireContext());

        int primary = ThemeHelper.resolveTextPrimary(settings);
        int secondary = ThemeHelper.resolveTextSecondary(settings);
        binding.homeGreeting.setTextColor(primary);
        binding.homeStatsLine.setTextColor(secondary);
        binding.homeContinueTitle.setTextColor(primary);
        binding.homeContinueArtist.setTextColor(secondary);
        binding.homeStatsDetail.setTextColor(secondary);

        applyHeroGradient(playerViewModel.getDynamicPalette().getValue());
    }

    private static List<HorizontalCardAdapter.CardItem> mapSongs(List<Song> songs) {
        List<HorizontalCardAdapter.CardItem> out = new ArrayList<>();
        int limit = Math.min(15, songs.size());
        for (int i = 0; i < limit; i++) {
            Song s = songs.get(i);
            out.add(new HorizontalCardAdapter.CardItem(s.title, s.artist, s.albumArtUri, R.drawable.img_default_album_art, s));
        }
        return out;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.example;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.data.model.Song;
import com.example.data.prefs.StartupTab;
import com.example.data.prefs.UserSettings;
import com.example.databinding.ActivityMainBinding;
import com.example.player.PlaybackManager;
import com.example.ui.AppNavigator;
import com.example.ui.dialog.AboutDialogFragment;
import com.example.ui.dialog.SleepTimerDialogFragment;
import com.example.ui.dialog.SongOptionsBottomSheet;
import com.example.ui.fragment.AlbumsFragment;
import com.example.ui.fragment.ArtistsFragment;
import com.example.ui.fragment.DetailCollectionFragment;
import com.example.ui.fragment.DuplicateDetectorFragment;
import com.example.ui.fragment.EqualizerFragment;
import com.example.ui.fragment.FoldersFragment;
import com.example.ui.fragment.HomeFragment;
import com.example.ui.fragment.LyricsFragment;
import com.example.ui.fragment.NowPlayingFragment;
import com.example.ui.fragment.PlaylistsFragment;
import com.example.ui.fragment.QueueFragment;
import com.example.ui.fragment.SearchFragment;
import com.example.ui.fragment.SettingsFragment;
import com.example.ui.fragment.SongsFragment;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.ui.viewmodel.ToolsViewModel;
import com.example.util.PermissionHelper;
import com.example.util.ThemeHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity implements AppNavigator {

    private static final String TAG_NOW_PLAYING = "now_playing";

    private ActivityMainBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;
    private ToolsViewModel toolsViewModel;

    private int activeTabIndex = 0;
    private boolean initialAutoScanTriggered = false;
    private Song currentMiniSong;
    private List<Song> pendingDeleteSongs = Collections.emptyList();

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                refreshPermissionGate();
                if (PermissionHelper.hasAudioPermission(this)) {
                    libraryViewModel.scanLibrary();
                } else {
                    showMessage("Audio permission is required to load offline songs.");
                }
            });

    private final ActivityResultLauncher<IntentSenderRequest> songDeleteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && !pendingDeleteSongs.isEmpty()) {
                    toolsViewModel.markDeletedFromDb(pendingDeleteSongs);
                    showMessage("Removed from device");
                }
                pendingDeleteSongs = Collections.emptyList();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AnniePlayerApp app = (AnniePlayerApp) getApplication();
        UserSettings initialSettings = app.container.settingsRepository.getCurrentSettings();
        ThemeHelper.applyNightMode(initialSettings);

        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        libraryViewModel = new ViewModelProvider(this).get(LibraryViewModel.class);
        playerViewModel = new ViewModelProvider(this).get(PlayerViewModel.class);
        toolsViewModel = new ViewModelProvider(this).get(ToolsViewModel.class);

        setupInsets();
        setupToolbarAndDrawer();
        setupBottomBar();
        setupMiniPlayer();
        setupBackNavigation();

        if (savedInstanceState == null) {
            int startTab = mapStartupTab(initialSettings.startupTab);
            selectRootTab(startTab);
        }

        observeGlobalState();
        refreshPermissionGate();
        requestStartupPermissionsIfNeeded();
        handleAudioIntent(getIntent());
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleAudioIntent(intent);
    }

    private void handleAudioIntent(@NonNull Intent intent) {
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            Uri uri = intent.getData();
            String last = uri.getLastPathSegment();
            String title = (last != null && !last.isEmpty()) ? last : "Audio Track";
            playerViewModel.playExternalUri(uri, title);
            openNowPlaying();
        }
    }

    private void setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainAppBar, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, sys.top, 0, 0);
            return insets;
        });
        ViewCompat.setOnApplyWindowInsetsListener(binding.includeBottomNav.bottomNavContainer, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, 0, 0, sys.bottom);
            return insets;
        });
    }

    private void setupToolbarAndDrawer() {
        binding.btnToolbarNav.setOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));
        binding.toolbarLogoCard.setOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));
        binding.btnToolbarSearch.setOnClickListener(v -> openSearch());
        binding.btnToolbarScan.setOnClickListener(v -> {
            if (PermissionHelper.hasAudioPermission(this)) {
                libraryViewModel.scanLibrary();
            } else {
                permissionLauncher.launch(PermissionHelper.getStartupPermissionsToRequest(this));
            }
        });
        binding.btnToolbarSettings.setOnClickListener(v -> openSettings());

        binding.btnGrantAudioPermission.setOnClickListener(v ->
                permissionLauncher.launch(PermissionHelper.getStartupPermissionsToRequest(this)));

        binding.navigationView.setNavigationItemSelectedListener(item -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            if (id == R.id.nav_drawer_search) openSearch();
            else if (id == R.id.nav_drawer_genres) openGenres();
            else if (id == R.id.nav_drawer_favorites) openCollection("favorites", "Favorite Songs");
            else if (id == R.id.nav_drawer_recent_played) openCollection("history", "Recently Played & History");
            else if (id == R.id.nav_drawer_recent_added) openCollection("recent_added", "Recently Added");
            else if (id == R.id.nav_drawer_most_played) openCollection("most_played", "Most Played");
            else if (id == R.id.nav_drawer_queue) openQueue();
            else if (id == R.id.nav_drawer_equalizer) openEqualizer();
            else if (id == R.id.nav_drawer_duplicates) openDuplicates();
            else if (id == R.id.nav_drawer_settings) openSettings();
            else if (id == R.id.nav_drawer_about) openAboutDialog();
            return true;
        });
    }

    private void setupBottomBar() {
        binding.includeBottomNav.tabHome.setOnClickListener(v -> selectRootTab(0));
        binding.includeBottomNav.tabSongs.setOnClickListener(v -> selectRootTab(1));
        binding.includeBottomNav.tabAlbums.setOnClickListener(v -> selectRootTab(2));
        binding.includeBottomNav.tabArtists.setOnClickListener(v -> selectRootTab(3));
        binding.includeBottomNav.tabPlaylists.setOnClickListener(v -> selectRootTab(4));
        binding.includeBottomNav.tabFolders.setOnClickListener(v -> selectRootTab(5));
    }

    private void setupMiniPlayer() {
        binding.includeMiniPlayer.miniPlayerCard.setOnClickListener(v -> openNowPlaying());
        binding.includeMiniPlayer.miniPlayerPlayPause.setOnClickListener(v -> playerViewModel.togglePlayPause());
        binding.includeMiniPlayer.miniPlayerNext.setOnClickListener(v -> playerViewModel.next());
        binding.includeMiniPlayer.miniPlayerFav.setOnClickListener(v -> {
            if (currentMiniSong != null) libraryViewModel.toggleFavorite(currentMiniSong);
        });
    }

    private void setupBackNavigation() {
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateShellVisibility);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                    return;
                }
                FragmentManager fm = getSupportFragmentManager();
                if (fm.getBackStackEntryCount() > 0) {
                    fm.popBackStack();
                } else if (activeTabIndex != 0) {
                    selectRootTab(0);
                } else {
                    finish();
                }
            }
        });
    }

    private void observeGlobalState() {
        libraryViewModel.getSettings().observe(this, settings -> {
            if (settings == null) return;
            ThemeHelper.applyNightMode(settings);
            applyThemeToShell(settings);

            if (settings.autoScanOnLaunch && !initialAutoScanTriggered && PermissionHelper.hasAudioPermission(this)) {
                initialAutoScanTriggered = true;
                libraryViewModel.scanLibrary();
            }
        });

        libraryViewModel.getScanProgress().observe(this, sp -> {
            if (sp == null) return;
            binding.mainScanProgress.setVisibility(sp.isScanning ? View.VISIBLE : View.GONE);
        });

        libraryViewModel.getStatusMessage().observe(this, msg -> {
            if (msg != null && !msg.trim().isEmpty()) {
                showMessage(msg);
                libraryViewModel.clearStatusMessage();
            }
        });

        libraryViewModel.getLibraryStats().observe(this, stats -> {
            if (stats == null) return;
            View header = binding.navigationView.getHeaderView(0);
            if (header != null) {
                TextView tv = header.findViewById(R.id.nav_header_stats);
                if (tv != null) {
                    tv.setText(stats.totalSongs + " tracks · " + stats.totalPlaylists + " playlists");
                }
            }
        });

        playerViewModel.getPlaybackState().observe(this, this::updatePlaybackShell);
        playerViewModel.getDynamicPalette().observe(this, pal -> {
            UserSettings s = libraryViewModel.settingsRepository.getCurrentSettings();
            applyMiniPlayerStyling(s, pal);
        });
    }

    private void updatePlaybackShell(PlaybackManager.PlaybackUiState st) {
        if (st == null) return;
        currentMiniSong = st.currentSong;

        if (st.playbackError != null && !st.playbackError.isEmpty()) {
            showMessage(st.playbackError);
            playerViewModel.clearPlaybackError();
        }

        UserSettings settings = libraryViewModel.settingsRepository.getCurrentSettings();
        if (settings.keepScreenAwake && st.isPlaying) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        updateShellVisibility();
        if (st.currentSong != null) {
            binding.includeMiniPlayer.miniPlayerTitle.setText(st.currentSong.title);
            binding.includeMiniPlayer.miniPlayerArtist.setText(st.currentSong.artist);
            ThemeHelper.loadArtwork(binding.includeMiniPlayer.miniPlayerArt, st.currentSong.albumArtUri, R.drawable.img_default_album_art);
            binding.includeMiniPlayer.miniPlayerPlayPause.setImageResource(st.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play_arrow);
            binding.includeMiniPlayer.miniPlayerFav.setImageResource(st.currentSong.isFavorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
            boolean dark = settings.isDarkThemeActive();
            int favUnselected = dark ? 0xFFFFFFFF : ThemeHelper.resolveTextSecondary(settings);
            binding.includeMiniPlayer.miniPlayerFav.setColorFilter(st.currentSong.isFavorite ? 0xFF1ED760 : favUnselected);

            long dur = Math.max(1L, st.durationMs);
            int progress = (int) Math.min(1000L, Math.max(0L, (st.positionMs * 1000L) / dur));
            binding.includeMiniPlayer.miniPlayerProgress.setProgress(progress);
        }
    }

    private void updateShellVisibility() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.main_fragment_container);
        boolean isNowPlaying = current instanceof NowPlayingFragment;
        boolean hasSong = currentMiniSong != null;
        binding.includeMiniPlayer.miniPlayerCard.setVisibility(hasSong && !isNowPlaying ? View.VISIBLE : View.GONE);
        boolean showTopAndBottom = !isNowPlaying;
        binding.mainAppBar.setVisibility(showTopAndBottom ? View.VISIBLE : View.GONE);
        binding.includeBottomNav.bottomNavContainer.setVisibility(showTopAndBottom ? View.VISIBLE : View.GONE);
    }

    private void applyThemeToShell(@NonNull UserSettings s) {
        int bg = ThemeHelper.resolveBackgroundColor(s);
        int surface = ThemeHelper.resolveSurfaceColor(s);
        int primaryText = ThemeHelper.resolveTextPrimary(s);

        binding.drawerLayout.setBackgroundColor(bg);
        binding.mainRootContainer.setBackgroundColor(bg);
        binding.permissionGateOverlay.setBackgroundColor(bg);
        binding.toolbarTitle.setTextColor(primaryText);
        binding.btnToolbarNav.setColorFilter(primaryText);
        binding.btnToolbarSearch.setColorFilter(primaryText);
        binding.btnToolbarScan.setColorFilter(primaryText);
        binding.btnToolbarSettings.setColorFilter(primaryText);

        if (s.isDarkThemeActive()) {
            binding.includeBottomNav.bottomNavContainer.setBackgroundResource(R.drawable.bg_bottom_nav_gradient);
        } else {
            binding.includeBottomNav.bottomNavContainer.setBackgroundColor(surface);
        }
        binding.navigationView.setBackgroundColor(surface);

        applyMiniPlayerStyling(s, playerViewModel.getDynamicPalette().getValue());
        updateTabHighlight(s);
    }

    private void applyMiniPlayerStyling(@NonNull UserSettings s, @Nullable int[] pal) {
        boolean dark = s.isDarkThemeActive();
        int cardColor;
        if (!dark) {
            cardColor = 0xFFEFEFEF;
        } else if (s.dynamicArtworkColors && pal != null && pal.length >= 1) {
            cardColor = ThemeHelper.darkenForSurface(pal[0], 0.56f);
        } else {
            cardColor = 0xFF282828;
        }
        binding.includeMiniPlayer.miniPlayerCard.setCardBackgroundColor(cardColor);
        binding.includeMiniPlayer.miniPlayerCard.setStrokeWidth(0);

        int primary = dark ? 0xFFFFFFFF : 0xFF121212;
        int secondary = dark ? 0xFFD0D0D0 : 0xFF5E5E5E;
        binding.includeMiniPlayer.miniPlayerTitle.setTextColor(primary);
        binding.includeMiniPlayer.miniPlayerArtist.setTextColor(secondary);
        binding.includeMiniPlayer.miniPlayerPlayPause.setColorFilter(primary);
        binding.includeMiniPlayer.miniPlayerNext.setColorFilter(primary);
        boolean isFav = currentMiniSong != null && currentMiniSong.isFavorite;
        binding.includeMiniPlayer.miniPlayerFav.setColorFilter(isFav ? 0xFF1ED760 : primary);
        binding.includeMiniPlayer.miniPlayerProgress.setIndicatorColor(dark ? 0xFFFFFFFF : s.getActiveAccentColor());
        binding.includeMiniPlayer.miniPlayerProgress.setTrackColor(dark ? 0x3DFFFFFF : 0x26000000);
    }

    private void selectRootTab(int tabIndex) {
        activeTabIndex = tabIndex;
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Fragment target;
        switch (tabIndex) {
            case 1: target = new SongsFragment(); break;
            case 2: target = new AlbumsFragment(); break;
            case 3: target = new ArtistsFragment(); break;
            case 4: target = new PlaylistsFragment(); break;
            case 5: target = FoldersFragment.newInstance("folders"); break;
            case 0:
            default: target = new HomeFragment(); break;
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main_fragment_container, target)
                .commit();
        updateTabHighlight(libraryViewModel.settingsRepository.getCurrentSettings());
        updateShellVisibility();
    }

    private void updateTabHighlight(@NonNull UserSettings s) {
        boolean dark = s.isDarkThemeActive();
        int activeColor = dark ? 0xFFFFFFFF : 0xFF121212;
        int inactiveColor = dark ? 0xFFA7A7A7 : 0xFF6A6A6A;

        View[] pills = {
                binding.includeBottomNav.tabHomePill,
                binding.includeBottomNav.tabSongsPill,
                binding.includeBottomNav.tabAlbumsPill,
                binding.includeBottomNav.tabArtistsPill,
                binding.includeBottomNav.tabPlaylistsPill,
                binding.includeBottomNav.tabFoldersPill
        };
        ImageView[] icons = {
                binding.includeBottomNav.tabHomeIcon,
                binding.includeBottomNav.tabSongsIcon,
                binding.includeBottomNav.tabAlbumsIcon,
                binding.includeBottomNav.tabArtistsIcon,
                binding.includeBottomNav.tabPlaylistsIcon,
                binding.includeBottomNav.tabFoldersIcon
        };
        TextView[] labels = {
                binding.includeBottomNav.tabHomeLabel,
                binding.includeBottomNav.tabSongsLabel,
                binding.includeBottomNav.tabAlbumsLabel,
                binding.includeBottomNav.tabArtistsLabel,
                binding.includeBottomNav.tabPlaylistsLabel,
                binding.includeBottomNav.tabFoldersLabel
        };

        for (int i = 0; i < pills.length; i++) {
            boolean active = i == activeTabIndex;
            pills[i].setBackground(null);
            icons[i].setColorFilter(active ? activeColor : inactiveColor);
            labels[i].setTextColor(active ? activeColor : inactiveColor);
        }
    }

    private void pushFragment(@NonNull Fragment fragment, @Nullable String backStackName) {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                        android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.main_fragment_container, fragment)
                .addToBackStack(backStackName)
                .commit();
    }

    private void refreshPermissionGate() {
        boolean granted = PermissionHelper.hasAudioPermission(this);
        binding.permissionGateOverlay.setVisibility(granted ? View.GONE : View.VISIBLE);
    }

    private void requestStartupPermissionsIfNeeded() {
        String[] perms = PermissionHelper.getStartupPermissionsToRequest(this);
        if (perms.length > 0) {
            permissionLauncher.launch(perms);
        }
    }

    private static int mapStartupTab(StartupTab tab) {
        if (tab == null) return 0;
        switch (tab) {
            case SONGS: return 1;
            case ALBUMS: return 2;
            case PLAYLISTS: return 4;
            case HOME:
            default: return 0;
        }
    }

    @Override
    public void openNowPlaying() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.main_fragment_container);
        if (current instanceof NowPlayingFragment) return;
        pushFragment(new NowPlayingFragment(), TAG_NOW_PLAYING);
    }

    @Override public void openEqualizer() { pushFragment(new EqualizerFragment(), "equalizer"); }
    @Override public void openLyrics() { pushFragment(new LyricsFragment(), "lyrics"); }
    @Override public void openQueue() { pushFragment(new QueueFragment(), "queue"); }
    @Override public void openSearch() { pushFragment(new SearchFragment(), "search"); }
    @Override public void openSettings() { pushFragment(new SettingsFragment(), "settings"); }
    @Override public void openDuplicates() { pushFragment(new DuplicateDetectorFragment(), "duplicates"); }
    @Override public void openGenres() { pushFragment(FoldersFragment.newInstance("genres"), "genres"); }
    @Override public void openSleepTimer() { new SleepTimerDialogFragment().show(getSupportFragmentManager(), "sleep_timer"); }
    @Override public void openAboutDialog() { new AboutDialogFragment().show(getSupportFragmentManager(), "about_annie"); }

    @Override
    public void openSongOptions(@NonNull Song song) {
        SongOptionsBottomSheet.newInstance(song.id).show(getSupportFragmentManager(), "song_options");
    }

    @Override public void openAlbumDetail(long albumId, @NonNull String albumTitle) { pushFragment(DetailCollectionFragment.newAlbum(albumId, albumTitle), "album_detail"); }
    @Override public void openArtistDetail(@NonNull String artistName) { pushFragment(DetailCollectionFragment.newArtist(artistName), "artist_detail"); }
    @Override public void openPlaylistDetail(long playlistId, @NonNull String playlistTitle) { pushFragment(DetailCollectionFragment.newPlaylist(playlistId, playlistTitle), "playlist_detail"); }
    @Override public void openFolderDetail(@NonNull String folderPath, @NonNull String folderName) { pushFragment(DetailCollectionFragment.newFolder(folderPath, folderName), "folder_detail"); }
    @Override public void openGenreDetail(@NonNull String genreName) { pushFragment(DetailCollectionFragment.newGenre(genreName), "genre_detail"); }
    @Override public void openCollection(@NonNull String mode, @NonNull String title) { pushFragment(DetailCollectionFragment.newCollection(mode, title), mode); }

    @Override
    public void navigateBack() {
        getOnBackPressedDispatcher().onBackPressed();
    }

    @Override
    public void requestSongDelete(@NonNull Song song) {
        requestMultiSongDelete(Collections.singletonList(song));
    }

    @Override
    public void requestMultiSongDelete(@NonNull List<Song> songs) {
        if (songs.isEmpty()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Audio File?")
                .setMessage("Permanently remove " + (songs.size() == 1 ? "\"" + songs.get(0).title + "\"" : songs.size() + " tracks") + " from your device?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    PendingIntent pi = toolsViewModel.createDeleteIntent(songs);
                    if (pi != null) {
                        pendingDeleteSongs = songs;
                        songDeleteLauncher.launch(new IntentSenderRequest.Builder(pi.getIntentSender()).build());
                    } else {
                        toolsViewModel.deleteLegacyAndRefresh(songs);
                    }
                })
                .show();
    }

    @Override
    public void showMessage(@NonNull String message) {
        Snackbar.make(binding.mainRootContainer, message, Snackbar.LENGTH_SHORT).show();
    }
}

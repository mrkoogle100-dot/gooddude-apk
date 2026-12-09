package com.example.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.Song
import com.example.data.prefs.StartupTab
import com.example.ui.components.AudioPermissionScreen
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SongOptionsBottomSheet
import com.example.ui.components.hasAudioPermission
import com.example.ui.components.requiredAudioPermission
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.DuplicateDetectorScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.GenresScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SongCollectionDetailScreen
import com.example.ui.screens.SongsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.ToolsViewModel
import kotlinx.coroutines.launch

private data class MainTabItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseWaveRoot(
    libraryVm: LibraryViewModel = viewModel(),
    playerVm: PlayerViewModel = viewModel(),
    toolsVm: ToolsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by libraryVm.settings.collectAsStateWithLifecycle()
    val allSongs by libraryVm.allSongs.collectAsStateWithLifecycle()
    val displayedSongs by libraryVm.displayedSongs.collectAsStateWithLifecycle()
    val albums by libraryVm.sortedAlbums.collectAsStateWithLifecycle()
    val allAlbums by libraryVm.albums.collectAsStateWithLifecycle()
    val artists by libraryVm.artists.collectAsStateWithLifecycle()
    val folders by libraryVm.folders.collectAsStateWithLifecycle()
    val genres by libraryVm.genres.collectAsStateWithLifecycle()
    val playlists by libraryVm.playlists.collectAsStateWithLifecycle()
    val favorites by libraryVm.favorites.collectAsStateWithLifecycle()
    val recentlyPlayed by libraryVm.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayed by libraryVm.mostPlayed.collectAsStateWithLifecycle()
    val recentlyAdded by libraryVm.recentlyAdded.collectAsStateWithLifecycle()
    val stats by libraryVm.libraryStats.collectAsStateWithLifecycle()
    val scanProgress by libraryVm.scanProgress.collectAsStateWithLifecycle()
    val songSort by libraryVm.songSort.collectAsStateWithLifecycle()
    val songFilter by libraryVm.songFilter.collectAsStateWithLifecycle()
    val albumSort by libraryVm.albumSort.collectAsStateWithLifecycle()
    val searchQuery by libraryVm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by libraryVm.searchResults.collectAsStateWithLifecycle()

    val playbackState by playerVm.playbackState.collectAsStateWithLifecycle()
    val eqState by playerVm.equalizerState.collectAsStateWithLifecycle()
    val dynamicColors by playerVm.dynamicColors.collectAsStateWithLifecycle()
    val lyricsState by toolsVm.lyricsState.collectAsStateWithLifecycle()
    val duplicateState by toolsVm.duplicateState.collectAsStateWithLifecycle()
    val settingsBanner by toolsVm.settingsBanner.collectAsStateWithLifecycle()

    var hasAudioPerm by remember { mutableStateOf(hasAudioPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val audioKey = requiredAudioPermission()
        hasAudioPerm = result[audioKey] == true || hasAudioPermission(context)
        if (hasAudioPerm) {
            libraryVm.onPermissionGrantedAndReady()
        }
    }

    LaunchedEffect(hasAudioPerm) {
        if (hasAudioPerm) {
            libraryVm.onPermissionGrantedAndReady()
        }
    }

    // Keep screen awake toggle
    val activity = context as? Activity
    DisposableEffect(settings.keepScreenAwake) {
        if (settings.keepScreenAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Surface playback errors cleanly
    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            playerVm.dismissError()
        }
    }

    if (!hasAudioPerm) {
        AudioPermissionScreen(
            onRequestPermissions = {
                val perms = buildList {
                    add(requiredAudioPermission())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permLauncher.launch(perms)
            },
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var sheetSong by remember { mutableStateOf<Song?>(null) }
    var showSleepTimer by remember { mutableStateOf(false) }

    val mainTabs = remember {
        listOf(
            MainTabItem(AppRoute.Home, "Home", Icons.Filled.Home),
            MainTabItem(AppRoute.Songs, "Songs", Icons.Filled.MusicNote),
            MainTabItem(AppRoute.Albums, "Albums", Icons.Filled.Album),
            MainTabItem(AppRoute.Artists, "Artists", Icons.Filled.Person),
            MainTabItem(AppRoute.Playlists, "Playlists", Icons.Filled.QueueMusic),
            MainTabItem(AppRoute.Folders, "Folders", Icons.Filled.Folder),
        )
    }

    val isMainTab = mainTabs.any { tab -> currentDest?.hasRoute(tab.route::class) == true }
    val isNowPlaying = currentDest?.hasRoute(AppRoute.NowPlaying::class) == true

    fun navigateToTab(route: AppRoute) {
        if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val startDest = remember(settings.startupTab) {
        when (settings.startupTab) {
            StartupTab.HOME -> AppRoute.Home
            StartupTab.SONGS -> AppRoute.Songs
            StartupTab.ALBUMS -> AppRoute.Albums
            StartupTab.PLAYLISTS -> AppRoute.Playlists
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isMainTab,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PulseWave", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${stats.totalSongs} offline tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                DrawerDestItem(Icons.Filled.Search, "Global Search") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.Search)
                }
                DrawerDestItem(Icons.Filled.Category, "Genres") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.Genres)
                }
                DrawerDestItem(Icons.Filled.Favorite, "Favorites") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.PlaylistDetail(-1L, "FAVORITES"))
                }
                DrawerDestItem(Icons.Filled.History, "Recently Played & History") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.History)
                }
                DrawerDestItem(Icons.Filled.LibraryAdd, "Recently Added") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.PlaylistDetail(-1L, "RECENTLY_ADDED"))
                }
                DrawerDestItem(Icons.Filled.TrendingUp, "Most Played") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.PlaylistDetail(-1L, "MOST_PLAYED"))
                }
                DrawerDestItem(Icons.AutoMirrored.Filled.QueueMusic, "Playing Queue") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.Queue)
                }
                DrawerDestItem(Icons.Filled.Equalizer, "Audio Equalizer") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.Equalizer)
                }
                DrawerDestItem(Icons.Filled.ContentCopy, "Duplicate Detector") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.DuplicateDetector)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DrawerDestItem(Icons.Filled.Settings, "Settings") {
                    coroutineScope.launch { drawerState.close() }
                    navController.navigate(AppRoute.Settings)
                }
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (isMainTab) {
                        TopAppBar(
                            title = { Text("PulseWave", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { coroutineScope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_btn"),
                                ) {
                                    Icon(Icons.Filled.Menu, contentDescription = "Open library drawer")
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navController.navigate(AppRoute.Search) },
                                    modifier = Modifier.testTag("topbar_search_btn"),
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = "Search")
                                }
                                IconButton(
                                    onClick = { navController.navigate(AppRoute.Equalizer) },
                                    modifier = Modifier.testTag("topbar_eq_btn"),
                                ) {
                                    Icon(Icons.Filled.Equalizer, contentDescription = "Equalizer")
                                }
                                IconButton(
                                    onClick = { navController.navigate(AppRoute.Settings) },
                                    modifier = Modifier.testTag("topbar_settings_btn"),
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    if (isMainTab && !useRail) {
                        Column(modifier = Modifier.navigationBarsPadding()) {
                            playbackState.currentSong?.let { current ->
                                MiniPlayer(
                                    song = current,
                                    isPlaying = playbackState.isPlaying,
                                    positionMs = playbackState.positionMs,
                                    durationMs = playbackState.durationMs,
                                    onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                                    onTogglePlayPause = { playerVm.togglePlayPause() },
                                    onNext = { playerVm.skipNext() },
                                    onPrevious = { playerVm.skipPrevious() },
                                )
                            }
                            NavigationBar {
                                mainTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        alwaysShowLabel = false,
                                        modifier = Modifier.testTag("nav_${tab.label.lowercase()}"),
                                    )
                                }
                            }
                        }
                    } else if (!isNowPlaying && playbackState.currentSong != null && !useRail) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            playbackState.currentSong?.let { current ->
                                MiniPlayer(
                                    song = current,
                                    isPlaying = playbackState.isPlaying,
                                    positionMs = playbackState.positionMs,
                                    durationMs = playbackState.durationMs,
                                    onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                                    onTogglePlayPause = { playerVm.togglePlayPause() },
                                    onNext = { playerVm.skipNext() },
                                    onPrevious = { playerVm.skipPrevious() },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail && !isNowPlaying) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            mainTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentModifier = if (isNowPlaying) Modifier.fillMaxSize() else Modifier.widthIn(max = 840.dp).fillMaxSize()
                        NavHost(
                            navController = navController,
                            startDestination = startDest,
                            modifier = contentModifier,
                        ) {
                            composable<AppRoute.Home> {
                                HomeScreen(
                                    allSongs = allSongs,
                                    recentlyPlayed = recentlyPlayed,
                                    recentlyAdded = recentlyAdded,
                                    favorites = favorites,
                                    mostPlayed = mostPlayed,
                                    albums = allAlbums,
                                    playlists = playlists,
                                    stats = stats,
                                    scanProgress = scanProgress,
                                    currentSong = playbackState.currentSong,
                                    isPlaying = playbackState.isPlaying,
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onResumeCurrent = { playerVm.togglePlayPause() },
                                    onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                                    onOpenAlbum = { al -> navController.navigate(AppRoute.AlbumDetail(al.id, al.title)) },
                                    onOpenPlaylist = { id, smart -> navController.navigate(AppRoute.PlaylistDetail(id, smart)) },
                                    onOpenSearch = { navController.navigate(AppRoute.Search) },
                                    onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                    onOpenSleepTimer = { showSleepTimer = true },
                                    onOpenDuplicates = { navController.navigate(AppRoute.DuplicateDetector) },
                                    onOpenSettings = { navController.navigate(AppRoute.Settings) },
                                    onOpenHistory = { navController.navigate(AppRoute.History) },
                                    onOpenQueue = { navController.navigate(AppRoute.Queue) },
                                    onRescan = { libraryVm.rescanLibrary() },
                                )
                            }

                            composable<AppRoute.Songs> {
                                SongsScreen(
                                    songs = displayedSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    isGrid = settings.songsGridView,
                                    sortOption = songSort,
                                    filterOption = songFilter,
                                    scanProgress = scanProgress,
                                    playlists = playlists,
                                    onToggleGrid = { toolsVm.setSongsGridView(it) },
                                    onSelectSort = { libraryVm.setSongSort(it) },
                                    onSelectFilter = { libraryVm.setSongFilter(it) },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onPlayNext = { playerVm.playNext(it) },
                                    onAddToQueue = { playerVm.addToQueue(it) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onBatchFavorite = { list, fav -> libraryVm.setSongsFavorite(list, fav) },
                                    onBatchAddToPlaylist = { pid, list -> libraryVm.addSongsToPlaylist(pid, list) },
                                    onCreatePlaylistWithSongs = { name, list -> libraryVm.createPlaylist(name, "", list) },
                                    onOpenSongMenu = { sheetSong = it },
                                    onRescan = { libraryVm.rescanLibrary() },
                                )
                            }

                            composable<AppRoute.Albums> {
                                AlbumsScreen(
                                    albums = albums,
                                    sortOption = albumSort,
                                    onSelectSort = { libraryVm.setAlbumSort(it) },
                                    onAlbumClick = { al -> navController.navigate(AppRoute.AlbumDetail(al.id, al.title)) },
                                )
                            }

                            composable<AppRoute.AlbumDetail> { entry ->
                                val route: AppRoute.AlbumDetail = entry.toRoute()
                                val albumSongs = remember(allSongs, route) {
                                    allSongs.filter { it.albumId == route.albumId && it.album == route.albumTitle }
                                }
                                AlbumDetailScreen(
                                    albumTitle = route.albumTitle,
                                    songs = albumSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    playlists = playlists,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                    onAddAlbumToPlaylist = { pid, list -> libraryVm.addSongsToPlaylist(pid, list) },
                                    onCreatePlaylistWithAlbum = { name, list -> libraryVm.createPlaylist(name, "", list) },
                                )
                            }

                            composable<AppRoute.Artists> {
                                ArtistsScreen(
                                    artists = artists,
                                    onArtistClick = { ar -> navController.navigate(AppRoute.ArtistDetail(ar.name)) },
                                )
                            }

                            composable<AppRoute.ArtistDetail> { entry ->
                                val route: AppRoute.ArtistDetail = entry.toRoute()
                                val artistSongs = remember(allSongs, route.artistName) {
                                    allSongs.filter { it.artist == route.artistName }
                                }
                                ArtistDetailScreen(
                                    artistName = route.artistName,
                                    songs = artistSongs,
                                    albums = allAlbums,
                                    currentSongId = playbackState.currentSong?.id,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onAlbumClick = { al -> navController.navigate(AppRoute.AlbumDetail(al.id, al.title)) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                )
                            }

                            composable<AppRoute.Playlists> {
                                PlaylistsScreen(
                                    playlists = playlists,
                                    favoritesCount = favorites.size,
                                    recentlyPlayedCount = recentlyPlayed.size,
                                    mostPlayedCount = mostPlayed.size,
                                    recentlyAddedCount = recentlyAdded.size,
                                    topSongsCount = mostPlayed.take(25).size,
                                    onOpenPlaylist = { id, smart -> navController.navigate(AppRoute.PlaylistDetail(id, smart)) },
                                    onCreatePlaylist = { name, desc -> libraryVm.createPlaylist(name, desc) },
                                    onRenamePlaylist = { id, name, desc -> libraryVm.renamePlaylist(id, name, desc) },
                                    onDeletePlaylist = { libraryVm.deletePlaylist(it) },
                                    onImportM3u = { uri ->
                                        libraryVm.importM3uPlaylist(uri) { ok ->
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(if (ok) "Playlist imported." else "Could not import M3U.")
                                            }
                                        }
                                    },
                                )
                            }

                            composable<AppRoute.PlaylistDetail> { entry ->
                                val route: AppRoute.PlaylistDetail = entry.toRoute()
                                val matchedCustom = playlists.firstOrNull { it.playlist.id == route.playlistId }
                                val (title, desc, list, editable) = when (route.smartType) {
                                    "FAVORITES" -> Quad("Favorites", "Your starred offline tracks", favorites, false)
                                    "RECENTLY_PLAYED" -> Quad("Recently Played", "Latest listening sessions", recentlyPlayed, false)
                                    "MOST_PLAYED" -> Quad("Most Played", "Your heaviest rotation tracks", mostPlayed, false)
                                    "RECENTLY_ADDED" -> Quad("Recently Added", "Newest tracks scanned on device", recentlyAdded, false)
                                    "TOP_SONGS" -> Quad("Top Songs", "Top 25 most played songs", mostPlayed.take(25), false)
                                    else -> Quad(
                                        matchedCustom?.playlist?.name ?: "Playlist",
                                        matchedCustom?.playlist?.description.orEmpty(),
                                        matchedCustom?.songs.orEmpty(),
                                        true,
                                    )
                                }
                                PlaylistDetailScreen(
                                    title = title,
                                    description = desc,
                                    songs = list,
                                    isEditable = editable,
                                    currentSongId = playbackState.currentSong?.id,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { songs, idx -> playerVm.playSongs(songs, idx) },
                                    onAddToQueue = { playerVm.addToQueue(it) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                    onRemoveSong = { songId -> libraryVm.removeSongFromPlaylist(route.playlistId, songId) },
                                    onReorderSongs = { ordered -> libraryVm.reorderPlaylistSongs(route.playlistId, ordered) },
                                    onExportM3u = { uri ->
                                        libraryVm.exportPlaylistM3u(uri, route.playlistId) { ok ->
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(if (ok) "Exported M3U playlist." else "Export failed.")
                                            }
                                        }
                                    },
                                )
                            }

                            composable<AppRoute.Folders> {
                                FoldersScreen(
                                    folders = folders,
                                    onFolderClick = { f -> navController.navigate(AppRoute.FolderDetail(f.path, f.name)) },
                                    onRefresh = { libraryVm.rescanLibrary() },
                                )
                            }

                            composable<AppRoute.FolderDetail> { entry ->
                                val route: AppRoute.FolderDetail = entry.toRoute()
                                val folderSongs = remember(allSongs, route.folderPath) {
                                    allSongs.filter { it.folderPath == route.folderPath }
                                }
                                SongCollectionDetailScreen(
                                    title = route.folderName,
                                    songs = folderSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                )
                            }

                            composable<AppRoute.Genres> {
                                GenresScreen(
                                    genres = genres,
                                    onBack = { navController.popBackStack() },
                                    onGenreClick = { g -> navController.navigate(AppRoute.GenreDetail(g.name)) },
                                )
                            }

                            composable<AppRoute.GenreDetail> { entry ->
                                val route: AppRoute.GenreDetail = entry.toRoute()
                                val genreSongs = remember(allSongs, route.genreName) {
                                    allSongs.filter { it.genre == route.genreName }
                                }
                                SongCollectionDetailScreen(
                                    title = route.genreName,
                                    songs = genreSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                )
                            }

                            composable<AppRoute.History> {
                                HistoryScreen(
                                    recentlyPlayed = recentlyPlayed,
                                    currentSongId = playbackState.currentSong?.id,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onOpenSongMenu = { sheetSong = it },
                                    onClearHistory = { libraryVm.clearHistory() },
                                )
                            }

                            composable<AppRoute.Search> {
                                SearchScreen(
                                    query = searchQuery,
                                    results = searchResults,
                                    recentSearches = settings.recentSearches,
                                    onQueryChange = { libraryVm.setSearchQuery(it) },
                                    onCommitQuery = { libraryVm.commitSearchQuery(it) },
                                    onClearHistory = { libraryVm.clearSearchHistory() },
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> playerVm.playSongs(list, idx) },
                                    onOpenAlbum = { al -> navController.navigate(AppRoute.AlbumDetail(al.id, al.title)) },
                                    onOpenArtist = { ar -> navController.navigate(AppRoute.ArtistDetail(ar.name)) },
                                    onOpenPlaylist = { pl -> navController.navigate(AppRoute.PlaylistDetail(pl.playlist.id, "")) },
                                    onOpenGenre = { g -> navController.navigate(AppRoute.GenreDetail(g.name)) },
                                    onOpenFolder = { f -> navController.navigate(AppRoute.FolderDetail(f.path, f.name)) },
                                )
                            }

                            composable<AppRoute.NowPlaying> {
                                NowPlayingScreen(
                                    playbackState = playbackState,
                                    dynamicColors = dynamicColors,
                                    onMinimize = { navController.popBackStack() },
                                    onTogglePlayPause = { playerVm.togglePlayPause() },
                                    onNext = { playerVm.skipNext() },
                                    onPrevious = { playerVm.skipPrevious() },
                                    onSeekTo = { playerVm.seekTo(it) },
                                    onToggleFavorite = { libraryVm.toggleFavorite(it) },
                                    onToggleShuffle = { playerVm.toggleShuffle() },
                                    onCycleRepeat = { playerVm.cycleRepeatMode() },
                                    onSelectSpeed = { playerVm.setPlaybackSpeed(it) },
                                    onToggleVinylMode = { toolsVm.setVinylSpinningMode(it) },
                                    onCycleVisualizerStyle = { toolsVm.setVisualizerStyle(it) },
                                    onOpenLyrics = {
                                        toolsVm.loadLyricsForSong(playbackState.currentSong)
                                        navController.navigate(AppRoute.Lyrics)
                                    },
                                    onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                    onOpenQueue = { navController.navigate(AppRoute.Queue) },
                                    onOpenSleepTimer = { showSleepTimer = true },
                                    onOpenSongOptions = { sheetSong = it },
                                )
                            }

                            composable<AppRoute.Equalizer> {
                                EqualizerScreen(
                                    eqState = eqState,
                                    onBack = { navController.popBackStack() },
                                    onToggleEnabled = { playerVm.setEqEnabled(it) },
                                    onSelectPreset = { playerVm.applyEqPreset(it) },
                                    onBandLevelChange = { idx, lvl -> playerVm.setEqBandLevel(idx, lvl) },
                                    onBassBoostChange = { playerVm.setBassBoost(it) },
                                    onVirtualizerChange = { playerVm.setVirtualizer(it) },
                                    onLoudnessGainChange = { playerVm.setLoudnessGain(it) },
                                    onBalanceChange = { playerVm.setAudioBalance(it) },
                                )
                            }

                            composable<AppRoute.Lyrics> {
                                LaunchedEffect(playbackState.currentSong?.id) {
                                    toolsVm.loadLyricsForSong(playbackState.currentSong)
                                }
                                LyricsScreen(
                                    lyricsState = lyricsState,
                                    positionMs = playbackState.positionMs,
                                    onBack = { navController.popBackStack() },
                                    onSeekTo = { playerVm.seekTo(it) },
                                    onToggleEdit = { toolsVm.toggleLyricsEditor(it) },
                                    onUpdateEditorText = { toolsVm.updateLyricsEditorText(it) },
                                    onSaveEdited = { toolsVm.saveEditedLyrics() },
                                    onToggleSyncMode = { toolsVm.toggleSyncMode(it) },
                                    onSelectSyncLine = { toolsVm.selectSyncLine(it) },
                                    onStampLine = { toolsVm.stampCurrentLineTimestamp(it) },
                                    onAdjustOffset = { toolsVm.adjustLyricsOffset(it) },
                                    onImportLyricsUri = { toolsVm.importLyricsFromFile(it) },
                                    onSearchQueryChange = { toolsVm.setLyricsSearchQuery(it) },
                                )
                            }

                            composable<AppRoute.Queue> {
                                QueueScreen(
                                    queue = playbackState.queue,
                                    currentIndex = playbackState.currentIndex,
                                    onBack = { navController.popBackStack() },
                                    onJumpToIndex = { playerVm.jumpToQueueIndex(it) },
                                    onMoveItem = { from, to -> playerVm.moveQueueItem(from, to) },
                                    onRemoveItem = { playerVm.removeQueueItem(it) },
                                    onShuffleQueue = { playerVm.shuffleQueue() },
                                    onClearQueue = { playerVm.clearQueue() },
                                    onSaveQueueAsPlaylist = { name ->
                                        libraryVm.createPlaylist(name, "Saved from queue", playbackState.queue)
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Saved queue as \"$name\".") }
                                    },
                                )
                            }

                            composable<AppRoute.DuplicateDetector> {
                                DuplicateDetectorScreen(
                                    state = duplicateState,
                                    onBack = { navController.popBackStack() },
                                    onStartScan = { toolsVm.scanForDuplicates() },
                                    onToggleSelect = { toolsVm.toggleDuplicateSelection(it) },
                                    onSelectAllDuplicates = { toolsVm.selectAllDuplicatesKeepFirst() },
                                    onClearSelection = { toolsVm.clearDuplicateSelection() },
                                    onConfirmDelete = { toolsVm.requestDeleteSelectedDuplicates() },
                                    onDeleteIntentResult = { toolsVm.onMediaStoreDeleteResult(it) },
                                )
                            }

                            composable<AppRoute.Settings> {
                                SettingsScreen(
                                    settings = settings,
                                    stats = stats,
                                    folders = folders,
                                    bannerMessage = settingsBanner,
                                    toolsVm = toolsVm,
                                    onBack = { navController.popBackStack() },
                                    onRescanLibrary = { libraryVm.rescanLibrary() },
                                    onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                    onOpenDuplicates = { navController.navigate(AppRoute.DuplicateDetector) },
                                    onClearSearchHistory = {
                                        libraryVm.clearSearchHistory()
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Search history cleared.") }
                                    },
                                    onClearPlaybackHistory = {
                                        libraryVm.clearHistory()
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Playback history cleared.") }
                                    },
                                    onSelectSpeed = { playerVm.setPlaybackSpeed(it) },
                                    onDismissBanner = { toolsVm.clearSettingsBanner() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    sheetSong?.let { target ->
        SongOptionsBottomSheet(
            song = target,
            playlists = playlists,
            onDismiss = { sheetSong = null },
            onPlayNow = { playerVm.playSong(target) },
            onPlayNext = { playerVm.playNext(listOf(target)) },
            onAddToQueue = { playerVm.addToQueue(listOf(target)) },
            onToggleFavorite = { libraryVm.toggleFavorite(target) },
            onAddToPlaylist = { pid -> libraryVm.addSongsToPlaylist(pid, listOf(target)) },
            onCreatePlaylistWithSong = { name -> libraryVm.createPlaylist(name, "", listOf(target)) },
            onSaveMetadata = { t, ar, al, g -> libraryVm.updateSongMetadata(target, t, ar, al, g) },
            onFeedbackMessage = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
        )
    }

    if (showSleepTimer) {
        SleepTimerDialog(
            remainingMs = playbackState.sleepTimerRemainingMs,
            targetClockLabel = playbackState.sleepTimerTargetLabel,
            onStartMinutes = { m, fade -> playerVm.startSleepTimer(m, fade) },
            onStartClockTime = { h, min, fade -> playerVm.startSleepTimerAtClock(h, min, fade) },
            onCancelTimer = { playerVm.cancelSleepTimer() },
            onDismiss = { showSleepTimer = false },
        )
    }
}

@Composable
private fun DrawerDestItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label) },
        selected = false,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

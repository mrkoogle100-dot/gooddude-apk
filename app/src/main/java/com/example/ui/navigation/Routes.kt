package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    // 6 Main Tabs
    @Serializable data object Home : AppRoute
    @Serializable data object Songs : AppRoute
    @Serializable data object Albums : AppRoute
    @Serializable data object Artists : AppRoute
    @Serializable data object Playlists : AppRoute
    @Serializable data object Folders : AppRoute

    // Secondary / Detail Screens
    @Serializable data class AlbumDetail(val albumId: Long, val albumTitle: String) : AppRoute
    @Serializable data class ArtistDetail(val artistName: String) : AppRoute
    @Serializable data class FolderDetail(val folderPath: String, val folderName: String) : AppRoute
    @Serializable data class PlaylistDetail(val playlistId: Long, val smartType: String = "") : AppRoute
    @Serializable data object Genres : AppRoute
    @Serializable data class GenreDetail(val genreName: String) : AppRoute
    @Serializable data object Search : AppRoute
    @Serializable data object NowPlaying : AppRoute
    @Serializable data object Equalizer : AppRoute
    @Serializable data object Lyrics : AppRoute
    @Serializable data object Queue : AppRoute
    @Serializable data object DuplicateDetector : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object History : AppRoute
}

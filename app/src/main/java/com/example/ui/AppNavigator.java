package com.example.ui;

import androidx.annotation.NonNull;

import com.example.data.model.Song;

public interface AppNavigator {
    void openNowPlaying();
    void openEqualizer();
    void openLyrics();
    void openQueue();
    void openSearch();
    void openSettings();
    void openDuplicates();
    void openGenres();
    void openSleepTimer();
    void openAboutDialog();
    void openSongOptions(@NonNull Song song);
    void openAlbumDetail(long albumId, @NonNull String albumTitle);
    void openArtistDetail(@NonNull String artistName);
    void openPlaylistDetail(long playlistId, @NonNull String playlistTitle);
    void openFolderDetail(@NonNull String folderPath, @NonNull String folderName);
    void openGenreDetail(@NonNull String genreName);
    void openCollection(@NonNull String mode, @NonNull String title);
    void navigateBack();
    void requestSongDelete(@NonNull Song song);
    void requestMultiSongDelete(@NonNull java.util.List<Song> songs);
    void showMessage(@NonNull String message);
}

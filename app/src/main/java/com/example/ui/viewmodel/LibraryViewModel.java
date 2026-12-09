package com.example.ui.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.AnniePlayerApp;
import com.example.data.model.Album;
import com.example.data.model.AlbumSortOption;
import com.example.data.model.Artist;
import com.example.data.model.FolderItem;
import com.example.data.model.GenreItem;
import com.example.data.model.LibraryStats;
import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.ScanProgress;
import com.example.data.model.Song;
import com.example.data.model.SongFilterOption;
import com.example.data.model.SongSortOption;
import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.UserSettings;
import com.example.data.repository.MusicRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class LibraryViewModel extends AndroidViewModel {

    public final MusicRepository musicRepository;
    public final SettingsRepository settingsRepository;

    private final MutableLiveData<SongSortOption> songSortOption = new MutableLiveData<>(SongSortOption.TITLE_ASC);
    private final MutableLiveData<SongFilterOption> songFilterOption = new MutableLiveData<>(SongFilterOption.ALL);
    private final MutableLiveData<AlbumSortOption> albumSortOption = new MutableLiveData<>(AlbumSortOption.TITLE_ASC);
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MutableLiveData<String> statusMessage = new MutableLiveData<>(null);

    private final MediatorLiveData<List<Song>> displayedSongs = new MediatorLiveData<>(Collections.emptyList());
    private final MediatorLiveData<List<Album>> displayedAlbums = new MediatorLiveData<>(Collections.emptyList());

    public LibraryViewModel(@NonNull Application application) {
        super(application);
        AnniePlayerApp app = (AnniePlayerApp) application;
        this.musicRepository = app.container.musicRepository;
        this.settingsRepository = app.container.settingsRepository;

        displayedSongs.addSource(musicRepository.allSongs, s -> recomputeDisplayedSongs());
        displayedSongs.addSource(songSortOption, opt -> recomputeDisplayedSongs());
        displayedSongs.addSource(songFilterOption, f -> recomputeDisplayedSongs());

        displayedAlbums.addSource(musicRepository.albums, a -> recomputeDisplayedAlbums());
        displayedAlbums.addSource(albumSortOption, opt -> recomputeDisplayedAlbums());
    }

    private void recomputeDisplayedSongs() {
        List<Song> base = musicRepository.allSongs.getValue();
        if (base == null) {
            displayedSongs.setValue(Collections.emptyList());
            return;
        }
        SongFilterOption filter = songFilterOption.getValue() != null ? songFilterOption.getValue() : SongFilterOption.ALL;
        List<Song> filtered = new ArrayList<>();
        for (Song s : base) {
            switch (filter) {
                case FAVORITES:
                    if (s.isFavorite) filtered.add(s);
                    break;
                case MOST_PLAYED:
                    if (s.playCount > 0) filtered.add(s);
                    break;
                case RECENTLY_ADDED:
                case ALL:
                default:
                    filtered.add(s);
                    break;
            }
        }

        SongSortOption sort = songSortOption.getValue() != null ? songSortOption.getValue() : SongSortOption.TITLE_ASC;
        if (filter == SongFilterOption.RECENTLY_ADDED && sort == SongSortOption.TITLE_ASC) {
            sort = SongSortOption.RECENTLY_ADDED;
        } else if (filter == SongFilterOption.MOST_PLAYED && sort == SongSortOption.TITLE_ASC) {
            sort = SongSortOption.MOST_PLAYED;
        }

        Comparator<Song> cmp;
        switch (sort) {
            case TITLE_DESC:
                cmp = (a, b) -> b.title.compareToIgnoreCase(a.title);
                break;
            case RECENTLY_ADDED:
                cmp = (a, b) -> Long.compare(b.dateAddedSec, a.dateAddedSec);
                break;
            case RECENTLY_PLAYED:
                cmp = (a, b) -> Long.compare(b.lastPlayedAt, a.lastPlayedAt);
                break;
            case MOST_PLAYED:
                cmp = (a, b) -> Integer.compare(b.playCount, a.playCount);
                break;
            case OLDEST_FIRST:
                cmp = Comparator.comparingLong(a -> a.dateAddedSec);
                break;
            case LONGEST_FIRST:
            case DURATION:
                cmp = (a, b) -> Long.compare(b.durationMs, a.durationMs);
                break;
            case SHORTEST_FIRST:
                cmp = Comparator.comparingLong(a -> a.durationMs);
                break;
            case ARTIST:
                cmp = (a, b) -> a.artist.compareToIgnoreCase(b.artist);
                break;
            case ALBUM:
                cmp = (a, b) -> a.album.compareToIgnoreCase(b.album);
                break;
            case TITLE_ASC:
            default:
                cmp = (a, b) -> a.title.compareToIgnoreCase(b.title);
                break;
        }
        Collections.sort(filtered, cmp);
        displayedSongs.setValue(filtered);
    }

    private void recomputeDisplayedAlbums() {
        List<Album> base = musicRepository.albums.getValue();
        if (base == null) {
            displayedAlbums.setValue(Collections.emptyList());
            return;
        }
        List<Album> sorted = new ArrayList<>(base);
        AlbumSortOption sort = albumSortOption.getValue() != null ? albumSortOption.getValue() : AlbumSortOption.TITLE_ASC;
        Comparator<Album> cmp;
        switch (sort) {
            case ARTIST_ASC:
                cmp = (a, b) -> a.artist.compareToIgnoreCase(b.artist);
                break;
            case SONG_COUNT:
                cmp = (a, b) -> Integer.compare(b.songCount, a.songCount);
                break;
            case YEAR_DESC:
                cmp = (a, b) -> Integer.compare(b.year, a.year);
                break;
            case TITLE_ASC:
            default:
                cmp = (a, b) -> a.title.compareToIgnoreCase(b.title);
                break;
        }
        Collections.sort(sorted, cmp);
        displayedAlbums.setValue(sorted);
    }

    public LiveData<List<Song>> getAllSongs() { return musicRepository.allSongs; }
    public LiveData<List<Song>> getDisplayedSongs() { return displayedSongs; }
    public LiveData<List<Song>> getFavoriteSongs() { return musicRepository.favoriteSongs; }
    public LiveData<List<Song>> getRecentlyPlayedSongs() { return musicRepository.recentlyPlayedSongs; }
    public LiveData<List<Song>> getMostPlayedSongs() { return musicRepository.mostPlayedSongs; }
    public LiveData<List<Song>> getRecentlyAddedSongs() { return musicRepository.recentlyAddedSongs; }
    public LiveData<List<Album>> getAlbums() { return musicRepository.albums; }
    public LiveData<List<Album>> getDisplayedAlbums() { return displayedAlbums; }
    public LiveData<List<Artist>> getArtists() { return musicRepository.artists; }
    public LiveData<List<FolderItem>> getFolders() { return musicRepository.folders; }
    public LiveData<List<GenreItem>> getGenres() { return musicRepository.genres; }
    public LiveData<List<PlaylistWithSongs>> getPlaylists() { return musicRepository.playlists; }
    public LiveData<LibraryStats> getLibraryStats() { return musicRepository.libraryStats; }
    public LiveData<ScanProgress> getScanProgress() { return musicRepository.getScanProgress(); }
    public LiveData<UserSettings> getSettings() { return settingsRepository.getSettings(); }
    public LiveData<SongSortOption> getSongSortOption() { return songSortOption; }
    public LiveData<SongFilterOption> getSongFilterOption() { return songFilterOption; }
    public LiveData<AlbumSortOption> getAlbumSortOption() { return albumSortOption; }
    public LiveData<String> getSearchQuery() { return searchQuery; }
    public LiveData<String> getStatusMessage() { return statusMessage; }

    public void setSongSortOption(@NonNull SongSortOption option) { songSortOption.setValue(option); }
    public void setSongFilterOption(@NonNull SongFilterOption option) { songFilterOption.setValue(option); }
    public void setAlbumSortOption(@NonNull AlbumSortOption option) { albumSortOption.setValue(option); }
    public void setSearchQuery(@NonNull String query) { searchQuery.setValue(query); }
    public void clearStatusMessage() { statusMessage.setValue(null); }

    public void scanLibrary() {
        UserSettings s = settingsRepository.getCurrentSettings();
        musicRepository.rescanLibrary(s, count ->
                statusMessage.postValue("Library refreshed: " + count + " tracks"));
    }

    public void toggleFavorite(@NonNull Song song) {
        musicRepository.toggleFavorite(song);
    }

    public void createPlaylist(@NonNull String name, @NonNull String description, @NonNull List<Song> songs) {
        musicRepository.createPlaylist(name, description, songs);
        statusMessage.postValue("Playlist \"" + name.trim() + "\" created");
    }

    public void renamePlaylist(long id, @NonNull String name, @NonNull String description) {
        musicRepository.renamePlaylist(id, name, description);
        statusMessage.postValue("Playlist updated");
    }

    public void deletePlaylist(long id) {
        musicRepository.deletePlaylist(id);
        statusMessage.postValue("Playlist deleted");
    }

    public void addSongsToPlaylist(long playlistId, @NonNull List<Song> songs) {
        musicRepository.addSongsToPlaylist(playlistId, songs);
        statusMessage.postValue("Added to playlist");
    }

    public void removeSongFromPlaylist(long playlistId, long songId) {
        musicRepository.removeSongFromPlaylist(playlistId, songId);
    }

    public void reorderPlaylistSongs(long playlistId, @NonNull List<Song> orderedSongs) {
        musicRepository.reorderPlaylistSongs(playlistId, orderedSongs);
    }

    public void updateSongMetadata(@NonNull Song song, @NonNull String title, @NonNull String artist, @NonNull String album, @NonNull String genre) {
        musicRepository.updateSongMetadata(song, title, artist, album, genre);
        statusMessage.postValue("Track details updated");
    }

    public void removeSongsFromDb(@NonNull List<Long> songIds) {
        musicRepository.removeSongsFromDb(songIds);
    }

    public void clearHistory() {
        musicRepository.clearHistory();
        statusMessage.postValue("Listening history cleared");
    }

    public void saveSearchQuery(@NonNull String q) {
        settingsRepository.addSearchQuery(q);
    }

    public void clearSearchHistory() {
        settingsRepository.clearSearchHistory();
    }

    public void exportBackup(@NonNull Uri uri) {
        musicRepository.exportBackup(uri, ok ->
                statusMessage.postValue(ok ? "Backup exported successfully" : "Failed to export backup"));
    }

    public void restoreBackup(@NonNull Uri uri) {
        musicRepository.restoreBackup(uri, res ->
                statusMessage.postValue("Restored " + res[0] + " favorites and " + res[1] + " playlists"));
    }

    public void importM3u(@NonNull Uri uri) {
        musicRepository.importM3uPlaylist(uri, ok ->
                statusMessage.postValue(ok ? "M3U playlist imported" : "Unable to read M3U playlist"));
    }

    public void exportPlaylistM3u(@NonNull Uri uri, long playlistId) {
        musicRepository.exportPlaylistM3u(uri, playlistId, ok ->
                statusMessage.postValue(ok ? "Playlist exported as M3U" : "Failed to export M3U"));
    }

    @NonNull
    public List<Song> filterSongsForAlbum(long albumId, @Nullable String albumTitle) {
        List<Song> all = musicRepository.allSongs.getValue();
        if (all == null) return Collections.emptyList();
        List<Song> result = new ArrayList<>();
        for (Song s : all) {
            if (s.albumId == albumId || (albumTitle != null && s.album.equalsIgnoreCase(albumTitle))) {
                result.add(s);
            }
        }
        Collections.sort(result, Comparator.comparingInt((Song s) -> s.trackNumber).thenComparing(s -> s.title.toLowerCase(Locale.ROOT)));
        return result;
    }

    @NonNull
    public List<Song> filterSongsForArtist(@NonNull String artistName) {
        List<Song> all = musicRepository.allSongs.getValue();
        if (all == null) return Collections.emptyList();
        List<Song> result = new ArrayList<>();
        for (Song s : all) {
            if (s.artist.equalsIgnoreCase(artistName)) result.add(s);
        }
        return result;
    }

    @NonNull
    public List<Song> filterSongsForFolder(@NonNull String folderPath) {
        List<Song> all = musicRepository.allSongs.getValue();
        if (all == null) return Collections.emptyList();
        List<Song> result = new ArrayList<>();
        for (Song s : all) {
            if (s.folderPath.equals(folderPath)) result.add(s);
        }
        return result;
    }

    @NonNull
    public List<Song> filterSongsForGenre(@NonNull String genreName) {
        List<Song> all = musicRepository.allSongs.getValue();
        if (all == null) return Collections.emptyList();
        List<Song> result = new ArrayList<>();
        for (Song s : all) {
            if (s.genre.equalsIgnoreCase(genreName)) result.add(s);
        }
        return result;
    }
}

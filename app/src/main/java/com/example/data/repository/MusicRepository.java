package com.example.data.repository;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.data.db.LyricsDao;
import com.example.data.db.PlaylistDao;
import com.example.data.db.SongDao;
import com.example.data.model.Album;
import com.example.data.model.Artist;
import com.example.data.model.FolderItem;
import com.example.data.model.GenreItem;
import com.example.data.model.LibraryStats;
import com.example.data.model.PlaybackHistoryEntity;
import com.example.data.model.PlaylistEntity;
import com.example.data.model.PlaylistSongCrossRef;
import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.ScanProgress;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.data.scanner.BackupManager;
import com.example.data.scanner.DuplicateDetector;
import com.example.data.scanner.MediaStoreScanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MusicRepository {
    public interface Callback<T> {
        void onResult(T result);
    }

    private final Context context;
    private final SongDao songDao;
    private final PlaylistDao playlistDao;
    public final LyricsDao lyricsDao;
    private final MediaStoreScanner scanner;
    public final DuplicateDetector duplicateDetector;
    public final BackupManager backupManager;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<ScanProgress> scanProgress = new MutableLiveData<>(new ScanProgress(false, 0, ""));

    public final LiveData<List<Song>> allSongs;
    public final LiveData<List<Song>> favoriteSongs;
    public final LiveData<List<Song>> recentlyPlayedSongs;
    public final LiveData<List<Song>> mostPlayedSongs;
    public final LiveData<List<Song>> recentlyAddedSongs;
    public final LiveData<List<PlaylistWithSongs>> playlists;
    public final LiveData<List<Album>> albums;
    public final LiveData<List<Artist>> artists;
    public final LiveData<List<FolderItem>> folders;
    public final LiveData<List<GenreItem>> genres;
    public final MediatorLiveData<LibraryStats> libraryStats = new MediatorLiveData<>();

    public MusicRepository(
            @NonNull Context context,
            @NonNull SongDao songDao,
            @NonNull PlaylistDao playlistDao,
            @NonNull LyricsDao lyricsDao,
            @NonNull MediaStoreScanner scanner,
            @NonNull DuplicateDetector duplicateDetector,
            @NonNull BackupManager backupManager
    ) {
        this.context = context.getApplicationContext();
        this.songDao = songDao;
        this.playlistDao = playlistDao;
        this.lyricsDao = lyricsDao;
        this.scanner = scanner;
        this.duplicateDetector = duplicateDetector;
        this.backupManager = backupManager;

        this.allSongs = songDao.observeAllSongs();
        this.favoriteSongs = songDao.observeFavorites();
        this.recentlyPlayedSongs = songDao.observeRecentlyPlayed();
        this.mostPlayedSongs = songDao.observeMostPlayed();
        this.recentlyAddedSongs = songDao.observeRecentlyAdded();
        this.playlists = playlistDao.observePlaylistsWithSongs();

        this.albums = Transformations.map(allSongs, this::deriveAlbums);
        this.artists = Transformations.map(allSongs, this::deriveArtists);
        this.folders = Transformations.map(allSongs, this::deriveFolders);
        this.genres = Transformations.map(allSongs, this::deriveGenres);

        libraryStats.setValue(new LibraryStats());
        libraryStats.addSource(allSongs, songs -> recomputeStats());
        libraryStats.addSource(playlists, pls -> recomputeStats());
    }

    private void recomputeStats() {
        List<Song> songs = allSongs.getValue();
        List<Album> albumList = albums.getValue();
        List<Artist> artistList = artists.getValue();
        List<FolderItem> folderList = folders.getValue();
        List<PlaylistWithSongs> plList = playlists.getValue();

        int sCount = songs != null ? songs.size() : 0;
        int alCount = albumList != null ? albumList.size() : 0;
        int arCount = artistList != null ? artistList.size() : 0;
        int fCount = folderList != null ? folderList.size() : 0;
        int pCount = plList != null ? plList.size() : 0;
        long totalDur = 0L;
        long totalSize = 0L;
        if (songs != null) {
            for (Song s : songs) {
                totalDur += s.durationMs;
                totalSize += s.sizeBytes;
            }
        }
        libraryStats.setValue(new LibraryStats(sCount, alCount, arCount, fCount, pCount, totalDur, totalSize));
    }

    private List<Album> deriveAlbums(List<Song> songs) {
        if (songs == null || songs.isEmpty()) return Collections.emptyList();
        Map<String, List<Song>> grouped = new LinkedHashMap<>();
        for (Song s : songs) {
            String key = s.albumId + "::" + s.album;
            List<Song> list = grouped.get(key);
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(key, list);
            }
            list.add(s);
        }
        List<Album> out = new ArrayList<>();
        for (List<Song> list : grouped.values()) {
            Song first = list.get(0);
            long dur = 0L;
            int maxYear = 0;
            for (Song s : list) {
                dur += s.durationMs;
                if (s.year > maxYear) maxYear = s.year;
            }
            out.add(new Album(first.albumId, first.album, first.artist, first.albumArtUri, list.size(), dur, maxYear));
        }
        Collections.sort(out, Comparator.comparing(a -> a.title.toLowerCase(Locale.ROOT)));
        return out;
    }

    private List<Artist> deriveArtists(List<Song> songs) {
        if (songs == null || songs.isEmpty()) return Collections.emptyList();
        Map<String, List<Song>> grouped = new LinkedHashMap<>();
        for (Song s : songs) {
            List<Song> list = grouped.get(s.artist);
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(s.artist, list);
            }
            list.add(s);
        }
        List<Artist> out = new ArrayList<>();
        for (Map.Entry<String, List<Song>> e : grouped.entrySet()) {
            List<Song> list = e.getValue();
            Set<Long> albumIds = new HashSet<>();
            for (Song s : list) albumIds.add(s.albumId);
            out.add(new Artist(e.getKey(), list.size(), albumIds.size(), list.get(0).albumArtUri));
        }
        Collections.sort(out, Comparator.comparing(a -> a.name.toLowerCase(Locale.ROOT)));
        return out;
    }

    private List<FolderItem> deriveFolders(List<Song> songs) {
        if (songs == null || songs.isEmpty()) return Collections.emptyList();
        Map<String, List<Song>> grouped = new LinkedHashMap<>();
        for (Song s : songs) {
            List<Song> list = grouped.get(s.folderPath);
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(s.folderPath, list);
            }
            list.add(s);
        }
        List<FolderItem> out = new ArrayList<>();
        for (Map.Entry<String, List<Song>> e : grouped.entrySet()) {
            List<Song> list = e.getValue();
            Song first = list.get(0);
            out.add(new FolderItem(e.getKey(), first.folderName, list.size(), first.albumArtUri));
        }
        Collections.sort(out, Comparator.comparing(f -> f.name.toLowerCase(Locale.ROOT)));
        return out;
    }

    private List<GenreItem> deriveGenres(List<Song> songs) {
        if (songs == null || songs.isEmpty()) return Collections.emptyList();
        Map<String, List<Song>> grouped = new LinkedHashMap<>();
        for (Song s : songs) {
            List<Song> list = grouped.get(s.genre);
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(s.genre, list);
            }
            list.add(s);
        }
        List<GenreItem> out = new ArrayList<>();
        for (Map.Entry<String, List<Song>> e : grouped.entrySet()) {
            List<Song> list = e.getValue();
            out.add(new GenreItem(e.getKey(), list.size(), list.get(0).albumArtUri));
        }
        Collections.sort(out, Comparator.comparing(g -> g.name.toLowerCase(Locale.ROOT)));
        return out;
    }

    public LiveData<ScanProgress> getScanProgress() {
        return scanProgress;
    }

    public void rescanLibrary(@NonNull UserSettings settings, Callback<Integer> callback) {
        scanProgress.postValue(new ScanProgress(true, 0, "Scanning audio storage..."));
        ioExecutor.execute(() -> {
            try {
                List<Song> existing = songDao.getAllSongsOnce();
                Map<Long, Song> existingMap = new HashMap<>();
                for (Song s : existing) existingMap.put(s.id, s);

                List<Song> scanned = scanner.scanDeviceAudio(settings, existingMap, count ->
                        scanProgress.postValue(new ScanProgress(true, count, "Found " + count + " audio tracks...")));

                Set<Long> scannedIds = new HashSet<>();
                for (Song s : scanned) scannedIds.add(s.id);

                List<Long> deletedIds = new ArrayList<>();
                for (Long id : existingMap.keySet()) {
                    if (!scannedIds.contains(id)) deletedIds.add(id);
                }
                if (!deletedIds.isEmpty()) songDao.deleteByIds(deletedIds);
                if (!scanned.isEmpty()) songDao.upsertSongs(scanned);

                scanProgress.postValue(new ScanProgress(false, scanned.size(), "Library up to date (" + scanned.size() + " tracks)"));
                if (callback != null) callback.onResult(scanned.size());
            } catch (Throwable t) {
                String msg = t.getMessage() != null ? t.getMessage() : "Scan failed";
                scanProgress.postValue(new ScanProgress(false, 0, msg));
                if (callback != null) callback.onResult(0);
            }
        });
    }

    public void toggleFavorite(@NonNull Song song) {
        ioExecutor.execute(() -> songDao.setFavorite(song.id, !song.isFavorite));
    }

    public void setFavorite(long songId, boolean favorite) {
        ioExecutor.execute(() -> songDao.setFavorite(songId, favorite));
    }

    public void recordPlay(long songId) {
        long now = System.currentTimeMillis();
        ioExecutor.execute(() -> {
            songDao.incrementPlayCount(songId, now);
            songDao.insertHistoryEntry(new PlaybackHistoryEntity(0L, songId, now));
        });
    }

    public void clearHistory() {
        ioExecutor.execute(() -> {
            songDao.clearRecentlyPlayed();
            songDao.clearHistoryTable();
        });
    }

    public void updateSongMetadata(@NonNull Song song, @NonNull String title, @NonNull String artist, @NonNull String album, @NonNull String genre) {
        ioExecutor.execute(() -> {
            songDao.updateMetadata(song.id, title, artist, album, genre);
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Audio.Media.TITLE, title);
                values.put(MediaStore.Audio.Media.ARTIST, artist);
                values.put(MediaStore.Audio.Media.ALBUM, album);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    values.put(MediaStore.Audio.Media.GENRE, genre);
                }
                context.getContentResolver().update(Uri.parse(song.contentUri), values, null, null);
            } catch (Throwable ignored) {
            }
        });
    }

    public void removeSongsFromDb(@NonNull List<Long> songIds) {
        if (songIds.isEmpty()) return;
        ioExecutor.execute(() -> songDao.deleteByIds(songIds));
    }

    @NonNull
    public List<Song> getAllSongsOnceSync() {
        return songDao.getAllSongsOnce();
    }

    public void getAllSongsOnce(Callback<List<Song>> callback) {
        ioExecutor.execute(() -> {
            if (callback != null) callback.onResult(songDao.getAllSongsOnce());
        });
    }

    public void createPlaylist(@NonNull String name, @NonNull String description, @NonNull List<Song> initialSongs) {
        ioExecutor.execute(() -> createPlaylistSync(name, description, initialSongs));
    }

    public long createPlaylistSync(@NonNull String name, @NonNull String description, @NonNull List<Song> initialSongs) {
        long id = playlistDao.insertPlaylist(new PlaylistEntity(0L, name.trim(), description.trim(), System.currentTimeMillis()));
        if (!initialSongs.isEmpty()) {
            List<PlaylistSongCrossRef> refs = new ArrayList<>();
            long now = System.currentTimeMillis();
            for (int i = 0; i < initialSongs.size(); i++) {
                refs.add(new PlaylistSongCrossRef(id, initialSongs.get(i).id, i, now));
            }
            playlistDao.insertCrossRefs(refs);
        }
        return id;
    }

    public void renamePlaylist(long id, @NonNull String name, @NonNull String description) {
        ioExecutor.execute(() -> playlistDao.updatePlaylist(id, name.trim(), description.trim()));
    }

    public void deletePlaylist(long id) {
        ioExecutor.execute(() -> playlistDao.deletePlaylist(id));
    }

    public void addSongsToPlaylist(long playlistId, @NonNull List<Song> songs) {
        ioExecutor.execute(() -> {
            int nextPos = playlistDao.getMaxPosition(playlistId) + 1;
            long now = System.currentTimeMillis();
            List<PlaylistSongCrossRef> refs = new ArrayList<>();
            for (Song s : songs) {
                refs.add(new PlaylistSongCrossRef(playlistId, s.id, nextPos++, now));
            }
            playlistDao.insertCrossRefs(refs);
        });
    }

    public void removeSongFromPlaylist(long playlistId, long songId) {
        ioExecutor.execute(() -> playlistDao.removeSongFromPlaylist(playlistId, songId));
    }

    public void reorderPlaylistSongs(long playlistId, @NonNull List<Song> orderedSongs) {
        ioExecutor.execute(() -> {
            playlistDao.clearPlaylistSongs(playlistId);
            long now = System.currentTimeMillis();
            List<PlaylistSongCrossRef> refs = new ArrayList<>();
            for (int i = 0; i < orderedSongs.size(); i++) {
                refs.add(new PlaylistSongCrossRef(playlistId, orderedSongs.get(i).id, i, now));
            }
            playlistDao.insertCrossRefs(refs);
        });
    }

    public void exportBackup(@NonNull Uri uri, Callback<Boolean> callback) {
        ioExecutor.execute(() -> {
            List<Song> songs = songDao.getAllSongsOnce();
            List<PlaylistWithSongs> pls = playlistDao.getPlaylistsWithSongsOnce();
            boolean ok = backupManager.exportBackupToUri(uri, songs, pls);
            if (callback != null) callback.onResult(ok);
        });
    }

    public void restoreBackup(@NonNull Uri uri, Callback<int[]> callback) {
        ioExecutor.execute(() -> {
            BackupManager.LibraryBackupPayload payload = backupManager.readBackupFromUri(uri);
            if (payload == null) {
                if (callback != null) callback.onResult(new int[]{0, 0});
                return;
            }
            List<Song> songs = songDao.getAllSongsOnce();
            Map<String, Song> byPath = new HashMap<>();
            for (Song s : songs) {
                byPath.put(!s.filePath.trim().isEmpty() ? s.filePath : s.contentUri, s);
            }
            int favRestored = 0;
            for (String path : payload.favoritePaths) {
                Song matched = byPath.get(path);
                if (matched != null) {
                    songDao.setFavorite(matched.id, true);
                    favRestored++;
                }
            }
            int playlistsRestored = 0;
            for (BackupManager.BackupPlaylist bp : payload.playlists) {
                List<Song> matchedSongs = new ArrayList<>();
                for (String p : bp.songPaths) {
                    Song matched = byPath.get(p);
                    if (matched != null) matchedSongs.add(matched);
                }
                createPlaylistSync(bp.name, bp.description, matchedSongs);
                playlistsRestored++;
            }
            if (callback != null) callback.onResult(new int[]{favRestored, playlistsRestored});
        });
    }

    public void importM3uPlaylist(@NonNull Uri uri, Callback<Boolean> callback) {
        ioExecutor.execute(() -> {
            BackupManager.M3uImportResult res = backupManager.importPlaylistM3u(uri);
            if (res == null) {
                if (callback != null) callback.onResult(false);
                return;
            }
            List<Song> songs = songDao.getAllSongsOnce();
            Map<String, Song> byPath = new HashMap<>();
            Map<String, Song> byName = new HashMap<>();
            for (Song s : songs) {
                byPath.put(!s.filePath.trim().isEmpty() ? s.filePath : s.contentUri, s);
                int slash = s.filePath.lastIndexOf('/');
                byName.put(slash >= 0 ? s.filePath.substring(slash + 1) : s.filePath, s);
            }
            List<Song> matched = new ArrayList<>();
            for (String p : res.paths) {
                Song s = byPath.get(p);
                if (s == null) {
                    int slash = p.lastIndexOf('/');
                    s = byName.get(slash >= 0 ? p.substring(slash + 1) : p);
                }
                if (s != null) matched.add(s);
            }
            createPlaylistSync(res.name, "Imported M3U playlist", matched);
            if (callback != null) callback.onResult(true);
        });
    }

    public void exportPlaylistM3u(@NonNull Uri uri, long playlistId, Callback<Boolean> callback) {
        ioExecutor.execute(() -> {
            List<PlaylistWithSongs> all = playlistDao.getPlaylistsWithSongsOnce();
            PlaylistWithSongs found = null;
            for (PlaylistWithSongs pw : all) {
                if (pw.playlist.id == playlistId) {
                    found = pw;
                    break;
                }
            }
            boolean ok = found != null && backupManager.exportPlaylistM3u(uri, found);
            if (callback != null) callback.onResult(ok);
        });
    }
}

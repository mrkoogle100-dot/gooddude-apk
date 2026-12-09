package com.example.data.scanner;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.Song;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class BackupManager {

    public static class BackupPlaylist {
        @NonNull
        public final String name;
        @NonNull
        public final String description;
        @NonNull
        public final List<String> songPaths;

        public BackupPlaylist(@NonNull String name, @NonNull String description, @NonNull List<String> songPaths) {
            this.name = name;
            this.description = description;
            this.songPaths = songPaths;
        }
    }

    public static class LibraryBackupPayload {
        public final int version;
        public final long exportedAt;
        @NonNull
        public final List<String> favoritePaths;
        @NonNull
        public final List<BackupPlaylist> playlists;

        public LibraryBackupPayload(int version, long exportedAt, @NonNull List<String> favoritePaths, @NonNull List<BackupPlaylist> playlists) {
            this.version = version;
            this.exportedAt = exportedAt;
            this.favoritePaths = favoritePaths;
            this.playlists = playlists;
        }
    }

    public static class M3uImportResult {
        @NonNull
        public final String name;
        @NonNull
        public final List<String> paths;

        public M3uImportResult(@NonNull String name, @NonNull List<String> paths) {
            this.name = name;
            this.paths = paths;
        }
    }

    private final Context context;

    public BackupManager(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean exportBackupToUri(@NonNull Uri uri, @NonNull List<Song> songs, @NonNull List<PlaylistWithSongs> playlists) {
        try {
            JSONArray favArr = new JSONArray();
            for (Song s : songs) {
                if (s.isFavorite) {
                    favArr.put(!s.filePath.trim().isEmpty() ? s.filePath : s.contentUri);
                }
            }
            JSONArray plArr = new JSONArray();
            for (PlaylistWithSongs pw : playlists) {
                JSONObject obj = new JSONObject();
                obj.put("name", pw.playlist.name);
                obj.put("description", pw.playlist.description);
                JSONArray paths = new JSONArray();
                for (Song s : pw.songs) {
                    paths.put(!s.filePath.trim().isEmpty() ? s.filePath : s.contentUri);
                }
                obj.put("songPaths", paths);
                plArr.put(obj);
            }
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("exportedAt", System.currentTimeMillis());
            root.put("favoritePaths", favArr);
            root.put("playlists", plArr);

            try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
                if (os == null) return false;
                try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                    writer.write(root.toString(2));
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Nullable
    public LibraryBackupPayload readBackupFromUri(@NonNull Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            return parseBackupJson(sb.toString());
        } catch (Throwable ignored) {
            return null;
        }
    }

    @NonNull
    public static String serializeBackupJson(@NonNull LibraryBackupPayload payload) throws Exception {
        JSONObject root = new JSONObject();
        root.put("version", payload.version);
        root.put("exportedAt", payload.exportedAt);
        JSONArray favArr = new JSONArray(payload.favoritePaths);
        root.put("favoritePaths", favArr);
        JSONArray plArr = new JSONArray();
        for (BackupPlaylist bp : payload.playlists) {
            JSONObject obj = new JSONObject();
            obj.put("name", bp.name);
            obj.put("description", bp.description);
            obj.put("songPaths", new JSONArray(bp.songPaths));
            plArr.put(obj);
        }
        root.put("playlists", plArr);
        return root.toString(2);
    }

    @NonNull
    public static LibraryBackupPayload parseBackupJson(@NonNull String raw) throws Exception {
        JSONObject root = new JSONObject(raw);
        int version = root.optInt("version", 1);
        long exportedAt = root.optLong("exportedAt", System.currentTimeMillis());
        List<String> favs = new ArrayList<>();
        JSONArray favArr = root.optJSONArray("favoritePaths");
        if (favArr != null) {
            for (int i = 0; i < favArr.length(); i++) favs.add(favArr.getString(i));
        }
        List<BackupPlaylist> pls = new ArrayList<>();
        JSONArray plArr = root.optJSONArray("playlists");
        if (plArr != null) {
            for (int i = 0; i < plArr.length(); i++) {
                JSONObject o = plArr.getJSONObject(i);
                List<String> paths = new ArrayList<>();
                JSONArray pArr = o.optJSONArray("songPaths");
                if (pArr != null) {
                    for (int j = 0; j < pArr.length(); j++) paths.add(pArr.getString(j));
                }
                pls.add(new BackupPlaylist(o.optString("name", "Playlist"), o.optString("description", ""), paths));
            }
        }
        return new LibraryBackupPayload(version, exportedAt, favs, pls);
    }

    public boolean exportPlaylistM3u(@NonNull Uri uri, @NonNull PlaylistWithSongs playlist) {
        try {
            StringBuilder sb = new StringBuilder("#EXTM3U\n");
            for (Song song : playlist.songs) {
                long sec = Math.max(0L, song.durationMs / 1000L);
                sb.append("#EXTINF:").append(sec).append(',').append(song.artist).append(" - ").append(song.title).append('\n');
                sb.append(!song.filePath.trim().isEmpty() ? song.filePath : song.contentUri).append('\n');
            }
            try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
                if (os == null) return false;
                try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                    writer.write(sb.toString());
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Nullable
    public M3uImportResult importPlaylistM3u(@NonNull Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            List<String> paths = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) paths.add(trimmed);
            }
            String seg = uri.getLastPathSegment();
            String name = "Imported Playlist";
            if (seg != null) {
                int slash = seg.lastIndexOf('/');
                String file = slash >= 0 ? seg.substring(slash + 1) : seg;
                int dot = file.lastIndexOf('.');
                String clean = dot > 0 ? file.substring(0, dot) : file;
                if (!clean.trim().isEmpty()) name = clean;
            }
            return new M3uImportResult(name, paths);
        } catch (Throwable ignored) {
            return null;
        }
    }
}

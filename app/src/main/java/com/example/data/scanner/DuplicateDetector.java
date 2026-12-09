package com.example.data.scanner;

import android.app.PendingIntent;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.data.model.DuplicateGroup;
import com.example.data.model.Song;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DuplicateDetector {
    public interface ProgressCallback {
        void onProgress(int current, int total);
    }

    private final Context context;

    public DuplicateDetector(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    public List<DuplicateGroup> scanForDuplicates(@NonNull List<Song> songs, @Nullable ProgressCallback callback) {
        if (songs.size() < 2) return Collections.emptyList();

        Map<Long, List<Song>> sizeBuckets = new HashMap<>();
        for (Song song : songs) {
            if (song.sizeBytes <= 0L) continue;
            List<Song> bucket = sizeBuckets.get(song.sizeBytes);
            if (bucket == null) {
                bucket = new ArrayList<>();
                sizeBuckets.put(song.sizeBytes, bucket);
            }
            bucket.add(song);
        }

        List<Song> candidates = new ArrayList<>();
        for (List<Song> bucket : sizeBuckets.values()) {
            if (bucket.size() > 1) candidates.addAll(bucket);
        }

        int total = candidates.size();
        if (total == 0) return Collections.emptyList();

        Map<String, List<Song>> hashGroups = new HashMap<>();
        for (int i = 0; i < candidates.size(); i++) {
            if (callback != null) callback.onProgress(i + 1, total);
            Song song = candidates.get(i);
            String hash = computeSha256(Uri.parse(song.contentUri));
            if (hash == null) continue;
            List<Song> list = hashGroups.get(hash);
            if (list == null) {
                list = new ArrayList<>();
                hashGroups.put(hash, list);
            }
            list.add(song);
        }

        List<DuplicateGroup> result = new ArrayList<>();
        for (Map.Entry<String, List<Song>> entry : hashGroups.entrySet()) {
            List<Song> list = entry.getValue();
            if (list.size() > 1) {
                Collections.sort(list, Comparator.comparingLong((Song s) -> s.dateAddedSec).thenComparing(s -> s.filePath));
                Song first = list.get(0);
                result.add(new DuplicateGroup(entry.getKey(), first.sizeBytes, first.durationMs, list));
            }
        }
        Collections.sort(result, (a, b) -> Long.compare(b.getWastedBytes(), a.getWastedBytes()));
        return result;
    }

    @Nullable
    private String computeSha256(Uri uri) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
                if (stream == null) return null;
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = stream.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            byte[] bytes = digest.digest();
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format(Locale.US, "%02x", b & 0xFF));
            }
            return hex.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    public PendingIntent createDeleteRequestPendingIntent(@NonNull List<Song> songsToDelete) {
        if (songsToDelete.isEmpty()) return null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            List<Uri> uris = new ArrayList<>();
            for (Song s : songsToDelete) uris.add(Uri.parse(s.contentUri));
            return MediaStore.createDeleteRequest(context.getContentResolver(), uris);
        }
        return null;
    }

    public int deleteLegacySongs(@NonNull List<Song> songsToDelete) {
        int deleted = 0;
        for (Song song : songsToDelete) {
            try {
                int rows = context.getContentResolver().delete(Uri.parse(song.contentUri), null, null);
                if (rows > 0) deleted++;
            } catch (Throwable ignored) {
            }
        }
        return deleted;
    }
}

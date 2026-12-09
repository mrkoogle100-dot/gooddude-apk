package com.example.data.scanner;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.annotation.NonNull;

import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MediaStoreScanner {
    public interface ProgressCallback {
        void onProgress(int count);
    }

    private static final Set<String> SUPPORTED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "wma", "aif", "aiff"
    ));

    private static final List<String> EXCLUDED_SYSTEM_PREFIXES = Arrays.asList(
            "/Android/data/",
            "/Android/obb/",
            "/Notifications/",
            "/Ringtones/",
            "/Alarms/",
            "/.cache/",
            "/WhatsApp/Media/WhatsApp Voice Notes/",
            "/WhatsApp/Media/WhatsApp Audio/Sent/"
    );

    private final Context context;

    public MediaStoreScanner(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    public List<Song> scanDeviceAudio(
            @NonNull UserSettings settings,
            @NonNull Map<Long, Song> existingSongsById,
            ProgressCallback callback
    ) {
        List<Song> discovered = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        Uri collectionUri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        List<String> projectionList = new ArrayList<>(Arrays.asList(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATE_MODIFIED,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.TRACK,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.DATA
        ));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList.add(MediaStore.Audio.Media.GENRE);
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH);
        }

        String[] projection = projectionList.toArray(new String[0]);
        long minDurationMs = Math.max(0, settings.ignoreShortAudioSec) * 1000L;
        long minSizeBytes = Math.max(0, settings.ignoreSmallFilesKb) * 1024L;
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0 OR " + MediaStore.Audio.Media.MIME_TYPE + " LIKE 'audio/%'";
        String sortOrder = MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC";

        try (Cursor cursor = resolver.query(collectionUri, projection, selection, null, sortOrder)) {
            if (cursor == null) {
                if (callback != null) callback.onProgress(0);
                return discovered;
            }
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
            int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
            int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
            int albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM);
            int albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
            int durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
            int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE);
            int dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED);
            int dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED);
            int mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE);
            int trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK);
            int yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR);
            int dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA);
            int genreCol = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) : -1;
            int relPathCol = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) : -1;

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                long duration = cursor.getLong(durationCol);
                long size = cursor.getLong(sizeCol);
                if (duration < minDurationMs || size < minSizeBytes) continue;

                String filePath = dataCol >= 0 && cursor.getString(dataCol) != null ? cursor.getString(dataCol) : "";
                String relPath = relPathCol >= 0 && cursor.getString(relPathCol) != null ? cursor.getString(relPathCol) : "";
                String mime = cursor.getString(mimeCol) != null ? cursor.getString(mimeCol) : "";
                int dotIdx = filePath.lastIndexOf('.');
                String ext = (dotIdx >= 0 && dotIdx < filePath.length() - 1)
                        ? filePath.substring(dotIdx + 1).toLowerCase(Locale.ROOT) : "";

                if (!ext.isEmpty() && !SUPPORTED_EXTENSIONS.contains(ext) && !mime.startsWith("audio/")) {
                    continue;
                }

                String effectivePath = !filePath.trim().isEmpty() ? filePath : relPath;
                if (containsAnyIgnoreCase(effectivePath, EXCLUDED_SYSTEM_PREFIXES)) {
                    continue;
                }

                File folderFile = !filePath.trim().isEmpty() ? new File(filePath).getParentFile() : null;
                String folderPath = folderFile != null
                        ? folderFile.getAbsolutePath()
                        : (trimTrailingSlash(relPath).isEmpty() ? "Internal Storage" : trimTrailingSlash(relPath));
                String folderName;
                if (folderFile != null && folderFile.getName() != null && !folderFile.getName().isEmpty()) {
                    folderName = folderFile.getName();
                } else {
                    String trimmed = trimTrailingSlash(relPath);
                    int slash = trimmed.lastIndexOf('/');
                    String part = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
                    folderName = part.trim().isEmpty() ? "Music" : part;
                }

                boolean isPrimary = folderPath.toLowerCase(Locale.ROOT).contains("/emulated/0") || !relPath.trim().isEmpty();
                if (!settings.scanInternalStorage && isPrimary) continue;
                if (!settings.scanExternalStorage && !isPrimary) continue;

                boolean excluded = false;
                for (String ex : settings.excludedFolders) {
                    if (folderPath.equalsIgnoreCase(ex)) {
                        excluded = true;
                        break;
                    }
                }
                if (excluded) continue;

                if (!settings.includedFolders.isEmpty()) {
                    boolean included = false;
                    String lowerFolder = folderPath.toLowerCase(Locale.ROOT);
                    for (String inc : settings.includedFolders) {
                        if (lowerFolder.startsWith(inc.toLowerCase(Locale.ROOT))) {
                            included = true;
                            break;
                        }
                    }
                    if (!included) continue;
                }

                long albumId = cursor.getLong(albumIdCol);
                String contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString();
                String albumArtUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString();

                String rawTitle = safeStr(cursor.getString(titleCol));
                if (rawTitle.trim().isEmpty()) {
                    rawTitle = stripExtension(new File(filePath).getName());
                    if (rawTitle.trim().isEmpty()) rawTitle = "Unknown Track";
                }
                String rawArtist = safeStr(cursor.getString(artistCol));
                if (rawArtist.trim().isEmpty() || "<unknown>".equals(rawArtist)) rawArtist = "Unknown Artist";

                String rawAlbum = safeStr(cursor.getString(albumCol));
                if (rawAlbum.trim().isEmpty() || "<unknown>".equals(rawAlbum)) rawAlbum = "Unknown Album";

                String genre = genreCol >= 0 ? safeStr(cursor.getString(genreCol)) : "";
                if (genre.trim().isEmpty()) genre = "Unknown";

                Song existing = existingSongsById.get(id);
                discovered.add(new Song(
                        id,
                        contentUri,
                        rawTitle,
                        rawArtist,
                        rawAlbum,
                        albumId,
                        albumArtUri,
                        genre,
                        cursor.getInt(trackCol) % 1000,
                        cursor.getInt(yearCol),
                        duration,
                        size,
                        cursor.getLong(dateAddedCol),
                        cursor.getLong(dateModCol),
                        mime,
                        folderPath,
                        folderName,
                        filePath,
                        existing != null ? existing.playCount : 0,
                        existing != null ? existing.lastPlayedAt : 0L,
                        existing != null && existing.isFavorite
                ));
                if (callback != null && discovered.size() % 25 == 0) {
                    callback.onProgress(discovered.size());
                }
            }
        } catch (Throwable ignored) {
        }
        if (callback != null) callback.onProgress(discovered.size());
        return discovered;
    }

    private static boolean containsAnyIgnoreCase(String target, List<String> needles) {
        String lower = target.toLowerCase(Locale.ROOT);
        for (String n : needles) {
            if (lower.contains(n.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    private static String trimTrailingSlash(String s) {
        if (s == null) return "";
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '/') end--;
        return s.substring(0, end);
    }

    private static String stripExtension(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }
}

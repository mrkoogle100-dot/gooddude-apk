package com.example.util;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.palette.graphics.Palette;

import com.example.data.model.Song;

import java.io.File;
import java.io.InputStream;
import java.util.Locale;

public final class Formatters {

    public static class AudioTechnicalInfo {
        @Nullable public final Integer bitrateKbps;
        @Nullable public final Integer sampleRateHz;
        @NonNull public final String codec;

        public AudioTechnicalInfo(@Nullable Integer bitrateKbps, @Nullable Integer sampleRateHz, @NonNull String codec) {
            this.bitrateKbps = bitrateKbps;
            this.sampleRateHz = sampleRateHz;
            this.codec = codec;
        }
    }

    public static class RingtoneResult {
        public static final int STATUS_SUCCESS = 0;
        public static final int STATUS_NEEDS_PERMISSION = 1;
        public static final int STATUS_ERROR = 2;

        public final int status;
        @Nullable public final String message;

        public RingtoneResult(int status, @Nullable String message) {
            this.status = status;
            this.message = message;
        }
    }

    private Formatters() {}

    @NonNull
    public static String formatDuration(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long hours = totalSec / 3600L;
        long mins = (totalSec % 3600L) / 60L;
        long secs = totalSec % 60L;
        if (hours > 0L) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", hours, mins, secs);
        }
        return String.format(Locale.getDefault(), "%d:%02d", mins, secs);
    }

    @NonNull
    public static String formatFileSize(long bytes) {
        if (bytes <= 0L) return "0 B";
        double kb = bytes / 1024.0;
        double mb = kb / 1024.0;
        double gb = mb / 1024.0;
        if (gb >= 1.0) return String.format(Locale.getDefault(), "%.2f GB", gb);
        if (mb >= 1.0) return String.format(Locale.getDefault(), "%.1f MB", mb);
        return String.format(Locale.getDefault(), "%.0f KB", kb);
    }

    @NonNull
    public static AudioTechnicalInfo readAudioTechnicalInfo(@NonNull Context context, @NonNull Song song) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, Uri.parse(song.contentUri));
            String brStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            Integer bitrate = brStr != null ? Integer.parseInt(brStr) / 1000 : null;
            Integer sampleRate = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                String srStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE);
                if (srStr != null) sampleRate = Integer.parseInt(srStr);
            }
            return new AudioTechnicalInfo(bitrate, sampleRate, song.getFormatLabel());
        } catch (Throwable ignored) {
            return new AudioTechnicalInfo(null, null, song.getFormatLabel());
        } finally {
            try {
                retriever.release();
            } catch (Throwable ignored) {
            }
        }
    }

    @Nullable
    public static int[] extractArtworkPalette(@NonNull Context context, @NonNull Song song) {
        Bitmap bmp = null;
        try (InputStream is = context.getContentResolver().openInputStream(Uri.parse(song.albumArtUri))) {
            if (is != null) bmp = BitmapFactory.decodeStream(is);
        } catch (Throwable ignored) {
        }

        if (bmp == null) {
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            try {
                retriever.setDataSource(context, Uri.parse(song.contentUri));
                byte[] bytes = retriever.getEmbeddedPicture();
                if (bytes != null) bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            } catch (Throwable ignored) {
            } finally {
                try {
                    retriever.release();
                } catch (Throwable ignored) {
                }
            }
        }
        if (bmp == null) return null;

        Palette palette = Palette.from(bmp).generate();
        int dominant = palette.getDarkVibrantColor(
                palette.getVibrantColor(palette.getDarkMutedColor(0xFF181818))
        );
        int vibrant = palette.getVibrantColor(palette.getLightVibrantColor(0xFF1ED760));
        return new int[]{dominant, vibrant};
    }

    public static void shareAudioSong(@NonNull Context context, @NonNull Song song) {
        Uri uriToShare;
        if (!song.filePath.trim().isEmpty() && new File(song.filePath).exists()) {
            try {
                uriToShare = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", new File(song.filePath));
            } catch (Throwable ignored) {
                uriToShare = Uri.parse(song.contentUri);
            }
        } else {
            uriToShare = Uri.parse(song.contentUri);
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(!song.mimeType.trim().isEmpty() ? song.mimeType : "audio/*");
        intent.putExtra(Intent.EXTRA_STREAM, uriToShare);
        intent.putExtra(Intent.EXTRA_SUBJECT, song.title + " - " + song.artist);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "Share \"" + song.title + "\""));
    }

    @NonNull
    public static RingtoneResult setSongAsRingtone(@NonNull Context context, @NonNull Song song) {
        if (!Settings.System.canWrite(context)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS);
            intent.setData(Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return new RingtoneResult(RingtoneResult.STATUS_NEEDS_PERMISSION, null);
        }
        try {
            Uri uri = Uri.parse(song.contentUri);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.IS_RINGTONE, true);
            try {
                context.getContentResolver().update(uri, values, null, null);
            } catch (Throwable ignored) {
            }
            RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri);
            return new RingtoneResult(RingtoneResult.STATUS_SUCCESS, null);
        } catch (Throwable t) {
            return new RingtoneResult(RingtoneResult.STATUS_ERROR, t.getMessage() != null ? t.getMessage() : "Failed to set ringtone.");
        }
    }
}

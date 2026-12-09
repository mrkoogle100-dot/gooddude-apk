package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import androidx.palette.graphics.Palette
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", mins, secs)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.getDefault(), "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        else -> String.format(Locale.getDefault(), "%.0f KB", kb)
    }
}

data class AudioTechnicalInfo(
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val codec: String,
)

suspend fun readAudioTechnicalInfo(context: Context, song: Song): AudioTechnicalInfo =
    withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, Uri.parse(song.contentUri))
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()?.div(1000)
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
            } else null
            AudioTechnicalInfo(
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate,
                codec = song.formatLabel,
            )
        }.getOrElse {
            AudioTechnicalInfo(null, null, song.formatLabel)
        }.also {
            runCatching { retriever.release() }
        }
    }

suspend fun extractArtworkPalette(context: Context, song: Song): Pair<Color, Color>? =
    withContext(Dispatchers.IO) {
        val bmp: Bitmap? = runCatching {
            context.contentResolver.openInputStream(Uri.parse(song.albumArtUri))?.use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull() ?: runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(song.contentUri))
                val bytes = retriever.embeddedPicture
                if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
            } finally {
                retriever.release()
            }
        }.getOrNull()

        if (bmp == null) return@withContext null
        val palette = Palette.from(bmp).generate()
        val dominant = palette.getDarkVibrantColor(
            palette.getVibrantColor(palette.getDarkMutedColor(0xFF15192B.toInt())),
        )
        val vibrant = palette.getVibrantColor(palette.getLightVibrantColor(0xFF00E5FF.toInt()))
        Color(dominant) to Color(vibrant)
    }

fun shareAudioSong(context: Context, song: Song) {
    val uriToShare: Uri = if (song.filePath.isNotBlank() && File(song.filePath).exists()) {
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(song.filePath))
        }.getOrElse { Uri.parse(song.contentUri) }
    } else {
        Uri.parse(song.contentUri)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = song.mimeType.ifBlank { "audio/*" }
        putExtra(Intent.EXTRA_STREAM, uriToShare)
        putExtra(Intent.EXTRA_SUBJECT, "${song.title} - ${song.artist}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share \"${song.title}\""))
}

sealed class RingtoneResult {
    data object Success : RingtoneResult()
    data object NeedsWriteSettingsPermission : RingtoneResult()
    data class Error(val message: String) : RingtoneResult()
}

fun setSongAsRingtone(context: Context, song: Song): RingtoneResult {
    if (!Settings.System.canWrite(context)) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return RingtoneResult.NeedsWriteSettingsPermission
    }
    return runCatching {
        val uri = Uri.parse(song.contentUri)
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.IS_RINGTONE, true)
        }
        runCatching { context.contentResolver.update(uri, values, null, null) }
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
        RingtoneResult.Success
    }.getOrElse {
        RingtoneResult.Error(it.message ?: "Failed to set ringtone on this device.")
    }
}

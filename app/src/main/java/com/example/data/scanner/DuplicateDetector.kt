package com.example.data.scanner

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.model.DuplicateGroup
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class DuplicateDetector(private val context: Context) {

    /**
     * Finds genuine byte-for-byte duplicate audio files.
     * Two different songs with matching names or metadata are never grouped
     * unless their exact file sizes AND SHA-256 content hashes match.
     */
    suspend fun scanForDuplicates(
        songs: List<Song>,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        if (songs.size < 2) return@withContext emptyList()

        // First bucket strictly by exact file size (> 0) so we only hash candidate pairs.
        val sizeBuckets = songs
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .filterValues { it.size > 1 }

        val candidates = sizeBuckets.values.flatten()
        val total = candidates.size
        if (total == 0) return@withContext emptyList()

        val hashGroups = mutableMapOf<String, MutableList<Song>>()
        candidates.forEachIndexed { idx, song ->
            onProgress(idx + 1, total)
            val hash = computeSha256(Uri.parse(song.contentUri)) ?: return@forEachIndexed
            hashGroups.getOrPut(hash) { mutableListOf() }.add(song)
        }

        hashGroups.entries
            .filter { it.value.size > 1 }
            .map { (hash, list) ->
                val sorted = list.sortedWith(compareBy<Song> { it.dateAddedSec }.thenBy { it.filePath })
                DuplicateGroup(
                    hash = hash,
                    fileSizeBytes = sorted.first().sizeBytes,
                    durationMs = sorted.first().durationMs,
                    songs = sorted,
                )
            }
            .sortedByDescending { it.wastedBytes }
    }

    private fun computeSha256(uri: Uri): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(16 * 1024)
                var read: Int
                while (stream.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    fun createDeleteRequestPendingIntent(songsToDelete: List<Song>): PendingIntent? {
        if (songsToDelete.isEmpty()) return null
        val uris = songsToDelete.map { Uri.parse(it.contentUri) }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MediaStore.createDeleteRequest(context.contentResolver, uris)
        } else {
            null
        }
    }

    suspend fun deleteLegacySongs(songsToDelete: List<Song>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        songsToDelete.forEach { song ->
            runCatching {
                val rows = context.contentResolver.delete(Uri.parse(song.contentUri), null, null)
                if (rows > 0) deleted++
            }
        }
        deleted
    }
}

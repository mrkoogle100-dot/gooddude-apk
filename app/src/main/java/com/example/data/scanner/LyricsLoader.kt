package com.example.data.scanner

import android.content.Context
import android.net.Uri
import com.example.data.db.LyricsDao
import com.example.data.model.LyricLine
import com.example.data.model.LyricsDocument
import com.example.data.model.LyricsSource
import com.example.data.model.SavedLyricsEntity
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset

class LyricsLoader(
    private val context: Context,
    private val lyricsDao: LyricsDao,
) {
    private val lrcLineRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    suspend fun loadLyricsForSong(song: Song, defaultOffsetMs: Long = 0L): LyricsDocument =
        withContext(Dispatchers.IO) {
            // 1. Check locally saved/edited lyrics in Room first
            val saved = lyricsDao.getLyrics(song.id)
            if (saved != null && saved.rawLyrics.isNotBlank()) {
                return@withContext LyricsDocument(
                    songId = song.id,
                    lines = parseLyricsText(saved.rawLyrics),
                    source = LyricsSource.LOCAL_SAVED,
                    offsetMs = saved.offsetMs,
                )
            }

            // 2. Check sidecar .lrc file next to audio file
            if (song.filePath.isNotBlank()) {
                val lrcFile = File(song.filePath.substringBeforeLast('.') + ".lrc")
                if (lrcFile.exists() && lrcFile.canRead()) {
                    val text = runCatching { lrcFile.readText() }.getOrNull()
                    if (!text.isNullOrBlank()) {
                        return@withContext LyricsDocument(
                            songId = song.id,
                            lines = parseLyricsText(text),
                            source = LyricsSource.LRC_FILE,
                            offsetMs = defaultOffsetMs,
                        )
                    }
                }
            }

            // 3. Inspect embedded USLT / LYRICS tags in audio file header if readable
            val embedded = extractEmbeddedLyrics(song)
            if (!embedded.isNullOrBlank()) {
                return@withContext LyricsDocument(
                    songId = song.id,
                    lines = parseLyricsText(embedded),
                    source = LyricsSource.EMBEDDED,
                    offsetMs = defaultOffsetMs,
                )
            }

            LyricsDocument(
                songId = song.id,
                lines = emptyList(),
                source = LyricsSource.NONE,
                offsetMs = defaultOffsetMs,
            )
        }

    suspend fun saveCustomLyrics(songId: Long, rawText: String, offsetMs: Long) {
        lyricsDao.saveLyrics(
            SavedLyricsEntity(
                songId = songId,
                rawLyrics = rawText.trim(),
                offsetMs = offsetMs,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updateOffset(songId: Long, offsetMs: Long, currentRawText: String) {
        val existing = lyricsDao.getLyrics(songId)
        if (existing != null) {
            lyricsDao.updateOffset(songId, offsetMs)
        } else if (currentRawText.isNotBlank()) {
            lyricsDao.saveLyrics(
                SavedLyricsEntity(
                    songId = songId,
                    rawLyrics = currentRawText,
                    offsetMs = offsetMs,
                ),
            )
        }
    }

    suspend fun importLyricsFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    fun parseLyricsText(raw: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        val rawLines = raw.lines()
        var foundTimestamps = false

        for (line in rawLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val matches = lrcLineRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                foundTimestamps = true
                // Handle multi-timestamp lines e.g. [00:12.00][01:02.00]Chorus
                val lastMatch = matches.last()
                val textPart = lastMatch.groupValues[4].trim()
                if (textPart.isNotEmpty() || matches.size == 1) {
                    for (m in matches) {
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val ms = when (fracStr.length) {
                            0 -> 0L
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            else -> fracStr.take(3).toLongOrNull() ?: 0L
                        }
                        val totalMs = min * 60_000L + sec * 1_000L + ms
                        result += LyricLine(timestampMs = totalMs, text = textPart.ifBlank { "♪" })
                    }
                }
            } else if (!trimmed.matches(Regex("""\[(ti|ar|al|by|offset|length|re|ve):.*]""", RegexOption.IGNORE_CASE))) {
                result += LyricLine(timestampMs = null, text = trimmed)
            }
        }

        return if (foundTimestamps) {
            result.sortedBy { it.timestampMs ?: Long.MAX_VALUE }
        } else {
            result
        }
    }

    /**
     * Lightweight ID3v2 USLT frame scanner for local MP3 files without external native dependencies.
     */
    private fun extractEmbeddedLyrics(song: Song): String? {
        return runCatching {
            val uri = Uri.parse(song.contentUri)
            val header = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(128 * 1024)
                val n = stream.read(buf)
                if (n > 0) buf.copyOf(n) else return null
            } ?: return null

            if (header.size < 10 || header[0].toInt().toChar() != 'I' || header[1].toInt().toChar() != 'D' || header[2].toInt().toChar() != '3') {
                return null
            }
            val major = header[3].toInt() and 0xFF
            if (major < 3) return null

            val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                ((header[7].toInt() and 0x7F) shl 14) or
                ((header[8].toInt() and 0x7F) shl 7) or
                (header[9].toInt() and 0x7F)

            val limit = minOf(header.size, tagSize + 10)
            var pos = 10
            while (pos + 10 <= limit) {
                val frameId = String(header, pos, 4, Charsets.ISO_8859_1)
                if (frameId.all { it == '\u0000' }) break
                val frameSize = if (major == 4) {
                    ((header[pos + 4].toInt() and 0x7F) shl 21) or
                        ((header[pos + 5].toInt() and 0x7F) shl 14) or
                        ((header[pos + 6].toInt() and 0x7F) shl 7) or
                        (header[pos + 7].toInt() and 0x7F)
                } else {
                    ((header[pos + 4].toInt() and 0xFF) shl 24) or
                        ((header[pos + 5].toInt() and 0xFF) shl 16) or
                        ((header[pos + 6].toInt() and 0xFF) shl 8) or
                        (header[pos + 7].toInt() and 0xFF)
                }
                if (frameSize <= 0 || pos + 10 + frameSize > limit) break

                if (frameId == "USLT") {
                    val payloadStart = pos + 10
                    val encoding = header[payloadStart].toInt() and 0xFF
                    // Skip 1 byte encoding + 3 bytes language
                    var textStart = payloadStart + 4
                    val charset: Charset = when (encoding) {
                        1 -> Charsets.UTF_16
                        2 -> Charsets.UTF_16BE
                        3 -> Charsets.UTF_8
                        else -> Charsets.ISO_8859_1
                    }
                    // Skip short content descriptor terminated by null
                    if (encoding == 1 || encoding == 2) {
                        while (textStart + 1 < payloadStart + frameSize) {
                            if (header[textStart].toInt() == 0 && header[textStart + 1].toInt() == 0) {
                                textStart += 2
                                break
                            }
                            textStart += 2
                        }
                    } else {
                        while (textStart < payloadStart + frameSize) {
                            if (header[textStart].toInt() == 0) {
                                textStart += 1
                                break
                            }
                            textStart++
                        }
                    }
                    val len = (payloadStart + frameSize) - textStart
                    if (len > 0) {
                        return String(header, textStart, len, charset).trim().ifBlank { null }
                    }
                }
                pos += 10 + frameSize
            }
            null
        }.getOrNull()
    }
}

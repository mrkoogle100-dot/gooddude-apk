package com.example.data.scanner;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.data.db.LyricsDao;
import com.example.data.model.LyricLine;
import com.example.data.model.LyricsDocument;
import com.example.data.model.LyricsSource;
import com.example.data.model.SavedLyricsEntity;
import com.example.data.model.Song;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LyricsLoader {
    private static final Pattern LRC_LINE_PATTERN = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)");
    private static final Pattern LRC_META_PATTERN = Pattern.compile("\\[(ti|ar|al|by|offset|length|re|ve):.*]", Pattern.CASE_INSENSITIVE);

    private final Context context;
    private final LyricsDao lyricsDao;

    public LyricsLoader(@NonNull Context context, @NonNull LyricsDao lyricsDao) {
        this.context = context.getApplicationContext();
        this.lyricsDao = lyricsDao;
    }

    @NonNull
    public LyricsDocument loadLyricsForSong(@NonNull Song song, long defaultOffsetMs) {
        SavedLyricsEntity saved = lyricsDao.getLyrics(song.id);
        if (saved != null && !saved.rawLyrics.trim().isEmpty()) {
            return new LyricsDocument(song.id, parseLyricsText(saved.rawLyrics), LyricsSource.LOCAL_SAVED, saved.offsetMs);
        }

        if (!song.filePath.trim().isEmpty()) {
            int dot = song.filePath.lastIndexOf('.');
            String base = dot > 0 ? song.filePath.substring(0, dot) : song.filePath;
            File lrcFile = new File(base + ".lrc");
            if (lrcFile.exists() && lrcFile.canRead()) {
                String text = readFileText(lrcFile);
                if (text != null && !text.trim().isEmpty()) {
                    return new LyricsDocument(song.id, parseLyricsText(text), LyricsSource.LRC_FILE, defaultOffsetMs);
                }
            }
        }

        String embedded = extractEmbeddedLyrics(song);
        if (embedded != null && !embedded.trim().isEmpty()) {
            return new LyricsDocument(song.id, parseLyricsText(embedded), LyricsSource.EMBEDDED, defaultOffsetMs);
        }

        return new LyricsDocument(song.id, Collections.emptyList(), LyricsSource.NONE, defaultOffsetMs);
    }

    public void saveCustomLyrics(long songId, @NonNull String rawText, long offsetMs) {
        lyricsDao.saveLyrics(new SavedLyricsEntity(songId, rawText.trim(), offsetMs, System.currentTimeMillis()));
    }

    public void updateOffset(long songId, long offsetMs, @NonNull String currentRawText) {
        SavedLyricsEntity existing = lyricsDao.getLyrics(songId);
        if (existing != null) {
            lyricsDao.updateOffset(songId, offsetMs);
        } else if (!currentRawText.trim().isEmpty()) {
            lyricsDao.saveLyrics(new SavedLyricsEntity(songId, currentRawText, offsetMs, System.currentTimeMillis()));
        }
    }

    @Nullable
    public String importLyricsFromUri(@NonNull Uri uri) {
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            if (stream == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    @NonNull
    public List<LyricLine> parseLyricsText(@NonNull String raw) {
        List<LyricLine> result = new ArrayList<>();
        String[] rawLines = raw.split("\\r?\\n");
        boolean foundTimestamps = false;

        for (String line : rawLines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            Matcher matcher = LRC_LINE_PATTERN.matcher(trimmed);
            List<long[]> timestamps = new ArrayList<>();
            String textPart = trimmed;
            int lastEnd = 0;

            while (matcher.find()) {
                foundTimestamps = true;
                long min = parseLongSafe(matcher.group(1));
                long sec = parseLongSafe(matcher.group(2));
                String frac = matcher.group(3) != null ? matcher.group(3) : "";
                long ms;
                if (frac.isEmpty()) ms = 0L;
                else if (frac.length() == 1) ms = parseLongSafe(frac) * 100L;
                else if (frac.length() == 2) ms = parseLongSafe(frac) * 10L;
                else ms = parseLongSafe(frac.substring(0, 3));

                timestamps.add(new long[]{min * 60_000L + sec * 1_000L + ms});
                textPart = matcher.group(4) != null ? matcher.group(4).trim() : "";
                lastEnd = matcher.end();
            }

            if (!timestamps.isEmpty() && lastEnd > 0) {
                // Re-extract text after the final bracket in multi-tag lines like [00:10.00][01:00.00]Line
                int lastBracket = trimmed.lastIndexOf(']');
                if (lastBracket >= 0 && lastBracket + 1 <= trimmed.length()) {
                    textPart = trimmed.substring(lastBracket + 1).trim();
                }
                if (!textPart.isEmpty() || timestamps.size() == 1) {
                    String display = textPart.isEmpty() ? "\u266A" : textPart;
                    for (long[] ts : timestamps) {
                        result.add(new LyricLine(ts[0], display));
                    }
                }
            } else if (!LRC_META_PATTERN.matcher(trimmed).matches()) {
                result.add(new LyricLine(null, trimmed));
            }
        }

        if (foundTimestamps) {
            Collections.sort(result, Comparator.comparingLong(l -> l.timestampMs != null ? l.timestampMs : Long.MAX_VALUE));
        }
        return result;
    }

    @Nullable
    private String extractEmbeddedLyrics(@NonNull Song song) {
        try (InputStream stream = context.getContentResolver().openInputStream(Uri.parse(song.contentUri))) {
            if (stream == null) return null;
            byte[] buf = new byte[128 * 1024];
            int n = stream.read(buf);
            if (n < 10) return null;
            if (buf[0] != 'I' || buf[1] != 'D' || buf[2] != '3') return null;

            int major = buf[3] & 0xFF;
            if (major < 3) return null;

            int tagSize = ((buf[6] & 0x7F) << 21) | ((buf[7] & 0x7F) << 14) | ((buf[8] & 0x7F) << 7) | (buf[9] & 0x7F);
            int limit = Math.min(n, tagSize + 10);
            int pos = 10;
            while (pos + 10 <= limit) {
                if (buf[pos] == 0 && buf[pos + 1] == 0 && buf[pos + 2] == 0 && buf[pos + 3] == 0) break;
                String frameId = new String(buf, pos, 4, StandardCharsets.ISO_8859_1);
                int frameSize;
                if (major == 4) {
                    frameSize = ((buf[pos + 4] & 0x7F) << 21) | ((buf[pos + 5] & 0x7F) << 14) | ((buf[pos + 6] & 0x7F) << 7) | (buf[pos + 7] & 0x7F);
                } else {
                    frameSize = ((buf[pos + 4] & 0xFF) << 24) | ((buf[pos + 5] & 0xFF) << 16) | ((buf[pos + 6] & 0xFF) << 8) | (buf[pos + 7] & 0xFF);
                }
                if (frameSize <= 0 || pos + 10 + frameSize > limit) break;

                if ("USLT".equals(frameId)) {
                    int payloadStart = pos + 10;
                    int encoding = buf[payloadStart] & 0xFF;
                    int textStart = payloadStart + 4;
                    Charset charset;
                    switch (encoding) {
                        case 1: charset = StandardCharsets.UTF_16; break;
                        case 2: charset = StandardCharsets.UTF_16BE; break;
                        case 3: charset = StandardCharsets.UTF_8; break;
                        default: charset = StandardCharsets.ISO_8859_1; break;
                    }
                    if (encoding == 1 || encoding == 2) {
                        while (textStart + 1 < payloadStart + frameSize) {
                            if (buf[textStart] == 0 && buf[textStart + 1] == 0) {
                                textStart += 2;
                                break;
                            }
                            textStart += 2;
                        }
                    } else {
                        while (textStart < payloadStart + frameSize) {
                            if (buf[textStart] == 0) {
                                textStart++;
                                break;
                            }
                            textStart++;
                        }
                    }
                    int len = (payloadStart + frameSize) - textStart;
                    if (len > 0) {
                        String decoded = new String(buf, textStart, len, charset).trim();
                        if (!decoded.isEmpty()) return decoded;
                    }
                }
                pos += 10 + frameSize;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Nullable
    private String readFileText(File file) {
        try (InputStream is = new FileInputStream(file)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
            return baos.toString(StandardCharsets.UTF_8.name());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static long parseLongSafe(String s) {
        try {
            return Long.parseLong(s);
        } catch (Throwable ignored) {
            return 0L;
        }
    }
}

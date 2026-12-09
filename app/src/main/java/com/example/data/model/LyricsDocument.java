package com.example.data.model;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class LyricsDocument {
    public final long songId;
    @NonNull
    public final List<LyricLine> lines;
    @NonNull
    public final LyricsSource source;
    public final long offsetMs;

    public LyricsDocument(long songId, List<LyricLine> lines, @NonNull LyricsSource source, long offsetMs) {
        this.songId = songId;
        this.lines = lines != null ? lines : Collections.emptyList();
        this.source = source;
        this.offsetMs = offsetMs;
    }

    public boolean isSynced() {
        for (LyricLine line : lines) {
            if (line.timestampMs != null) return true;
        }
        return false;
    }

    @NonNull
    public String getRawText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) sb.append('\n');
            LyricLine line = lines.get(i);
            if (line.timestampMs != null) {
                long ts = Math.max(0L, line.timestampMs);
                long mins = ts / 60000L;
                long secs = (ts % 60000L) / 1000L;
                long cs = (ts % 1000L) / 10L;
                sb.append(String.format(Locale.US, "[%02d:%02d.%02d]%s", mins, secs, cs, line.text));
            } else {
                sb.append(line.text);
            }
        }
        return sb.toString();
    }
}

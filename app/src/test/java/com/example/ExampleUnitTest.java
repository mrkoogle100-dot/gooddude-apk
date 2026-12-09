package com.example;

import static org.junit.Assert.assertEquals;

import com.example.data.model.Song;
import com.example.util.Formatters;

import org.junit.Test;

public class ExampleUnitTest {

    @Test
    public void formatters_durationAndSize_areAccurate() {
        assertEquals("0:00", Formatters.formatDuration(0L));
        assertEquals("3:05", Formatters.formatDuration(185_000L));
        assertEquals("1:02:03", Formatters.formatDuration(3723_000L));
        assertEquals("2.0 MB", Formatters.formatFileSize(2L * 1024L * 1024L));
    }

    @Test
    public void song_formatLabel_detectsLosslessAndCompressed() {
        Song flac = new Song(1L, "content://media/1", "Test", "Artist", "Album", 1L, "", "Rock",
                1, 2025, 180_000L, 1024L, 100L, 100L, "audio/flac", "/Music", "Music", "/Music/test.flac", 0, 0L, false);
        assertEquals("FLAC", flac.getFormatLabel());

        Song mp3 = new Song(2L, "content://media/2", "Test2", "Artist", "Album", 1L, "", "Pop",
                2, 2025, 180_000L, 1024L, 100L, 100L, "audio/mpeg", "/Music", "Music", "/Music/test.mp3", 0, 0L, false);
        assertEquals("MP3", mp3.getFormatLabel());
    }
}

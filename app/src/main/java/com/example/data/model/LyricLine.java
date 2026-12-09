package com.example.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class LyricLine {
    @Nullable
    public final Long timestampMs;
    @NonNull
    public final String text;

    public LyricLine(@Nullable Long timestampMs, @NonNull String text) {
        this.timestampMs = timestampMs;
        this.text = text;
    }
}

package com.example.data.prefs;

public enum ArtworkShape {
    ROUNDED("Rounded"),
    CIRCLE("Vinyl Circle"),
    SHARP("Minimal Sharp");

    public final String label;

    ArtworkShape(String label) {
        this.label = label;
    }
}

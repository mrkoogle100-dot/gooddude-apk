package com.example.data.prefs;

public enum ThemeMode {
    SYSTEM("System Default"),
    DARK("Dark"),
    LIGHT("Light");

    public final String label;

    ThemeMode(String label) {
        this.label = label;
    }
}

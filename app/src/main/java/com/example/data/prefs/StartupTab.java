package com.example.data.prefs;

public enum StartupTab {
    HOME("Home"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists");

    public final String label;

    StartupTab(String label) {
        this.label = label;
    }
}

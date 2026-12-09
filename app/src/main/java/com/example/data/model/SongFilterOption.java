package com.example.data.model;

public enum SongFilterOption {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played");

    public final String label;

    SongFilterOption(String label) {
        this.label = label;
    }
}

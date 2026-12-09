package com.example.data.model;

public enum AlbumSortOption {
    TITLE_ASC("Title A-Z"),
    ARTIST_ASC("Artist"),
    SONG_COUNT("Most Songs"),
    YEAR_DESC("Newest");

    public final String label;

    AlbumSortOption(String label) {
        this.label = label;
    }
}

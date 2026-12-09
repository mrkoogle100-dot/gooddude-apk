package com.example.data.model;

public enum SongSortOption {
    TITLE_ASC("A to Z"),
    TITLE_DESC("Z to A"),
    RECENTLY_ADDED("Recently Added"),
    RECENTLY_PLAYED("Recently Played"),
    MOST_PLAYED("Most Played"),
    OLDEST_FIRST("Oldest First"),
    LONGEST_FIRST("Longest First"),
    SHORTEST_FIRST("Shortest First"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration");

    public final String label;

    SongSortOption(String label) {
        this.label = label;
    }
}

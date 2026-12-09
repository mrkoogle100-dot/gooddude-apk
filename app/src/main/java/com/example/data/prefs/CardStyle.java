package com.example.data.prefs;

public enum CardStyle {
    ELEVATED("Elevated"),
    OUTLINED("Outlined"),
    GLASS("Frosted");

    public final String label;

    CardStyle(String label) {
        this.label = label;
    }
}

package com.example.data.model;

public enum VisualizerStyle {
    WAVEFORM("Waveform"),
    BARS("Bars"),
    CIRCULAR("Circular"),
    SPECTRUM("Spectrum"),
    MINIMAL_PULSE("Minimal Pulse");

    public final String label;

    VisualizerStyle(String label) {
        this.label = label;
    }
}

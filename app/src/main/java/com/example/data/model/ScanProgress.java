package com.example.data.model;

import androidx.annotation.NonNull;

public class ScanProgress {
    public final boolean isScanning;
    public final int discoveredCount;
    @NonNull
    public final String statusText;

    public ScanProgress(boolean isScanning, int discoveredCount, @NonNull String statusText) {
        this.isScanning = isScanning;
        this.discoveredCount = discoveredCount;
        this.statusText = statusText;
    }
}

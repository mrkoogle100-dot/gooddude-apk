package com.example.data.prefs;

public enum AppThemeId {
    SPOTIFY_EMERALD("Spotify Dark", 0xFF1ED760, 0xFF1DB954, 0xFF121212, 0xFF181818),
    ANNIE_VIOLET("Annie Violet", 0xFFA855F7, 0xFF00D4FF, 0xFF090717, 0xFF14112B),
    AMOLED_BLACK("Pure AMOLED Black", 0xFF1ED760, 0xFF38BDF8, 0xFF000000, 0xFF121212),
    LIGHT_MINIMAL("Light Minimal", 0xFF1DB954, 0xFF121212, 0xFFFFFFFF, 0xFFF2F2F2),
    MIDNIGHT_BLUE("Midnight Blue", 0xFF60A5FA, 0xFF818CF8, 0xFF081226, 0xFF101E3A),
    COSMIC_MAGENTA("Cosmic Magenta", 0xFFEC4899, 0xFFA855F7, 0xFF15091D, 0xFF231030),
    OCEAN_TEAL("Ocean Teal", 0xFF2DD4BF, 0xFF38BDF8, 0xFF071A23, 0xFF0E2936),
    EMERALD_GREEN("Emerald Green", 0xFF34D399, 0xFF2DD4BF, 0xFF071A13, 0xFF0E2920),
    SUNSET_AMBER("Sunset Amber", 0xFFFB923C, 0xFFF43F5E, 0xFF1C100B, 0xFF2B1912),
    CRIMSON_VELVET("Crimson Velvet", 0xFFF43F5E, 0xFFA855F7, 0xFF1A0A12, 0xFF2A121E),
    CUSTOM("Custom Accent", 0xFF1ED760, 0xFF1DB954, 0xFF121212, 0xFF181818);

    public final String displayName;
    public final int accentArgb;
    public final int secondaryArgb;
    public final int bgArgb;
    public final int surfaceArgb;

    AppThemeId(String displayName, long accentArgb, long secondaryArgb, long bgArgb, long surfaceArgb) {
        this.displayName = displayName;
        this.accentArgb = (int) accentArgb;
        this.secondaryArgb = (int) secondaryArgb;
        this.bgArgb = (int) bgArgb;
        this.surfaceArgb = (int) surfaceArgb;
    }

    public boolean isLight() {
        return this == LIGHT_MINIMAL;
    }
}

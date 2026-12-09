package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.data.model.LyricLine;
import com.example.data.prefs.AppThemeId;
import com.example.data.prefs.SettingsRepository;
import com.example.data.scanner.LyricsLoader;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34, application = AnniePlayerApp.class)
public class ExampleRobolectricTest {

    @Test
    public void appName_isAnniePlayer() {
        Context ctx = ApplicationProvider.getApplicationContext();
        assertEquals("AnniePlayer", ctx.getString(R.string.app_name));
    }

    @Test
    public void lyricsParser_parsesSyncedLrcLines() {
        Context ctx = ApplicationProvider.getApplicationContext();
        AnniePlayerApp app = (AnniePlayerApp) ctx;
        LyricsLoader loader = app.container.lyricsLoader;
        List<LyricLine> lines = loader.parseLyricsText("[00:10.50]Hello AnniePlayer\n[00:25.00]Pure Studio Audio");
        assertEquals(2, lines.size());
        assertEquals(Long.valueOf(10500L), lines.get(0).timestampMs);
        assertEquals("Hello AnniePlayer", lines.get(0).text);
    }

    @Test
    public void settingsRepository_savesAndLoadsTheme() {
        Context ctx = ApplicationProvider.getApplicationContext();
        SettingsRepository repo = new SettingsRepository(ctx);
        repo.setTheme(AppThemeId.MIDNIGHT_BLUE);
        SettingsRepository reloaded = new SettingsRepository(ctx);
        assertEquals(AppThemeId.MIDNIGHT_BLUE, reloaded.getCurrentSettings().themeId);
    }

    @Test
    public void mainActivity_launchesWithSpotifyStyledShell() {
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            assertNotNull(activity.findViewById(R.id.toolbar_logo_card));
            assertNotNull(activity.findViewById(R.id.tab_home));
            assertNotNull(activity.findViewById(R.id.tab_songs));
            assertNotNull(activity.findViewById(R.id.tab_albums));
            assertNotNull(activity.findViewById(R.id.tab_artists));
            assertNotNull(activity.findViewById(R.id.tab_playlists));
            assertNotNull(activity.findViewById(R.id.tab_folders));
            assertNotNull(activity.findViewById(R.id.rv_home_quick_grid));
            View title = activity.findViewById(R.id.toolbar_title);
            assertNotNull(title);
            assertTrue(title.getVisibility() == View.VISIBLE);
        }
    }

    @Test
    public void settingsRepository_defaultsToSpotifyEmerald() {
        Context ctx = ApplicationProvider.getApplicationContext();
        ctx.getSharedPreferences("annie_player_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        SettingsRepository repo = new SettingsRepository(ctx);
        assertEquals(AppThemeId.SPOTIFY_EMERALD, repo.getCurrentSettings().themeId);
        assertEquals(0xFF1ED760, repo.getCurrentSettings().getActiveAccentColor());
    }

    @Test
    public void splashActivity_rendersAnniePlayerBranding() {
        try (ActivityController<SplashActivity> controller = Robolectric.buildActivity(SplashActivity.class).setup()) {
            SplashActivity activity = controller.get();
            assertNotNull(activity.findViewById(R.id.splash_logo_image));
            assertNotNull(activity.findViewById(R.id.splash_title));
            assertNotNull(activity.findViewById(R.id.splash_visualizer));
        }
    }
}

package com.example.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.ColorUtils;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.data.prefs.ArtworkShape;
import com.example.data.prefs.CardStyle;
import com.example.data.prefs.ThemeMode;
import com.example.data.prefs.UserSettings;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.ShapeAppearanceModel;

public final class ThemeHelper {
    private ThemeHelper() {}

    public static void applyNightMode(@NonNull UserSettings settings) {
        int mode;
        if (settings.themeId.isLight() || settings.themeMode == ThemeMode.LIGHT) {
            mode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (settings.themeMode == ThemeMode.DARK) {
            mode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
    }

    public static int resolveBackgroundColor(@NonNull UserSettings settings) {
        if (!settings.isDarkThemeActive()) return 0xFFFFFFFF;
        return settings.getActiveBackgroundColor();
    }

    public static int resolveSurfaceColor(@NonNull UserSettings settings) {
        if (!settings.isDarkThemeActive()) return 0xFFF2F2F2;
        return settings.themeId.surfaceArgb;
    }

    public static int resolveElevatedSurfaceColor(@NonNull UserSettings settings) {
        int base = resolveSurfaceColor(settings);
        if (!settings.isDarkThemeActive()) return 0xFFE8E8E8;
        return ColorUtils.blendARGB(base, 0xFF282828, 0.72f);
    }

    public static int resolveTextPrimary(@NonNull UserSettings settings) {
        return settings.isDarkThemeActive() ? 0xFFFFFFFF : 0xFF121212;
    }

    public static int resolveTextSecondary(@NonNull UserSettings settings) {
        return settings.isDarkThemeActive() ? 0xFFB3B3B3 : 0xFF5E5E5E;
    }

    public static void styleCard(@NonNull MaterialCardView card, @NonNull UserSettings settings, @NonNull Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        float radiusPx = Math.max(4f, Math.min(16f, settings.cornerRadiusDp)) * density;
        card.setRadius(radiusPx);

        int surface = resolveSurfaceColor(settings);
        int elevated = resolveElevatedSurfaceColor(settings);

        if (settings.cardStyle == CardStyle.GLASS) {
            int alphaSurface = Color.argb(200, Color.red(elevated), Color.green(elevated), Color.blue(elevated));
            card.setCardBackgroundColor(alphaSurface);
            card.setStrokeColor(settings.isDarkThemeActive() ? 0x1FFFFFFF : 0x1F000000);
            card.setStrokeWidth(Math.round(0.8f * density));
            card.setCardElevation(0f);
        } else if (settings.cardStyle == CardStyle.OUTLINED) {
            card.setCardBackgroundColor(surface);
            card.setStrokeColor(settings.isDarkThemeActive() ? 0xFF282828 : 0xFFE0E0E0);
            card.setStrokeWidth(Math.round(1f * density));
            card.setCardElevation(0f);
        } else {
            card.setCardBackgroundColor(elevated);
            card.setStrokeWidth(0);
            card.setCardElevation(0f);
        }
    }

    public static void styleBorderlessRow(@NonNull MaterialCardView card) {
        card.setCardBackgroundColor(Color.TRANSPARENT);
        card.setStrokeWidth(0);
        card.setCardElevation(0f);
    }

    public static void applyArtworkShape(@NonNull ShapeableImageView imageView, @NonNull ArtworkShape shape, float defaultDp) {
        float density = imageView.getResources().getDisplayMetrics().density;
        ShapeAppearanceModel.Builder builder = new ShapeAppearanceModel.Builder();
        if (shape == ArtworkShape.CIRCLE) {
            builder.setAllCornerSizes(ShapeAppearanceModel.PILL);
        } else if (shape == ArtworkShape.SHARP) {
            builder.setAllCorners(CornerFamily.ROUNDED, 2f * density);
        } else {
            builder.setAllCorners(CornerFamily.ROUNDED, defaultDp * density);
        }
        imageView.setShapeAppearanceModel(builder.build());
    }

    public static void loadArtwork(@NonNull ImageView imageView, @Nullable String uri, int fallbackResId) {
        if (uri == null || uri.trim().isEmpty()) {
            Glide.with(imageView.getContext()).clear(imageView);
            imageView.setImageResource(fallbackResId);
            return;
        }
        Glide.with(imageView.getContext())
                .load(uri)
                .placeholder(fallbackResId)
                .error(fallbackResId)
                .transition(DrawableTransitionOptions.withCrossFade(180))
                .into(imageView);
    }

    public static GradientDrawable createTintedPill(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(radiusPx);
        d.setColor(Color.argb(46, Color.red(color), Color.green(color), Color.blue(color)));
        return d;
    }

    public static GradientDrawable createVerticalGradient(int topColor, int bottomColor) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, bottomColor}
        );
        d.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        return d;
    }

    public static GradientDrawable createThreeStopVerticalGradient(int topColor, int midColor, int bottomColor) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, midColor, bottomColor}
        );
        d.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        return d;
    }

    public static int darkenForSurface(int color, float towardBlackRatio) {
        return ColorUtils.blendARGB(color, 0xFF121212, Math.max(0f, Math.min(1f, towardBlackRatio)));
    }

    public static int dpToPx(@NonNull Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}

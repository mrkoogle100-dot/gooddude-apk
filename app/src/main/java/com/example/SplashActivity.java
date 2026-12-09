package com.example;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.data.model.VisualizerStyle;
import com.example.data.prefs.UserSettings;
import com.example.databinding.ActivitySplashBinding;
import com.example.util.ThemeHelper;

public class SplashActivity extends AppCompatActivity {

    private ActivitySplashBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean navigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UserSettings settings = ((AnniePlayerApp) getApplication()).container.settingsRepository.getCurrentSettings();
        ThemeHelper.applyNightMode(settings);
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.splashVisualizer.setVisualizerStyle(VisualizerStyle.BARS);
        binding.splashVisualizer.setColors(0xFF1ED760, 0xFF1DB954);
        binding.splashVisualizer.setPlaying(true);

        animateBrandEntrance();

        handler.postDelayed(this::openMainActivity, 1450L);
    }

    private void animateBrandEntrance() {
        View logoCard = binding.splashLogoCard;
        View title = binding.splashTitle;
        View tagline = binding.splashTagline;
        View outerGlow = binding.splashGlowOuter;
        View innerGlow = binding.splashGlowInner;

        logoCard.setScaleX(0.65f);
        logoCard.setScaleY(0.65f);
        logoCard.setAlpha(0f);
        title.setAlpha(0f);
        title.setTranslationY(24f);
        tagline.setAlpha(0f);
        tagline.setTranslationY(18f);

        AnimatorSet set = new AnimatorSet();
        ObjectAnimator sx = ObjectAnimator.ofFloat(logoCard, View.SCALE_X, 0.65f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(logoCard, View.SCALE_Y, 0.65f, 1f);
        ObjectAnimator sa = ObjectAnimator.ofFloat(logoCard, View.ALPHA, 0f, 1f);
        sx.setInterpolator(new OvershootInterpolator(1.2f));
        sy.setInterpolator(new OvershootInterpolator(1.2f));

        ObjectAnimator ta = ObjectAnimator.ofFloat(title, View.ALPHA, 0f, 1f);
        ObjectAnimator ty = ObjectAnimator.ofFloat(title, View.TRANSLATION_Y, 24f, 0f);
        ObjectAnimator subA = ObjectAnimator.ofFloat(tagline, View.ALPHA, 0f, 1f);
        ObjectAnimator subY = ObjectAnimator.ofFloat(tagline, View.TRANSLATION_Y, 18f, 0f);

        set.playTogether(sx, sy, sa, ta, ty, subA, subY);
        set.setDuration(750L);
        set.start();

        ObjectAnimator pulseOuterX = ObjectAnimator.ofFloat(outerGlow, View.SCALE_X, 0.92f, 1.12f);
        ObjectAnimator pulseOuterY = ObjectAnimator.ofFloat(outerGlow, View.SCALE_Y, 0.92f, 1.12f);
        pulseOuterX.setRepeatCount(ObjectAnimator.INFINITE);
        pulseOuterX.setRepeatMode(ObjectAnimator.REVERSE);
        pulseOuterY.setRepeatCount(ObjectAnimator.INFINITE);
        pulseOuterY.setRepeatMode(ObjectAnimator.REVERSE);
        pulseOuterX.setDuration(900L);
        pulseOuterY.setDuration(900L);
        pulseOuterX.start();
        pulseOuterY.start();

        ObjectAnimator pulseInner = ObjectAnimator.ofFloat(innerGlow, View.ALPHA, 0.45f, 0.95f);
        pulseInner.setRepeatCount(ObjectAnimator.INFINITE);
        pulseInner.setRepeatMode(ObjectAnimator.REVERSE);
        pulseInner.setDuration(800L);
        pulseInner.start();
    }

    private void openMainActivity() {
        if (navigated || isFinishing()) return;
        navigated = true;
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

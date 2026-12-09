package com.example.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.data.model.VisualizerStyle;

public class AudioVisualizerView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secondaryPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final RectF barRect = new RectF();

    private VisualizerStyle style = VisualizerStyle.WAVEFORM;
    private int primaryColor = 0xFF1ED760;
    private int secondaryColor = 0xFF1DB954;
    private boolean playing = false;
    private float phase = 0f;
    private ValueAnimator animator;

    public AudioVisualizerView(@NonNull Context context) {
        super(context);
        init();
    }

    public AudioVisualizerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AudioVisualizerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setStrokeCap(Paint.Cap.ROUND);
        secondaryPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setVisualizerStyle(@NonNull VisualizerStyle style) {
        this.style = style;
        invalidate();
    }

    public void setColors(int primaryColor, int secondaryColor) {
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        invalidate();
    }

    public void setPlaying(boolean playing) {
        if (this.playing == playing) return;
        this.playing = playing;
        if (playing) startAnimation();
        else stopAnimation();
        invalidate();
    }

    private void startAnimation() {
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
            animator.setDuration(2400L);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(anim -> {
                phase = (float) anim.getAnimatedValue();
                invalidate();
            });
        }
        if (!animator.isStarted()) animator.start();
    }

    private void stopAnimation() {
        if (animator != null) {
            animator.cancel();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (playing) startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        paint.setShader(new LinearGradient(0f, 0f, w, 0f, primaryColor, secondaryColor, Shader.TileMode.CLAMP));
        float amp = playing ? 1f : 0.22f;

        switch (style) {
            case BARS:
                drawBars(canvas, w, h, 22, amp, false);
                break;
            case SPECTRUM:
                drawBars(canvas, w, h, 30, amp, true);
                break;
            case CIRCULAR:
                drawCircular(canvas, w, h, amp);
                break;
            case MINIMAL_PULSE:
                drawPulse(canvas, w, h, amp);
                break;
            case WAVEFORM:
            default:
                drawWaveform(canvas, w, h, amp);
                break;
        }
    }

    private void drawBars(Canvas canvas, float w, float h, int count, float amp, boolean mirrored) {
        paint.setStyle(Paint.Style.FILL);
        float gap = w / (count * 1.8f);
        float barW = (w - gap * (count - 1)) / count;
        float midY = h / 2f;
        for (int i = 0; i < count; i++) {
            double norm = 0.28 + 0.65 * Math.abs(Math.sin(phase * 1.4 + i * 0.42)) * Math.cos(i * 0.2 + phase * 0.5);
            float barH = (float) Math.max(h * 0.14f, h * Math.abs(norm) * amp);
            float left = i * (barW + gap);
            if (mirrored) {
                barRect.set(left, midY - barH / 2f, left + barW, midY + barH / 2f);
            } else {
                barRect.set(left, h - barH, left + barW, h);
            }
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, paint);
        }
    }

    private void drawWaveform(Canvas canvas, float w, float h, float amp) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        wavePath.reset();
        float midY = h / 2f;
        int steps = 48;
        for (int i = 0; i <= steps; i++) {
            float x = (w * i) / steps;
            double env = Math.sin(Math.PI * i / steps);
            float y = midY + (float) (Math.sin(phase * 2.0 + i * 0.35) * env * (h * 0.38f) * amp);
            if (i == 0) wavePath.moveTo(x, y);
            else wavePath.lineTo(x, y);
        }
        canvas.drawPath(wavePath, paint);
    }

    private void drawCircular(Canvas canvas, float w, float h, float amp) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f);
        float cx = w / 2f;
        float cy = h / 2f;
        float baseR = Math.min(w, h) * 0.26f;
        int spokes = 28;
        for (int i = 0; i < spokes; i++) {
            double angle = (2.0 * Math.PI * i) / spokes + phase * 0.25;
            float len = baseR * (0.25f + 0.7f * amp * (float) Math.abs(Math.sin(phase * 2.0 + i * 0.45)));
            float sx = cx + (float) Math.cos(angle) * baseR;
            float sy = cy + (float) Math.sin(angle) * baseR;
            float ex = cx + (float) Math.cos(angle) * (baseR + len);
            float ey = cy + (float) Math.sin(angle) * (baseR + len);
            canvas.drawLine(sx, sy, ex, ey, paint);
        }
    }

    private void drawPulse(Canvas canvas, float w, float h, float amp) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f);
        float midY = h / 2f;
        float pulse = (float) Math.abs(Math.sin(phase * 1.5)) * amp;
        canvas.drawLine(w * 0.1f, midY, w * 0.9f, midY, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(w / 2f, midY, (h * 0.18f) + (h * 0.22f * pulse), paint);
    }
}

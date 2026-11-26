package com.example.assignment2hci.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.assignment2hci.R;

/**
 * Custom Canvas overlay drawing rounded orange viewfinder brackets and an animated scan line
 * on Screen 1 (Rescue Scanner), matching the prototype reference visual design.
 */
public final class ScannerOverlayView extends View {

    private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scanLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private float scanProgress = 0.28f;
    private boolean scanningActive = false;
    private ValueAnimator scanAnimator;

    public ScannerOverlayView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ScannerOverlayView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ScannerOverlayView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        int orange = ContextCompat.getColor(context, R.color.paws_orange);
        float density = getResources().getDisplayMetrics().density;

        bracketPaint.setColor(orange);
        bracketPaint.setStyle(Paint.Style.STROKE);
        bracketPaint.setStrokeWidth(3f * density);
        bracketPaint.setStrokeCap(Paint.Cap.ROUND);
        bracketPaint.setAlpha(190);

        scanLinePaint.setColor(orange);
        scanLinePaint.setStyle(Paint.Style.STROKE);
        scanLinePaint.setStrokeWidth(2f * density);
        scanLinePaint.setAlpha(150);
    }

    public void setScanningActive(boolean active) {
        if (this.scanningActive == active) {
            return;
        }
        this.scanningActive = active;
        if (active) {
            startAnimation();
        } else {
            stopAnimation();
            scanProgress = 0.28f;
            invalidate();
        }
    }

    private void startAnimation() {
        if (scanAnimator != null) {
            scanAnimator.cancel();
        }
        scanAnimator = ValueAnimator.ofFloat(0.15f, 0.85f);
        scanAnimator.setDuration(1100L);
        scanAnimator.setRepeatMode(ValueAnimator.REVERSE);
        scanAnimator.setRepeatCount(ValueAnimator.INFINITE);
        scanAnimator.setInterpolator(new LinearInterpolator());
        scanAnimator.addUpdateListener(anim -> {
            scanProgress = (float) anim.getAnimatedValue();
            invalidate();
        });
        scanAnimator.start();
    }

    private void stopAnimation() {
        if (scanAnimator != null) {
            scanAnimator.cancel();
            scanAnimator = null;
        }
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
        if (w <= 0 || h <= 0) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float pad = 6f * density;
        float cornerLen = Math.min(w, h) * 0.14f;
        float radius = 18f * density;

        float left = pad;
        float top = pad;
        float right = w - pad;
        float bottom = h - pad;

        // Top-left bracket
        canvas.drawLine(left + radius, top, left + cornerLen, top, bracketPaint);
        canvas.drawLine(left, top + radius, left, top + cornerLen, bracketPaint);
        arcRect.set(left, top, left + 2 * radius, top + 2 * radius);
        canvas.drawArc(arcRect, 180f, 90f, false, bracketPaint);

        // Top-right bracket
        canvas.drawLine(right - cornerLen, top, right - radius, top, bracketPaint);
        canvas.drawLine(right, top + radius, right, top + cornerLen, bracketPaint);
        arcRect.set(right - 2 * radius, top, right, top + 2 * radius);
        canvas.drawArc(arcRect, 270f, 90f, false, bracketPaint);

        // Bottom-left bracket
        canvas.drawLine(left, bottom - cornerLen, left, bottom - radius, bracketPaint);
        canvas.drawLine(left + radius, bottom, left + cornerLen, bottom, bracketPaint);
        arcRect.set(left, bottom - 2 * radius, left + 2 * radius, bottom);
        canvas.drawArc(arcRect, 90f, 90f, false, bracketPaint);

        // Bottom-right bracket
        canvas.drawLine(right, bottom - cornerLen, right, bottom - radius, bracketPaint);
        canvas.drawLine(right - cornerLen, bottom, right - radius, bottom, bracketPaint);
        arcRect.set(right - 2 * radius, bottom - 2 * radius, right, bottom);
        canvas.drawArc(arcRect, 0f, 90f, false, bracketPaint);

        // Horizontal scan line matching reference wireframe
        float lineY = top + (bottom - top) * scanProgress;
        scanLinePaint.setAlpha(scanningActive ? 225 : 135);
        canvas.drawLine(left + 8f * density, lineY, right - 8f * density, lineY, scanLinePaint);
    }
}

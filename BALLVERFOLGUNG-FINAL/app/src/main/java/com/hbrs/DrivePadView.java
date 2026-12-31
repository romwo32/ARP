package com.hbrs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

// Zeichnet nur den Joystick im flachen Pastel-Minimalismus. Touch-Ereignisse und Motoren behandelt die Activity.
public class DrivePadView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp = getResources().getDisplayMetrics().density;
    private float x, y;

    public DrivePadView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(true);
    }

    public void setPosition(float x, float y) {
        this.x = Math.max(-1, Math.min(1, x));
        this.y = Math.max(-1, Math.min(1, y));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float cx = width / 2;
        float cy = height / 2;
        float corner = 22 * dp;

        int bgLight = ContextCompat.getColor(getContext(), R.color.bg_light);
        int strokeLight = ContextCompat.getColor(getContext(), R.color.stroke_light);
        int inkMuted = ContextCompat.getColor(getContext(), R.color.ink_muted);
        int inkDark = ContextCompat.getColor(getContext(), R.color.bg_dark);
        int pastelBlue = ContextCompat.getColor(getContext(), R.color.pastel_blue);

        // Flat off-white arena
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgLight);
        canvas.drawRoundRect(0, 0, width, height, corner, corner, paint);

        // 1dp flat border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp);
        paint.setColor(strokeLight);
        canvas.drawRoundRect(dp * 0.5f, dp * 0.5f, width - dp * 0.5f, height - dp * 0.5f, corner, corner, paint);

        // Deadzone pill
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(strokeLight);
        canvas.drawRoundRect(
                cx * (1 - DriveMixer.DEAD_ZONE), cy * (1 - DriveMixer.DEAD_ZONE),
                cx * (1 + DriveMixer.DEAD_ZONE), cy * (1 + DriveMixer.DEAD_ZONE),
                10 * dp, 10 * dp, paint);

        // Subtle crosshairs
        paint.setStrokeWidth(dp);
        paint.setColor(strokeLight);
        canvas.drawLine(16 * dp, cy, width - 16 * dp, cy, paint);
        canvas.drawLine(cx, 16 * dp, cx, height - 16 * dp, paint);

        // Minimal directional labels
        paint.setColor(inkMuted);
        paint.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(getContext().getString(R.string.forward), cx, 22 * dp, paint);
        canvas.drawText(getContext().getString(R.string.reverse), cx, height - 12 * dp, paint);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(getContext().getString(R.string.pad_left), 14 * dp, cy - 8 * dp, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(getContext().getString(R.string.pad_right), width - 14 * dp, cy - 8 * dp, paint);

        // Flat thumb puck (pastel_blue + dark ring when active)
        float radius = 16 * dp;
        float dotX = Math.max(radius + 4 * dp, Math.min(width - radius - 4 * dp, (x + 1) * cx));
        float dotY = Math.max(radius + 4 * dp, Math.min(height - radius - 4 * dp, (1 - y) * cy));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isEnabled() ? pastelBlue : strokeLight);
        canvas.drawCircle(dotX, dotY, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setColor(isEnabled() ? inkDark : inkMuted);
        canvas.drawCircle(dotX, dotY, radius, paint);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}

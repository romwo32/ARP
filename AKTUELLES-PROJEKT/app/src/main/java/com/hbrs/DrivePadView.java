package com.hbrs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

// Zeichnet nur den Joystick. Touch-Ereignisse und Motoren behandelt die Activity.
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

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(241, 245, 249));
        canvas.drawRoundRect(0, 0, width, height, 12 * dp, 12 * dp, paint);
        paint.setColor(Color.rgb(203, 213, 225));
        canvas.drawRect(cx * (1 - DriveMixer.DEAD_ZONE), cy * (1 - DriveMixer.DEAD_ZONE),
                cx * (1 + DriveMixer.DEAD_ZONE), cy * (1 + DriveMixer.DEAD_ZONE), paint);
        paint.setColor(Color.rgb(100, 116, 139));
        paint.setStrokeWidth(dp);
        canvas.drawLine(0, cy, width, cy, paint);
        canvas.drawLine(cx, 0, cx, height, paint);

        paint.setTextSize(14 * getResources().getDisplayMetrics().scaledDensity);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(getContext().getString(R.string.forward), cx, 22 * dp, paint);
        canvas.drawText(getContext().getString(R.string.reverse), cx, height - 12 * dp, paint);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(getContext().getString(R.string.pad_left), 12 * dp, cy - 10 * dp, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(getContext().getString(R.string.pad_right), width - 12 * dp, cy - 10 * dp, paint);

        paint.setColor(isEnabled() ? Color.rgb(21, 101, 192) : Color.GRAY);
        float radius = 12 * dp;
        float dotX = Math.max(radius, Math.min(width - radius, (x + 1) * cx));
        float dotY = Math.max(radius, Math.min(height - radius, (1 - y) * cy));
        canvas.drawCircle(dotX, dotY, radius, paint);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}

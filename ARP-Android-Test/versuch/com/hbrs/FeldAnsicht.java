package com.hbrs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

final class FeldAnsicht extends View {
    private final Testfeld welt;
    private final Runnable neuerBall;
    private final Paint stift = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path spur = new Path();
    private final DashPathEffect gestrichelt = new DashPathEffect(new float[]{3, 3}, 0);
    private float faktor, rand;
    private float zuletztX, zuletztY;

    FeldAnsicht(Context context, Testfeld welt, Runnable neuerBall) {
        super(context);
        this.welt = welt;
        this.neuerBall = neuerBall;
        setContentDescription("Testfeld. Im blauen Bereich tippen oder den roten Ball ziehen.");
        setBackgroundColor(0xff102039);
        setClickable(true);
        spurLoeschen();
    }

    void spurLoeschen() {
        spur.rewind();
        zuletztX = (float) welt.x;
        zuletztY = (float) welt.y;
        spur.moveTo(zuletztX, zuletztY);
    }

    @Override protected void onMeasure(int breite, int hoehe) {
        int w = MeasureSpec.getSize(breite);
        int h = Math.min(w * Testfeld.HOEHE / Testfeld.BREITE, getResources().getDisplayMetrics().heightPixels / 3);
        setMeasuredDimension(w, resolveSize(h, hoehe));
    }

    @Override protected void onSizeChanged(int w, int h, int altW, int altH) {
        faktor = Math.min((float) w / Testfeld.BREITE, (float) h / Testfeld.HOEHE);
        rand = (w - Testfeld.BREITE * faktor) / 2;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled() || faktor <= 0) return false;
        int aktion = e.getActionMasked();
        if (aktion == MotionEvent.ACTION_DOWN || aktion == MotionEvent.ACTION_MOVE) {
            getParent().requestDisallowInterceptTouchEvent(true);
            welt.platzieren((e.getX() - rand) / faktor, e.getY() / faktor);
            if (aktion == MotionEvent.ACTION_DOWN) neuerBall.run();
            invalidate();
        } else {
            getParent().requestDisallowInterceptTouchEvent(false);
            if (aktion == MotionEvent.ACTION_UP) performClick();
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float x = (float) welt.x, y = (float) welt.y;
        float winkel = (float) Math.toDegrees(welt.richtung);
        c.translate(rand, 0);
        c.scale(faktor, faktor);
        c.clipRect(0, 0, Testfeld.BREITE, Testfeld.HOEHE);
        c.drawColor(0xff15283f);
        stift.setStyle(Paint.Style.FILL);
        stift.setColor(0xff47617b);
        for (int i = 0; i <= Testfeld.BREITE; i += 10) {
            for (int j = 0; j <= Testfeld.HOEHE; j += 10) c.drawCircle(i, j, .48f, stift);
        }

        float halb = (float) Math.toDegrees(Testfeld.HALBWINKEL);
        stift.setColor(0x592487ff);
        c.drawArc(x-340, y-340, x+340, y+340, winkel-halb, 2*halb, true, stift);
        stift.setColor(0x3577dfff);
        c.drawArc(x-340, y-340, x+340, y+340, winkel-4.8f, 9.6f, true, stift);
        if (Math.hypot(x-zuletztX, y-zuletztY) > 1) {
            spur.lineTo(x, y);
            zuletztX = x;
            zuletztY = y;
        }
        stift.setStyle(Paint.Style.STROKE);
        stift.setStrokeWidth(1);
        stift.setColor(0xff6edef0);
        stift.setPathEffect(gestrichelt);
        c.drawPath(spur, stift);
        if (welt.sichtbar) {
            stift.setColor(0xaffd909b);
            c.drawCircle((float) welt.ballX, (float) welt.ballY, BallFahrt.ZIEL_CM, stift);
        }
        stift.setPathEffect(null);
        stift.setStyle(Paint.Style.FILL);

        c.save();
        c.translate(x, y);
        c.rotate(winkel);
        for (int seite = -11; seite <= 11; seite += 22) {
            stift.setColor(0xff070e19);
            c.drawRoundRect(-15, seite-4, 15, seite+4, 2, 2, stift);
            stift.setColor(0xff607389);
            for (int t = -13; t <= 13; t += 3) c.drawRect(t, seite-3, t+1.6f, seite+3, stift);
        }
        stift.setColor(0xfff1f6fc);
        c.drawRoundRect(-13, -9, 13, 9, 3, 3, stift);
        stift.setColor(0xff2866d7);
        c.drawRoundRect(-10, -6.5f, 9, 6.5f, 2, 2, stift);
        stift.setStrokeWidth(2);
        stift.setColor(0xffffffff);
        c.drawLine(-2, -4, 3, 0, stift);
        c.drawLine(-2, 4, 3, 0, stift);
        stift.setColor(0xff071625);
        c.drawRect(10, -4, 15, 4, stift);
        stift.setColor(0xff77ebff);
        c.drawRect(14, -3, 15, 3, stift);
        c.restore();

        if (welt.sichtbar) {
            float bx = (float) welt.ballX, by = (float) welt.ballY;
            stift.setColor(0x44ff4a59);
            c.drawCircle(bx, by, 10, stift);
            stift.setColor(0xffe92949);
            c.drawCircle(bx, by, 8, stift);
            stift.setColor(0xffff6d6c);
            c.drawCircle(bx-1, by-1, 5.5f, stift);
            stift.setColor(0xffffe0db);
            c.drawCircle(bx-2.8f, by-3.1f, 1.8f, stift);
        }
    }
}

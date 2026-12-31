package com.hbrs;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.Log;
import android.widget.ImageView;

import androidx.activity.ComponentActivity;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import org.opencv.android.OpenCVLoader;

final class BildAnalyse implements ImageAnalysis.Analyzer {
    interface BallListener {
        void neuesBild(float x, float durchmesser, long bildZeit);
    }

    private final ComponentActivity activity;
    private final BallListener listener;
    private final ImageView ausgabe;
    private final BallErkennung farbe;
    private final boolean maskeZeigen;
    private final Paint stift = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int[] pixels = new int[0];
    private byte[] maske = new byte[0];
    private volatile boolean aktiv = true;
    private volatile boolean bildWartet;

    BildAnalyse(ComponentActivity activity, BallListener listener, BallErkennung farbe, boolean maskeZeigen) {
        if (!OpenCVLoader.initLocal()) throw new IllegalStateException("OpenCV fehlt");
        this.activity = activity;
        this.listener = listener;
        this.farbe = farbe;
        this.maskeZeigen = maskeZeigen;
        ausgabe = activity.findViewById(R.id.processed_image);
        stift.setStyle(Paint.Style.STROKE);
        stift.setStrokeWidth(2);
    }

    @Override
    public void analyze(ImageProxy bild) {
        long bildZeit = SystemClock.elapsedRealtime();
        try {
            if (!aktiv || bildWartet) return;
            Bitmap original = bild.toBitmap();
            Bitmap bm = original.isMutable() ? original : original.copy(Bitmap.Config.ARGB_8888, true);
            verarbeite(bm, bildZeit);
        } catch (RuntimeException fehler) {
            bildFehler(fehler);
        } finally {
            bild.close();
        }
    }

    // Beide Bildquellen liefern ein beschreibbares RGB-Bild auf einem Arbeitsthread.
    void verarbeite(Bitmap bm, long bildZeit) {
        if (!aktiv || bildWartet) return;
        int w = bm.getWidth();
        int h = bm.getHeight();
        if (pixels.length != w * h) {
            pixels = new int[w * h];
            maske = new byte[w * h];
        }

        bm.getPixels(pixels, 0, w, 0, 0, w, h);
        farbe.farbmaske(pixels, maske, maskeZeigen);
        BallErkennung.Ball ball = BallErkennung.rundesterBall(maske, w, h);
        if (maskeZeigen) bm.setPixels(pixels, 0, w, 0, 0, w, h);
        markieren(bm, ball);

        // Höchstens ein fertiges Bild wartet auf die Anzeige.
        bildWartet = true;
        activity.runOnUiThread(() -> zeigeBild(bm, ball, bildZeit));
    }

    void bildFehler(RuntimeException fehler) {
        Log.w("BildAnalyse", "Bildverarbeitung fehlgeschlagen", fehler);
        activity.runOnUiThread(() -> {
            if (aktiv) {
                ausgabe.setImageDrawable(null);
                listener.neuesBild(0, 0, -1);
            }
        });
    }

    private void markieren(Bitmap bm, BallErkennung.Ball ball) {
        Canvas canvas = new Canvas(bm);
        float mitte = bm.getWidth() * 0.5f;
        float rand = mitte * BallFahrt.MITTE;
        stift.setColor(0xAA53E8FF);
        canvas.drawLine(mitte - rand, 0, mitte - rand, bm.getHeight(), stift);
        canvas.drawLine(mitte + rand, 0, mitte + rand, bm.getHeight(), stift);
        if (ball == null) return;
        stift.setColor(Color.YELLOW);
        float x = ball.mitteX;
        float y = ball.mitteY;
        canvas.drawCircle(x, y, ball.durchmesser * 0.5f, stift);
        canvas.drawLine(x - 6, y, x + 6, y, stift);
        canvas.drawLine(x, y - 6, x, y + 6, stift);
    }

    private void zeigeBild(Bitmap bm, BallErkennung.Ball ball, long bildZeit) {
        bildWartet = false;
        if (!aktiv || activity.isDestroyed() || activity.isFinishing()) return;
        ausgabe.setImageBitmap(bm);
        float x = ball == null ? 0 : 2 * ball.mitteX / bm.getWidth() - 1;
        if (ausgabe.getRotation() == 180) x = -x;
        listener.neuesBild(x, ball == null ? 0 : ball.durchmesser, bildZeit);
    }

    void stoppen() {
        aktiv = false;
        ausgabe.setImageDrawable(null);
    }
}

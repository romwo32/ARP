package com.hbrs;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import org.opencv.android.OpenCVLoader;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

final class BildAnalyse implements ImageAnalysis.Analyzer {
    // Startwerte für die Beleuchtung im Raum; bei Bedarf hier anpassen.
    static final float H_DELTA = 20f;  // Grad links und rechts von Rot
    static final float S_LIMIT = 0.5f;
    static final int V_LIMIT = 50;     // RGB-Werte gehen von 0 bis 255

    static final double KREIS_LIMIT = 0.85;
    static final double MIN_BALL_FLAECHE = 200; // Konturflaeche in Pixeln

    private final ComponentActivity activity;
    private final BallListener ballListener;
    private final ImageView ausgabe;
    private final TextView ergebnisText;
    // volatile macht Änderungen zwischen Kamera-Thread und UI-Thread sichtbar.
    private volatile boolean aktiv = true;
    private volatile boolean bildWartet;

    BildAnalyse(ComponentActivity activity, BallListener ballListener) {
        if (!OpenCVLoader.initLocal()) {
            throw new IllegalStateException("OpenCV konnte nicht geladen werden");
        }
        this.activity = activity;
        this.ballListener = ballListener;
        ausgabe = activity.findViewById(R.id.processed_image);
        ergebnisText = activity.findViewById(R.id.detection_result);
        ergebnisText.setText(R.string.detection_waiting);
    }

    @Override
    public void analyze(ImageProxy imageProxy) {
        try {
            if (!aktiv || bildWartet) {
                return;
            }
            Bitmap bm = imageProxy.toBitmap().copy(Bitmap.Config.ARGB_8888, true);
            int breite = bm.getWidth();
            int hoehe = bm.getHeight();
            int[] pixels = new int[breite * hoehe];
            bm.getPixels(pixels, 0, breite, 0, 0, breite, hoehe);

            Ergebnis ergebnis = erkenneRot(pixels, breite, hoehe);
            Ball ball = erkenneBall(ergebnis.maske, breite, hoehe);
            bm.setPixels(pixels, 0, breite, 0, 0, breite, hoehe);
            if (ball != null) {
                Canvas canvas = new Canvas(bm);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Color.YELLOW);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);
                float x = ball.mitteX;
                float y = ball.mitteY;
                canvas.drawCircle(x, y, ball.durchmesser / 2, paint);
                canvas.drawLine(x - 6, y, x + 6, y, paint);
                canvas.drawLine(x, y - 6, x, y + 6, paint);
            }

            // Nur die Anzeige läuft auf dem UI-Thread. Keine Bilder dort aufstauen.
            bildWartet = true;
            activity.runOnUiThread(() -> zeigeBild(bm, ergebnis, ball));
        } catch (RuntimeException fehler) {
            bildWartet = false;
            Log.w("BildAnalyse", "Kamerabild konnte nicht verarbeitet werden", fehler);
            activity.runOnUiThread(() -> {
                if (aktiv) {
                    ausgabe.setImageDrawable(null);
                    ergebnisText.setText(R.string.detection_error);
                }
            });
        } finally {
            // Auch bei Abbruch oder Fehler freigeben, sonst kommen keine neuen Bilder.
            imageProxy.close();
        }
    }

    private void zeigeBild(Bitmap bm, Ergebnis ergebnis, Ball ball) {
        bildWartet = false;
        if (!aktiv || activity.isDestroyed() || activity.isFinishing()) {
            bm.recycle();
            return;
        }
        ausgabe.setImageBitmap(bm);
        float xNorm = ball == null ? 0 : 2 * ball.mitteX / bm.getWidth() - 1;
        if (ball == null) {
            ergebnisText.setText(R.string.detection_none);
        } else {
            float yNorm = 1 - 2 * ball.mitteY / bm.getHeight();
            ergebnisText.setText(activity.getString(R.string.detection_values,
                    ergebnis.anzahl, xNorm, yNorm, ball.durchmesser));
        }
        ballListener.ballErkannt(ball != null, xNorm);
    }

    // Die Rechnung aus dem Skript: Pixel prüfen, Koordinaten summieren, Mittelwert bilden.
    static Ergebnis erkenneRot(int[] pixels, int breite, int hoehe) {
        if (breite <= 0 || hoehe <= 0 || pixels.length != (long) breite * hoehe) {
            throw new IllegalArgumentException("Bildgröße passt nicht zum Pixelarray");
        }
        Ergebnis ergebnis = new Ergebnis();
        ergebnis.maske = new byte[pixels.length];
        long summeX = 0;
        long summeY = 0;
        for (int i = 0, y = 0; y < hoehe; y++) {
            for (int x = 0; x < breite; x++, i++) {
                int r = (pixels[i] >> 16) & 255;
                int g = (pixels[i] >> 8) & 255;
                int b = pixels[i] & 255;
                boolean rot = false;
                if (r > g && r > b) {
                    // Rot ist am staerksten. Die Nenner sind dadurch groesser als 0.
                    int unterschied = r - Math.min(g, b);
                    int helligkeit = r;                           // V: 0 bis 255
                    double saettigung = (double) unterschied / r; // S: 0 bis 1
                    double farbton = 60.0 * (g - b) / unterschied; // H: Grad um Rot

                    // Rot liegt bei 0 Grad. Beide Seiten des roten Bereichs zulassen.
                    rot = Math.abs(farbton) < H_DELTA
                            && saettigung > S_LIMIT
                            && helligkeit > V_LIMIT;
                }
                if (rot) {
                    ergebnis.maske[i] = (byte) 255;
                    ergebnis.anzahl++;
                    summeX += x;
                    summeY += y;
                } else {
                    int grau = 255 - (r + g + b) / 8;
                    pixels[i] = 0xFF000000 | (grau << 16) | (grau << 8) | grau;
                }
            }
        }
        if (ergebnis.anzahl > 0) {
            ergebnis.mitteX = (float) summeX / ergebnis.anzahl;
            ergebnis.mitteY = (float) summeY / ergebnis.anzahl;
            ergebnis.radius = (float) Math.sqrt(ergebnis.anzahl / Math.PI);
            ergebnis.xNorm = 2 * ergebnis.mitteX / breite - 1;
            ergebnis.yNorm = -2 * ergebnis.mitteY / hoehe + 1;
        }
        return ergebnis;
    }

    // Nur die vorhandene Farbmaske auswerten. Keine neue Farbpruefung.
    static Ball erkenneBall(byte[] farbmaske, int breite, int hoehe) {
        if (breite <= 0 || hoehe <= 0 || farbmaske.length != (long) breite * hoehe) {
            throw new IllegalArgumentException("Bildgroesse passt nicht zur Farbmaske");
        }
        Mat maske = new Mat(hoehe, breite, CvType.CV_8UC1);
        Mat hierarchie = new Mat();
        MatOfPoint2f punkte = new MatOfPoint2f();
        List<MatOfPoint> konturen = new ArrayList<>();
        try {
            maske.put(0, 0, farbmaske);
            Imgproc.findContours(maske, konturen, hierarchie,
                    Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
            Ball ball = null;
            double groessteFlaeche = 0;
            for (MatOfPoint kontur : konturen) {
                double flaeche = Imgproc.contourArea(kontur);
                if (flaeche < MIN_BALL_FLAECHE || flaeche <= groessteFlaeche) continue;
                punkte.fromArray(kontur.toArray());
                double umfang = Imgproc.arcLength(punkte, true);
                if (umfang <= 0) continue;
                double kreisfoermigkeit = 4 * Math.PI * flaeche / (umfang * umfang);
                if (kreisfoermigkeit <= KREIS_LIMIT) continue;

                Point mitte = new Point();
                float[] radius = new float[1];
                Imgproc.minEnclosingCircle(punkte, mitte, radius);
                ball = new Ball();
                ball.mitteX = (float) mitte.x;
                ball.mitteY = (float) mitte.y;
                ball.durchmesser = 2 * radius[0];
                groessteFlaeche = flaeche;
            }
            return ball;
        } finally {
            // OpenCV-Bildspeicher nach jedem Bild wieder freigeben.
            maske.release();
            hierarchie.release();
            punkte.release();
            for (MatOfPoint kontur : konturen) kontur.release();
        }
    }

    void stoppen() {
        aktiv = false; // Ein bereits berechnetes Bild darf später nicht mehr erscheinen.
        ausgabe.setImageDrawable(null);
        ergebnisText.setText(R.string.detection_waiting);
    }

    interface BallListener {
        void ballErkannt(boolean gefunden, float x);
    }

    static class Ball {
        float mitteX, mitteY, durchmesser;
    }

    static class Ergebnis {
        byte[] maske;
        int anzahl;
        float mitteX, mitteY, radius;
        float xNorm, yNorm;
    }
}

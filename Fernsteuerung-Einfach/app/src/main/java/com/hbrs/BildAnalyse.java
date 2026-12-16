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

final class BildAnalyse implements ImageAnalysis.Analyzer {
    // Startwerte für die Beleuchtung im Raum; bei Bedarf hier anpassen.
    static final float H_DELTA = 20f;  // Grad links und rechts von Rot
    static final float S_LIMIT = 0.5f;
    static final int V_LIMIT = 50;     // RGB-Werte gehen von 0 bis 255

    private final ComponentActivity activity;
    private final ImageView ausgabe;
    private final TextView ergebnisText;
    // volatile macht Änderungen zwischen Kamera-Thread und UI-Thread sichtbar.
    private volatile boolean aktiv = true;
    private volatile boolean bildWartet;

    BildAnalyse(ComponentActivity activity) {
        this.activity = activity;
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
            bm.setPixels(pixels, 0, breite, 0, 0, breite, hoehe);
            if (ergebnis.anzahl > 0) {
                Canvas canvas = new Canvas(bm);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Color.YELLOW);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);
                float x = ergebnis.mitteX;
                float y = ergebnis.mitteY;
                canvas.drawCircle(x, y, ergebnis.radius, paint);
                canvas.drawLine(x - 6, y, x + 6, y, paint);
                canvas.drawLine(x, y - 6, x, y + 6, paint);
            }

            // Nur die Anzeige läuft auf dem UI-Thread. Keine Bilder dort aufstauen.
            bildWartet = true;
            activity.runOnUiThread(() -> zeigeBild(bm, ergebnis));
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

    private void zeigeBild(Bitmap bm, Ergebnis ergebnis) {
        bildWartet = false;
        if (!aktiv || activity.isDestroyed() || activity.isFinishing()) {
            bm.recycle();
            return;
        }
        ausgabe.setImageBitmap(bm);
        if (ergebnis.anzahl == 0) {
            ergebnisText.setText(R.string.detection_none);
        } else {
            ergebnisText.setText(activity.getString(R.string.detection_values,
                    ergebnis.anzahl, ergebnis.xNorm, ergebnis.yNorm, ergebnis.radius));
        }
    }

    // Die Rechnung aus dem Skript: Pixel prüfen, Koordinaten summieren, Mittelwert bilden.
    static Ergebnis erkenneRot(int[] pixels, int breite, int hoehe) {
        if (breite <= 0 || hoehe <= 0 || pixels.length != (long) breite * hoehe) {
            throw new IllegalArgumentException("Bildgröße passt nicht zum Pixelarray");
        }
        Ergebnis ergebnis = new Ergebnis();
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

    void stoppen() {
        aktiv = false; // Ein bereits berechnetes Bild darf später nicht mehr erscheinen.
        ausgabe.setImageDrawable(null);
        ergebnisText.setText(R.string.detection_waiting);
    }

    static class Ergebnis {
        int anzahl;
        float mitteX, mitteY, radius;
        float xNorm, yNorm;
    }
}

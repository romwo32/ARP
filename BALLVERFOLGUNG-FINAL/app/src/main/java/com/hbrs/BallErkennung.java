package com.hbrs;

import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

final class BallErkennung {
    static final int MIN_FLAECHE = 200;
    static final double MIN_KREISFAKTOR = 0.85;
    static final BallErkennung STANDARD = new BallErkennung(20, 50, 50);

    final int rotGrad, saettigungProzent, helligkeit;

    BallErkennung(int rotGrad, int saettigungProzent, int helligkeit) {
        this.rotGrad = rotGrad;
        this.saettigungProzent = saettigungProzent;
        this.helligkeit = helligkeit;
    }

    void farbmaske(int[] pixels, byte[] maske, boolean grauAnzeigen) {
        if (pixels.length != maske.length) throw new IllegalArgumentException("Falsche Maskengröße");
        for (int i = 0; i < pixels.length; i++) {
            int r = (pixels[i] >> 16) & 255;
            int g = (pixels[i] >> 8) & 255;
            int b = pixels[i] & 255;
            int differenz = r - Math.min(g, b);

            // HSV um Rot. Die positiven Nenner stehen auf der anderen Seite der Ungleichung.
            boolean rot = r > g && r > b && r > helligkeit
                    && 100 * differenz > saettigungProzent * r
                    && 60 * Math.abs(g - b) < rotGrad * differenz;
            maske[i] = rot ? (byte) 255 : 0;
            if (grauAnzeigen && !rot) {
                int grau = 255 - ((r + g + b) >> 3);
                pixels[i] = 0xFF000000 | (grau << 16) | (grau << 8) | grau;
            }
        }
    }

    static Ball rundesterBall(byte[] farbmaske, int breite, int hoehe) {
        if (breite <= 0 || hoehe <= 0 || farbmaske.length != (long) breite * hoehe) {
            throw new IllegalArgumentException("Bildgröße passt nicht zur Farbmaske");
        }
        Mat maske = new Mat(hoehe, breite, CvType.CV_8UC1);
        Mat hierarchie = new Mat();
        MatOfPoint2f punkte = new MatOfPoint2f();
        List<MatOfPoint> konturen = new ArrayList<>();
        try {
            maske.put(0, 0, farbmaske);
            Imgproc.medianBlur(maske, maske, 3); // Einzelne Störpixel vor der Kontursuche entfernen.
            Imgproc.findContours(maske, konturen, hierarchie,
                    Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
            Ball bester = null;
            double besteFlaeche = 0;
            double bestesUmfangQuadrat = 1;
            Point mitte = new Point();
            float[] radius = new float[1];
            for (MatOfPoint kontur : konturen) {
                double flaeche = Imgproc.contourArea(kontur);
                if (flaeche < MIN_FLAECHE) continue;
                kontur.convertTo(punkte, CvType.CV_32F);
                double umfang = Imgproc.arcLength(punkte, true);
                double quadrat = umfang * umfang;
                // Kreisfaktor = 4 * pi * Fläche / Umfang². Brüche über Kreuz vergleichen.
                if (quadrat <= 0 || 4 * Math.PI * flaeche <= MIN_KREISFAKTOR * quadrat) continue;
                double vergleich = flaeche * bestesUmfangQuadrat - besteFlaeche * quadrat;
                if (vergleich < 0 || (vergleich == 0 && flaeche <= besteFlaeche)) continue;

                Imgproc.minEnclosingCircle(punkte, mitte, radius);
                // Am Bildrand wäre der Durchmesser eines angeschnittenen Balls unzuverlässig.
                if (mitte.x - radius[0] <= 0 || mitte.x + radius[0] >= breite - 1
                        || mitte.y - radius[0] <= 0 || mitte.y + radius[0] >= hoehe - 1) continue;
                bester = new Ball((float) mitte.x, (float) mitte.y, 2 * radius[0]);
                besteFlaeche = flaeche;
                bestesUmfangQuadrat = quadrat;
            }
            return bester;
        } finally {
            maske.release();
            hierarchie.release();
            punkte.release();
            for (MatOfPoint kontur : konturen) kontur.release();
        }
    }

    static final class Ball {
        final float mitteX, mitteY, durchmesser;

        Ball(float x, float y, float durchmesser) {
            this.mitteX = x;
            this.mitteY = y;
            this.durchmesser = durchmesser;
        }
    }
}

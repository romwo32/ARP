package com.hbrs;

import java.util.Arrays;

// Nur die Außenwelt. Dieses Modell kennt weder die Fahrregeln noch den Zielabstand.
final class Testfeld {
    static final int BREITE = 260, HOEHE = 156;
    static final int BILD_B = 448, BILD_H = 210;
    // Fahrversuch fordert erst nach Abschluss der Analyse das nächste Bild an.
    private final int[] pixel = new int[BILD_B * BILD_H];
    static final double HALBWINKEL = Math.toRadians(40);

    double x, y, richtung, ballX, ballY;
    int m1, m4;
    boolean sichtbar, stoerobjekte;

    Testfeld() {
        reset();
    }

    void reset() {
        x = 54;
        y = 84;
        richtung = 0;
        ballX = x + 50;
        ballY = y;
        sichtbar = true;
    }

    void platzieren(double x, double y) {
        ballX = Math.max(8, Math.min(BREITE - 8, x));
        ballY = Math.max(8, Math.min(HOEHE - 8, y));
        sichtbar = true;
    }

    void bewegen(double sekunden) {
        // M1 ist gespiegelt montiert. Tempo und Spurweite sind Modellwerte.
        double links = -m1 * 0.075 * sekunden;
        double rechts = m4 * 0.075 * sekunden;
        double drehung = (links - rechts) / 22;
        double weg = (links + rechts) * 0.5;
        x += Math.cos(richtung + drehung * 0.5) * weg;
        y += Math.sin(richtung + drehung * 0.5) * weg;
        x = Math.max(16, Math.min(BREITE - 16, x));
        y = Math.max(16, Math.min(HOEHE - 16, y));
        richtung += drehung;
    }

    // Die App bekommt ausschließlich Pixel. Sie muss den Ball darin selbst finden.
    int[] kamerabild() {
        Arrays.fill(pixel, 0, pixel.length / 2, 0xff293f59);
        Arrays.fill(pixel, pixel.length / 2, pixel.length, 0xff45617e);
        if (stoerobjekte) {
            // Rechteck und hohe Dose. Beide sind rot, aber zu länglich für einen Ball.
            for (int j = 36; j < 80; j++) {
                Arrays.fill(pixel, j * BILD_B + 16, j * BILD_B + 108, 0xffed2632);
            }
            for (int j = 48; j <= 160; j++) {
                int dy = Math.max(0, Math.abs(j - 104) - 48);
                int breite = (int) (18 * Math.sqrt(1 - dy * dy / 64.0));
                int mitte = j * BILD_B + BILD_B - 48;
                Arrays.fill(pixel, mitte - breite, mitte + breite + 1, 0xffed2632);
            }
        }
        if (!sichtbar) return pixel;
        double dx = ballX - x, dy = ballY - y;
        double vorne = dx * Math.cos(richtung) + dy * Math.sin(richtung);
        double seite = dy * Math.cos(richtung) - dx * Math.sin(richtung);
        if (vorne <= 0 || Math.abs(seite) > vorne * Math.tan(HALBWINKEL)) return pixel;

        double fokus = BILD_B * 0.5 / Math.tan(HALBWINKEL);
        int mitte = (int) Math.round(BILD_B * 0.5 + fokus * seite / vorne);
        int radius = (int) Math.round(fokus * 8 / Math.max(1, Math.hypot(dx, dy)));
        int mitteY = BILD_H / 2;
        for (int j = Math.max(0, mitteY - radius); j <= Math.min(BILD_H - 1, mitteY + radius); j++) {
            int k = j - mitteY;
            int halb = (int) Math.sqrt(radius * radius - k * k);
            int von = Math.max(0, mitte - halb);
            int bis = Math.min(BILD_B, mitte + halb + 1);
            Arrays.fill(pixel, j * BILD_B + von, j * BILD_B + bis, 0xffed2632);
        }
        return pixel;
    }
}

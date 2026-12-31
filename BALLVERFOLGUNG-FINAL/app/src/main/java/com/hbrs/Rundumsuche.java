package com.hbrs;

// Eine Suche pro Zielverlust. Winkel in Radiant, monotone Zeit in Millisekunden.
final class Rundumsuche {
    enum Ergebnis { SUCHEN, RUNDE_VOLL, MESSFEHLER, BLOCKIERT, ZEITLIMIT }

    private final long beginn;
    private long fortschrittSeit;
    private double vorher, gedreht, letzteMarke;

    Rundumsuche(double richtung, long jetzt) {
        vorher = richtung;
        beginn = fortschrittSeit = jetzt;
    }

    Ergebnis pruefen(double richtung, long jetzt) {
        // Auch beim Übergang von +180° auf -180° nur den kleinen Schritt zählen.
        double schritt = Math.IEEEremainder(richtung - vorher, 2 * Math.PI);
        if (Double.isNaN(schritt) || Math.abs(schritt) > Math.PI / 3) {
            return Ergebnis.MESSFEHLER;
        }
        vorher = richtung;
        gedreht += schritt;
        // Vorzeichen erst nach dem Aufsummieren entfernen. Zittern zählt nicht als Runde.
        double strecke = Math.abs(gedreht);
        if (strecke >= 2 * Math.PI) return Ergebnis.RUNDE_VOLL;
        if (jetzt - beginn >= 20_000) return Ergebnis.ZEITLIMIT;
        if (strecke - letzteMarke >= Math.toRadians(4)) {
            letzteMarke = strecke;
            fortschrittSeit = jetzt;
        }
        if (jetzt - fortschrittSeit >= 2_000) return Ergebnis.BLOCKIERT;
        return Ergebnis.SUCHEN;
    }
}

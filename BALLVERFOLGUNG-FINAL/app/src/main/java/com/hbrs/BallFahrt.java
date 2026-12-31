package com.hbrs;

final class BallFahrt {
    static final float MITTE = 0.10f;
    static final float GROSSE_ABWEICHUNG = 0.35f;
    // Hier die beiden Zeiten in Sekunden einstellen. Die Anzeige liest dieselben Werte.
    static final int EINSPANN_SEKUNDEN = 15;
    static final int ZIELHALT_SEKUNDEN = 5;
    // Dauerverfolgung: So lange muss der Ball im Bild ruhen, bis die Verfolgung endet.
    static final int STILLSTAND_SEKUNDEN = 15;
    // Messrauschen: Kleinere Änderungen von Lage und Größe gelten noch als ruhender Ball.
    static final float RUHE_LAGE = 0.10f;
    static final float RUHE_GROESSE = 0.15f;
    static final int COUNTDOWN_MS = EINSPANN_SEKUNDEN * 1000;
    enum Modus { EINMAL, VERFOLGEN }
    static final int TIMEOUT_MS = 500;

    enum Befehl {
        HALT(0, 0), LINKS(-200, 200), RECHTS(200, -200),
        GERADE(350, 350), KURVE_LINKS(175, 350), KURVE_RECHTS(350, 175);

        final int links, rechts;

        Befehl(int links, int rechts) {
            this.links = links;
            this.rechts = rechts;
        }
    }

    final Modus modus;
    private long zielSeit = -1;
    private final float referenzPx;
    private final long start;
    private boolean amZiel;
    private float ruheX, ruheDurchmesser;
    private long ruheSeit = -1;

    BallFahrt(Modus modus, float referenzPx, long jetzt) {
        this.modus = modus;
        this.referenzPx = referenzPx;
        start = jetzt + COUNTDOWN_MS;
    }

    static boolean frisch(long bildZeit, long jetzt) {
        return bildZeit >= 0 && jetzt >= bildZeit && jetzt - bildZeit < TIMEOUT_MS;
    }

    // Gleicher Ball und gleiche Optik: größer im Bild bedeutet näher.
    static boolean zielErreicht(float referenzPx, float durchmesser) {
        return referenzPx > 0 && durchmesser >= referenzPx;
    }

    int restSekunden(long bildZeit) {
        return (int) Math.max(0, (start - bildZeit + 999) / 1000);
    }

    int zielRestSekunden(long jetzt) {
        if (zielSeit < 0) return ZIELHALT_SEKUNDEN;
        return (int) Math.max(0, (zielSeit + ZIELHALT_SEKUNDEN * 1000L - jetzt + 999) / 1000);
    }

    // Zählt, wie lange der Ball schon unverändert im Bild liegt, egal was der Roboter gerade tut.
    // So endet die Verfolgung auch dann, wenn der Roboter knapp neben der Mitte stehen bleibt.
    int ruheRestSekunden(long jetzt) {
        if (ruheSeit < 0) return STILLSTAND_SEKUNDEN;
        return (int) Math.max(0, (ruheSeit + STILLSTAND_SEKUNDEN * 1000L - jetzt + 999) / 1000);
    }

    // Nur ein durchgehender Halt vor dem sichtbaren, zentrierten Ball zählt.
    // Auf der Stelle drehen oder den Ball suchen unterbricht die Wartezeit.
    Befehl entscheide(float x, float durchmesser, long bildZeit) {
        if (bildZeit < start || durchmesser <= 0 || referenzPx <= 0) {
            zielSeit = -1;
            ruheSeit = -1;
            return Befehl.HALT;
        }
        if (ruheSeit < 0 || Math.abs(x - ruheX) > RUHE_LAGE
                || Math.abs(durchmesser - ruheDurchmesser) > ruheDurchmesser * RUHE_GROESSE) {
            ruheX = x;
            ruheDurchmesser = durchmesser;
            ruheSeit = bildZeit;
        }
        // Nach einem Halt erst bei mehr als 12,5 % zusätzlichem Abstand wieder anfahren.
        amZiel = amZiel ? durchmesser * 9 >= referenzPx * 8
                : zielErreicht(referenzPx, durchmesser);
        if (amZiel && Math.abs(x) <= MITTE) {
            if (zielSeit < 0) zielSeit = bildZeit;
            return Befehl.HALT;
        }
        zielSeit = -1;
        if (amZiel || Math.abs(x) > GROSSE_ABWEICHUNG) {
            return x < 0 ? Befehl.LINKS : Befehl.RECHTS;
        }
        if (x < -MITTE) return Befehl.KURVE_LINKS;
        if (x > MITTE) return Befehl.KURVE_RECHTS;
        return Befehl.GERADE;
    }
}

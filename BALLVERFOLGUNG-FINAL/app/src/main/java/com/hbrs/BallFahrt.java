package com.hbrs;

final class BallFahrt {
    static final int REFERENZ_CM = 50;
    static final int ZIEL_CM = 40;
    static final int NEUSTART_CM = 45;
    static final float MITTE = 0.10f;
    static final float GROSSE_ABWEICHUNG = 0.35f;
    static final int COUNTDOWN_MS = 3000;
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

    private final boolean folgen;
    private final float referenzPx;
    private final long start;
    private boolean amZiel;

    BallFahrt(boolean folgen, float referenzPx, long jetzt) {
        this.folgen = folgen;
        this.referenzPx = referenzPx;
        start = jetzt + COUNTDOWN_MS;
    }

    static boolean frisch(long bildZeit, long jetzt) {
        return bildZeit >= 0 && jetzt >= bildZeit && jetzt - bildZeit < TIMEOUT_MS;
    }

    static int abstandCm(float referenzPx, float durchmesser) {
        if (durchmesser <= 0 || referenzPx <= 0) return 0;
        return Math.round(REFERENZ_CM * referenzPx / durchmesser);
    }

    int restSekunden(long bildZeit) {
        return (int) Math.max(0, (start - bildZeit + 999) / 1000);
    }

    // x reicht von -1 (links) bis +1 (rechts). Ein neuer Start hat immer einen Countdown.
    Befehl entscheide(float x, float durchmesser, long bildZeit) {
        if (bildZeit < start || durchmesser <= 0) return Befehl.HALT;
        if (folgen) {
            // Nach einem Halt erst bei 45 cm weiterfahren. So führt Messrauschen nicht zu Ruckeln.
            int grenze = amZiel ? NEUSTART_CM : ZIEL_CM;
            amZiel = referenzPx * REFERENZ_CM <= grenze * durchmesser;
            if (amZiel) return Befehl.HALT;
        }

        if (!folgen || Math.abs(x) > GROSSE_ABWEICHUNG) {
            if (x < -MITTE) return Befehl.LINKS;
            if (x > MITTE) return Befehl.RECHTS;
            return Befehl.HALT;
        }
        if (x < -MITTE) return Befehl.KURVE_LINKS;
        if (x > MITTE) return Befehl.KURVE_RECHTS;
        return Befehl.GERADE;
    }
}

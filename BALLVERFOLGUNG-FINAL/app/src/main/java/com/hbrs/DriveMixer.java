package com.hbrs;

final class DriveMixer {
    static final int STANDARD_TEMPO = 10;

    static int mitTempo(int wert, int zehntel) {
        // Betrag runden, damit gegenläufige Ketten auch bei halben Schritten
        // exakt gleich schnell drehen. Faktor 10 entspricht 1,0×.
        int faktor = Math.max(5, Math.min(15, zehntel));
        return Integer.signum(wert) * ((Math.abs(wert) * faktor + 5) / STANDARD_TEMPO);
    }

    static final float DEAD_ZONE = 0.08f;

    static float axis(float value) {
        value = Math.max(-1, Math.min(1, value));
        float magnitude = Math.abs(value);
        if (magnitude <= DEAD_ZONE) {
            return 0;
        }
        return Math.copySign((magnitude - DEAD_ZONE) / (1 - DEAD_ZONE), value);
    }

    // Ergebnis: [linke Kette, rechte Kette]. Positiv bedeutet vorwärts.
    static int[] mix(float x, float y, int maxSpeed) {
        float turn = axis(x);
        float forward = axis(y);
        float left = forward + turn;
        float right = forward - turn;
        float scale = Math.max(1, Math.max(Math.abs(left), Math.abs(right)));
        return new int[] {
                Math.round(left / scale * maxSpeed),
                Math.round(right / scale * maxSpeed)
        };
    }
}

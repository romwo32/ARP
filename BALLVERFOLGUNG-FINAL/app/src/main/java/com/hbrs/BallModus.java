package com.hbrs;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

// Verbindet die Bildanalyse mit dem Fahrprogramm. Alle Methoden laufen auf dem UI-Thread.
final class BallModus {
    interface Antrieb {
        boolean verbunden();
        void motoren(int links, int rechts);
        default void verbindungVerloren() {}
        default void freigabe(boolean aktiv, boolean erkannt, boolean kalibriert) {}
    }

    private final ComponentActivity app;
    private final Antrieb antrieb;
    private final Button ausrichten, folgen, messen, einstellungen;
    private final TextView messung, zustand;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> bildFehlt(R.string.timeout);
    private BallFahrt fahrt;
    private boolean folgt;
    private float x, durchmesser, referenzPx;
    private long bildZeit = -1;

    BallModus(ComponentActivity app, Antrieb antrieb) {
        this.antrieb = antrieb;
        this.app = app;
        messung = app.findViewById(R.id.detection_result);
        zustand = app.findViewById(R.id.drive_state);
        ausrichten = app.findViewById(R.id.align_ball);
        folgen = app.findViewById(R.id.follow_ball);
        messen = app.findViewById(R.id.reference);
        einstellungen = app.findViewById(R.id.camera_settings);
        ausrichten.setOnClickListener(v -> starten(false));
        folgen.setOnClickListener(v -> starten(true));
        messen.setOnClickListener(v -> messen());
        Button stopp = app.findViewById(R.id.stop);
        stopp.setOnClickListener(v -> stoppen(R.string.stopped));
        stopp.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) v.performClick();
            return true;
        });
        zuruecksetzen();
    }

    void zuruecksetzen() {
        referenzPx = 0;
        bildFehlt(R.string.stopped);
        if (!antrieb.verbunden()) zustand.setText(R.string.disconnected);
    }

    void bildFehlt(int grund) {
        timer.removeCallbacks(timeout);
        ImageView bild = app.findViewById(R.id.processed_image);
        bild.setImageDrawable(null);
        bildZeit = -1;
        durchmesser = 0;
        stoppen(grund);
        messung.setText(R.string.detection_waiting);
    }

    void bilderPausiert() {
        // Keine neue Messung oder Fahrt mit dem letzten Bild. Der Timeout läuft weiter.
        durchmesser = 0;
        tastenAktualisieren();
    }

    private boolean ballDa() {
        return durchmesser > 0 && BallFahrt.frisch(bildZeit, SystemClock.elapsedRealtime());
    }

    private void tastenAktualisieren() {
        boolean erkannt = ballDa();
        boolean bereit = fahrt == null && erkannt;
        boolean startklar = bereit && antrieb.verbunden();
        messen.setEnabled(bereit && Math.abs(x) <= BallFahrt.MITTE);
        ausrichten.setEnabled(startklar);
        folgen.setEnabled(startklar && referenzPx > 0);
        if (einstellungen != null) einstellungen.setEnabled(fahrt == null);
        antrieb.freigabe(fahrt != null, erkannt, referenzPx > 0);
    }

    private void messen() {
        if (fahrt != null || !ballDa() || Math.abs(x) > BallFahrt.MITTE) return;
        referenzPx = durchmesser;
        TextView info = app.findViewById(R.id.camera_status);
        info.setText(app.getString(R.string.calibrated, referenzPx, BallFahrt.ZIEL_CM));
        tastenAktualisieren();
    }

    private void starten(boolean folgen) {
        if (fahrt != null || !app.hasWindowFocus() || !antrieb.verbunden() || !ballDa()) return;
        if (folgen && referenzPx <= 0) return;
        antrieb.motoren(0, 0);
        folgt = folgen;
        fahrt = new BallFahrt(folgen, referenzPx, SystemClock.elapsedRealtime());
        zustand.setKeepScreenOn(true);
        tastenAktualisieren();
        countdown(BallFahrt.COUNTDOWN_MS / 1000);
    }

    void stoppen(int grund) {
        if (fahrt != null) antrieb.motoren(0, 0);
        fahrt = null;
        zustand.setKeepScreenOn(false);
        zustand.setText(grund);
        tastenAktualisieren();
    }

    void neuesBild(float x, float durchmesser, long zeit) {
        if (app.findViewById(R.id.camera_panel).getVisibility() != View.VISIBLE) return;
        long jetzt = SystemClock.elapsedRealtime();
        if (!BallFahrt.frisch(zeit, jetzt)) {
            bildFehlt(R.string.detection_error);
            return;
        }
        // Auch bei einer blockierten Anzeige darf ein neues Bild keine alte Fahrt fortsetzen.
        if (fahrt != null && !BallFahrt.frisch(bildZeit, jetzt)) stoppen(R.string.timeout);
        bildZeit = zeit;
        this.x = x;
        this.durchmesser = durchmesser;
        timer.removeCallbacks(timeout);
        timer.postDelayed(timeout, BallFahrt.TIMEOUT_MS - (jetzt - zeit));
        zeigeMessung();
        tastenAktualisieren();

        if (!antrieb.verbunden()) {
            if (fahrt != null) stoppen(R.string.disconnected);
            else zustand.setText(R.string.disconnected);
            antrieb.verbindungVerloren();
            return;
        }
        if (fahrt == null) return;
        if (!app.hasWindowFocus() || durchmesser <= 0) {
            stoppen(R.string.lost);
            return;
        }
        int rest = fahrt.restSekunden(zeit);
        if (rest > 0) {
            countdown(rest);
            return;
        }
        BallFahrt.Befehl befehl = fahrt.entscheide(x, durchmesser, zeit);
        antrieb.motoren(befehl.links, befehl.rechts);
        zustand.setText(switch (befehl) {
            case LINKS -> R.string.turning_left;
            case RECHTS -> R.string.turning_right;
            case GERADE -> R.string.straight;
            case KURVE_LINKS -> R.string.curve_left;
            case KURVE_RECHTS -> R.string.curve_right;
            case HALT -> folgt ? R.string.target_reached : R.string.aligned;
        });
    }

    private void countdown(int sekunden) {
        String modus = app.getString(folgt ? R.string.follow_ball : R.string.align_ball);
        zustand.setText(app.getString(R.string.countdown, modus, sekunden));
    }

    private void zeigeMessung() {
        if (durchmesser <= 0) {
            messung.setText(R.string.detection_none);
            return;
        }
        int seite = R.string.centered;
        if (x < -BallFahrt.MITTE) seite = R.string.pad_left;
        if (x > BallFahrt.MITTE) seite = R.string.pad_right;
        String text = app.getString(R.string.detection_values, app.getString(seite), durchmesser);
        if (referenzPx > 0) {
            int cm = BallFahrt.abstandCm(referenzPx, durchmesser);
            text = app.getString(R.string.with_distance, text, cm);
        }
        messung.setText(text);
    }
}

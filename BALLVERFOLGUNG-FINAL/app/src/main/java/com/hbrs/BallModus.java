package com.hbrs;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.RadioGroup;

import androidx.activity.ComponentActivity;

// Verbindet die Bildanalyse mit dem Fahrprogramm. Alle Methoden laufen auf dem UI-Thread.
final class BallModus {
    enum Phase { GESTOPPT, EINSPANNEN, SUCHE, AUSRICHTEN, VERFOLGEN, ZIEL_HALT }
    private Phase phase = Phase.GESTOPPT;
    Phase phase() { return phase; }

    interface Antrieb {
        boolean verbunden();
        void motoren(int links, int rechts);
        // Horizontale Blickrichtung in Radiant, NaN bei fehlender Messung.
        default double richtung() { return Double.NaN; }
        default void verbindungVerloren() {}
    }

    private final ComponentActivity app;
    private final Antrieb antrieb;
    private enum Schritt { VORSCHAU, KALIBRIEREN, BEREIT }
    private Schritt schritt = Schritt.VORSCHAU;
    private final Button kalibrieren, messen, starten, stopp;
    private final RadioGroup auswahl;
    private final TextView messung, zustand, info;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> bildFehlt(R.string.timeout);
    private BallFahrt fahrt;
    private Rundumsuche suche;
    private final Runnable winkelPruefen = this::suchePruefen;
    private boolean bildUnterbrochen;
    private float x, durchmesser, referenzPx;
    private long bildZeit = -1;

    BallModus(ComponentActivity app, Antrieb antrieb) {
        this.antrieb = antrieb;
        this.app = app;
        messung = app.findViewById(R.id.detection_result);
        zustand = app.findViewById(R.id.drive_state);
        info = app.findViewById(R.id.camera_status);
        kalibrieren = app.findViewById(R.id.recalibrate);
        messen = app.findViewById(R.id.reference);
        starten = app.findViewById(R.id.follow_ball);
        stopp = app.findViewById(R.id.stop);
        auswahl = app.findViewById(R.id.drive_mode);
        auswahl.setOnCheckedChangeListener((gruppe, id) -> tastenAktualisieren());
        kalibrieren.setOnClickListener(v -> {
            if (schritt != Schritt.VORSCHAU || !bildFrisch()) return;
            schritt = Schritt.KALIBRIEREN;
            zustand.setText(R.string.calibration);
            tastenAktualisieren();
        });
        starten.setOnClickListener(v -> starten());
        messen.setOnClickListener(v -> messen());
        stopp.setOnClickListener(v -> stoppen(R.string.stopped));
        stopp.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) v.performClick();
            return true;
        });
        zuruecksetzen();
    }

    void zuruecksetzen() {
        schritt = Schritt.VORSCHAU;
        referenzPx = 0;
        bildFehlt(R.string.preview);
    }

    void bildFehlt(int grund) {
        timer.removeCallbacks(timeout);
        bildUnterbrochen = grund == R.string.timeout || grund == R.string.detection_error;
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

    private boolean bildFrisch() {
        return BallFahrt.frisch(bildZeit, SystemClock.elapsedRealtime());
    }

    private boolean messbar() {
        return schritt == Schritt.KALIBRIEREN && bildFrisch()
                && durchmesser > 0 && Math.abs(x) <= BallFahrt.MITTE;
    }

    private boolean startklar() {
        return schritt == Schritt.BEREIT && fahrt == null && referenzPx > 0
                && antrieb.verbunden() && bildFrisch()
                && (durchmesser > 0 || sucheMoeglich());
    }

    private BallFahrt.Modus modus() {
        return auswahl.getCheckedRadioButtonId() == R.id.drive_once
                ? BallFahrt.Modus.EINMAL : BallFahrt.Modus.VERFOLGEN;
    }

    private void tastenAktualisieren() {
        boolean bereit = schritt == Schritt.BEREIT && fahrt == null;
        kalibrieren.setVisibility(schritt == Schritt.VORSCHAU ? View.VISIBLE : View.GONE);
        kalibrieren.setEnabled(schritt == Schritt.VORSCHAU && bildFrisch());
        messen.setVisibility(schritt == Schritt.KALIBRIEREN ? View.VISIBLE : View.GONE);
        messen.setEnabled(messbar());
        auswahl.setVisibility(bereit ? View.VISIBLE : View.GONE);
        starten.setVisibility(bereit ? View.VISIBLE : View.GONE);
        starten.setEnabled(startklar());
        stopp.setVisibility(fahrt != null ? View.VISIBLE : View.GONE);
        if (bildZeit >= 0) {
            String text = hinweis();
            if (!text.contentEquals(info.getText())) info.setText(text);
        }
    }

    private String hinweis() {
        if (fahrt != null) {
            if (phase == Phase.EINSPANNEN) return app.getString(
                    BallFahrt.zielErreicht(referenzPx, durchmesser)
                            ? R.string.mount_near : R.string.mount_phone);
            if (phase == Phase.SUCHE) return app.getString(R.string.search_help);
            if (fahrt.modus == BallFahrt.Modus.EINMAL) return app.getString(
                    phase == Phase.ZIEL_HALT ? R.string.once_wait : R.string.once_active);
            return app.getString(phase == Phase.ZIEL_HALT ? R.string.waiting_follow : R.string.active_follow);
        }
        if (schritt == Schritt.VORSCHAU) return app.getString(
                antrieb.verbunden() ? R.string.preview_help : R.string.preview_no_board);
        if (schritt == Schritt.KALIBRIEREN) {
            if (durchmesser <= 0) return app.getString(R.string.show_ball);
            return app.getString(messbar() ? R.string.camera_live : R.string.center_ball);
        }
        if (!antrieb.verbunden()) return app.getString(R.string.need_board);
        if (durchmesser <= 0 && !sucheMoeglich()) return app.getString(R.string.need_ball);
        return app.getString(modus() == BallFahrt.Modus.EINMAL ? R.string.setup_once : R.string.setup_follow,
                BallFahrt.EINSPANN_SEKUNDEN, modus() == BallFahrt.Modus.EINMAL
                        ? BallFahrt.ZIELHALT_SEKUNDEN : BallFahrt.STILLSTAND_SEKUNDEN);
    }

    private void messen() {
        if (!messbar()) return;
        referenzPx = durchmesser;
        schritt = Schritt.BEREIT;
        zustand.setText(antrieb.verbunden() ? R.string.ready : R.string.disconnected);
        zeigeMessung();
        tastenAktualisieren();
    }

    private boolean sucheMoeglich() {
        return bildFrisch() && !Double.isNaN(antrieb.richtung());
    }

    private void starten() {
        if (!startklar() || !app.hasWindowFocus()) return;
        fahrt = new BallFahrt(modus(), referenzPx, SystemClock.elapsedRealtime());
        phase = Phase.EINSPANNEN;
        antrieb.motoren(0, 0);
        zustand.setKeepScreenOn(true);
        tastenAktualisieren();
        countdown(BallFahrt.EINSPANN_SEKUNDEN);
    }

    void stoppen(int grund) {
        sucheBeenden();
        phase = Phase.GESTOPPT;
        if (fahrt != null) antrieb.motoren(0, 0);
        fahrt = null;
        zustand.setKeepScreenOn(false);
        zustand.setText(grund);
        tastenAktualisieren();
    }

    private void sucheBeenden() {
        timer.removeCallbacks(winkelPruefen);
        suche = null;
    }

    private void suchePruefen() {
        if (suche == null) return;
        long jetzt = SystemClock.elapsedRealtime();
        if (!app.hasWindowFocus() || !antrieb.verbunden()) {
            stoppen(app.hasWindowFocus() ? R.string.disconnected : R.string.stopped);
            return;
        }
        if (!BallFahrt.frisch(bildZeit, jetzt)) {
            bildFehlt(R.string.timeout);
            return;
        }
        switch (suche.pruefen(antrieb.richtung(), jetzt)) {
            case SUCHEN -> timer.postDelayed(winkelPruefen, 40);
            case RUNDE_VOLL -> stoppen(R.string.search_finished);
            case MESSFEHLER -> stoppen(R.string.search_sensor);
            case BLOCKIERT -> stoppen(R.string.search_stalled);
            case ZEITLIMIT -> stoppen(R.string.search_timeout);
        }
    }

    void neuesBild(float x, float durchmesser, long zeit) {
        if (app.findViewById(R.id.camera_panel).getVisibility() != View.VISIBLE) return;
        long jetzt = SystemClock.elapsedRealtime();
        if (!BallFahrt.frisch(zeit, jetzt)) {
            bildFehlt(R.string.detection_error);
            return;
        }
        // Auch bei einer blockierten Anzeige darf ein neues Bild keine alte Fahrt fortsetzen.
        if (fahrt != null && !BallFahrt.frisch(bildZeit, jetzt)) {
            stoppen(R.string.timeout);
            bildUnterbrochen = true;
        }
        if (bildUnterbrochen) {
            bildUnterbrochen = false;
            zustand.setText(switch (schritt) {
                case VORSCHAU -> R.string.preview;
                case KALIBRIEREN -> R.string.calibration;
                case BEREIT -> R.string.retry_drive;
            });
        }
        bildZeit = zeit;
        this.x = x;
        this.durchmesser = durchmesser;
        timer.removeCallbacks(timeout);
        timer.postDelayed(timeout, BallFahrt.TIMEOUT_MS - (jetzt - zeit));
        zeigeMessung();
        fahrtAktualisieren(jetzt, zeit);
        tastenAktualisieren();
    }

    private void fahrtAktualisieren(long jetzt, long zeit) {
        if (!antrieb.verbunden()) {
            if (fahrt != null) stoppen(R.string.disconnected);
            else if (schritt == Schritt.BEREIT) zustand.setText(R.string.disconnected);
            antrieb.verbindungVerloren();
            return;
        }
        if (fahrt == null) return;
        if (!app.hasWindowFocus()) {
            stoppen(R.string.stopped);
            return;
        }
        int rest = fahrt.restSekunden(zeit);
        if (rest > 0) {
            countdown(rest);
            return;
        }
        BallFahrt.Befehl befehl = fahrt.entscheide(x, durchmesser, zeit);
        if (durchmesser <= 0) {
            if (!sucheMoeglich()) {
                stoppen(suche == null ? R.string.lost : R.string.search_sensor);
                return;
            }
            if (suche == null) {
                phase = Phase.SUCHE;
                suche = new Rundumsuche(antrieb.richtung(), jetzt);
                zustand.setText(R.string.searching);
                suchePruefen();
            }
            if (suche != null) antrieb.motoren(150, -150);
            return;
        }
        if (suche != null) sucheBeenden();
        boolean einmal = fahrt.modus == BallFahrt.Modus.EINMAL;
        // Dauerverfolgung endet, sobald der Ball lange genug unverändert im Bild liegt.
        int ruhe = fahrt.ruheRestSekunden(zeit);
        if (!einmal && ruhe == 0) {
            stoppen(R.string.follow_done);
            return;
        }
        if (befehl == BallFahrt.Befehl.HALT) {
            int verbleibend = einmal ? fahrt.zielRestSekunden(zeit) : ruhe;
            if (verbleibend == 0) {
                stoppen(R.string.once_done);
                return;
            }
            phase = Phase.ZIEL_HALT;
            antrieb.motoren(0, 0);
            zustand.setText(app.getString(
                    einmal ? R.string.once_countdown : R.string.follow_countdown, verbleibend));
            return;
        }
        phase = switch (befehl) {
            case LINKS, RECHTS -> Phase.AUSRICHTEN;
            default -> Phase.VERFOLGEN;
        };
        antrieb.motoren(befehl.links, befehl.rechts);
        // Ruht der Ball schon einige Sekunden, obwohl der Roboter noch korrigiert, Restzeit zeigen.
        if (!einmal && ruhe <= BallFahrt.STILLSTAND_SEKUNDEN - 3) {
            zustand.setText(app.getString(R.string.follow_countdown, ruhe));
            return;
        }
        zustand.setText(switch (befehl) {
            case LINKS -> R.string.turning_left;
            case RECHTS -> R.string.turning_right;
            case GERADE -> R.string.straight;
            case KURVE_LINKS -> R.string.curve_left;
            case KURVE_RECHTS -> R.string.curve_right;
            case HALT -> throw new IllegalStateException();
        });
    }

    private void countdown(int sekunden) {
        String text = app.getString(R.string.countdown, sekunden);
        if (!text.contentEquals(zustand.getText())) zustand.setText(text);
    }

    private void zeigeMessung() {
        if (durchmesser <= 0) {
            String text = app.getString(R.string.detection_none);
            if (!text.contentEquals(messung.getText())) messung.setText(text);
            return;
        }
        int seite = R.string.centered;
        if (x < -BallFahrt.MITTE) seite = R.string.pad_left;
        if (x > BallFahrt.MITTE) seite = R.string.pad_right;
        String text = app.getString(R.string.detection_values, app.getString(seite));
        if (referenzPx > 0) {
            text = app.getString(BallFahrt.zielErreicht(referenzPx, durchmesser)
                    ? R.string.ball_near : R.string.ball_far, app.getString(seite));
        }
        if (!text.contentEquals(messung.getText())) messung.setText(text);
    }
}

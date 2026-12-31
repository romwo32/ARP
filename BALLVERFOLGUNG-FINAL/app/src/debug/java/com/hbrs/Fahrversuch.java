package com.hbrs;

import android.os.SystemClock;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import androidx.camera.core.ImageAnalysis;

import java.util.concurrent.Executor;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

// Die Welt erhält nur decodierte Pakete und liefert Kamerabilder mit Blickrichtung.
// Sie kennt weder die Ballmessung noch die Fahrbefehle der Automatik.
final class Fahrversuch implements BildQuelle, Runnable {
    final Testfeld welt = new Testfeld();
    final FeldAnsicht feld;
    final LinearLayout ansicht;
    private final Button sichtbar;
    private final LinearLayout zeile;
    private ImageAnalysis.Analyzer analyse;
    private Executor arbeit;
    private boolean aktiv, beschaeftigt, manuell;
    private long letzterSchritt, letztesBild;

    Fahrversuch(MainActivity2 app) {
        ansicht = new LinearLayout(app);
        ansicht.setOrientation(LinearLayout.VERTICAL);
        sichtbar = new Button(app);
        sichtbar.setId(R.id.sim_ball);
        sichtbar.setText(R.string.hide_ball);
        sichtbar.setAllCaps(false);
        feld = new FeldAnsicht(app, welt, () -> sichtbar.setText(R.string.hide_ball));
        feld.setId(R.id.sim_feld);
        feld.setBackgroundResource(R.drawable.bg_tile);
        feld.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff102039));
        feld.setClipToOutline(true);
        ansicht.addView(feld, MATCH_PARENT, WRAP_CONTENT);

        zeile = new LinearLayout(app);
        sichtbar.setOnClickListener(v -> {
            welt.sichtbar = !welt.sichtbar;
            feld.invalidate();
            sichtbar.setText(welt.sichtbar ? R.string.hide_ball : R.string.show_sim_ball);
        });
        CheckBox stoerung = new CheckBox(app);
        stoerung.setId(R.id.sim_stoerung);
        stoerung.setText(R.string.distractors);
        stoerung.setOnCheckedChangeListener((v, an) -> welt.stoerobjekte = an);
        Button reset = new Button(app);
        reset.setText(R.string.reset_scene);
        reset.setAllCaps(false);
        reset.setOnClickListener(v -> {
            welt.reset();
            feld.spurLoeschen();
            feld.invalidate();
            sichtbar.setText(R.string.hide_ball);
        });
        float dp = app.getResources().getDisplayMetrics().density;
        zeile.setGravity(android.view.Gravity.CENTER_VERTICAL);
        zeile.setPadding(0, (int) (6 * dp), 0, (int) (6 * dp));
        for (Button taste : new Button[]{sichtbar, reset}) {
            taste.setBackgroundResource(R.drawable.bg_row);
            taste.setStateListAnimator(null);
            taste.setMinWidth((int) (76 * dp));
            taste.setMinimumWidth((int) (76 * dp));
            taste.setMinimumHeight((int) (48 * dp));
            taste.setPadding((int) (8 * dp), 0, (int) (8 * dp), 0);
            taste.setTextSize(13);
            taste.setTextColor(0xff111214);
        }
        stoerung.setTextSize(13);
        stoerung.setMinHeight((int) (48 * dp));
        zeile.addView(sichtbar);
        LinearLayout.LayoutParams option = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
        option.setMarginStart((int) (8 * dp));
        zeile.addView(stoerung, option);
        zeile.addView(reset);
        ansicht.addView(zeile, MATCH_PARENT, WRAP_CONTENT);
    }

    void manuellStarten() {
        manuell = true;
        zeile.setVisibility(android.view.View.GONE);
        fortsetzen();
    }

    @Override public boolean brauchtKamerazugriff() { return false; }
    @Override public double richtung() { return welt.richtung; }

    @Override public void starten(Executor executor, ImageAnalysis.Analyzer analyzer,
                                  Runnable bereit, Runnable fehler) {
        arbeit = executor;
        analyse = analyzer;
        bereit.run();
        fortsetzen();
    }

    @Override public void pausieren() {
        aktiv = false;
        feld.removeCallbacks(this);
    }

    @Override public void fortsetzen() {
        if (aktiv || (!manuell && analyse == null)) return;
        aktiv = true;
        letzterSchritt = SystemClock.elapsedRealtime();
        feld.post(this);
    }

    @Override public void stoppen() {
        pausieren();
        manuell = false;
        analyse = null;
        arbeit = null;
    }

    void motorpaket(VirtuellesBoard.Paket paket) {
        // Bis zum Paketzeitpunkt gilt noch der vorige Befehl, auch beim Stopp.
        if (aktiv) bewegenBis(paket.zeit);
        welt.m1 = paket.m1;
        welt.m4 = paket.m4;
    }

    private void bewegenBis(long jetzt) {
        long dauer = jetzt - letzterSchritt;
        if (dauer <= 0) return;
        letzterSchritt = jetzt;
        if (welt.m1 != 0 || welt.m4 != 0) {
            // Bei langsamer Anzeige die Zeit zwischen Bildern mitrechnen.
            // Nach einem Hänger höchstens bis zum Bild-Timeout nachholen.
            dauer = Math.min(dauer, BallFahrt.TIMEOUT_MS);
            while (dauer > 0) {
                long schritt = Math.min(40, dauer);
                welt.bewegen(schritt * 0.001);
                dauer -= schritt;
            }
            feld.invalidate();
        }
    }

    @Override public void run() {
        if (!aktiv) return;
        long jetzt = SystemClock.elapsedRealtime();
        bewegenBis(jetzt);
        if (!manuell && !beschaeftigt && jetzt - letztesBild >= 80) {
            letztesBild = jetzt;
            beschaeftigt = true;
            Kamerabild bild = new Kamerabild(welt.kamerabild());
            ImageAnalysis.Analyzer empfaenger = analyse;
            arbeit.execute(() -> {
                try {
                    empfaenger.analyze(bild);
                } finally {
                    feld.post(() -> beschaeftigt = false);
                }
            });
        }
        // Die Kamera liefert auch dann neue Bilder, wenn der Emulator gerade
        // keinen Display-Frame zeichnet. Der Bild-Timeout der App bleibt aktiv.
        feld.postDelayed(this, 40);
    }
}

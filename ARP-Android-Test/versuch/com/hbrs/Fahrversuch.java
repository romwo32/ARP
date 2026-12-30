package com.hbrs;

import android.bluetooth.BluetoothDevice;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;

import com.hbrs.ORB.ORB;
import com.hbrs.ORB.ORB_RemoteBT;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

// Der Test steckt virtuelle Hardware an eine bereits gestartete MainActivity2.
final class Fahrversuch implements Runnable {
    final Testfeld welt = new Testfeld();
    final FeldAnsicht feld;
    private final MainActivity2 app;
    private final ORB orb;
    private final BallModus modus;
    private final KameraEinstellungen einstellungen;
    private final ByteBuffer paket = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
    private final ExecutorService arbeit = Executors.newSingleThreadExecutor();
    private final View steuerung, kamera, folgen, referenz;
    private final TextView motoren, hinweis, zustand;
    private final Button ausblenden;
    private BildAnalyse analyse;
    private boolean offen, beschaeftigt, kalibrieren, starten;
    private boolean sucht, erfolglos, nurDrehen;
    private double suchStart;
    private long letzteSichtpruefung;
    private float letztesX, letzterDurchmesser;
    private long letzterSchritt, letztesBild, szene, bildSzene;

    Fahrversuch(MainActivity2 activity) {
        app = activity;
        orb = original("orb", ORB.class);
        modus = original("ballModus", BallModus.class);
        einstellungen = original("bild", KameraEinstellungen.class);
        virtuellesBoard();

        steuerung = app.findViewById(R.id.controls_scroll);
        kamera = app.findViewById(R.id.camera_panel);
        folgen = app.findViewById(R.id.follow_ball);
        referenz = app.findViewById(R.id.reference);
        zustand = app.findViewById(R.id.drive_state);
        hinweis = app.findViewById(R.id.camera_status);
        feld = new FeldAnsicht(app, welt, this::neuesZiel);
        motoren = new TextView(app);
        ausblenden = new Button(app);
        ansichtEinrichten();
        zuruecksetzen();

        app.getOnBackPressedDispatcher().addCallback(app, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                anhalten();
                app.finish();
            }
        });
        app.getLifecycle().addObserver((LifecycleEventObserver) (owner, event) -> {
            if (event == Lifecycle.Event.ON_RESUME) {
                offen = true;
                letzterSchritt = SystemClock.elapsedRealtime();
                feld.postOnAnimation(this);
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                offen = false;
                feld.removeCallbacks(this);
                anhalten();
            } else if (event == Lifecycle.Event.ON_DESTROY) {
                analyse.stoppen();
                arbeit.shutdown();
            }
        });
    }

    // Dieselben privaten Felder wie im Gerätetest lesen, ohne die App zu bearbeiten.
    private <T> T original(String name, Class<T> typ) {
        try {
            Field feld = MainActivity2.class.getDeclaredField(name);
            feld.setAccessible(true);
            return typ.cast(feld.get(app));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Diese APK passt nicht zum Test. Feld fehlt: " + name, e);
        }
    }

    private void virtuellesBoard() {
        orb.close();
        orb.orb_BT = new ORB_RemoteBT(orb) {
            @Override public boolean isConnected() { return true; }
            @Override public void open(BluetoothDevice device) {
                throw new IllegalStateException("Im Fahrtest ist Funk abgeschaltet");
            }
        };
        orb.settingsToORB.isNew = false;
        orb.configToORB.isNew = false;
        app.findViewById(R.id.connect).setOnClickListener(null);
        app.findViewById(R.id.connect).setVisibility(View.GONE);
        for (int id : new int[]{R.id.forward, R.id.reverse, R.id.left, R.id.right, R.id.drive_pad}) {
            app.findViewById(id).setEnabled(true);
        }
        TextView status = app.findViewById(R.id.status);
        status.setText("Virtuelles Board · Tasten oder Joystick gedrückt halten");
    }

    private void ansichtEinrichten() {
        ViewGroup rahmen = (ViewGroup) kamera.getParent();
        rahmen.removeView(kamera);
        rahmen.removeView(steuerung);
        LinearLayout spalte = new LinearLayout(app);
        spalte.setOrientation(LinearLayout.VERTICAL);
        rahmen.addView(spalte, MATCH_PARENT, MATCH_PARENT);
        spalte.addView(feld, MATCH_PARENT, WRAP_CONTENT);

        LinearLayout leiste = new LinearLayout(app);
        leiste.setGravity(Gravity.CENTER_VERTICAL);
        leiste.setBackgroundColor(0xff102039);
        motoren.setTextColor(Color.WHITE);
        motoren.setGravity(Gravity.CENTER);
        motoren.setTextSize(13);
        leiste.addView(motoren, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        Button reset = new Button(app);
        reset.setText("Reset");
        reset.setAllCaps(false);
        reset.setOnClickListener(v -> zuruecksetzen());
        ausblenden.setAllCaps(false);
        ausblenden.setOnClickListener(v -> {
            szene++;
            starten = false;
            welt.sichtbar = !welt.sichtbar;
            ausblenden.setText(welt.sichtbar ? "Ball aus" : "Ball ein");
        });
        Button suche = new Button(app);
        suche.setText("Suche");
        suche.setAllCaps(false);
        suche.setOnClickListener(v -> {
            if (kamera.getVisibility() == View.VISIBLE && !kalibrieren && !sucht) {
                anhalten();
                starten = true;
            }
        });
        leiste.addView(suche);
        leiste.addView(ausblenden);
        leiste.addView(reset);
        spalte.addView(leiste, MATCH_PARENT, WRAP_CONTENT);
        spalte.addView(steuerung, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        spalte.addView(kamera, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        app.findViewById(R.id.processed_image).getLayoutParams().height =
                Math.round(100 * app.getResources().getDisplayMetrics().density);

        Button manuell = app.findViewById(R.id.close_camera);
        manuell.setText("Manuell");
        manuell.setAllCaps(false);
        manuell.setOnClickListener(v -> {
            anhalten();
            kamera.setVisibility(View.GONE);
            steuerung.setVisibility(View.VISIBLE);
            feld.setEnabled(true);
        });
        app.findViewById(R.id.open_camera).setOnClickListener(v -> zuruecksetzen());
        app.findViewById(R.id.camera_settings).setOnClickListener(v -> {
            anhalten();
            einstellungen.oeffnen(this::zuruecksetzen);
        });
        folgen.setOnClickListener(v -> sofortStarten(true));
        app.findViewById(R.id.align_ball).setOnClickListener(v -> sofortStarten(false));
        // Auch einen noch nicht ausgewerteten Tipp auf das Feld abbrechen.
        app.findViewById(R.id.stop).setOnClickListener(v -> anhalten());
    }

    private void sofortStarten(boolean verfolgen) {
        long jetzt = SystemClock.elapsedRealtime();
        if (!offen || !app.hasWindowFocus() || !app.verbunden() || kalibrieren
                || zustand.getKeepScreenOn() || letzterDurchmesser <= 0
                || !BallFahrt.frisch(letzteSichtpruefung, jetzt)) return;
        try {
            // Nur im virtuellen Test gilt die Wartezeit bereits beim ersten Bild als abgelaufen.
            Field referenzWert = BallModus.class.getDeclaredField("referenzPx");
            referenzWert.setAccessible(true);
            float pixel = referenzWert.getFloat(modus);
            if (verfolgen && pixel <= 0) return;
            Field fahrt = BallModus.class.getDeclaredField("fahrt");
            fahrt.setAccessible(true);
            Field folgt = BallModus.class.getDeclaredField("folgt");
            folgt.setAccessible(true);
            folgt.setBoolean(modus, verfolgen);
            fahrt.set(modus, new BallFahrt(verfolgen, pixel, letzteSichtpruefung - BallFahrt.COUNTDOWN_MS));
            nurDrehen = !verfolgen;
            zustand.setKeepScreenOn(true);
            modus.neuesBild(letztesX, letzterDurchmesser, letzteSichtpruefung);
        } catch (ReflectiveOperationException e) {
            anhalten();
            throw new IllegalStateException("BallModus passt nicht zum Fahrtest", e);
        }
    }

    private void anhalten() {
        sucht = false;
        erfolglos = false;
        szene++;
        starten = false;
        modus.stoppen(R.string.stopped);
        app.motoren(0, 0);
        welt.m1 = welt.m4 = 0;
    }

    void zuruecksetzen() {
        anhalten();
        steuerung.setVisibility(View.GONE);
        kamera.setVisibility(View.VISIBLE);
        modus.zuruecksetzen();
        welt.reset();
        feld.spurLoeschen();
        feld.setEnabled(false);
        kalibrieren = true;
        ausblenden.setText("Ball aus");
        ausblenden.setEnabled(false);
        hinweis.setText("Referenz bei 50 cm wird gemessen …");
        if (analyse != null) analyse.stoppen();
        analyse = new BildAnalyse(app, this::ausgewertet, einstellungen.farbe, einstellungen.maske);
    }

    private void neuesZiel() {
        szene++;
        ausblenden.setText("Ball aus");
        starten = kamera.getVisibility() == View.VISIBLE && !sucht && !zustand.getKeepScreenOn();
    }

    private void ausgewertet(float x, float durchmesser, long zeit) {
        if (!offen || szene != bildSzene || kamera.getVisibility() != View.VISIBLE) return;
        if (!BallFahrt.frisch(zeit, SystemClock.elapsedRealtime()) || !app.hasWindowFocus()) {
            anhalten();
            return;
        }
        letzteSichtpruefung = zeit;
        boolean aktiv = zustand.getKeepScreenOn() && !sucht;
        letztesX = x;
        letzterDurchmesser = durchmesser;
        modus.neuesBild(x, durchmesser, zeit);
        if (kalibrieren) {
            if (!referenz.isEnabled()) {
                hinweis.setText("Kein Referenzball. Unter „Bild und Farbe“ die Standardwerte wählen.");
                return;
            }
            referenz.performClick();
            if (!folgen.isEnabled()) return;
            kalibrieren = false;
            feld.setEnabled(true);
            ausblenden.setEnabled(true);
            welt.platzieren(209, 54);
            hinweis.setText("Ball setzen oder Suche starten.");
            return;
        }

        if (erfolglos && durchmesser > 0) zustand.setText("Ball wieder sichtbar · gestoppt");
        if (starten || aktiv || durchmesser > 0) erfolglos = false;
        if (starten) nurDrehen = false;
        if (durchmesser <= 0) {
            if (!sucht && (aktiv || starten)) {
                sucht = true;
                suchStart = welt.richtung;
            }
            starten = false;
            if (sucht) {
                zustand.setKeepScreenOn(true);
                zustand.setText("Suche läuft · " + (int) Math.toDegrees(Math.abs(welt.richtung - suchStart)) + "°");
                hinweis.setText("Der Roboter sucht eine Runde lang.");
                app.motoren(150, -150);
            } else if (!erfolglos) {
                hinweis.setText("Kein Ball sichtbar. Mit „Suche“ eine Runde drehen.");
            }
            return;
        }

        if (sucht || starten) {
            app.motoren(0, 0);
            zustand.setKeepScreenOn(false);
            sucht = starten = false;
            View taste = nurDrehen ? app.findViewById(R.id.align_ball) : folgen;
            if (taste.isEnabled()) taste.performClick();
        }
        if (zustand.getKeepScreenOn()) {
            // Auch am Ziel seitlich mitdrehen, ohne weiter auf den Ball zuzufahren.
            if (app.getString(R.string.target_reached).contentEquals(zustand.getText())
                    && Math.abs(x) > BallFahrt.MITTE) {
                int tempo = x < 0 ? -120 : 120;
                app.motoren(tempo, -tempo);
                zustand.setText("Zielabstand erreicht · richte mich aus");
            }
            hinweis.setText("Ball ziehen zum Weiterverfolgen.");
        } else {
            hinweis.setText("Tippe ins Feld oder drücke „Folgen“.");
        }
    }

    private void bewegen(long jetzt) {
        double dt = Math.min(80, jetzt - letzterSchritt) * 0.001;
        if (sucht && (!app.hasWindowFocus() || !BallFahrt.frisch(letzteSichtpruefung, jetzt))) {
            anhalten();
            return;
        }
        welt.bewegen(dt);
        if (sucht && Math.abs(welt.richtung - suchStart) >= 2 * Math.PI) {
            welt.richtung = suchStart;
            anhalten();
            erfolglos = true;
            zustand.setText("Ball nicht im Sichtfeld");
            hinweis.setText("360° abgesucht. Neue Suche mit „Suche“ starten.");
        }
    }

    @Override public void run() {
        if (!offen) return;
        long jetzt = SystemClock.elapsedRealtime();
        // Genau die Pakete auswerten, die das Board bekommen hätte.
        orb.settingsToORB.isNew = false;
        orb.fill(paket);
        welt.paketLesen(paket);
        bewegen(jetzt);
        letzterSchritt = jetzt;
        feld.invalidate();

        if (!beschaeftigt && jetzt - letztesBild >= 60) {
            letztesBild = jetzt;
            motoren.setText("M1  " + welt.m1 + "\nM4  " + welt.m4);
            if (kamera.getVisibility() == View.VISIBLE) {
                beschaeftigt = true;
                bildSzene = szene;
                Kamerabild bild = new Kamerabild(welt.kamerabild());
                BildAnalyse aktuell = analyse;
                arbeit.execute(() -> {
                    try {
                        aktuell.analyze(bild);
                    } finally {
                        app.runOnUiThread(() -> beschaeftigt = false);
                    }
                });
            }
        }
        feld.postOnAnimation(this);
    }
}

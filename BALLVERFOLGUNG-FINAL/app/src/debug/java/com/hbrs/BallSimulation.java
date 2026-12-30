package com.hbrs;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class BallSimulation extends ComponentActivity implements BallModus.Antrieb {
    private static final int BREITE = 640, HOEHE = 480;
    private final int[] pixel = new int[BREITE * HOEHE];
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final ExecutorService arbeit = Executors.newSingleThreadExecutor();
    private BallModus modus;
    private BildAnalyse analyse;
    private SeekBar groesse, helligkeit;
    private CheckBox ausblenden, pause;
    private Button verbindung;
    private TextView position, motorwerte, hinweis;
    private int x, y;
    private boolean online = true;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.ball_simulation);
        // Bei einer neuen Sitzung keine alten Regler- oder Schalterwerte einspielen.
        findViewById(R.id.camera_panel).setSaveFromParentEnabled(false);
        position = findViewById(R.id.position);
        motorwerte = findViewById(R.id.motors);
        hinweis = findViewById(R.id.permission_hint);
        groesse = regler(R.id.diameter, R.id.size_label, R.string.sim_size);
        helligkeit = regler(R.id.brightness, R.id.light_label, R.string.sim_light);
        ausblenden = findViewById(R.id.hide_ball);
        pause = findViewById(R.id.pause_frames);
        verbindung = findViewById(R.id.virtual_connection);
        modus = new BallModus(this, this);
        zuruecksetzen();
        ImageView bild = findViewById(R.id.processed_image);
        // Per Tastatur oder TalkBack kann der Ball wieder zentriert werden.
        bild.setOnClickListener(v -> setzen(BREITE / 2, HOEHE / 2));
        bild.setOnTouchListener(this::verschieben);
        pause.setOnCheckedChangeListener((v, pausiert) -> {
            if (pausiert) {
                bilderStoppen();
                modus.bilderPausiert();
            } else {
                bilderStarten();
            }
        });
        verbindung.setOnClickListener(v -> {
            online = !online;
            verbindung.setText(online ? R.string.sim_disconnect : R.string.sim_connect);
            modus.stoppen(online ? R.string.stopped : R.string.disconnected);
        });
        findViewById(R.id.reset).setOnClickListener(v -> {
            bilderStoppen();
            zuruecksetzen();
            bilderStarten();
        });
        findViewById(R.id.close_camera).setOnClickListener(v -> finish());
    }

    private void zuruecksetzen() {
        online = true;
        verbindung.setText(R.string.sim_disconnect);
        ausblenden.setChecked(false);
        setzen(BREITE / 2, HOEHE / 2);
        groesse.setProgress(80);
        helligkeit.setProgress(255);
        motoren(0, 0);
        modus.zuruecksetzen();
        TextView info = findViewById(R.id.camera_status);
        info.setText(R.string.sim_drag);
        pause.setChecked(false);
    }

    private SeekBar regler(int id, int label, int format) {
        SeekBar regler = findViewById(id);
        TextView wert = findViewById(label);
        regler.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int n, boolean user) {
                wert.setText(getString(format, n));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        return regler;
    }

    private boolean verschieben(View bild, MotionEvent event) {
        int aktion = event.getActionMasked();
        if (aktion == MotionEvent.ACTION_DOWN || aktion == MotionEvent.ACTION_MOVE) {
            bild.getParent().requestDisallowInterceptTouchEvent(true);
            // fitCenter lässt je nach Bildschirm oben oder seitlich freie Streifen.
            float faktor = Math.min((float) bild.getWidth() / BREITE, (float) bild.getHeight() / HOEHE);
            setzen(Math.round((event.getX() - bild.getWidth() / 2f) / faktor + BREITE / 2f),
                    Math.round((event.getY() - bild.getHeight() / 2f) / faktor + HOEHE / 2f));
        }
        return true;
    }

    private void setzen(int px, int py) {
        x = Math.max(0, Math.min(BREITE - 1, px));
        y = Math.max(0, Math.min(HOEHE - 1, py));
        position.setText(getString(R.string.sim_position, x, y));
    }

    private void bilderStarten() {
        if (pause.isChecked() || analyse != null) return;
        analyse = new BildAnalyse(this, (mitte, durchmesser, zeit) -> {
            modus.neuesBild(mitte, durchmesser, zeit);
            // Erst nach der Anzeige das nächste Bild anfordern. Keine Warteschlange.
            timer.postDelayed(this::naechstesBild, 80);
        }, BallErkennung.STANDARD, false);
        naechstesBild();
    }

    private void naechstesBild() {
        BildAnalyse ziel = analyse;
        int px = x, py = y, rot = helligkeit.getProgress();
        int d = ausblenden.isChecked() ? 0 : groesse.getProgress();
        long zeit = SystemClock.elapsedRealtime();
        arbeit.execute(() -> {
            try {
                ziel.verarbeite(szene(px, py, d, rot), zeit);
            } catch (RuntimeException fehler) {
                ziel.bildFehler(fehler);
            }
        });
    }

    // Nur die Bildquelle kennt die Vorgaben. Die Fahrlogik sieht nur das OpenCV-Ergebnis.
    private Bitmap szene(int px, int py, int d, int rot) {
        Arrays.fill(pixel, 0xFF526372);
        if (d > 0) {
            int radius = d / 2;
            int farbe = Color.rgb(rot, 0, 0);
            for (int j = Math.max(0, py - radius); j <= Math.min(HOEHE - 1, py + radius); j++) {
                for (int i = Math.max(0, px - radius); i <= Math.min(BREITE - 1, px + radius); i++) {
                    int dx = i - px, dy = j - py;
                    if (4 * (dx * dx + dy * dy) <= d * d) pixel[j * BREITE + i] = farbe;
                }
            }
        }
        Bitmap bild = Bitmap.createBitmap(BREITE, HOEHE, Bitmap.Config.ARGB_8888);
        bild.setPixels(pixel, 0, BREITE, 0, 0, BREITE, HOEHE);
        return bild;
    }

    private void bilderStoppen() {
        timer.removeCallbacksAndMessages(null);
        if (analyse != null) analyse.stoppen();
        analyse = null;
    }

    @Override public boolean verbunden() {
        return online;
    }

    @Override public void motoren(int links, int rechts) {
        motorwerte.setText(getString(R.string.sim_motors, links, rechts));
    }

    @Override public void freigabe(boolean aktiv, boolean erkannt, boolean kalibriert) {
        int text = R.string.sim_ready;
        if (!online) text = R.string.sim_offline;
        else if (aktiv) text = R.string.sim_active;
        else if (pause.isChecked()) text = R.string.sim_no_frames;
        else if (!erkannt) text = R.string.sim_no_ball;
        else if (!kalibriert) text = R.string.sim_no_reference;
        hinweis.setText(text);
    }

    @Override protected void onResume() {
        super.onResume();
        bilderStarten();
    }

    @Override public void onWindowFocusChanged(boolean fokus) {
        super.onWindowFocusChanged(fokus);
        if (!fokus) modus.stoppen(R.string.stopped);
    }

    @Override protected void onPause() {
        bilderStoppen();
        modus.bildFehlt(R.string.stopped);
        super.onPause();
    }

    @Override protected void onDestroy() {
        modus.zuruecksetzen();
        arbeit.shutdownNow();
        super.onDestroy();
    }
}

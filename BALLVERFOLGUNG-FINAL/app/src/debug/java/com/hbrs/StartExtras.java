package com.hbrs;

import android.graphics.Typeface;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.hbrs.ORB.ORB;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

// Ausschließlich Debug-Oberfläche und Hardwareauswahl. Alle App-Tasten behalten ihre Listener.
final class StartExtras {
    private final MainActivity2 app;
    private final LinearLayout manuell;
    private final int joystickHoehe;
    private final TextView monitor;
    private final LinearLayout inhalt;
    private final int bildHoehe;
    private final SimpleDateFormat uhr = new SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT);
    private String letzterEintrag = "";
    private ORB board;
    Fahrversuch versuch;
    VirtuellesBoard.Empfaenger beobachter;

    StartExtras(MainActivity2 app) {
        this.app = app;
        float dp = app.getResources().getDisplayMetrics().density;
        inhalt = app.findViewById(R.id.camera_content);
        bildHoehe = app.findViewById(R.id.processed_image).getLayoutParams().height;

        ViewGroup menue = app.findViewById(R.id.debug_slot);
        app.getLayoutInflater().inflate(R.layout.simulation_actions, menue, true);
        manuell = app.findViewById(R.id.manual_slot);
        joystickHoehe = app.findViewById(R.id.drive_pad).getLayoutParams().height;
        menue.findViewById(R.id.open_manual_sim).setOnClickListener(v -> {
            Fahrversuch feld = new Fahrversuch(app);
            if (!wechsel(feld, true)) return;
            manuell.addView(feld.ansicht, MATCH_PARENT, WRAP_CONTENT);
            manuell.setVisibility(View.VISIBLE);
            int ziel = Math.max(Math.round(152 * dp),
                    app.getResources().getDisplayMetrics().heightPixels / 5);
            app.findViewById(R.id.drive_pad).getLayoutParams().height = Math.min(joystickHoehe, ziel);
            app.manuelleSimulationOeffnen();
            feld.manuellStarten();
        });
        menue.findViewById(R.id.open_dry_run).setOnClickListener(v -> {
            if (wechsel(null, true)) app.kameraOeffnen();
        });
        menue.findViewById(R.id.open_fahrtest).setOnClickListener(v -> {
            Fahrversuch feld = new Fahrversuch(app);
            if (!wechsel(feld, true)) return;
            inhalt.addView(feld.ansicht, 0, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
            app.findViewById(R.id.processed_image).getLayoutParams().height =
                    Math.round(108 * app.getResources().getDisplayMetrics().density);
            app.kameraOeffnen();
        });
        // Der Monitor bleibt beim Scrollen und bei manueller Fahrt sichtbar.
        View steuerung = app.findViewById(R.id.controls_scroll);
        View panel = app.findViewById(R.id.camera_panel);
        ViewGroup wurzel = (ViewGroup) steuerung.getParent();
        wurzel.removeView(steuerung);
        wurzel.removeView(panel);
        LinearLayout spalte = new LinearLayout(app);
        spalte.setOrientation(LinearLayout.VERTICAL);
        spalte.setMotionEventSplittingEnabled(false);
        wurzel.addView(spalte, MATCH_PARENT, MATCH_PARENT);
        monitor = new TextView(app);
        monitor.setId(R.id.orb_monitor);
        monitor.setVisibility(View.GONE);
        monitor.setBackgroundColor(ContextCompat.getColor(app, R.color.bg_dark));
        monitor.setTextColor(ContextCompat.getColor(app, R.color.pastel_blue));
        monitor.setTextSize(12);
        monitor.setTypeface(Typeface.MONOSPACE);
        monitor.setLines(4);
        monitor.setPadding(Math.round(16 * dp), Math.round(8 * dp), Math.round(16 * dp), Math.round(8 * dp));
        spalte.addView(monitor, MATCH_PARENT, WRAP_CONTENT);
        FrameLayout rahmen = new FrameLayout(app);
        rahmen.setMotionEventSplittingEnabled(false);
        spalte.addView(rahmen, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        rahmen.addView(steuerung);
        rahmen.addView(panel);
    }

    private boolean wechsel(Fahrversuch feld, boolean virtuell) {
        ORB neu = virtuell ? new ORB(orb -> new VirtuellesBoard(orb, this::empfangen)) : null;
        BildQuelle quelle = feld == null ? new CameraXQuelle(app) : feld;
        Fahrversuch vorher = versuch;
        String vorherigerEintrag = letzterEintrag;
        letzterEintrag = "";
        versuch = feld;
        if (!app.hardwareWechseln(board, neu, quelle)) {
            versuch = vorher;
            letzterEintrag = vorherigerEintrag;
            if (neu != null) neu.close();
            Toast.makeText(app, R.string.robot_busy, Toast.LENGTH_SHORT).show();
            return false;
        }
        board = neu;
        monitor.setVisibility(virtuell ? View.VISIBLE : View.GONE);
        if (virtuell) {
            TextView status = app.findViewById(R.id.status);
            status.setText(R.string.virtual_status);
        } else {
            letzterEintrag = "";
        }
        return true;
    }

    void simulationSchliessen() {
        if (board == null) return;
        if (versuch != null) {
            versuch.stoppen();
            if (versuch.ansicht.getParent() == manuell) {
                manuell.removeView(versuch.ansicht);
                manuell.setVisibility(View.GONE);
                app.findViewById(R.id.drive_pad).getLayoutParams().height = joystickHoehe;
            } else {
                inhalt.removeView(versuch.ansicht);
                app.findViewById(R.id.processed_image).getLayoutParams().height = bildHoehe;
                ((ScrollView) app.findViewById(R.id.camera_scroll)).scrollTo(0, 0);
            }
        }
        wechsel(null, false);
    }

    private void empfangen(VirtuellesBoard.Paket p) {
        if (versuch != null) versuch.motorpaket(p);
        String art = app.getString(versuch == null ? R.string.dry_run : R.string.simulation_label);
        String phase = app.getString(switch (app.ballModus.phase()) {
            case GESTOPPT -> R.string.phase_stopped;
            case EINSPANNEN -> R.string.phase_mount;
            case SUCHE -> R.string.phase_search;
            case AUSRICHTEN -> R.string.phase_align;
            case VERFOLGEN -> R.string.phase_track;
            case ZIEL_HALT -> R.string.phase_target;
        });
        if (app.findViewById(R.id.controls_scroll).isShown() && (p.m1 != 0 || p.m4 != 0)) {
            phase = app.getString(R.string.manual_label);
        }
        String werte = "M1=" + p.m1 + "  M4=" + p.m4;
        String eintrag = uhr.format(new Date()) + " · " + werte;
        Log.i("ARP-ORB", art + " " + phase + " " + eintrag);
        monitor.setText(app.getString(R.string.monitor_title, art) + "\n" + phase + "  " + werte
                + "\n" + eintrag + "\n" + letzterEintrag);
        letzterEintrag = eintrag;
        if (beobachter != null) beobachter.empfangen(p);
    }
}

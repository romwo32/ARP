package com.hbrs;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Switch;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import com.hbrs.ORB.ORB;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity2 extends ComponentActivity
        implements View.OnClickListener, View.OnTouchListener {
    private static final int DRIVE_SPEED = 1000;
    private static final int REFRESH_MS = 100;
    private static final int DREH_SPEED = 200;
    private static final float MITTE_TOLERANZ = 0.1f;
    private static final int BALL_TIMEOUT_MS = 500;
    private static final int BLUETOOTH_PERMISSION = 1;
    private static final int CAMERA_PERMISSION = 2;

    private final Handler timer = new Handler(Looper.getMainLooper());
    // Bluetooth arbeitet im Hintergrund, damit die Bedienung nicht hängen bleibt.
    private final ExecutorService bluetoothArbeit = Executors.newSingleThreadExecutor();
    private ORB orb;
    private Button verbindenButton, vorwaertsButton, rueckwaertsButton, linksButton, rechtsButton;
    private TextView statusText;
    private DrivePadView joystick;
    private View aktiveSteuerung;
    private int joystickLinks, joystickRechts;
    private View steuerung, kameraAnsicht;
    private CameraPreviewController kamera;
    private Switch ausrichtenSchalter;
    private boolean ausrichtungAktiv, kameraBildDa;

    // Bleiben neue Bilder aus, stoppen und den Modus ausschalten.
    private final Runnable ballTimeout = () -> {
        kameraBildDa = false;
        ausrichtenSchalter.setEnabled(false);
        anhalten();
    };
    private final OnBackPressedCallback kameraZurueck = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            kameraSchliessen();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main2);
        orb = new ORB(this);

        verbindenButton = findViewById(R.id.connect);
        vorwaertsButton = findViewById(R.id.forward);
        rueckwaertsButton = findViewById(R.id.reverse);
        linksButton = findViewById(R.id.left);
        rechtsButton = findViewById(R.id.right);
        statusText = findViewById(R.id.status);
        joystick = findViewById(R.id.drive_pad);
        ausrichtenSchalter = findViewById(R.id.align_ball);
        ausrichtenSchalter.setOnCheckedChangeListener((button, aktiv) -> ausrichtungUmschalten(aktiv));
        joystick.setOnTouchListener(this);

        verbindenButton.setOnClickListener(this);
        // Alle Fahrbuttons benutzen dieselbe Logik zum Halten und Loslassen.
        vorwaertsButton.setOnTouchListener(this);
        rueckwaertsButton.setOnTouchListener(this);
        linksButton.setOnTouchListener(this);
        rechtsButton.setOnTouchListener(this);
        bedienungFreigeben(false);

        steuerung = findViewById(R.id.controls_scroll);
        kameraAnsicht = findViewById(R.id.camera_panel);
        kamera = new CameraPreviewController(this, this::ballAusrichten);
        findViewById(R.id.open_camera).setOnClickListener(this);
        findViewById(R.id.close_camera).setOnClickListener(this);
        findViewById(R.id.camera_retry).setOnClickListener(this);
        getOnBackPressedDispatcher().addCallback(this, kameraZurueck);
    }

    // Android ruft diese Methode bei Klicks auf.
    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.connect) {
            roboterAuswaehlen();
        } else if (view.getId() == R.id.open_camera) {
            kameraOeffnen();
        } else if (view.getId() == R.id.close_camera) {
            kameraSchliessen();
        } else if (view.getId() == R.id.camera_retry) {
            kameraStarten();
        }
    }

    private void kameraOeffnen() {
        // Vor dem Wechsel zur Kamera die Fahrt beenden, auch bei gehaltenem Joystick.
        anhalten();
        steuerung.setVisibility(View.GONE);
        kameraAnsicht.setVisibility(View.VISIBLE);
        kameraZurueck.setEnabled(true);
        kameraStarten();
    }

    private void kameraStarten() {
        anhalten();
        kameraBildDa = false;
        ausrichtenSchalter.setEnabled(false);
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            kamera.starten();
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
        }
    }

    private void kameraSchliessen() {
        anhalten();
        kameraBildDa = false;
        ausrichtenSchalter.setEnabled(false);
        kamera.stoppen();
        kameraAnsicht.setVisibility(View.GONE);
        steuerung.setVisibility(View.VISIBLE);
        kameraZurueck.setEnabled(false);
    }

    private void ausrichtungUmschalten(boolean aktiv) {
        if (aktiv == ausrichtungAktiv) return;
        if (!aktiv || !kameraBildDa || !orb.orb_BT.isConnected()
                || kameraAnsicht.getVisibility() != View.VISIBLE || !hasWindowFocus()) {
            anhalten();
            return;
        }
        ausrichtungAktiv = true;
        ausrichtenSchalter.setKeepScreenOn(true);
        motoren(0, 0); // Erst ein neues Kamerabild darf eine Drehung ausloesen.
        timer.postDelayed(ballTimeout, BALL_TIMEOUT_MS);
    }

    // Wird fuer jedes ausgewertete Kamerabild auf dem UI-Thread aufgerufen.
    private void ballAusrichten(boolean ballGefunden, float x) {
        if (kameraAnsicht.getVisibility() != View.VISIBLE) return;
        kameraBildDa = true;
        boolean verbunden = orb.orb_BT.isConnected();
        ausrichtenSchalter.setEnabled(verbunden);
        if (!ausrichtungAktiv) return;
        if (!verbunden) {
            anhalten();
            bedienungFreigeben(false);
            statusText.setText(R.string.disconnected);
            return;
        }
        timer.removeCallbacks(ballTimeout);
        timer.postDelayed(ballTimeout, BALL_TIMEOUT_MS);

        if (!ballGefunden) {
            motoren(0, 0);
        } else if (x < -MITTE_TOLERANZ) {
            motoren(-DREH_SPEED, DREH_SPEED);
        } else if (x > MITTE_TOLERANZ) {
            motoren(DREH_SPEED, -DREH_SPEED);
        } else {
            motoren(0, 0);
        }
    }

    // Positiv heißt: Diese Kette soll vorwärts laufen. Negativ heißt: rückwärts.
    private void vorwaerts() {
        motoren(DRIVE_SPEED, DRIVE_SPEED);
    }

    private void rueckwaerts() {
        motoren(-DRIVE_SPEED, -DRIVE_SPEED);
    }

    // Zum Drehen auf der Stelle laufen die Ketten gegeneinander.
    private void linksDrehen() {
        motoren(-DRIVE_SPEED, DRIVE_SPEED);
    }

    private void rechtsDrehen() {
        motoren(DRIVE_SPEED, -DRIVE_SPEED);
    }

    private void updatePad(MotionEvent event) {
        if (joystick.getWidth() == 0 || joystick.getHeight() == 0) {
            anhalten();
            return;
        }
        float x = 2 * event.getX() / joystick.getWidth() - 1;
        float y = 1 - 2 * event.getY() / joystick.getHeight();
        joystick.setPosition(x, y);
        int[] werte = DriveMixer.mix(x, y, DRIVE_SPEED);
        joystickLinks = werte[0];
        joystickRechts = werte[1];

        // Bewegung wirkt sofort; es bleibt genau eine Wiederholung geplant.
        timer.removeCallbacks(fahrWiederholung);
        fahrWiederholung.run();
    }

    private void motoren(int linkeKette, int rechteKette) {
        // M1 ist links, M4 rechts. Das Minus bei M1 gleicht die Montage aus.
        // Beide Werte zusammen vorbereiten, bevor die ORB-Bibliothek sie versendet.
        synchronized (orb.propToORB) {
            orb.setMotor(ORB.M1, ORB.SPEED_MODE, -linkeKette, 0);
            orb.setMotor(ORB.M4, ORB.SPEED_MODE, rechteKette, 0);
        }
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (!view.isEnabled()) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                anhalten();
                aktiveSteuerung = view;
                view.setPressed(true);
                view.setKeepScreenOn(true);
                if (view == joystick) {
                    // Ziehen im Joystick soll nicht die ganze Seite scrollen.
                    view.getParent().requestDisallowInterceptTouchEvent(true);
                    updatePad(event);
                } else {
                    fahrWiederholung.run();
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (view == joystick && aktiveSteuerung == joystick) {
                    updatePad(event);
                }
                break;
            case MotionEvent.ACTION_UP:
                anhalten();
                view.performClick();
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
                anhalten();
                break;
        }
        return true;
    }

    // Auch ein still gehaltener Finger erneuert den Fahrbefehl alle 100 ms.
    private final Runnable fahrWiederholung = new Runnable() {
        @Override
        public void run() {
            if (aktiveSteuerung == null) {
                return;
            }
            if (!orb.orb_BT.isConnected()) {
                anhalten();
                bedienungFreigeben(false);
                statusText.setText(R.string.disconnected);
                return;
            }

            if (aktiveSteuerung == joystick) {
                motoren(joystickLinks, joystickRechts);
            } else if (aktiveSteuerung == vorwaertsButton) {
                vorwaerts();
            } else if (aktiveSteuerung == rueckwaertsButton) {
                rueckwaerts();
            } else if (aktiveSteuerung == linksButton) {
                linksDrehen();
            } else if (aktiveSteuerung == rechtsButton) {
                rechtsDrehen();
            }

            timer.postDelayed(this, REFRESH_MS);
        }
    };

    private void anhalten() {
        timer.removeCallbacks(fahrWiederholung);
        timer.removeCallbacks(ballTimeout);
        if (aktiveSteuerung != null || ausrichtungAktiv) motoren(0, 0);
        ausrichtungAktiv = false;
        ausrichtenSchalter.setChecked(false);
        ausrichtenSchalter.setKeepScreenOn(false);
        if (aktiveSteuerung != null) {
            aktiveSteuerung.setKeepScreenOn(false);
            aktiveSteuerung.setPressed(false);
            aktiveSteuerung = null;
        }
        joystickLinks = 0;
        joystickRechts = 0;
        joystick.setPosition(0, 0);
        joystick.getParent().requestDisallowInterceptTouchEvent(false);
    }

    private void bedienungFreigeben(boolean enabled) {
        vorwaertsButton.setEnabled(enabled);
        rueckwaertsButton.setEnabled(enabled);
        linksButton.setEnabled(enabled);
        rechtsButton.setEnabled(enabled);
        joystick.setEnabled(enabled);
        joystick.invalidate();
        ausrichtenSchalter.setEnabled(enabled && kameraBildDa);
    }

    // Bluetooth prüfen und bereits gekoppelte Geräte zur Auswahl anzeigen.
    private void roboterAuswaehlen() {
        anhalten();
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, BLUETOOTH_PERMISSION);
            return;
        }

        BluetoothManager manager = getSystemService(BluetoothManager.class);
        if (manager == null) {
            statusText.setText(R.string.bluetooth_off);
            return;
        }
        BluetoothAdapter adapter = manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            statusText.setText(R.string.bluetooth_off);
            return;
        }

        BluetoothDevice[] geraete = adapter.getBondedDevices().toArray(new BluetoothDevice[0]);
        if (geraete.length == 0) {
            statusText.setText(R.string.no_devices);
            return;
        }

        String[] auswahlTexte = new String[geraete.length];
        for (int i = 0; i < geraete.length; i++) {
            String name = geraete[i].getName();
            String adresse = geraete[i].getAddress();
            if (name == null) {
                auswahlTexte[i] = adresse;
            } else {
                auswahlTexte[i] = name + "\n" + adresse;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.select_robot)
                .setItems(auswahlTexte, (dialog, i) -> verbinden(geraete[i]))
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int anfrage, String[] berechtigungen, int[] ergebnisse) {
        super.onRequestPermissionsResult(anfrage, berechtigungen, ergebnisse);
        if (anfrage == CAMERA_PERMISSION) {
            if (kameraAnsicht.getVisibility() == View.VISIBLE) {
                if (ergebnisse.length > 0 && ergebnisse[0] == PackageManager.PERMISSION_GRANTED) {
                    kamera.starten();
                } else {
                    kamera.zeigeFehler(R.string.camera_permission_denied);
                }
            }
            return;
        }
        if (anfrage != BLUETOOTH_PERMISSION) {
            return;
        }
        if (ergebnisse.length > 0 && ergebnisse[0] == PackageManager.PERMISSION_GRANTED) {
            roboterAuswaehlen();
        } else {
            statusText.setText(R.string.permission_denied);
        }
    }

    private void verbinden(BluetoothDevice roboter) {
        bedienungFreigeben(false);
        verbindenButton.setEnabled(false);
        statusText.setText(R.string.connecting);

        // Verbinden dauert eventuell etwas: Der Bildschirm soll dabei bedienbar bleiben.
        bluetoothArbeit.execute(() -> {
            orb.openBT(roboter);
            runOnUiThread(this::verbindungAbschliessen);
        });
    }

    private void verbindungAbschliessen() {
        if (isDestroyed() || isFinishing()) {
            return;
        }
        boolean verbunden = orb.orb_BT.isConnected();
        if (verbunden) {
            synchronized (orb.configToORB) {
                orb.configMotor(ORB.M1, 144, 50, 50, 30);
                orb.configMotor(ORB.M4, 144, 50, 50, 30);
            }
            motoren(0, 0);
        }
        bedienungFreigeben(verbunden);
        verbindenButton.setEnabled(true);
        if (verbunden) {
            statusText.setText(R.string.connected_controls);
        } else {
            statusText.setText(R.string.connection_failed);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) {
            anhalten();
        }
    }

    // Auch beim Verlassen oder Schließen des Bildschirms stoppen.
    @Override
    protected void onPause() {
        anhalten();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        anhalten();
        kamera.schliessen();
        bluetoothArbeit.execute(orb::close);
        bluetoothArbeit.shutdown();
        super.onDestroy();
    }
}

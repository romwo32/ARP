package com.hbrs;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import java.util.Locale;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.hbrs.ORB.ORB;
import com.hbrs.databinding.ActivityMain2Binding;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity2 extends AppCompatActivity
        implements View.OnClickListener, View.OnTouchListener, BallModus.Antrieb {
    private static final int DRIVE_SPEED = 1000;
    private static final int REFRESH_MS = 100;
    private static final int BLUETOOTH_PERMISSION = 1;
    private static final int CAMERA_PERMISSION = 2;

    private final Handler timer = new Handler(Looper.getMainLooper());
    // Bluetooth arbeitet im Hintergrund, damit die Bedienung nicht hängen bleibt.
    private final ExecutorService bluetoothArbeit = Executors.newSingleThreadExecutor();
    private ActivityMain2Binding binding;
    private ORB orb;
    private Button verbindenButton, vorwaertsButton, rueckwaertsButton, linksButton, rechtsButton;
    private TextView statusText;
    private DrivePadView joystick;
    private View aktiveSteuerung;
    private int joystickLinks, joystickRechts;
    private View steuerung, kameraAnsicht;
    private CameraPreviewController kamera;
    private BildQuelle kameraQuelle;
    StartExtras extras;
    BallModus ballModus;
    KameraEinstellungen bild;
    private CheckBox fahrtTauschen, lenkungTauschen;
    private boolean verbindungsFehler;
    private boolean manuelleSimulation;
    private int tempoZehntel = DriveMixer.STANDARD_TEMPO;

    private final OnBackPressedCallback zumStart = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() {
            if (binding.setupPage.isShown()) zeigeSeite(R.id.nav_home);
            else binding.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    };

    private final OnBackPressedCallback kameraZurueck = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            kameraSchliessen();
        }
    };

    @Override
    protected void attachBaseContext(Context base) {
        String sprache = base.getSharedPreferences("sprache", MODE_PRIVATE).getString("code", "de");
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(sprache));
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    private void spracheWechseln() {
        // Beim Neuaufbau der Activity würde eine aktive ORB-Verbindung geschlossen.
        if (!verbindenButton.isEnabled() || verbunden()) {
            android.widget.Toast.makeText(this, R.string.language_disconnect,
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        var prefs = getSharedPreferences("sprache", MODE_PRIVATE);
        String ziel = "de".equals(prefs.getString("code", "de")) ? "en" : "de";
        prefs.edit().putString("code", ziel).apply();
        recreate();
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityMain2Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        verbindenButton = binding.connect;
        binding.languageSwitch.setOnClickListener(v -> spracheWechseln());
        vorwaertsButton = binding.forward;
        rueckwaertsButton = binding.reverse;
        linksButton = binding.left;
        rechtsButton = binding.right;
        statusText = binding.status;
        joystick = binding.drivePad;
        fahrtTauschen = binding.reverseDrive;
        lenkungTauschen = binding.reverseTurn;
        var profil = getSharedPreferences("fahrprofil", MODE_PRIVATE);
        fahrtTauschen.setChecked(profil.getBoolean("antrieb", false));
        lenkungTauschen.setChecked(profil.getBoolean("lenkung", false));
        fahrtTauschen.setOnCheckedChangeListener((v, aktiv) -> {
            anhalten();
            profil.edit().putBoolean("antrieb", aktiv).apply();
        });
        lenkungTauschen.setOnCheckedChangeListener((v, aktiv) -> {
            anhalten();
            profil.edit().putBoolean("lenkung", aktiv).apply();
        });
        joystick.setOnTouchListener(this);

        verbindenButton.setOnClickListener(this);

        // Alle Fahrbuttons benutzen dieselbe Logik zum Halten und Loslassen.
        vorwaertsButton.setOnTouchListener(this);
        rueckwaertsButton.setOnTouchListener(this);
        linksButton.setOnTouchListener(this);
        rechtsButton.setOnTouchListener(this);
        bedienungFreigeben(false);

        steuerung = binding.controlsScroll;
        kameraAnsicht = binding.cameraPanel.getRoot();
        binding.cameraPanel.processedImage.setClipToOutline(true);
        // Auf kleinen Displays beim Einblenden beide Fahrmodi ins Sichtfeld holen.
        binding.cameraPanel.driveMode.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (v.isShown() && b > t) {
                v.requestRectangleOnScreen(new android.graphics.Rect(0, 0, r - l, b - t), true);
            }
        });
        ballModus = new BallModus(this, this);
        bild = new KameraEinstellungen(this);
        kamera = new CameraPreviewController(this, ballModus::neuesBild);
        binding.openSettings.setOnClickListener(v -> zeigeSeite(R.id.setup_page));
        binding.startTour.setOnClickListener(v -> {
            anhalten();
            new AppTutorial(this, binding, () -> zeigeSeite(R.id.setup_page),
                    () -> zeigeSeite(R.id.nav_home)).starten();
        });
        binding.openCamera.setOnClickListener(this);
        binding.openDrive.setOnClickListener(v -> binding.bottomNav.setSelectedItemId(R.id.nav_drive));
        binding.exitSim.setOnClickListener(v -> zumStart.handleOnBackPressed());
        tempoZehntel = Math.max(5, Math.min(15, profil.getInt("tempo", DriveMixer.STANDARD_TEMPO)));
        binding.speedSlider.setValue(tempoZehntel);
        binding.speedSlider.setLabelFormatter(w -> tempoText(Math.round(w)));
        binding.speedReset.setOnClickListener(v -> binding.speedSlider.setValue(DriveMixer.STANDARD_TEMPO));
        binding.speedSlider.addOnChangeListener((slider, wert, vomNutzer) -> {
            tempoZehntel = Math.round(wert);
            profil.edit().putInt("tempo", tempoZehntel).apply();
            aktualisiereHeroStatus();
        });
        binding.cameraPanel.closeCamera.setOnClickListener(this);
        binding.cameraPanel.cameraRetry.setOnClickListener(this);
        kameraQuelle = new CameraXQuelle(this);
        extras = new StartExtras(this);
        getOnBackPressedDispatcher().addCallback(this, zumStart);
        getOnBackPressedDispatcher().addCallback(this, kameraZurueck);

        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_camera) kameraOeffnen();
            else zeigeSeite(item.getItemId());
            return true;
        });
        binding.bottomNav.setOnItemReselectedListener(item -> binding.controlsScroll.scrollTo(0, 0));
        aktualisiereHeroStatus();
    }

    // Die Simulation verwendet denselben Joystick und dieselben Richtungstasten.
    void manuelleSimulationOeffnen() {
        binding.bottomNav.setSelectedItemId(R.id.nav_drive);
        manuelleSimulation = true;
        binding.headerTitle.setVisibility(View.GONE);
        binding.exitSim.setVisibility(View.VISIBLE);
        binding.bottomNav.setVisibility(View.GONE);
        binding.bottomNavDivider.setVisibility(View.GONE);
        aktualisiereHeroStatus();
    }

    private String tempoText(int zehntel) {
        return getString(R.string.speed_value_format, zehntel / 10f);
    }

    private void zeigeSeite(int id) {
        if (kameraZurueck.isEnabled()) kameraSchliessen();
        else anhalten();
        if (manuelleSimulation) {
            extras.simulationSchliessen();
            manuelleSimulation = false;
        }
        boolean einstellungen = id == R.id.setup_page;
        zumStart.setEnabled(id != R.id.nav_home);
        binding.exitSim.setVisibility(einstellungen ? View.VISIBLE : View.GONE);
        binding.headerTitle.setVisibility(einstellungen ? View.GONE : View.VISIBLE);
        binding.bottomNav.setVisibility(einstellungen ? View.GONE : View.VISIBLE);
        binding.bottomNavDivider.setVisibility(einstellungen ? View.GONE : View.VISIBLE);
        binding.languageSwitch.setVisibility(id == R.id.nav_home ? View.VISIBLE : View.GONE);
        binding.homePage.setVisibility(id == R.id.nav_home ? View.VISIBLE : View.GONE);
        binding.drivePage.setVisibility(id == R.id.nav_drive ? View.VISIBLE : View.GONE);
        binding.setupPage.setVisibility(einstellungen ? View.VISIBLE : View.GONE);
        binding.headerTitle.setText(id == R.id.nav_drive ? R.string.section_controls : R.string.hero_greeting);
        binding.controlsScroll.scrollTo(0, 0);
    }

    private void aktualisiereHeroStatus() {
        int cardColorRes;
        int badgeTextRes;
        if (aktiveSteuerung != null) {
            cardColorRes = R.color.pastel_pink;
            badgeTextRes = R.string.hero_badge_manual;
        } else if (verbindungsFehler) {
            cardColorRes = R.color.pastel_pink;
            badgeTextRes = R.string.hero_badge_offline;
        } else if (verbunden()) {
            cardColorRes = R.color.pastel_blue;
            badgeTextRes = R.string.hero_badge_connected;
        } else {
            cardColorRes = R.color.pastel_mint;
            badgeTextRes = R.string.hero_badge_offline;
        }
        boolean virtuell = verbindenButton.getVisibility() != View.VISIBLE;
        if (virtuell) badgeTextRes = R.string.board_virtual;
        boolean online = verbunden();
        binding.driveHint.setVisibility(online ? View.GONE : View.VISIBLE);
        statusText.setVisibility(virtuell || verbindungsFehler || !verbindenButton.isEnabled()
                ? View.VISIBLE : View.GONE);
        int label = online ? R.string.disconnect_robot : R.string.connect;
        if (!getString(label).contentEquals(verbindenButton.getText())) verbindenButton.setText(label);
        binding.heroModePill.getCompoundDrawablesRelative()[0].mutate().setTint(
                online ? 0xff09805b : verbindungsFehler ? 0xffb52339 : 0xff818996);
        binding.heroMascotCard.setCardBackgroundColor(ContextCompat.getColor(this, cardColorRes));
        String tempo = tempoText(tempoZehntel);
        boolean schneller = tempoZehntel > DriveMixer.STANDARD_TEMPO;
        binding.speedValue.setText(tempo);
        binding.speedValue.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(this, schneller ? R.color.pastel_pink : R.color.pastel_mint)));
        binding.heroModePill.setText(getString(R.string.speed_badge, getString(badgeTextRes), tempo));
        binding.cameraPanel.cameraMode.setText(getString(R.string.speed_badge,
                getString(virtuell ? R.string.board_virtual : R.string.camera_real), tempo));
    }

    // Android ruft diese Methode bei Klicks auf.
    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.connect) {
            if (verbindenButton.getVisibility() != View.VISIBLE || !verbindenButton.isEnabled()) return;
            if (verbunden()) roboterTrennen();
            else roboterAuswaehlen();
        } else if (view.getId() == R.id.open_camera) {
            kameraOeffnen();
        } else if (view.getId() == R.id.close_camera) {
            kameraSchliessen();
        } else if (view.getId() == R.id.camera_retry) {
            kameraStarten();
        }
    }

    void kameraOeffnen() {
        steuerung.setVisibility(View.GONE);
        kameraAnsicht.setVisibility(View.VISIBLE);
        kameraZurueck.setEnabled(true);
        binding.bottomNav.setVisibility(View.GONE);
        binding.bottomNavDivider.setVisibility(View.GONE);
        binding.cameraPanel.cameraScroll.scrollTo(0, 0);
        kameraStarten();
    }

    private void kameraStarten() {
        anhalten();
        ballModus.zuruecksetzen();
        if (!kameraQuelle.verfuegbar()) {
            kamera.zeigeFehler(R.string.camera_missing);
        } else if (!kameraQuelle.brauchtKamerazugriff()
                || checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            kamera.starten(kameraQuelle, BallErkennung.STANDARD, bild.maske);
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
        }
    }

    private void kameraSchliessen() {
        anhalten();
        ballModus.zuruecksetzen();
        kamera.stoppen();
        kameraAnsicht.setVisibility(View.GONE);
        steuerung.setVisibility(View.VISIBLE);
        kameraZurueck.setEnabled(false);
        binding.bottomNav.setVisibility(View.VISIBLE);
        binding.bottomNavDivider.setVisibility(View.VISIBLE);
        int seite = binding.drivePage.isShown() ? R.id.nav_drive
                : R.id.nav_home;
        binding.bottomNav.getMenu().findItem(seite).setChecked(true);
        extras.simulationSchliessen();
        aktualisiereHeroStatus();
    }

    @Override
    public double richtung() {
        return kameraQuelle == null ? Double.NaN : kameraQuelle.richtung();
    }

    // Wechsel nur im Hauptmenü. Ein tatsächlich verbundenes Board darf
    // weder verdrängt noch versehentlich für virtuelle Bilder verwendet werden.
    boolean hardwareWechseln(ORB bisher, ORB neu, BildQuelle quelle) {
        if (kameraZurueck.isEnabled() || aktiveSteuerung != null) return false;
        if (bisher == null ? !roboterFrei() : bisher != orb) return false;
        anhalten();
        if (orb != null && orb != neu) orb.close();
        orb = neu;
        kameraQuelle = quelle;
        verbindungsFehler = false;
        verbindenButton.setVisibility(neu == null ? View.VISIBLE : View.GONE);
        if (neu != null) verbindungAbschliessen();
        else {
            bedienungFreigeben(false);
            statusText.setText(R.string.disconnected);
            aktualisiereHeroStatus();
        }
        return true;
    }

    @Override
    public boolean verbunden() {
        return orb != null && orb.orb_BT.isConnected() && verbindenButton.isEnabled();
    }

    boolean roboterFrei() {
        if (!verbindenButton.isEnabled() || aktiveSteuerung != null) return false;
        if (orb == null) return true;
        if (orb.orb_BT.isConnected() || orb.orb_USB.isConnected()) return false;
        // Auch den Sendethread einer abgebrochenen Verbindung vor dem Wechsel beenden.
        orb.close();
        orb = null;
        verbindungVerloren();
        return true;
    }

    @Override
    public void verbindungVerloren() {
        if (joystick.isEnabled()) {
            bedienungFreigeben(false);
            statusText.setText(R.string.disconnected);
            aktualisiereHeroStatus();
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

    @Override
    public void motoren(int links, int rechts) {
        // Fahrtrichtung tauschen soll die Drehung auf der Stelle unverändert lassen.
        int linkeKette = fahrtTauschen.isChecked() ? -rechts : links;
        int rechteKette = fahrtTauschen.isChecked() ? -links : rechts;
        if (lenkungTauschen.isChecked()) {
            int vorherLinks = linkeKette;
            linkeKette = rechteKette;
            rechteKette = vorherLinks;
        }
        // Nur hier skalieren. Die virtuelle und die physische Verbindung erhalten
        // dieselben Werte einschließlich der Suchdrehung und der Stopps.
        linkeKette = DriveMixer.mitTempo(linkeKette, tempoZehntel);
        rechteKette = DriveMixer.mitTempo(rechteKette, tempoZehntel);
        // M1 ist links, M4 rechts. Das Minus bei M1 gleicht die Montage aus.
        // Beide Werte zusammen vorbereiten, bevor die ORB-Bibliothek sie versendet.
        synchronized (orb.propToORB) {
            orb.setMotor(ORB.M1, ORB.SPEED_MODE, -linkeKette, 0);
            orb.setMotor(ORB.M4, ORB.SPEED_MODE, rechteKette, 0);
        }
        orb.orb_BT.motorwerteBereit();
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
                aktualisiereHeroStatus();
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
            if (!verbunden()) {
                anhalten();
                verbindungVerloren();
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
        ballModus.stoppen(R.string.stopped);
        if (aktiveSteuerung != null) {
            motoren(0, 0);
            aktiveSteuerung.setKeepScreenOn(false);
            aktiveSteuerung.setPressed(false);
            aktiveSteuerung = null;
        }
        joystickLinks = 0;
        joystickRechts = 0;
        joystick.setPosition(0, 0);
        joystick.getParent().requestDisallowInterceptTouchEvent(false);
        aktualisiereHeroStatus();
    }

    private void bedienungFreigeben(boolean enabled) {
        vorwaertsButton.setEnabled(enabled);
        rueckwaertsButton.setEnabled(enabled);
        linksButton.setEnabled(enabled);
        rechtsButton.setEnabled(enabled);
        joystick.setEnabled(enabled);
        joystick.invalidate();
    }

    // Nur vom Startbildschirm aus. Während des Trennens darf noch kein
    // anderes Board die Steuerung übernehmen.
    private void roboterTrennen() {
        anhalten();
        motoren(0, 0);
        bedienungFreigeben(false);
        verbindenButton.setEnabled(false);
        statusText.setText(R.string.disconnecting);
        aktualisiereHeroStatus();
        ORB bisher = orb;
        bluetoothArbeit.execute(() -> {
            bisher.close();
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing() || orb != bisher) return;
                orb = null;
                verbindungsFehler = false;
                verbindenButton.setEnabled(true);
                statusText.setText(R.string.disconnected);
                aktualisiereHeroStatus();
            });
        });
    }

    // Bluetooth prüfen und bereits gekoppelte Geräte zur Auswahl anzeigen.
    private void roboterAuswaehlen() {
        if (verbindenButton.getVisibility() != View.VISIBLE) return;
        anhalten();
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, BLUETOOTH_PERMISSION);
            return;
        }

        BluetoothManager manager = getSystemService(BluetoothManager.class);
        if (manager == null) {
            verbindungsFehler = true;
            statusText.setText(R.string.bluetooth_off);
            aktualisiereHeroStatus();
            return;
        }
        BluetoothAdapter adapter = manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            verbindungsFehler = true;
            statusText.setText(R.string.bluetooth_off);
            aktualisiereHeroStatus();
            return;
        }

        BluetoothDevice[] geraete = adapter.getBondedDevices().toArray(new BluetoothDevice[0]);
        if (geraete.length == 0) {
            verbindungsFehler = true;
            statusText.setText(R.string.no_devices);
            aktualisiereHeroStatus();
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
                    kameraStarten();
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
            verbindungsFehler = true;
            statusText.setText(R.string.permission_denied);
            aktualisiereHeroStatus();
        }
    }

    private void verbinden(BluetoothDevice roboter) {
        if (verbindenButton.getVisibility() != View.VISIBLE) return;
        bedienungFreigeben(false);
        verbindenButton.setEnabled(false);
        verbindungsFehler = false;
        statusText.setText(R.string.connecting);
        aktualisiereHeroStatus();
        // Erst beim echten Verbindungsversuch USB, Bluetooth und ORB initialisieren.
        if (orb == null) orb = new ORB(this);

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
        verbindungsFehler = !verbunden;
        if (verbunden) {
            statusText.setText(R.string.connected_controls);
        } else {
            statusText.setText(R.string.connection_failed);
        }
        aktualisiereHeroStatus();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) {
            anhalten();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (kameraZurueck.isEnabled()) kameraQuelle.fortsetzen();
    }

    // Auch beim Verlassen oder Schließen des Bildschirms stoppen.
    @Override
    protected void onPause() {
        anhalten();
        kameraQuelle.pausieren();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        anhalten();
        kamera.schliessen();
        if (orb != null) bluetoothArbeit.execute(orb::close);
        bluetoothArbeit.shutdown();
        super.onDestroy();
    }
}

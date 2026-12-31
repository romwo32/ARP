package com.hbrs;

import android.bluetooth.BluetoothDevice;
import android.os.SystemClock;
import com.hbrs.ORB.ORB;
import com.hbrs.ORB.ORB_RemoteBT;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

// Nur der Transport ist virtuell. ORB konfiguriert und serialisiert wie beim Funkbetrieb.
final class VirtuellesBoard extends ORB_RemoteBT {
    interface Empfaenger { void empfangen(Paket paket); }

    static final class Paket {
        final long zeit = SystemClock.elapsedRealtime();
        final byte[] daten;
        final int m1, m4;

        Paket(ByteBuffer p, int laenge) {
            // ORB.fill reserviert zwei CRC-Bytes vor der Nutzlast. Ein Motor
            // belegt 7 Bytes (Modus, int16 Tempo, int32 Position), Little Endian.
            if (laenge != 34 || p.get(2) != 1 || p.get(4) != ORB.SPEED_MODE
                    || p.get(25) != ORB.SPEED_MODE) {
                throw new IllegalStateException("Unerwartetes ORB-Motorpaket");
            }
            daten = Arrays.copyOf(p.array(), laenge + 2);
            m1 = p.getShort(5);
            m4 = p.getShort(26);
        }
    }

    private final ORB board;
    private final Empfaenger empfaenger;
    private final ByteBuffer p = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
    private boolean verbunden = true;

    VirtuellesBoard(ORB board, Empfaenger empfaenger) {
        super(board);
        this.board = board;
        this.empfaenger = empfaenger;
    }

    @Override public boolean isConnected() { return verbunden; }
    @Override public void close() { verbunden = false; }
    @Override public void open(BluetoothDevice geraet) {
        throw new IllegalStateException("Virtuelles Board hat keinen Funkzugang");
    }

    @Override public void motorwerteBereit() {
        if (!verbunden) return;
        // Die echte Sendereihenfolge ist Einstellungen, Konfiguration, Motoren.
        // Das virtuelle Board quittiert die Einstellungen sofort.
        for (int i = 0; i < 3; i++) {
            int laenge = board.fill(p);
            switch (p.get(2)) {
                case 6 -> board.settingsToORB.isNew = false;
                case 0 -> { /* Konfiguration empfangen */ }
                case 1 -> {
                    empfaenger.empfangen(new Paket(p, laenge));
                    return;
                }
                default -> throw new IllegalStateException("Motorpaket fehlt");
            }
        }
        throw new IllegalStateException("ORB-Konfiguration nicht abgeschlossen");
    }
}

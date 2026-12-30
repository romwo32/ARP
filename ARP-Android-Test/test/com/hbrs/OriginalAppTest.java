package com.hbrs;

import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.SystemClock;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

// Dieser Test läuft IM Prozess der installierten Original-APK.
public final class OriginalAppTest {
    private final Instrumentation android = InstrumentationRegistry.getInstrumentation();
    private MainActivity2 app;
    private Fahrversuch test;

    @Before public void oeffnen() {
        Intent start = new Intent(android.getTargetContext(), MainActivity2.class);
        start.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        app = (MainActivity2) android.startActivitySync(start);
        android.runOnMainSync(() -> {
            app.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
            test = new Fahrversuch(app);
        });
    }

    @After public void schliessen() {
        if (app != null && !app.isDestroyed()) android.runOnMainSync(app::finish);
    }

    @Test public void ausprobieren() {
        // Das Testfenster bleibt offen, bis der Benutzer die Aktivität verlässt.
        while (!app.isFinishing() && !app.isDestroyed()) SystemClock.sleep(200);
    }

    @Test public void automatisch() {
        warten(() -> test.feld.isEnabled() && app.hasWindowFocus(), 8000, "50-cm-Messung");
        android.runOnMainSync(() -> app.findViewById(R.id.follow_ball).performClick());
        warten(() -> test.welt.m1 < 0 && test.welt.m4 > 0, 1500, "Direkte Vorwärtsfahrt");
        warten(() -> test.welt.m1 == 0 && test.welt.m4 == 0 && distanz() < 43, 15000, "Zielstopp");
        android.runOnMainSync(() -> {
            assertTrue(distanz() > 32);
            test.welt.platzieren(test.welt.x + 70 * Math.cos(test.welt.richtung),
                    test.welt.y + 70 * Math.sin(test.welt.richtung));
        });
        warten(() -> test.welt.m1 < 0 && test.welt.m4 > 0, 2000, "Wiederanfahren");
        android.runOnMainSync(() -> test.welt.sichtbar = false);
        warten(() -> test.welt.m1 == -150 && test.welt.m4 == -150, 2000, "Suche");
        warten(() -> test.welt.m1 == 0 && test.welt.m4 == 0
                && !app.findViewById(R.id.drive_state).getKeepScreenOn(), 10000, "Suchende");
        android.runOnMainSync(() -> test.welt.sichtbar = true);
        SystemClock.sleep(1000);
        android.runOnMainSync(() -> {
            assertFalse(app.findViewById(R.id.drive_state).getKeepScreenOn());
            assertEquals(0, test.welt.m1);
            assertEquals(0, test.welt.m4);
        });
    }

    private double distanz() {
        return Math.hypot(test.welt.x - test.welt.ballX, test.welt.y - test.welt.ballY);
    }

    private interface Pruefung { boolean ok(); }

    private void warten(Pruefung check, long timeout, String schritt) {
        long ende = SystemClock.elapsedRealtime() + timeout;
        AtomicBoolean fertig = new AtomicBoolean();
        while (SystemClock.elapsedRealtime() < ende) {
            android.runOnMainSync(() -> fertig.set(check.ok()));
            if (fertig.get()) return;
            SystemClock.sleep(50);
        }
        fail("Zeitüberschreitung bei " + schritt);
    }
}

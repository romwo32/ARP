package com.hbrs;

import android.Manifest;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.hbrs.ORB.ORB;
import com.hbrs.ORB.ORB_RemoteBT;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.*;

public class BallSimulationTest {
    private final Instrumentation test = InstrumentationRegistry.getInstrumentation();
    private MainActivity2 start;
    private BallSimulation sim;
    private Field hardware;
    private int motorCalls;

    @Before public void launch() throws Exception {
        start = (MainActivity2) test.startActivitySync(new Intent(test.getTargetContext(), MainActivity2.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        hardware = MainActivity2.class.getDeclaredField("orb");
        hardware.setAccessible(true);
        assertNull("Am Start wird kein ORB initialisiert", hardware.get(start));
    }

    private void open() throws Exception {
        Instrumentation.ActivityMonitor monitor = test.addMonitor(BallSimulation.class.getName(), null, false);
        test.runOnMainSync(() -> start.findViewById(R.id.open_simulation).performClick());
        sim = (BallSimulation) test.waitForMonitorWithTimeout(monitor, 5000);
        test.removeMonitor(monitor);
        assertNotNull(sim);
        assertNull(hardware.get(start));
        // Überwache die echte Ausgabestelle auch für Stoppbefehle. Kein Sendethread.
        hardware.set(start, new ORB(start) {
            @Override public void run() {}
            @Override public void setMotor(int id, int mode, int speed, int pos) { motorCalls++; }
        });
        await("Startbild", () -> sim.hasWindowFocus() && enabled(R.id.reference));
        assertTrue(text(R.id.detection_result).contains("80 px"));
        assertFalse(enabled(R.id.follow_ball));
        assertTrue(motors(0, 0));
    }

    @After public void close() {
        if (sim != null && !sim.isDestroyed()) test.runOnMainSync(sim::finish);
        test.waitForIdleSync();
        if (start != null) test.runOnMainSync(start::finish);
        test.waitForIdleSync();
        assertEquals("Kein einziger ORB-Motoraufruf", 0, motorCalls);
    }

    @Test public void activeOrPendingConnectionBlocksEntry() throws Exception {
        ORB orb = new ORB(start) { @Override public void run() {} };
        hardware.set(start, orb);
        Instrumentation.ActivityMonitor monitor = test.addMonitor(BallSimulation.class.getName(), null, true);
        test.runOnMainSync(() -> {
            View open = start.findViewById(R.id.open_simulation);
            start.findViewById(R.id.connect).setEnabled(false);
            open.performClick();
            start.findViewById(R.id.connect).setEnabled(true);
            orb.orb_BT = new ORB_RemoteBT(orb) {
                @Override public boolean isConnected() { return true; }
            };
            open.performClick();
        });
        assertEquals(0, monitor.getHits());
        test.removeMonitor(monitor);
    }

    @Test public void referenceCountdownSteeringAndHysteresis() throws Exception {
        open();
        ImageView image = sim.findViewById(R.id.processed_image);
        BitmapDrawable frame = (BitmapDrawable) image.getDrawable();
        assertEquals(640, frame.getBitmap().getWidth());
        assertEquals(480, frame.getBitmap().getHeight());
        click(R.id.reference);
        diameter(40, 100);
        click(R.id.follow_ball);
        assertTrue(motors(0, 0));
        click(R.id.stop);
        assertFalse(active());
        assertTrue(motors(0, 0));
        long before = SystemClock.elapsedRealtime();
        click(R.id.follow_ball);
        await("Ende des Countdowns", () -> motors(350, 350));
        assertTrue(SystemClock.elapsedRealtime() - before >= BallFahrt.COUNTDOWN_MS);
        int[][] points = {{100,-200,200}, {250,175,350}, {320,350,350}, {390,350,175}, {540,200,-200}};
        for (int[] p : points) {
            drag(p[0]);
            await("x = " + p[0], () -> motors(p[1], p[2]));
        }
        drag(320);
        diameter(67, 60);
        assertTrue(motors(350, 350));
        diameter(105, 38);
        assertTrue(motors(0, 0));
        diameter(93, 43);
        assertTrue(motors(0, 0));
        diameter(83, 48);
        assertTrue(motors(350, 350));
        click(R.id.reset);
        await("Reset", () -> enabled(R.id.reference) && !enabled(R.id.follow_ball));
        assertTrue(motors(0, 0));
        assertFalse(text(R.id.detection_result).contains("cm"));
    }

    @Test public void alignAndRejectCroppedDarkAndHiddenBall() throws Exception {
        open();
        click(R.id.align_ball);
        await("Mitte", () -> text(R.id.drive_state).equals(sim.getString(R.string.aligned)));
        assertTrue(motors(0, 0));
        drag(390);
        await("Drehen", () -> motors(200, -200));
        drag(630);
        lost();
        drag(320);
        await("Ball wieder da", () -> enabled(R.id.reference));
        click(R.id.reference);
        follow();
        slider(R.id.brightness, 50);
        lost();
        slider(R.id.brightness, 255);
        follow();
        click(R.id.hide_ball);
        lost();
        SystemClock.sleep(650);
        assertTrue("Leere Bilder laufen weiter", text(R.id.drive_state).equals(sim.getString(R.string.lost)));
        click(R.id.hide_ball);
        await("Kein Wiederanlauf", () -> enabled(R.id.follow_ball) && motors(0, 0));
    }

    @Test public void noRestartAfterTimeoutDisconnectFocusOrPause() throws Exception {
        open();
        click(R.id.reference);
        follow();
        click(R.id.pause_frames);
        assertTrue(active());
        await("Bildausfall", () -> text(R.id.drive_state).equals(sim.getString(R.string.timeout)));
        stopped();
        click(R.id.pause_frames);
        follow();
        click(R.id.virtual_connection);
        stopped();
        click(R.id.virtual_connection);
        follow();
        test.runOnMainSync(() -> sim.onWindowFocusChanged(false));
        assertFalse(active());
        assertTrue(motors(0, 0));
        test.runOnMainSync(() -> sim.onWindowFocusChanged(true));
        follow();
        test.runOnMainSync(() -> test.callActivityOnPause(sim));
        stopped();
        test.runOnMainSync(() -> test.callActivityOnResume(sim));
        await("Zurück im Vordergrund", () -> enabled(R.id.follow_ball) && motors(0, 0));
    }

    @Test public void exitStopsFramesAndCameraNeedsItsOwnReference() throws Exception {
        open();
        click(R.id.reference);
        follow();
        ImageView image = sim.findViewById(R.id.processed_image);
        click(R.id.close_camera);
        await("Simulation geschlossen", () -> sim.isDestroyed() && start.hasWindowFocus());
        assertTrue(motors(0, 0));
        test.getUiAutomation().grantRuntimePermission(start.getPackageName(), Manifest.permission.CAMERA);
        Field field = MainActivity2.class.getDeclaredField("ballModus");
        field.setAccessible(true);
        BallModus camera = (BallModus) field.get(start);
        test.runOnMainSync(() -> {
            start.findViewById(R.id.open_camera).performClick();
            camera.neuesBild(0, 40, SystemClock.elapsedRealtime());
            TextView result = start.findViewById(R.id.detection_result);
            assertFalse(result.getText().toString().contains("cm"));
        });
        SystemClock.sleep(650);
        assertNull(image.getDrawable());
    }

    private void lost() {
        await("Ballverlust", () -> text(R.id.drive_state).equals(sim.getString(R.string.lost)));
        stopped();
    }

    private void stopped() {
        assertFalse(active());
        assertFalse(enabled(R.id.follow_ball));
        assertTrue(motors(0, 0));
    }

    private void follow() {
        await("Bereit zum Start", () -> enabled(R.id.follow_ball) && motors(0, 0));
        click(R.id.follow_ball);
        await("Geradeaus", () -> motors(350, 350));
    }

    private boolean active() { return sim.findViewById(R.id.drive_state).getKeepScreenOn(); }
    private boolean enabled(int id) { return sim.findViewById(id).isEnabled(); }
    private String text(int id) { return ((TextView) sim.findViewById(id)).getText().toString(); }
    private boolean motors(int left, int right) {
        return text(R.id.motors).equals(sim.getString(R.string.sim_motors, left, right));
    }

    private void click(int id) {
        test.runOnMainSync(() -> {
            assertTrue("Taste gesperrt: " + id, enabled(id));
            sim.findViewById(id).performClick();
        });
    }

    private void diameter(int px, int cm) {
        slider(R.id.diameter, px);
        await("Abstand " + cm, () -> text(R.id.detection_result).endsWith(" " + cm + " cm"));
    }

    private void slider(int id, int value) {
        test.runOnMainSync(() -> ((SeekBar) sim.findViewById(id)).setProgress(value));
    }

    private void drag(int x) {
        test.runOnMainSync(() -> {
            View image = sim.findViewById(R.id.processed_image);
            float scale = Math.min(image.getWidth() / 640f, image.getHeight() / 480f);
            long now = SystemClock.uptimeMillis();
            for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP}) {
                float dx = action == MotionEvent.ACTION_DOWN ? 0 : (x - 320) * scale;
                MotionEvent event = MotionEvent.obtain(now, now, action,
                        image.getWidth() / 2f + dx, image.getHeight() / 2f, 0);
                image.dispatchTouchEvent(event);
                event.recycle();
            }
        });
    }

    private interface Check { boolean ok(); }

    private void await(String step, Check check) {
        long end = SystemClock.elapsedRealtime() + 5000;
        boolean[] ready = {false};
        do {
            test.runOnMainSync(() -> ready[0] = check.ok());
            if (ready[0]) return;
            SystemClock.sleep(30);
        } while (SystemClock.elapsedRealtime() < end);
        fail(step + " · " + text(R.id.detection_result) + " · " + text(R.id.drive_state) + " · " + text(R.id.motors));
    }
}

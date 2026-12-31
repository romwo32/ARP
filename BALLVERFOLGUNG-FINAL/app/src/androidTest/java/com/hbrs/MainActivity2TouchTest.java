package com.hbrs;

import android.Manifest;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.CheckBox;

import androidx.test.platform.app.InstrumentationRegistry;

import com.hbrs.ORB.ORB;
import com.hbrs.ORB.ORB_RemoteBT;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MainActivity2TouchTest {
    private static final long HOLD_MS = 10_000;
    // Android-Timer können unter Last verzögert werden. Größere Lücken schlagen fehl.
    private static final long MAX_COMMAND_GAP_MS = 500;

    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private MainActivity2 activity;
    private ORB orb;
    private View forward;
    private View reverse;
    private View left;
    private View right;
    private DrivePadView pad;
    private int driveSpeed, turnSpeed;
    private View follow, stop;
    private BallModus modus;
    private volatile boolean connected = true;
    private long downTime;

    @Before
    public void prepareConnectedRobot() throws Exception {
        activity = (MainActivity2) instrumentation.startActivitySync(
                new Intent(instrumentation.getTargetContext(), MainActivity2.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            com.google.android.material.bottomnavigation.BottomNavigationView navigation =
                    activity.findViewById(R.id.bottom_nav);
            navigation.setSelectedItemId(R.id.nav_drive);
        });
        instrumentation.waitForIdleSync();
        forward = activity.findViewById(R.id.forward);
        reverse = activity.findViewById(R.id.reverse);
        left = activity.findViewById(R.id.left);
        right = activity.findViewById(R.id.right);
        pad = activity.findViewById(R.id.drive_pad);
        follow = activity.findViewById(R.id.follow_ball);
        stop = activity.findViewById(R.id.stop);
        Field feld = MainActivity2.class.getDeclaredField("ballModus");
        feld.setAccessible(true);
        modus = (BallModus) feld.get(activity);
        assertFalse(follow.isEnabled());
        Field speedField = MainActivity2.class.getDeclaredField("DRIVE_SPEED");
        speedField.setAccessible(true);
        driveSpeed = speedField.getInt(null);
        turnSpeed = BallFahrt.Befehl.LINKS.rechts;
        assertTrue("Ausrichtung dreht langsamer als manuelle Fahrt",
                turnSpeed > 0 && turnSpeed < driveSpeed);
        for (View button : new View[]{forward, reverse, left, right}) {
            assertFalse("Vor dem Verbinden sind alle Fahrbuttons gesperrt", button.isEnabled());
        }

        assertFalse("Joystick vor der Verbindung gesperrt", pad.isEnabled());

        // Der Test liest die ORB-Pakete selbst, deshalb zuerst den Sendethread beenden.
        Field orbField = MainActivity2.class.getDeclaredField("orb");
        orbField.setAccessible(true);
        assertNull(orbField.get(activity));
        orb = new ORB(activity);
        orbField.set(activity, orb);
        orb.close();
        Field threadField = ORB.class.getDeclaredField("mainThread");
        threadField.setAccessible(true);
        Thread sender = (Thread) threadField.get(orb);
        sender.join(3000);
        assertFalse("ORB-Sendethread wurde beendet", sender.isAlive());

        // Eine bestehende Verbindung simulieren. Touch-Listener und Motorprotokoll laufen echt.
        orb.orb_BT = new ORB_RemoteBT(orb) {
            @Override
            public boolean isConnected() {
                return connected;
            }
        };
        orb.settingsToORB.isNew = false;
        orb.configToORB.isNew = false;
        nextPacket();
        instrumentation.runOnMainSync(() -> {
            forward.setEnabled(true);
            reverse.setEnabled(true);
            left.setEnabled(true);
            right.setEnabled(true);
            pad.setEnabled(true);
        });
    }

    @After
    public void closeActivity() {
        if (activity != null) {
            instrumentation.runOnMainSync(activity::finish);
            instrumentation.waitForIdleSync();
        }
    }

    @Test
    public void forwardKeepsSendingUntilReleased() {
        holdThenRelease(forward, -driveSpeed, driveSpeed);
    }

    @Test
    public void reverseKeepsSendingUntilReleased() {
        holdThenRelease(reverse, driveSpeed, -driveSpeed);
    }

    @Test
    public void leftKeepsSendingUntilReleased() {
        holdThenRelease(left, driveSpeed, driveSpeed);
    }

    @Test
    public void rightKeepsSendingUntilReleased() {
        holdThenRelease(right, -driveSpeed, -driveSpeed);
    }

    @Test
    public void secondFingerStopsDriving() {
        touch(left, MotionEvent.ACTION_DOWN);
        expectMotorCommand(driveSpeed, driveSpeed);
        secondFinger(left);
        expectStopped();
    }

    @Test
    public void lostConnectionStopsRepeatingAndDisablesButtons() {
        touch(right, MotionEvent.ACTION_DOWN);
        expectMotorCommand(-driveSpeed, -driveSpeed);
        // Auf dem Hauptthread wechseln, damit kein Fahrbefehl mehr dazwischenkommt.
        instrumentation.runOnMainSync(() -> {
            connected = false;
            nextPacket();
        });
        expectStopped();
        instrumentation.runOnMainSync(() -> {
            for (View button : new View[]{forward, reverse, left, right}) {
                assertFalse("Nach Verbindungsverlust sind die Fahrbuttons gesperrt", button.isEnabled());
            }
        });
    }

    @Test
    public void cancelledTouchStopsDriving() {
        touch(forward, MotionEvent.ACTION_DOWN);
        expectMotorCommand(-driveSpeed, driveSpeed);
        touch(forward, MotionEvent.ACTION_CANCEL);
        expectStopped();
    }

    @Test
    public void losingFocusStopsDriving() {
        touch(forward, MotionEvent.ACTION_DOWN);
        expectMotorCommand(-driveSpeed, driveSpeed);
        instrumentation.runOnMainSync(() -> activity.onWindowFocusChanged(false));
        expectStopped();
    }

    @Test
    public void pausingActivityStopsDriving() {
        touch(reverse, MotionEvent.ACTION_DOWN);
        expectMotorCommand(driveSpeed, -driveSpeed);
        instrumentation.runOnMainSync(() -> instrumentation.callActivityOnPause(activity));
        expectStopped();
    }

    @Test
    public void drawingThePadDoesNotStartDriving() {
        instrumentation.runOnMainSync(() -> pad.setPosition(1, 1));
        expectNoMoreCommands();
    }

    @Test
    public void stationaryPadTouchKeepsSendingUntilReleased() {
        startPad(0, 1);
        long start = SystemClock.uptimeMillis();
        do {
            expectMotorCommand(-driveSpeed, driveSpeed);
        } while (SystemClock.uptimeMillis() - start < HOLD_MS);
        padTouch(MotionEvent.ACTION_UP, 0, 1);
        expectStopped();
        assertPadReleased();
    }

    @Test
    public void draggingChangesDirectionWithoutScrolling() {
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        final int[] scrollY = new int[1];
        instrumentation.runOnMainSync(() -> scrollY[0] =
                activity.findViewById(R.id.controls_scroll).getScrollY());
        padTouch(MotionEvent.ACTION_MOVE, 1, 0);
        expectMotorCommand(-driveSpeed, -driveSpeed);
        padTouch(MotionEvent.ACTION_MOVE, 0, -1);
        expectMotorCommand(driveSpeed, -driveSpeed);
        instrumentation.runOnMainSync(() -> assertEquals(scrollY[0],
                activity.findViewById(R.id.controls_scroll).getScrollY()));
        padTouch(MotionEvent.ACTION_UP, 0, -1);
        expectStopped();
    }

    @Test
    public void padCornersUseTheCorrectMotorMapping() {
        startPad(1, 1);
        expectMotorCommand(-driveSpeed, 0);
        padTouch(MotionEvent.ACTION_MOVE, -1, 1);
        expectMotorCommand(0, driveSpeed);
        padTouch(MotionEvent.ACTION_MOVE, 1, -1);
        expectMotorCommand(0, -driveSpeed);
        padTouch(MotionEvent.ACTION_MOVE, -1, -1);
        expectMotorCommand(driveSpeed, 0);
        padTouch(MotionEvent.ACTION_UP, -1, -1);
        expectStopped();
    }

    @Test
    public void centerAndDeadZoneSendZeroWhileHeld() {
        startPad(0.04f, -0.04f);
        expectMotorCommand(0, 0);
        padTouch(MotionEvent.ACTION_MOVE, 0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        padTouch(MotionEvent.ACTION_MOVE, 0, 0);
        expectMotorCommand(0, 0);
        padTouch(MotionEvent.ACTION_UP, 0, 0);
        expectStopped();
    }

    @Test
    public void draggingOutsideThePadClampsSpeeds() {
        startPad(0, 1);
        padTouch(MotionEvent.ACTION_MOVE, 2, 2);
        expectMotorCommand(-driveSpeed, 0);
        padTouch(MotionEvent.ACTION_UP, 2, 2);
        expectStopped();
    }

    @Test
    public void cancelledPadTouchCannotRestartOnMove() {
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        padTouch(MotionEvent.ACTION_CANCEL, 0, 1);
        expectStopped();
        padTouch(MotionEvent.ACTION_MOVE, 1, 1);
        expectNoMoreCommands();
        assertPadReleased();
    }

    @Test
    public void pausingStopsPadAndResumingDoesNotRestart() {
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        instrumentation.runOnMainSync(() -> instrumentation.callActivityOnPause(activity));
        expectStopped();
        assertPadReleased();
        instrumentation.runOnMainSync(() -> instrumentation.callActivityOnResume(activity));
        padTouch(MotionEvent.ACTION_MOVE, 0, 1);
        expectNoMoreCommands();
    }

    @Test
    public void focusLossStopsPadUntilANewTouch() {
        startPad(1, 0);
        expectMotorCommand(-driveSpeed, -driveSpeed);
        instrumentation.runOnMainSync(() -> activity.onWindowFocusChanged(false));
        expectStopped();
        assertPadReleased();
        instrumentation.runOnMainSync(() -> activity.onWindowFocusChanged(true));
        padTouch(MotionEvent.ACTION_MOVE, 1, 0);
        expectNoMoreCommands();
    }

    @Test
    public void connectionLossStopsAndDisablesPad() {
        startPad(0, -1);
        expectMotorCommand(driveSpeed, -driveSpeed);
        instrumentation.runOnMainSync(() -> {
            connected = false;
            nextPacket();
        });
        expectStopped();
        assertPadReleased();
        instrumentation.runOnMainSync(() -> assertFalse(pad.isEnabled()));
    }

    @Test
    public void directionButtonReplacesPadDriving() {
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        touch(left, MotionEvent.ACTION_DOWN);
        expectMotorCommand(driveSpeed, driveSpeed);
        assertPadReleased();
        touch(left, MotionEvent.ACTION_UP);
        expectStopped();
    }

    @Test
    public void secondFingerStopsPadUntilANewTouch() {
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);
        secondFinger(pad);
        expectStopped();
        padTouch(MotionEvent.ACTION_MOVE, 0, 1);
        expectNoMoreCommands();
        assertPadReleased();
    }

    private void assertPadReleased() {
        instrumentation.runOnMainSync(() -> {
            assertFalse(pad.isPressed());
            assertFalse(pad.getKeepScreenOn());
        });
    }

    @Test
    public void openingCameraStopsPadAndClosingDoesNotRestart() {
        allowCamera();
        startPad(0, 1);
        expectMotorCommand(-driveSpeed, driveSpeed);

        instrumentation.runOnMainSync(() -> activity.findViewById(R.id.open_camera).performClick());
        expectStopped();
        assertPadReleased();
        assertCameraVisible(true);

        instrumentation.runOnMainSync(() -> activity.findViewById(R.id.close_camera).performClick());
        assertCameraVisible(false);
        expectNoMoreCommands();
    }

    @Test
    public void openingCameraStopsHeldButtonAndBackReturnsToControls() {
        allowCamera();
        touch(forward, MotionEvent.ACTION_DOWN);
        expectMotorCommand(-driveSpeed, driveSpeed);

        instrumentation.runOnMainSync(() -> activity.findViewById(R.id.open_camera).performClick());
        expectStopped();
        assertCameraVisible(true);

        instrumentation.runOnMainSync(() -> activity.getOnBackPressedDispatcher().onBackPressed());
        assertCameraVisible(false);
        expectNoMoreCommands();
    }


    @Test
    public void alignmentNeedsExplicitActivation() {
        showFakeCamera();
        ballFrame(true, -0.8f);
        expectNoMoreCommands();
        instrumentation.runOnMainSync(() -> assertFalse(automationIsActive()));
    }

    @Test
    public void alignmentTurnsSlowlyAndStopsAtBothMiddleBoundaries() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        ballFrame(true, 0.6f);
        expectMotorCommand(-turnSpeed, -turnSpeed);
        for (float x : new float[]{-0.1f, 0, 0.1f}) {
            ballFrame(true, x);
            expectMotorCommand(0, 0);
        }
    }

    @Test
    public void lostBallStopsAndReappearanceRequiresAnotherStart() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        ballFrame(false, 0);
        expectMotorCommand(0, 0);
        ballFrame(true, 0.6f);
        expectNoMoreCommands();
    }

    @Test
    public void switchingAlignmentOffStopsAndIgnoresLaterResults() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        instrumentation.runOnMainSync(() -> stop.performClick());
        expectStopped();
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
    }

    @Test
    public void closingCameraStopsAlignmentAndIgnoresLaterResults() {
        startAlignment();
        ballFrame(true, 0.6f);
        expectMotorCommand(-turnSpeed, -turnSpeed);
        instrumentation.runOnMainSync(() -> activity.findViewById(R.id.close_camera).performClick());
        expectStopped();
        assertCameraVisible(false);
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
        instrumentation.runOnMainSync(() -> {
            assertFalse(automationIsActive());
            assertFalse(follow.isEnabled());
        });
    }

    @Test
    public void pausingStopsAlignmentAndLaterResultsDoNotRestartIt() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        instrumentation.runOnMainSync(() -> instrumentation.callActivityOnPause(activity));
        expectStopped();
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
        instrumentation.runOnMainSync(() -> assertFalse(automationIsActive()));
    }

    @Test
    public void losingFocusStopsAlignment() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        instrumentation.runOnMainSync(() -> activity.onWindowFocusChanged(false));
        expectStopped();
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
        instrumentation.runOnMainSync(() -> assertFalse(automationIsActive()));
    }

    @Test
    public void disconnectedRobotDisablesAlignment() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        instrumentation.runOnMainSync(() -> {
            connected = false;
            notifyBall(true, -0.6f);
            assertFalse(automationIsActive());
            assertFalse(follow.isEnabled());
            assertFalse(pad.isEnabled());
        });
        expectStopped();
    }

    @Test
    public void missingFramesStopAndRequireNewActivation() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        SystemClock.sleep(750);
        expectStopped();
        instrumentation.runOnMainSync(() -> {
            assertFalse(automationIsActive());
            assertFalse(follow.isEnabled());
        });
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
    }

    @Test
    public void manualControlReplacesAlignment() {
        startAlignment();
        ballFrame(true, -0.6f);
        expectMotorCommand(turnSpeed, turnSpeed);
        directForwardTouch(MotionEvent.ACTION_DOWN);
        expectMotorCommand(-driveSpeed, driveSpeed);
        ballFrame(true, -0.6f);
        expectMotorCommand(-driveSpeed, driveSpeed);
        instrumentation.runOnMainSync(() -> assertFalse(automationIsActive()));
        directForwardTouch(MotionEvent.ACTION_UP);
        expectStopped();
    }

    @Test
    public void alignmentCannotStartWithoutFramesOrConnection() {
        showFakeCamera();
        instrumentation.runOnMainSync(() -> {
            follow.performClick();
            assertFalse(automationIsActive());
            connected = false;
            notifyBall(true, -0.6f);
            follow.performClick();
            assertFalse(automationIsActive());
        });
        expectNoMoreCommands();
    }

    @Test
    public void imageCallbackReportsBallXAndStopsReportingAfterCameraStops() {
        final int[] reports = {0};
        final boolean[] found = {false};
        final float[] x = {0};
        instrumentation.runOnMainSync(() -> {
            activity.findViewById(R.id.processed_image).setRotation(0);
            BildAnalyse analyse = new BildAnalyse(activity, (ballX, diameter, time) -> {
                reports[0]++;
                found[0] = diameter > 0;
                x[0] = ballX;
            }, BallErkennung.STANDARD, false);
            BallErkennung.Ball ball = new BallErkennung.Ball(75, 40, 20);
            showDetection(analyse, ball);
            assertTrue(found[0]);
            assertEquals(0.5f, x[0], 0.001f);
            activity.findViewById(R.id.processed_image).setRotation(180);
            showDetection(analyse, ball);
            assertEquals(-0.5f, x[0], 0.001f);
            showDetection(analyse, null);
            assertFalse(found[0]);
            assertEquals(0, x[0], 0.001f);
            analyse.stoppen();
            showDetection(analyse, ball);
            assertEquals("Gestoppte Analyse meldet keine alten Ergebnisse", 3, reports[0]);
        });
    }

    private void showDetection(BildAnalyse analyse, BallErkennung.Ball ball) {
        try {
            Method method = BildAnalyse.class.getDeclaredMethod("zeigeBild",
                    Bitmap.class, BallErkennung.Ball.class, long.class);
            method.setAccessible(true);
            method.invoke(analyse, Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888), ball, SystemClock.elapsedRealtime());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void showFakeCamera() {
        instrumentation.runOnMainSync(() -> {
            activity.findViewById(R.id.controls_scroll).setVisibility(View.GONE);
            activity.findViewById(R.id.camera_panel).setVisibility(View.VISIBLE);
        });
    }

    private boolean automationIsActive() {
        return activity.findViewById(R.id.drive_state).getKeepScreenOn();
    }

    private void kalibrieren() {
        activity.findViewById(R.id.recalibrate).performClick();
        activity.findViewById(R.id.reference).performClick();
        assertTrue(follow.isEnabled());
    }

    private void startAlignment() {
        showFakeCamera();
        ballFrame(true, 0);
        instrumentation.runOnMainSync(() -> {
            kalibrieren();
            follow.performClick();
            assertTrue(automationIsActive());
        });
        expectMotorCommand(0, 0);
        countdown();
    }

    private void countdown() {
        long ende = SystemClock.elapsedRealtime() + BallFahrt.COUNTDOWN_MS;
        while (SystemClock.elapsedRealtime() < ende) {
            ballFrame(true, 0);
            SystemClock.sleep(100);
        }
    }

    private void ballFrame(boolean found, float x) {
        instrumentation.runOnMainSync(() -> notifyBall(found, x));
    }

    private void notifyBall(boolean found, float x) {
        modus.neuesBild(x, found ? 80 : 0, SystemClock.elapsedRealtime());
    }

    @Test
    public void followNeedsReferenceAndStopsOnLoss() {
        showFakeCamera();
        ballFrame(true, 0);
        instrumentation.runOnMainSync(() -> {
            assertFalse(follow.isEnabled());
            kalibrieren();
            follow.performClick();
        });
        expectMotorCommand(0, 0);
        countdown();
        instrumentation.runOnMainSync(() -> modus.neuesBild(0, 40, SystemClock.elapsedRealtime()));
        expectMotorCommand(-350, 350);
        instrumentation.runOnMainSync(() -> modus.neuesBild(-0.2f, 40, SystemClock.elapsedRealtime()));
        expectMotorCommand(-175, 350);
        ballFrame(true, 0);
        expectMotorCommand(0, 0);
        ballFrame(false, 0);
        expectStopped();
        ballFrame(true, 0);
        expectNoMoreCommands();
    }

    @Test
    public void stopDuringCountdownCancelsStart() {
        showFakeCamera();
        ballFrame(true, 0);
        instrumentation.runOnMainSync(() -> {
            kalibrieren();
            follow.performClick();
        });
        expectMotorCommand(0, 0);
        instrumentation.runOnMainSync(() -> stop.performClick());
        expectStopped();
        countdown();
        ballFrame(true, -0.6f);
        expectNoMoreCommands();
    }

    @Test
    public void staleFramesCannotDrive() {
        startAlignment();
        ballFrame(true, 0.6f);
        expectMotorCommand(-turnSpeed, -turnSpeed);
        instrumentation.runOnMainSync(() -> modus.neuesBild(0.6f, 80,
                SystemClock.elapsedRealtime() - BallFahrt.TIMEOUT_MS));
        expectStopped();
    }

    @Test
    public void softwareReversalAppliesToAllMotorCommands() {
        instrumentation.runOnMainSync(() -> {
            CheckBox drive = activity.findViewById(R.id.reverse_drive);
            CheckBox turn = activity.findViewById(R.id.reverse_turn);
            drive.setChecked(true);
            activity.motoren(200, 400);
            expectMotorCommand(400, -200);
            turn.setChecked(true);
            activity.motoren(200, 400);
            expectMotorCommand(200, -400);
            drive.setChecked(false);
            activity.motoren(200, 400);
            expectMotorCommand(-400, 200);
            activity.motoren(0, 0);
        });
    }

    private void directForwardTouch(int action) {
        instrumentation.runOnMainSync(() -> {
            MotionEvent event = MotionEvent.obtain(0, SystemClock.uptimeMillis(), action, 0, 0, 0);
            try {
                activity.onTouch(forward, event);
            } finally {
                event.recycle();
            }
        });
    }

    private void allowCamera() {
        instrumentation.getUiAutomation().grantRuntimePermission(
                instrumentation.getTargetContext().getPackageName(), Manifest.permission.CAMERA);
        instrumentation.waitForIdleSync();
    }

    private void assertCameraVisible(boolean visible) {
        instrumentation.runOnMainSync(() -> {
            assertEquals(visible ? View.VISIBLE : View.GONE,
                    activity.findViewById(R.id.camera_panel).getVisibility());
            assertEquals(visible ? View.GONE : View.VISIBLE,
                    activity.findViewById(R.id.controls_scroll).getVisibility());
        });
    }

    private void secondFinger(View view) {
        instrumentation.runOnMainSync(() -> {
            MotionEvent.PointerProperties[] fingers = new MotionEvent.PointerProperties[2];
            MotionEvent.PointerCoords[] positions = new MotionEvent.PointerCoords[2];
            int[] location = new int[2];
            view.getLocationInWindow(location);
            for (int i = 0; i < 2; i++) {
                fingers[i] = new MotionEvent.PointerProperties();
                fingers[i].id = i;
                fingers[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
                positions[i] = new MotionEvent.PointerCoords();
                positions[i].x = location[0] + view.getWidth() / 2f + i * 10;
                positions[i].y = location[1] + view.getHeight() / 2f;
                positions[i].pressure = 1;
                positions[i].size = 1;
            }
            MotionEvent event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(),
                    MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    2, fingers, positions, 0, 0, 1, 1, 0, 0, 0, 0);
            try {
                activity.dispatchTouchEvent(event);
            } finally {
                event.recycle();
            }
        });
    }

    private void startPad(float x, float y) {
        instrumentation.runOnMainSync(() -> pad.requestRectangleOnScreen(
                new Rect(0, 0, pad.getWidth(), pad.getHeight()), true));
        instrumentation.waitForIdleSync();
        padTouch(MotionEvent.ACTION_DOWN, 0, 0);
        padTouch(MotionEvent.ACTION_MOVE, x, y);
    }

    private void padTouch(int action, float x, float y) {
        instrumentation.runOnMainSync(() -> {
            long now = SystemClock.uptimeMillis();
            if (action == MotionEvent.ACTION_DOWN) downTime = now;
            int[] position = new int[2];
            pad.getLocationInWindow(position);
            MotionEvent event = MotionEvent.obtain(downTime, now, action,
                    position[0] + (x + 1) * pad.getWidth() / 2f,
                    position[1] + (1 - y) * pad.getHeight() / 2f, 0);
            try {
                activity.dispatchTouchEvent(event);
            } finally {
                event.recycle();
            }
        });
    }

    private void holdThenRelease(View button, int m1, int m4) {
        touch(button, MotionEvent.ACTION_DOWN);
        long start = SystemClock.uptimeMillis();
        long previousCommand = start;
        long largestGap = 0;
        int commands = 0;

        // Ein einziges ACTION_DOWN. Während des Haltens gibt es keine MOVE-Ereignisse.
        do {
            expectMotorCommand(m1, m4);
            long now = SystemClock.uptimeMillis();
            largestGap = Math.max(largestGap, now - previousCommand);
            previousCommand = now;
            commands++;
        } while (SystemClock.uptimeMillis() - start < HOLD_MS);

        touch(button, MotionEvent.ACTION_UP);
        expectStopped();
        Log.i("MainActivity2TouchTest", "M1=" + m1 + ", M4=" + m4
                + ", Halten=" + HOLD_MS + " ms, Fahrpakete=" + commands
                + ", größte Lücke=" + largestGap + " ms, danach Stopp geprüft");
    }

    private void touch(View button, int action) {
        if (action == MotionEvent.ACTION_DOWN) {
            instrumentation.runOnMainSync(() -> button.requestRectangleOnScreen(
                    new Rect(0, 0, button.getWidth(), button.getHeight()), true));
            instrumentation.waitForIdleSync();
        }
        instrumentation.runOnMainSync(() -> {
            long now = SystemClock.uptimeMillis();
            if (action == MotionEvent.ACTION_DOWN) downTime = now;
            int[] position = new int[2];
            button.getLocationInWindow(position);
            MotionEvent event = MotionEvent.obtain(downTime, now, action,
                    position[0] + button.getWidth() / 2f,
                    position[1] + button.getHeight() / 2f, 0);
            try {
                activity.dispatchTouchEvent(event);
            } finally {
                event.recycle();
            }
        });
    }

    private ByteBuffer nextPacket() {
        ByteBuffer packet = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
        orb.fill(packet);
        return packet;
    }

    private void expectMotorCommand(int m1, int m4) {
        long deadline = SystemClock.uptimeMillis() + MAX_COMMAND_GAP_MS;
        ByteBuffer packet = nextPacket();
        while (packet.get(2) == 3 && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(5);
            packet = nextPacket();
        }
        // fill() verbraucht jeden neuen Befehl. Ein alter Motorwert kann den Test nicht bestehen.
        assertEquals("Innerhalb von 500 ms muss ein neues Motorpaket entstehen", 1, packet.get(2));
        assertEquals("M1 im SPEED_MODE", ORB.SPEED_MODE, packet.get(4));
        assertEquals("M4 im SPEED_MODE", ORB.SPEED_MODE, packet.get(25));
        assertEquals("Geschwindigkeit M1", m1, packet.getShort(5));
        assertEquals("Geschwindigkeit M4", m4, packet.getShort(26));
    }

    private void expectStopped() {
        expectMotorCommand(0, 0);
        expectNoMoreCommands();
    }

    private void expectNoMoreCommands() {
        long deadline = SystemClock.uptimeMillis() + MAX_COMMAND_GAP_MS;
        do {
            assertEquals("Nach dem Stopp darf kein weiterer Fahrbefehl entstehen", 3, nextPacket().get(2));
            SystemClock.sleep(10);
        } while (SystemClock.uptimeMillis() < deadline);
        instrumentation.runOnMainSync(() -> {
            for (View button : new View[]{forward, reverse, left, right}) {
                assertFalse("Keine Taste bleibt gedrückt", button.isPressed());
            }
        });
    }
}

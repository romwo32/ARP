package com.hbrs;

import org.junit.Test;

import static com.hbrs.BallFahrt.Befehl.*;
import static org.junit.Assert.*;

public class BallFahrtTest {
    private final BallFahrt folgen = new BallFahrt(true, 80, 0);
    private final BallFahrt drehen = new BallFahrt(false, 0, 0);

    @Test
    public void countdownNeedsThreeSecondsAndANewImage() {
        assertEquals(3, folgen.restSekunden(0));
        assertEquals(2, folgen.restSekunden(1000));
        assertEquals(1, folgen.restSekunden(2999));
        assertEquals(HALT, folgen.entscheide(0, 40, 2999));
        assertEquals(HALT, drehen.entscheide(-1, 40, 2999));
        assertEquals(0, folgen.restSekunden(3000));
        assertEquals(GERADE, folgen.entscheide(0, 40, 3000));
    }

    @Test
    public void alignOnlyNeverDrivesForward() {
        assertEquals(LINKS, drehen.entscheide(-0.11f, 20, 3500));
        assertEquals(HALT, drehen.entscheide(-0.1f, 20, 3600));
        assertEquals(HALT, drehen.entscheide(0.1f, 20, 3700));
        assertEquals(RECHTS, drehen.entscheide(0.11f, 20, 3800));
    }

    @Test
    public void turnThenCorrectWhileMovingForward() {
        assertEquals(LINKS, folgen.entscheide(-0.6f, 40, 3000));
        assertEquals(KURVE_LINKS, folgen.entscheide(-0.2f, 40, 3100));
        assertEquals(GERADE, folgen.entscheide(0.1f, 40, 3200));
        assertEquals(KURVE_RECHTS, folgen.entscheide(0.2f, 40, 3300));
        assertEquals(RECHTS, folgen.entscheide(0.6f, 40, 3400));
        assertTrue(KURVE_LINKS.links > 0 && KURVE_LINKS.links < KURVE_LINKS.rechts);
        assertTrue(KURVE_RECHTS.rechts > 0 && KURVE_RECHTS.rechts < KURVE_RECHTS.links);
    }

    @Test
    public void distanceUsesSameBallAndSameLens() {
        assertEquals(50, BallFahrt.abstandCm(80, 80));
        assertEquals(100, BallFahrt.abstandCm(80, 40));
        assertEquals(25, BallFahrt.abstandCm(80, 160));
        assertEquals(0, BallFahrt.abstandCm(80, 0));
    }

    @Test
    public void stopAt40AndWaitForMoreThan45Centimeters() {
        assertEquals(GERADE, folgen.entscheide(0, 99, 3000));
        assertEquals(HALT, folgen.entscheide(0, 100, 3100));
        assertEquals(HALT, folgen.entscheide(-0.9f, 130, 3200));
        assertEquals(HALT, folgen.entscheide(0, 99, 3300));
        assertEquals(HALT, folgen.entscheide(0, 89, 3400));
        assertEquals(GERADE, folgen.entscheide(0, 88, 3500));
    }

    @Test
    public void exactThresholdsAndRestartAfterWaiting() {
        // 90 px bei 50 cm ergeben exakt 45 cm bei 100 px.
        BallFahrt fahrt = new BallFahrt(true, 90, 0);
        assertEquals(GERADE, fahrt.entscheide(0, 75, 3000));   // 60 cm
        assertEquals(HALT, fahrt.entscheide(0, 112.5f, 3100)); // 40 cm
        assertEquals(HALT, fahrt.entscheide(0, 100, 3200));    // 45 cm
        assertEquals(GERADE, fahrt.entscheide(0, 99.99f, 3300));
    }

    @Test
    public void missingBallOrCalibrationMeansStop() {
        assertEquals(HALT, folgen.entscheide(0, 0, 3000));
        assertEquals(HALT, drehen.entscheide(1, 0, 3000));
        assertEquals(HALT, new BallFahrt(true, 0, 0).entscheide(0, 40, 3000));
    }

    @Test
    public void rejectStaleAndInvalidTimestamps() {
        assertTrue(BallFahrt.frisch(10, 509));
        assertFalse(BallFahrt.frisch(10, 510));
        assertFalse(BallFahrt.frisch(-1, 10));
        assertFalse(BallFahrt.frisch(11, 10));
    }
}

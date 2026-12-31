package com.hbrs;

import org.junit.Test;

import static com.hbrs.BallFahrt.Befehl.*;
import static org.junit.Assert.*;

public class BallFahrtTest {
    private final BallFahrt folgen = new BallFahrt(BallFahrt.Modus.VERFOLGEN, 80, 0);
    private static final int START = BallFahrt.COUNTDOWN_MS;

    @Test
    public void countdownNeedsTheFullDelayAndANewImage() {
        assertEquals(BallFahrt.EINSPANN_SEKUNDEN, folgen.restSekunden(0));
        assertEquals(2, folgen.restSekunden(START - 2000));
        assertEquals(1, folgen.restSekunden(START - 1));
        assertEquals(HALT, folgen.entscheide(0, 40, START - 1));
        assertEquals(HALT, folgen.entscheide(-1, 40, START - 1));
        assertEquals(0, folgen.restSekunden(START));
        assertEquals(GERADE, folgen.entscheide(0, 40, START));
    }

    @Test
    public void alignAtTargetNeverDrivesForward() {
        assertEquals(LINKS, folgen.entscheide(-0.11f, 80, START + 500));
        assertEquals(HALT, folgen.entscheide(-0.1f, 80, START + 600));
        assertEquals(HALT, folgen.entscheide(0.1f, 80, START + 700));
        assertEquals(RECHTS, folgen.entscheide(0.11f, 80, START + 800));
    }

    @Test
    public void turnThenCorrectWhileMovingForward() {
        assertEquals(LINKS, folgen.entscheide(-0.6f, 40, START));
        assertEquals(KURVE_LINKS, folgen.entscheide(-0.2f, 40, START + 100));
        assertEquals(GERADE, folgen.entscheide(0.1f, 40, START + 200));
        assertEquals(KURVE_RECHTS, folgen.entscheide(0.2f, 40, START + 300));
        assertEquals(RECHTS, folgen.entscheide(0.6f, 40, START + 400));
        assertTrue(KURVE_LINKS.links > 0 && KURVE_LINKS.links < KURVE_LINKS.rechts);
        assertTrue(KURVE_RECHTS.rechts > 0 && KURVE_RECHTS.rechts < KURVE_RECHTS.links);
    }

    @Test
    public void targetIsTheSavedBallSize() {
        assertTrue(BallFahrt.zielErreicht(80, 80));
        assertFalse(BallFahrt.zielErreicht(80, 40));
        assertTrue(BallFahrt.zielErreicht(80, 160));
        assertFalse(BallFahrt.zielErreicht(80, 0));
        assertFalse(BallFahrt.zielErreicht(0, 80));
    }

    @Test
    public void stopAtSavedDistanceAndWaitUntilBallIsFurtherAway() {
        assertEquals(GERADE, folgen.entscheide(0, 79, START));
        assertEquals(HALT, folgen.entscheide(0, 80, START + 100));
        assertEquals(LINKS, folgen.entscheide(-0.9f, 130, START + 200));
        assertEquals(HALT, folgen.entscheide(0, 79, START + 300));
        assertEquals(HALT, folgen.entscheide(0, 72, START + 400));
        assertEquals(GERADE, folgen.entscheide(0, 71, START + 500));
    }

    @Test
    public void exactThresholdsAndRestartAfterWaiting() {
        BallFahrt fahrt = new BallFahrt(BallFahrt.Modus.VERFOLGEN, 90, 0);
        assertEquals(GERADE, fahrt.entscheide(0, 75, START));
        assertEquals(HALT, fahrt.entscheide(0, 90, START + 100));
        assertEquals(HALT, fahrt.entscheide(0, 80, START + 200));
        assertEquals(GERADE, fahrt.entscheide(0, 79.99f, START + 300));
    }

    @Test
    public void missingBallOrCalibrationMeansStop() {
        assertEquals(HALT, folgen.entscheide(0, 0, START));
        assertEquals(HALT, folgen.entscheide(1, 0, START));
        assertEquals(HALT, new BallFahrt(BallFahrt.Modus.VERFOLGEN, 0, 0).entscheide(0, 40, START));
    }

    @Test
    public void singleTripNeedsAnUninterruptedHold() {
        BallFahrt fahrt = new BallFahrt(BallFahrt.Modus.EINMAL, 80, 0);
        long halt = BallFahrt.ZIELHALT_SEKUNDEN * 1000L;
        assertEquals(HALT, fahrt.entscheide(0, 80, START));
        assertEquals(1, fahrt.zielRestSekunden(START + halt - 1));
        assertEquals(RECHTS, fahrt.entscheide(1, 80, START + halt - 1));
        fahrt.entscheide(0, 80, START + halt);
        assertEquals(BallFahrt.ZIELHALT_SEKUNDEN, fahrt.zielRestSekunden(START + halt));
        fahrt.entscheide(0, 0, START + halt * 2 - 1);
        fahrt.entscheide(0, 80, START + halt * 2);
        assertEquals(BallFahrt.ZIELHALT_SEKUNDEN, fahrt.zielRestSekunden(START + halt * 2));
        assertEquals(GERADE, fahrt.entscheide(0, 40, START + halt * 3 - 1));
        fahrt.entscheide(0, 80, START + halt * 3);
        assertEquals(1, fahrt.zielRestSekunden(START + halt * 4 - 1));
        assertEquals(0, fahrt.zielRestSekunden(START + halt * 4));
    }

    @Test
    public void followEndsWhenTheBallStaysStillInTheImage() {
        long ruhe = BallFahrt.STILLSTAND_SEKUNDEN * 1000L;
        assertEquals(BallFahrt.STILLSTAND_SEKUNDEN, folgen.ruheRestSekunden(START));
        assertEquals(HALT, folgen.entscheide(0.05f, 80, START));
        // Rauschen und ein Roboter, der neben der Mitte nicht weiterkommt, unterbrechen nicht.
        assertEquals(RECHTS, folgen.entscheide(0.11f, 84, START + 1000));
        assertEquals(1, folgen.ruheRestSekunden(START + ruhe - 1));
        assertEquals(0, folgen.ruheRestSekunden(START + ruhe));
        // Bewegt sich der Ball, wird er größer, kleiner oder verschwindet er, zählt es neu.
        folgen.entscheide(0.3f, 80, START + ruhe);
        assertEquals(BallFahrt.STILLSTAND_SEKUNDEN, folgen.ruheRestSekunden(START + ruhe));
        folgen.entscheide(0.3f, 60, START + ruhe + 1000);
        assertEquals(BallFahrt.STILLSTAND_SEKUNDEN, folgen.ruheRestSekunden(START + ruhe + 1000));
        folgen.entscheide(0, 0, START + ruhe + 2000);
        folgen.entscheide(0.3f, 60, START + ruhe + 3000);
        assertEquals(BallFahrt.STILLSTAND_SEKUNDEN, folgen.ruheRestSekunden(START + ruhe + 3000));
        assertEquals(0, folgen.ruheRestSekunden(START + ruhe * 2 + 3000));
    }

    @Test
    public void rejectStaleAndInvalidTimestamps() {
        assertTrue(BallFahrt.frisch(10, 509));
        assertFalse(BallFahrt.frisch(10, 510));
        assertFalse(BallFahrt.frisch(-1, 10));
        assertFalse(BallFahrt.frisch(11, 10));
    }
}

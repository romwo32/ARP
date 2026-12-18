package com.hbrs;

import org.junit.Test;

import static org.junit.Assert.*;

public class DriveMixerTest {
    @Test
    public void deadZoneAndRescalingMatchTheExample() {
        assertEquals(0, DriveMixer.axis(0.08f), 0);
        assertEquals(0, DriveMixer.axis(-0.08f), 0);
        assertEquals(0.5f, DriveMixer.axis(0.54f), 0.00001f);
        assertEquals(-0.5f, DriveMixer.axis(-0.54f), 0.00001f);
        assertEquals(1, DriveMixer.axis(2), 0);
        assertEquals(-1, DriveMixer.axis(-2), 0);
    }

    @Test
    public void centerAndMainDirectionsHaveCorrectTrackSpeeds() {
        assertArrayEquals(new int[]{0, 0}, DriveMixer.mix(0, 0, 1000));
        assertArrayEquals(new int[]{1000, 1000}, DriveMixer.mix(0, 1, 1000));
        assertArrayEquals(new int[]{-1000, -1000}, DriveMixer.mix(0, -1, 1000));
        assertArrayEquals(new int[]{1000, -1000}, DriveMixer.mix(1, 0, 1000));
        assertArrayEquals(new int[]{-1000, 1000}, DriveMixer.mix(-1, 0, 1000));
    }

    @Test
    public void cornersStopTheInnerTrack() {
        assertArrayEquals(new int[]{1000, 0}, DriveMixer.mix(1, 1, 1000));
        assertArrayEquals(new int[]{0, 1000}, DriveMixer.mix(-1, 1, 1000));
        assertArrayEquals(new int[]{0, -1000}, DriveMixer.mix(1, -1, 1000));
        assertArrayEquals(new int[]{-1000, 0}, DriveMixer.mix(-1, -1, 1000));
    }

    @Test
    public void exampleUsesIndependentForwardAndTurnRequests() {
        // Rohwerte 0.264 und 0.632 ergeben nach der Ruhezone 0.2 und 0.6.
        assertArrayEquals(new int[]{2000, 1000}, DriveMixer.mix(0.264f, 0.632f, 2500));
        assertArrayEquals(new int[]{-1000, -2000}, DriveMixer.mix(0.264f, -0.632f, 2500));
    }

    @Test
    public void scalingPreservesTheRatioAndClampsBothTracks() {
        // Nach Ruhezone: vorwärts = 1, drehen = 0.5. Verhältnis 1.5 : 0.5.
        assertArrayEquals(new int[]{3000, 1000}, DriveMixer.mix(0.54f, 1, 3000));
        assertArrayEquals(DriveMixer.mix(1, -1, 1000), DriveMixer.mix(5, -4, 1000));
    }

    @Test
    public void speedLimitAndLeftRightSymmetryHoldAcrossThePad() {
        for (int x = -100; x <= 100; x++) {
            for (int y = -100; y <= 100; y++) {
                int[] a = DriveMixer.mix(x / 100f, y / 100f, 1000);
                int[] b = DriveMixer.mix(-x / 100f, y / 100f, 1000);
                assertTrue(Math.abs(a[0]) <= 1000);
                assertTrue(Math.abs(a[1]) <= 1000);
                assertEquals(a[0], b[1]);
                assertEquals(a[1], b[0]);
            }
        }
    }
}

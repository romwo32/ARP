package com.hbrs;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.*;

public class BildAnalyseTest {
    private final BallErkennung farbe = BallErkennung.STANDARD;

    @Test
    public void redOnBothSidesOfZeroHueIsAccepted() {
        assertTrue(isRed(255, 0, 0));
        assertTrue(isRed(240, 40, 20));
        assertTrue(isRed(240, 20, 40));
        assertFalse(isRed(0, 255, 0));
        assertFalse(isRed(0, 0, 255));
        assertFalse(isRed(255, 255, 0));
        assertFalse(isRed(255, 0, 255));
    }

    @Test
    public void brightnessSaturationAndHueUseStrictLimits() {
        assertFalse(isRed(50, 0, 0));  // V = 50
        assertTrue(isRed(51, 0, 0));
        assertFalse(isRed(200, 100, 100)); // S = 0.5
        assertTrue(isRed(200, 99, 99));
        assertFalse(isRed(180, 60, 0)); // H = +20 Grad
        assertFalse(isRed(180, 0, 60)); // H = -20 Grad
        assertTrue(isRed(180, 59, 0));
        assertTrue(isRed(180, 0, 59));
        assertFalse(isRed(0, 0, 0));
        assertFalse(isRed(255, 255, 255));
    }

    @Test
    public void nonRedPixelsBecomeInvertedGrayAndRedStaysUnchanged() {
        int red = rgb(240, 20, 30);
        int[] pixels = {red, rgb(0, 255, 0), rgb(0, 0, 0), rgb(255, 255, 255)};
        farbe.farbmaske(pixels, new byte[4], true);
        assertArrayEquals(new int[]{red, rgb(224, 224, 224),
                rgb(255, 255, 255), rgb(160, 160, 160)}, pixels);
    }

    @Test
    public void reusedMaskClearsOldBallAndKeepsOriginalImage() {
        byte[] maske = new byte[1];
        farbe.farbmaske(new int[]{rgb(255, 0, 0)}, maske, false);
        assertEquals(-1, maske[0]);
        int[] gruen = {rgb(0, 255, 0)};
        farbe.farbmaske(gruen, maske, false);
        assertEquals(0, maske[0]);
        assertEquals(rgb(0, 255, 0), gruen[0]);
    }

    @Test
    public void calibrationChangesOnlyTheSelectedThresholds() {
        int[] pixels = {rgb(45, 0, 0), rgb(200, 125, 125), rgb(255, 100, 0)};
        byte[] maske = new byte[3];
        farbe.farbmaske(pixels, maske, false);
        assertArrayEquals(new byte[]{0, 0, 0}, maske);
        new BallErkennung(25, 30, 40).farbmaske(pixels, maske, false);
        assertArrayEquals(new byte[]{-1, -1, -1}, maske);
    }

    @Test
    public void multiplicationRuleAgreesWithIndependentHsvConversion() {
        Random random = new Random(42);
        for (int i = 0; i < 10_000; i++) {
            int r = random.nextInt(256);
            int g = random.nextInt(256);
            int b = random.nextInt(256);
            // Zum Vergleich die ursprünglichen Formeln mit Division verwenden.
            int max = Math.max(r, Math.max(g, b));
            int min = Math.min(r, Math.min(g, b));
            double saturation = max == 0 ? 0 : (double) (max - min) / max;
            double hue = 180;
            if (r > g && r > b) {
                hue = 60.0 * (g - b) / (r - min);
            }
            boolean expected = max > 50 && saturation > 0.5 && Math.abs(hue) < 20;
            assertEquals("RGB " + r + "," + g + "," + b, expected, isRed(r, g, b));
        }
    }

    @Test
    public void colorMaskUsesExactlyTheExistingRedFilter() {
        int[] pixels = {rgb(255, 0, 0), rgb(0, 255, 0), rgb(200, 100, 100),
                rgb(200, 99, 99), rgb(180, 60, 0), rgb(180, 0, 59), rgb(50, 0, 0)};
        byte[] maske = new byte[7];
        farbe.farbmaske(pixels, maske, false);
        assertArrayEquals(new byte[]{-1, 0, 0, -1, 0, -1, 0}, maske);
    }

    @Test(expected = IllegalArgumentException.class)
    public void mismatchedDimensionsAreRejected() {
        farbe.farbmaske(new int[3], new byte[4], true);
    }

    private boolean isRed(int r, int g, int b) {
        byte[] maske = new byte[1];
        farbe.farbmaske(new int[]{rgb(r, g, b)}, maske, false);
        return maske[0] != 0;
    }

    private int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}

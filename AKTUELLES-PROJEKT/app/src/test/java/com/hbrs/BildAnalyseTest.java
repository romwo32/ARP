package com.hbrs;

import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.*;

public class BildAnalyseTest {
    private static final float DELTA = 0.0001f;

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
    public void centroidRadiusAndNormalizedCoordinatesMatchKnownPixels() {
        int[] pixels = new int[8 * 4];
        Arrays.fill(pixels, rgb(0, 0, 0));
        pixels[1 * 8 + 1] = rgb(255, 0, 0);
        pixels[1 * 8 + 3] = rgb(255, 0, 0);
        BildAnalyse.Ergebnis e = BildAnalyse.erkenneRot(pixels, 8, 4);
        assertEquals(2, e.anzahl);
        assertEquals(2f, e.mitteX, DELTA);
        assertEquals(1f, e.mitteY, DELTA);
        assertEquals((float) Math.sqrt(2 / Math.PI), e.radius, DELTA);
        assertEquals(-0.5f, e.xNorm, DELTA);
        assertEquals(0.5f, e.yNorm, DELTA);
    }

    @Test
    public void imageAxesPointRightAndUp() {
        int[] pixels = new int[4 * 4];
        pixels[3 * 4 + 3] = rgb(255, 0, 0);
        BildAnalyse.Ergebnis e = BildAnalyse.erkenneRot(pixels, 4, 4);
        assertEquals(0.5f, e.xNorm, DELTA);
        assertEquals(-0.5f, e.yNorm, DELTA);
    }

    @Test
    public void nonRedPixelsBecomeInvertedGrayAndRedStaysUnchanged() {
        int red = rgb(240, 20, 30);
        int[] pixels = {red, rgb(0, 255, 0), rgb(0, 0, 0), rgb(255, 255, 255)};
        BildAnalyse.erkenneRot(pixels, 4, 1);
        assertArrayEquals(new int[]{red, rgb(224, 224, 224),
                rgb(255, 255, 255), rgb(160, 160, 160)}, pixels);
    }

    @Test
    public void noRedDoesNotReusePreviousDetectionOrDivideByZero() {
        BildAnalyse.erkenneRot(new int[]{rgb(255, 0, 0)}, 1, 1);
        BildAnalyse.Ergebnis e = BildAnalyse.erkenneRot(new int[]{rgb(0, 255, 0)}, 1, 1);
        assertEquals(0, e.anzahl);
        assertEquals(0f, e.mitteX, 0f);
        assertEquals(0f, e.mitteY, 0f);
        assertEquals(0f, e.radius, 0f);
        assertEquals(0f, e.xNorm, 0f);
        assertEquals(0f, e.yNorm, 0f);
    }

    @Test
    public void fullRedImageHasNoCoordinateSumOverflow() {
        int width = 3000;
        int height = 1000;
        int[] pixels = new int[width * height];
        Arrays.fill(pixels, rgb(255, 0, 0));
        BildAnalyse.Ergebnis e = BildAnalyse.erkenneRot(pixels, width, height);
        assertEquals(width * height, e.anzahl);
        assertEquals((width - 1) / 2f, e.mitteX, DELTA);
        assertEquals((height - 1) / 2f, e.mitteY, DELTA);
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
            // Rundung direkt auf einer HSV-Grenze separat mit festen Werten prüfen.
            if (Math.abs(Math.abs(hue) - 20) < 0.001f
                    || Math.abs(saturation - 0.5) < 0.00001) continue;
            boolean expected = max > 50 && saturation > 0.5 && Math.abs(hue) < 20;
            assertEquals("RGB " + r + "," + g + "," + b, expected, isRed(r, g, b));
        }
    }

    @Test
    public void colorMaskUsesExactlyTheExistingRedFilter() {
        int[] pixels = {rgb(255, 0, 0), rgb(0, 255, 0), rgb(200, 100, 100),
                rgb(200, 99, 99), rgb(180, 60, 0), rgb(180, 0, 59), rgb(50, 0, 0)};
        BildAnalyse.Ergebnis e = BildAnalyse.erkenneRot(pixels, 7, 1);
        assertArrayEquals(new byte[]{-1, 0, 0, -1, 0, -1, 0}, e.maske);
    }

    @Test(expected = IllegalArgumentException.class)
    public void mismatchedDimensionsAreRejected() {
        BildAnalyse.erkenneRot(new int[3], 2, 2);
    }

    private boolean isRed(int r, int g, int b) {
        return BildAnalyse.erkenneRot(new int[]{rgb(r, g, b)}, 1, 1).anzahl == 1;
    }

    private int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}

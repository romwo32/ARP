package com.hbrs;

import org.junit.BeforeClass;
import org.junit.Test;
import org.opencv.android.OpenCVLoader;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.*;

public class BallErkennungTest {
    @BeforeClass
    public static void ladeOpenCV() {
        assertTrue("OpenCV muss auf dem Android-Geraet geladen werden", OpenCVLoader.initLocal());
    }

    @Test
    public void circleHasCorrectCenterAndDiameter() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(90, 80), 30, new Scalar(255), -1);
        BallErkennung.Ball ball = erkenne(maske);
        assertNotNull(ball);
        assertEquals(90, ball.mitteX, 0.1);
        assertEquals(80, ball.mitteY, 0.1);
        assertEquals(60, ball.durchmesser, 0.1);
    }

    @Test
    public void squareAndLineAreRejected() {
        Mat maske = neueMaske();
        Imgproc.rectangle(maske, new Point(20, 20), new Point(80, 80), new Scalar(255), -1);
        Imgproc.line(maske, new Point(120, 20), new Point(120, 100), new Scalar(255));
        assertNull(erkenne(maske));
    }

    @Test
    public void tinyCircleIsRejected() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(50, 50), 6, new Scalar(255), -1);
        assertNull(erkenne(maske));
    }

    @Test
    public void smallerRounderBallBeatsLargeAlmostRoundObject() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(50, 60), 30, new Scalar(255), -1);
        Imgproc.ellipse(maske, new Point(170, 100), new Size(50, 39),
                0, 0, 360, new Scalar(255), -1);
        BallErkennung.Ball ball = erkenne(maske);
        assertNotNull(ball);
        assertEquals(50, ball.mitteX, 0.1);
        assertEquals(60, ball.durchmesser, 0.1);
    }

    @Test
    public void secondCandidateAlsoPassesThresholdOnItsOwn() {
        Mat maske = neueMaske();
        Imgproc.ellipse(maske, new Point(170, 100), new Size(50, 39),
                0, 0, 360, new Scalar(255), -1);
        assertNotNull(erkenne(maske));
    }

    @Test
    public void fullFrameToMotorCommandsUnderDifferentLighting() {
        BallFahrt fahrt = new BallFahrt(BallFahrt.Modus.VERFOLGEN, 80, 0);
        for (int rot : new int[]{65, 140, 255}) {
            assertEquals(BallFahrt.Befehl.LINKS, szene(fahrt, 100, 25, rot));
            assertEquals(BallFahrt.Befehl.KURVE_LINKS, szene(fahrt, 250, 25, rot));
            assertEquals(BallFahrt.Befehl.GERADE, szene(fahrt, 320, 25, rot));
            assertEquals(BallFahrt.Befehl.RECHTS, szene(fahrt, 530, 25, rot));
            assertEquals(BallFahrt.Befehl.HALT, szene(fahrt, 320, 50, rot));
        }
        assertEquals(BallFahrt.Befehl.HALT, szene(fahrt, 320, 25, 45));
    }

    private BallFahrt.Befehl szene(BallFahrt fahrt, int x, int radius, int rot) {
        int[] pixels = new int[640 * 480];
        Arrays.fill(pixels, 0xFF8090A0);
        for (int y = -radius; y <= radius; y++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx * dx + y * y <= radius * radius) {
                    pixels[(240 + y) * 640 + x + dx] = 0xFF000A0A | (rot << 16);
                }
            }
        }
        byte[] maske = new byte[pixels.length];
        BallErkennung.STANDARD.farbmaske(pixels, maske, false);
        BallErkennung.Ball ball = BallErkennung.rundesterBall(maske, 640, 480);
        if (rot <= 50) assertNull(ball);
        else assertNotNull(ball);
        if (ball == null) return fahrt.entscheide(0, 0, BallFahrt.COUNTDOWN_MS + 500);
        return fahrt.entscheide(2 * ball.mitteX / 640 - 1, ball.durchmesser, BallFahrt.COUNTDOWN_MS + 500);
    }

    @Test
    public void ballsWithRedNoiseAcross300Frames() {
        Random random = new Random(123);
        int[] pixels = new int[640 * 480];
        byte[] maske = new byte[pixels.length];
        long[] zeiten = new long[300];
        // Die ersten 50 Bilder wärmen OpenCV auf und zählen nicht zur Zeitmessung.
        for (int i = -50; i < zeiten.length; i++) {
            int x = 90 + random.nextInt(460);
            int y = 90 + random.nextInt(300);
            int radius = 12 + random.nextInt(55);
            int rot = 68 + random.nextInt(188);
            Arrays.fill(pixels, 0xFF658597);
            for (int k = 0; k < 200; k++) pixels[random.nextInt(pixels.length)] = 0xFFDD1818;
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (dx * dx + dy * dy <= radius * radius) {
                        pixels[(y + dy) * 640 + x + dx] = 0xFF000F11 | (rot << 16);
                    }
                }
            }

            long start = System.nanoTime();
            BallErkennung.STANDARD.farbmaske(pixels, maske, false);
            BallErkennung.Ball ball = BallErkennung.rundesterBall(maske, 640, 480);
            if (i < 0) continue;
            zeiten[i] = System.nanoTime() - start;
            assertNotNull("Bild " + i, ball);
            assertEquals(x, ball.mitteX, 1);
            assertEquals(y, ball.mitteY, 1);
            assertEquals(2 * radius, ball.durchmesser, 2.1);
        }
        Arrays.sort(zeiten);
        System.out.println("Erkennung bei 640 × 480, Median " + zeiten[150] / 1e6
                + " ms, 95. Perzentil " + zeiten[284] / 1e6 + " ms");
    }

    @Test
    public void croppedBallIsNotUsedToEstimateDistance() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(29, 90), 30, new Scalar(255), -1);
        assertNull(erkenne(maske));
    }

    @Test
    public void largeRectangleDoesNotHideSmallerBall() {
        Mat maske = neueMaske();
        Imgproc.rectangle(maske, new Point(5, 5), new Point(100, 120), new Scalar(255), -1);
        Imgproc.circle(maske, new Point(170, 100), 25, new Scalar(255), -1);
        BallErkennung.Ball ball = erkenne(maske);
        assertNotNull(ball);
        assertEquals(170, ball.mitteX, 0.1);
        assertEquals(50, ball.durchmesser, 0.1);
    }

    @Test
    public void emptyMaskDoesNotReusePreviousBall() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(90, 80), 30, new Scalar(255), -1);
        assertNotNull(erkenne(maske));
        assertNull(erkenne(neueMaske()));
    }

    private Mat neueMaske() {
        return Mat.zeros(180, 240, CvType.CV_8UC1);
    }

    private BallErkennung.Ball erkenne(Mat maske) {
        try {
            byte[] pixels = new byte[maske.rows() * maske.cols()];
            maske.get(0, 0, pixels);
            return BallErkennung.rundesterBall(pixels, maske.cols(), maske.rows());
        } finally {
            maske.release();
        }
    }
}

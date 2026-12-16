package com.hbrs;

import org.junit.BeforeClass;
import org.junit.Test;
import org.opencv.android.OpenCVLoader;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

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
        BildAnalyse.Ball ball = erkenne(maske);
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
    public void largestCircleIsSelected() {
        Mat maske = neueMaske();
        Imgproc.circle(maske, new Point(50, 60), 22, new Scalar(255), -1);
        Imgproc.circle(maske, new Point(170, 100), 35, new Scalar(255), -1);
        BildAnalyse.Ball ball = erkenne(maske);
        assertNotNull(ball);
        assertEquals(170, ball.mitteX, 0.1);
        assertEquals(100, ball.mitteY, 0.1);
        assertEquals(70, ball.durchmesser, 0.1);
    }

    @Test
    public void largeRectangleDoesNotHideSmallerBall() {
        Mat maske = neueMaske();
        Imgproc.rectangle(maske, new Point(5, 5), new Point(100, 120), new Scalar(255), -1);
        Imgproc.circle(maske, new Point(170, 100), 25, new Scalar(255), -1);
        BildAnalyse.Ball ball = erkenne(maske);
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

    private BildAnalyse.Ball erkenne(Mat maske) {
        try {
            byte[] pixels = new byte[maske.rows() * maske.cols()];
            maske.get(0, 0, pixels);
            return BildAnalyse.erkenneBall(pixels, maske.cols(), maske.rows());
        } finally {
            maske.release();
        }
    }
}

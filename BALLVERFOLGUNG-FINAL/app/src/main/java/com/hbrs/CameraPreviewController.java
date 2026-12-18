package com.hbrs;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class CameraPreviewController {
    private final ComponentActivity activity;
    private final BildAnalyse.BallListener ballListener;
    private final ImageView kamerabild;
    private final TextView statusText;
    private final Button erneutButton;
    private ProcessCameraProvider kamera;
    private ImageAnalysis analyse;
    private BildAnalyse bildAnalyse;
    private final ExecutorService bildArbeit = Executors.newSingleThreadExecutor();
    private boolean sichtbar;
    private int generation;

    CameraPreviewController(ComponentActivity activity, BildAnalyse.BallListener ballListener) {
        this.activity = activity;
        this.ballListener = ballListener;
        kamerabild = activity.findViewById(R.id.processed_image);
        statusText = activity.findViewById(R.id.camera_status);
        erneutButton = activity.findViewById(R.id.camera_retry);
    }

    void starten(BallErkennung farbe, boolean maske) {
        stoppen();
        sichtbar = true;
        int anlauf = ++generation;
        statusText.setText(R.string.camera_starting);
        erneutButton.setVisibility(View.GONE);

        ListenableFuture<ProcessCameraProvider> anfrage = ProcessCameraProvider.getInstance(activity);
        anfrage.addListener(() -> {
            if (anlauf != generation || !sichtbar || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            try {
                kamera = anfrage.get();
                analyseStarten(farbe, maske);
            } catch (Exception fehler) {
                stoppen();
                zeigeFehler(R.string.camera_unavailable);
            }
        }, ContextCompat.getMainExecutor(activity));
    }

    private void analyseStarten(BallErkennung farbe, boolean maske) {
        int drehung = kamerabild.getDisplay().getRotation();
        bildAnalyse = new BildAnalyse(activity, ballListener, farbe, maske);
        analyse = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(drehung)
                .setOutputImageRotationEnabled(true) // Pixel und Koordinaten stehen aufrecht.
                .build();
        analyse.setAnalyzer(bildArbeit, bildAnalyse);
        kamera.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, analyse);
        statusText.setText(R.string.camera_live);
    }

    void stoppen() {
        sichtbar = false;
        if (bildAnalyse != null) {
            bildAnalyse.stoppen();
            bildAnalyse = null;
        }
        if (analyse != null) {
            analyse.clearAnalyzer();
            analyse = null;
        }
        if (kamera != null) {
            kamera.unbindAll();
        }
    }

    void schliessen() {
        stoppen();
        bildArbeit.shutdown();
    }

    void zeigeFehler(int meldung) {
        statusText.setText(meldung);
        erneutButton.setVisibility(View.VISIBLE);
    }
}

package com.hbrs;

import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Kamera öffnen und Vorschau + Bildanalyse verbinden, wie in der Kursvorlage.
final class CameraPreviewController {
    private final ComponentActivity activity;
    private final PreviewView kamerabild;
    private final TextView statusText;
    private final Button erneutButton;
    private ProcessCameraProvider kamera;
    private ImageAnalysis analyse;
    private BildAnalyse bildAnalyse;
    private final ExecutorService bildArbeit = Executors.newSingleThreadExecutor();
    private boolean sichtbar;
    private boolean startet;

    CameraPreviewController(ComponentActivity activity) {
        this.activity = activity;
        kamerabild = activity.findViewById(R.id.camera_preview);
        statusText = activity.findViewById(R.id.camera_status);
        erneutButton = activity.findViewById(R.id.camera_retry);
    }

    void starten() {
        sichtbar = true;
        if (analyse != null || startet) {
            return;
        }
        statusText.setText(R.string.camera_starting);
        erneutButton.setVisibility(View.GONE);
        startet = true;

        // Die Kamera ist erst verfügbar, wenn Android mit dem Öffnen fertig ist.
        ListenableFuture<ProcessCameraProvider> anfrage = ProcessCameraProvider.getInstance(activity);
        anfrage.addListener(() -> {
            startet = false;
            if (!sichtbar || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            try {
                kamera = anfrage.get();
                bindPreview();
            } catch (Exception fehler) {
                stoppen();
                zeigeFehler(R.string.camera_unavailable);
            }
        }, ContextCompat.getMainExecutor(activity));
    }

    private void bindPreview() {
        int drehung = kamerabild.getDisplay().getRotation();
        Preview vorschau = new Preview.Builder().setTargetRotation(drehung).build();
        vorschau.setSurfaceProvider(kamerabild.getSurfaceProvider());

        bildAnalyse = new BildAnalyse(activity);
        analyse = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(drehung)
                .setOutputImageRotationEnabled(true) // Pixel und Koordinaten stehen aufrecht.
                .build();
        analyse.setAnalyzer(bildArbeit, bildAnalyse);
        kamera.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, vorschau, analyse);
        statusText.setText(R.string.camera_live);
    }

    void stoppen() {
        sichtbar = false;
        if (bildAnalyse != null) {
            bildAnalyse.stoppen();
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

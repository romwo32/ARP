package com.hbrs;

import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import com.google.common.util.concurrent.ListenableFuture;
import java.util.concurrent.Executor;

final class CameraXQuelle implements BildQuelle {
    private final ComponentActivity activity;
    private final Drehsensor sensor;
    private ProcessCameraProvider kamera;
    private ImageAnalysis aufnahme;
    private int generation;

    CameraXQuelle(ComponentActivity activity) {
        this.activity = activity;
        sensor = new Drehsensor(activity);
    }

    @Override public boolean brauchtKamerazugriff() { return true; }

    @Override public boolean verfuegbar() {
        // Der Emulator meldet FEATURE_CAMERA auch mit ausschließlich einer Frontkamera.
        CameraManager manager = activity.getSystemService(CameraManager.class);
        if (manager == null) return false;
        try {
            for (String id : manager.getCameraIdList()) {
                Integer seite = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (seite != null && seite == CameraCharacteristics.LENS_FACING_BACK) return true;
            }
            return false;
        } catch (CameraAccessException | SecurityException e) {
            // Bei unklarem Status die Berechtigungsabfrage und CameraX entscheiden lassen.
            return true;
        }
    }

    @Override public double richtung() { return sensor.richtung(); }
    @Override public void pausieren() { sensor.stoppen(); }
    @Override public void fortsetzen() { if (aufnahme != null) sensor.starten(); }

    @Override public void starten(Executor arbeit, ImageAnalysis.Analyzer analyse,
                                  Runnable bereit, Runnable fehler) {
        int anlauf = ++generation;
        ListenableFuture<ProcessCameraProvider> anfrage = ProcessCameraProvider.getInstance(activity);
        anfrage.addListener(() -> {
            if (anlauf != generation || activity.isFinishing() || activity.isDestroyed()) return;
            try {
                kamera = anfrage.get();
                View bild = activity.findViewById(R.id.processed_image);
                aufnahme = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setTargetRotation(bild.getDisplay().getRotation())
                        .setOutputImageRotationEnabled(true).build();
                aufnahme.setAnalyzer(arbeit, analyse);
                kamera.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, aufnahme);
                if (activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) sensor.starten();
                bereit.run();
            } catch (Exception e) {
                android.util.Log.e("CameraXQuelle", "Rückkamera nicht verfügbar", e);
                fehler.run();
            }
        }, ContextCompat.getMainExecutor(activity));
    }

    @Override public void stoppen() {
        generation++;
        sensor.stoppen();
        if (aufnahme != null) {
            aufnahme.clearAnalyzer();
            if (kamera != null) kamera.unbind(aufnahme);
            aufnahme = null;
        }
        kamera = null;
    }
}

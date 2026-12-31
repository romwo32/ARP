package com.hbrs;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

// Richtung der Rückkamera in der horizontalen Ebene. Nur Änderungen sind relevant.
final class Drehsensor implements SensorEventListener {
    private final SensorManager manager;
    private final float[] matrix = new float[9];
    private Sensor sensor;
    private double winkel = Double.NaN;
    private long messzeit = -1;

    Drehsensor(Context context) {
        manager = context.getSystemService(SensorManager.class);
    }

    void starten() {
        if (manager == null || sensor != null) return;
        // Der Game Rotation Vector braucht keinen Kompass neben den Motoren.
        if (!anmelden(Sensor.TYPE_GAME_ROTATION_VECTOR)) anmelden(Sensor.TYPE_ROTATION_VECTOR);
    }

    private boolean anmelden(int typ) {
        Sensor kandidat = manager.getDefaultSensor(typ);
        if (kandidat == null || !manager.registerListener(this, kandidat,
                SensorManager.SENSOR_DELAY_GAME)) return false;
        sensor = kandidat;
        return true;
    }

    void stoppen() {
        if (sensor != null) manager.unregisterListener(this);
        sensor = null;
        messzeit = -1;
        winkel = Double.NaN;
    }

    double richtung() {
        return BallFahrt.frisch(messzeit, SystemClock.elapsedRealtime()) ? winkel : Double.NaN;
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (sensor == null || event.sensor != sensor) return;
        if (sensor.getType() == Sensor.TYPE_ROTATION_VECTOR
                && event.accuracy <= SensorManager.SENSOR_STATUS_UNRELIABLE) {
            winkel = Double.NaN;
            return;
        }
        messzeit = event.timestamp / 1_000_000L;
        SensorManager.getRotationMatrixFromVector(matrix, event.values);
        // Die Rückkamera blickt entlang -Z, auch bei quer oder kopfüber montiertem Handy.
        // Bei fast senkrechtem Blick auf Boden/Decke ist die Richtung unbestimmt.
        double x = -matrix[2], y = -matrix[5];
        winkel = Math.hypot(x, y) >= 0.3 ? Math.atan2(x, y) : Double.NaN;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}

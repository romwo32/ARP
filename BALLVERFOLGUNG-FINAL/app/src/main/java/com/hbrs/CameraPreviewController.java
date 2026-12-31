package com.hbrs;

import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.ComponentActivity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class CameraPreviewController {
    private final ComponentActivity activity;
    private final BildAnalyse.BallListener ballListener;
    private final TextView statusText;
    private final Button erneutButton;
    private final ExecutorService bildArbeit = Executors.newSingleThreadExecutor();
    private BildAnalyse bildAnalyse;
    private BildQuelle quelle;

    CameraPreviewController(ComponentActivity activity, BildAnalyse.BallListener ballListener) {
        this.activity = activity;
        this.ballListener = ballListener;
        statusText = activity.findViewById(R.id.camera_status);
        erneutButton = activity.findViewById(R.id.camera_retry);
    }

    void starten(BildQuelle eingang, BallErkennung farbe, boolean maske) {
        stoppen();
        statusText.setText(R.string.camera_starting);
        fehlerAnsicht(false);
        quelle = eingang;
        try {
            bildAnalyse = new BildAnalyse(activity, ballListener, farbe, maske);
            quelle.starten(bildArbeit, bildAnalyse,
                    () -> statusText.setText(R.string.preview_help),
                    () -> zeigeFehler(R.string.camera_unavailable));
        } catch (RuntimeException fehler) {
            android.util.Log.e("Kamera", "Start fehlgeschlagen", fehler);
            zeigeFehler(R.string.camera_unavailable);
        }
    }

    void stoppen() {
        if (bildAnalyse != null) bildAnalyse.stoppen();
        if (quelle != null) quelle.stoppen();
        bildAnalyse = null;
        quelle = null;
    }

    void schliessen() {
        stoppen();
        bildArbeit.shutdown();
    }

    void zeigeFehler(int meldung) {
        stoppen();
        statusText.setText(meldung);
        fehlerAnsicht(true);
        if (meldung == R.string.camera_missing) erneutButton.setVisibility(View.GONE);
    }

    private void fehlerAnsicht(boolean fehler) {
        erneutButton.setVisibility(fehler ? View.VISIBLE : View.GONE);
        int sichtbar = fehler ? View.GONE : View.VISIBLE;
        activity.findViewById(R.id.camera_unavailable_icon).setVisibility(fehler ? View.VISIBLE : View.GONE);
        activity.findViewById(R.id.processed_image).setVisibility(sichtbar);
        activity.findViewById(R.id.detection_result).setVisibility(sichtbar);
        activity.findViewById(R.id.camera_options).setVisibility(sichtbar);
        if (fehler) {
            TextView titel = activity.findViewById(R.id.drive_state);
            titel.setText(R.string.nav_camera);
        }
    }
}

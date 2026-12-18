package com.hbrs;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

final class KameraEinstellungen {
    private final MainActivity2 app;
    private final SharedPreferences werte;
    BallErkennung farbe;
    boolean maske;

    KameraEinstellungen(MainActivity2 app) {
        this.app = app;
        werte = app.getSharedPreferences("kamera", Context.MODE_PRIVATE);
        BallErkennung standard = BallErkennung.STANDARD;
        farbe = new BallErkennung(werte.getInt("h", standard.rotGrad),
                werte.getInt("s", standard.saettigungProzent), werte.getInt("v", standard.helligkeit));
        maske = werte.getBoolean("maske", false);
        bildDrehen(werte.getBoolean("drehen", false));
    }

    private void bildDrehen(boolean drehen) {
        app.findViewById(R.id.processed_image).setRotation(drehen ? 180 : 0);
    }

    void oeffnen(Runnable neuStarten) {
        View dialog = app.getLayoutInflater().inflate(R.layout.camera_settings, null);
        CheckBox drehen = dialog.findViewById(R.id.upside_down);
        CheckBox grau = dialog.findViewById(R.id.show_mask);
        drehen.setChecked(werte.getBoolean("drehen", false));
        grau.setChecked(maske);
        EditText h = dialog.findViewById(R.id.hue);
        EditText s = dialog.findViewById(R.id.saturation);
        EditText v = dialog.findViewById(R.id.value);
        h.setText(String.valueOf(farbe.rotGrad));
        s.setText(String.valueOf(farbe.saettigungProzent));
        v.setText(String.valueOf(farbe.helligkeit));

        AlertDialog fenster = new AlertDialog.Builder(app)
                .setTitle(R.string.camera_settings)
                .setView(dialog)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.defaults, null)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        fenster.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(button -> {
            BallErkennung standard = BallErkennung.STANDARD;
            h.setText(String.valueOf(standard.rotGrad));
            s.setText(String.valueOf(standard.saettigungProzent));
            v.setText(String.valueOf(standard.helligkeit));
        });
        fenster.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            int grad = zahl(h, 1, 60);
            int prozent = zahl(s, 0, 99);
            int helligkeit = zahl(v, 0, 254);
            if (grad < 0 || prozent < 0 || helligkeit < 0) return;
            farbe = new BallErkennung(grad, prozent, helligkeit);
            maske = grau.isChecked();
            bildDrehen(drehen.isChecked());
            werte.edit().putInt("h", grad).putInt("s", prozent).putInt("v", helligkeit)
                    .putBoolean("drehen", drehen.isChecked()).putBoolean("maske", maske).apply();
            fenster.dismiss();
            neuStarten.run();
        });
    }

    private int zahl(EditText feld, int min, int max) {
        String text = feld.getText().toString();
        int wert = text.isEmpty() ? -1 : Integer.parseInt(text);
        if (wert >= min && wert <= max) return wert;
        feld.setError(min + " – " + max);
        return -1;
    }
}

package com.hbrs;

import android.content.Context;
import android.widget.CheckBox;

final class KameraEinstellungen {
    boolean maske;

    KameraEinstellungen(MainActivity2 app) {
        var werte = app.getSharedPreferences("kamera", Context.MODE_PRIVATE);
        CheckBox drehen = app.findViewById(R.id.upside_down);
        CheckBox rot = app.findViewById(R.id.show_mask);
        drehen.setChecked(werte.getBoolean("drehen", false));
        maske = werte.getBoolean("maske", false);
        rot.setChecked(maske);
        app.findViewById(R.id.processed_image).setRotation(drehen.isChecked() ? 180 : 0);
        drehen.setOnCheckedChangeListener((taste, aktiv) -> {
            app.findViewById(R.id.processed_image).setRotation(aktiv ? 180 : 0);
            werte.edit().putBoolean("drehen", aktiv).apply();
        });
        rot.setOnCheckedChangeListener((taste, aktiv) -> {
            maske = aktiv;
            werte.edit().putBoolean("maske", aktiv).apply();
        });
    }
}

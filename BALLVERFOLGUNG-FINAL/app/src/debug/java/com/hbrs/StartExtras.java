package com.hbrs;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

final class StartExtras {
    static void einrichten(MainActivity2 app) {
        View kamera = app.findViewById(R.id.open_camera);
        ViewGroup menue = (ViewGroup) kamera.getParent();
        Button start = new Button(app);
        start.setId(R.id.open_simulation);
        start.setText(R.string.open_simulation);
        start.setOnClickListener(v -> {
            if (app.roboterFrei()) {
                app.startActivity(new Intent(app, BallSimulation.class));
            } else {
                Toast.makeText(app, R.string.robot_busy, Toast.LENGTH_SHORT).show();
            }
        });
        menue.addView(start, menue.indexOfChild(kamera) + 1);
    }
}

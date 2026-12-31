package com.hbrs;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.core.view.OneShotPreDrawListener;

import com.hbrs.databinding.ActivityMain2Binding;

import java.util.ArrayList;
import java.util.List;

// Die Tour zeigt auf die echten Bedienelemente. Auch im hellen Ausschnitt
// nimmt die darüberliegende Fläche alle Berührungen entgegen.
final class AppTutorial extends FrameLayout {
    private static final class Schritt {
        final View ziel;
        final int titel, text;
        Schritt(View ziel, int titel, int text) {
            this.ziel = ziel;
            this.titel = titel;
            this.text = text;
        }
    }

    private final ActivityMain2Binding ui;
    private final Runnable einstellungen, startseite;
    private final List<Schritt> schritte = new ArrayList<>();
    private final RectF rahmen = new RectF();
    private final Path maske = new Path();
    private final Paint stift = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ScrollView karte;
    private final int rand, erstesSetup;
    private int index;
    private final OnBackPressedCallback zurueck = new OnBackPressedCallback(true) {
        @Override public void handleOnBackPressed() { beenden(); }
    };

    AppTutorial(MainActivity2 app, ActivityMain2Binding ui, Runnable einstellungen, Runnable startseite) {
        super(app);
        this.ui = ui;
        this.einstellungen = einstellungen;
        this.startseite = startseite;
        rand = Math.round(14 * getResources().getDisplayMetrics().density);
        schritte.add(new Schritt(ui.connect, R.string.connect, R.string.tour_connect));
        schritte.add(new Schritt(ui.openDrive, R.string.drive_real, R.string.tour_drive));
        schritte.add(new Schritt(ui.openCamera, R.string.camera_action_title, R.string.tour_track));
        if (ui.debugSlot.getChildCount() > 0) {
            schritte.add(new Schritt(ui.debugSlot, R.string.tour_simulation, R.string.tour_sim));
        }
        schritte.add(new Schritt(ui.openSettings, R.string.section_setup, R.string.tour_settings));
        erstesSetup = schritte.size();
        schritte.add(new Schritt(ui.speedSlider, R.string.speed_title, R.string.tour_speed));
        schritte.add(new Schritt(ui.imageOptions, R.string.camera_settings, R.string.tour_image));
        setWillNotDraw(false);
        setClickable(true);
        setFocusableInTouchMode(true);
        setElevation(rand);
        app.getLayoutInflater().inflate(R.layout.tutorial_card, this, true);
        karte = (ScrollView) getChildAt(0);
        findViewById(R.id.tour_end).setOnClickListener(v -> beenden());
        findViewById(R.id.tour_next).setOnClickListener(v -> {
            if (++index == schritte.size()) beenden();
            else anzeigen();
        });
        app.getOnBackPressedDispatcher().addCallback(app, zurueck);
    }

    void starten() {
        ui.contentContainer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        ui.bottomNav.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        ui.getRoot().addView(this, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        requestFocus();
        anzeigen();
    }

    private void beenden() {
        zurueck.remove();
        ui.getRoot().removeView(this);
        ui.contentContainer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        ui.bottomNav.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        startseite.run();
    }

    private void anzeigen() {
        if (index == erstesSetup) einstellungen.run();
        Schritt schritt = schritte.get(index);
        TextView fortschritt = findViewById(R.id.tour_progress);
        fortschritt.setText(getResources().getString(R.string.tour_progress, index + 1, schritte.size()));
        ((TextView) findViewById(R.id.tour_title)).setText(schritt.titel);
        ((TextView) findViewById(R.id.tour_text)).setText(schritt.text);
        ((TextView) findViewById(R.id.tour_next)).setText(
                index + 1 == schritte.size() ? R.string.tour_done : R.string.tour_next);
        karte.scrollTo(0, 0);
        OneShotPreDrawListener.add(this, () -> {
            View ziel = schritt.ziel;
            ziel.requestRectangleOnScreen(new Rect(0, -rand, ziel.getWidth(), ziel.getHeight() + rand), true);
            requestLayout();
            invalidate();
            karte.announceForAccessibility(fortschritt.getText() + ". "
                    + getResources().getString(schritt.titel) + ". " + getResources().getString(schritt.text));
        });
        requestLayout();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        View ziel = schritte.get(index).ziel;
        int[] ort = new int[2];
        getLocationInWindow(ort);
        int x = ort[0], y = ort[1];
        ziel.getLocationInWindow(ort);
        rahmen.set(ort[0] - x, ort[1] - y, ort[0] - x + ziel.getWidth(), ort[1] - y + ziel.getHeight());
        rahmen.inset(-rand / 3f, -rand / 3f);

        int oben = Math.round(rahmen.top) - rand;
        int unten = Math.round(rahmen.bottom) + rand;
        boolean darunter = getHeight() - unten >= oben;
        int platz = darunter ? getHeight() - unten - rand : oben - rand;
        if (platz < 7 * rand) {
            // Im Querformat die Hilfe am Rand platzieren und scrollbar lassen.
            platz = getHeight() / 2;
            oben = rand + platz;
            unten = getHeight() - rand - platz;
        }
        int breite = Math.min(getWidth() - 2 * rand, 32 * rand);
        karte.measure(MeasureSpec.makeMeasureSpec(breite, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(platz, MeasureSpec.AT_MOST));
        int links = (getWidth() - breite) / 2;
        int start = darunter ? unten : oben - karte.getMeasuredHeight();
        karte.layout(links, start, links + breite, start + karte.getMeasuredHeight());
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        maske.rewind();
        maske.setFillType(Path.FillType.EVEN_ODD);
        maske.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        maske.addRoundRect(rahmen, rand, rand, Path.Direction.CW);
        stift.setStyle(Paint.Style.FILL);
        stift.setColor(0xBC08131F);
        canvas.drawPath(maske, stift);
        stift.setStyle(Paint.Style.STROKE);
        stift.setStrokeWidth(rand / 5f);
        stift.setColor(0xFF8BF2C4);
        canvas.drawRoundRect(rahmen, rand, rand, stift);
    }
}

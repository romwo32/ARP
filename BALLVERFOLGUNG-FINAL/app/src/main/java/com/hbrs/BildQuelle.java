package com.hbrs;

import androidx.camera.core.ImageAnalysis;
import java.util.concurrent.Executor;

// Beide Quellen liefern ImageProxy an denselben Analyzer. Die Blickrichtung
// gehört zur Kamera und wird ausschließlich zur Begrenzung der Suche benutzt.
interface BildQuelle {
    boolean brauchtKamerazugriff();
    default boolean verfuegbar() { return true; }
    void starten(Executor arbeit, ImageAnalysis.Analyzer analyse, Runnable bereit, Runnable fehler);
    void stoppen();
    double richtung();
    default void pausieren() {}
    default void fortsetzen() {}
}

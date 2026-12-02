# ARP – Fernsteuerung mit Kamera

Diese Version verbindet die einfache Fahrsteuerung mit Kamerabild und Roterkennung nach der Kursvorlage.

## Öffnen und starten

1. In Android Studio diesen Ordner mit `settings.gradle` öffnen: `Fernsteuerung-Einfach`.
2. Gradle synchronisieren. Benötigt werden JDK 21 und Android SDK 36.
3. Handy per USB anschließen, USB-Debugging erlauben und **app** starten.
4. Auf dem Handy **Roboter 4 Tasten** öffnen. Die ältere `MainActivity` bleibt zusätzlich vorhanden.

## Fahren

Den Roboter zuerst in den Bluetooth-Einstellungen koppeln, dann in der App **Verbinden** wählen.

- **Vorwärts, Rückwärts, Links, Rechts:** gedrückt halten zum Fahren, loslassen zum Stoppen.
- **Geschwindigkeit:** 0 = rückwärts, 50 = Stopp, 100 = vorwärts.
- **Lenkung:** 0 = links, 50 = geradeaus, 100 = rechts.
- Die Regler wirken sofort und behalten beim Loslassen ihren Wert.
- Geschwindigkeit 50 stoppt beide Motoren bei jeder Lenkstellung.
- Die Richtungstasten übernehmen beim Drücken und setzen die Regler zurück.
- Links und Rechts drehen auf der Stelle. Mit den Reglern wird zum Lenken eine Kette langsamer.
- Fokusverlust, Verlassen der App oder erkannter Verbindungsverlust beenden die Fahrt.

M1 ist die linke Kette, M4 die rechte. `DRIVE_SPEED = 5100` und die bisherigen Motorvorzeichen bleiben erhalten. Nach einem Funkabbruch kann die App keinen Stopp mehr zuverlässig übertragen; das Verhalten des Boards muss am Roboter geprüft werden.

## Kamera

**Kamera öffnen** zeigt oben das normale Kamerabild und unten das bearbeitete Bild. Dafür ist keine Bluetooth-Verbindung nötig. Beim ersten Öffnen fragt Android nach der Kamera-Berechtigung.

Vor dem Wechsel stoppt die App die Fahrt und setzt beide Regler auf 50. **Zurück zur Steuerung** oder die Android-Zurück-Taste beendet die Vorschau. Die Fahrt startet danach nicht von selbst.

Bei verweigerter Berechtigung oder Kamerafehler erscheint eine Meldung mit **Erneut versuchen**. Falls Android nicht erneut fragt, die Kamera-Berechtigung in den App-Einstellungen erlauben. CameraX pausiert das Kamerabild im Hintergrund.

Rote Pixel bleiben farbig. Alle anderen Pixel werden grau. Ein gelber Kreis mit einem Kreuz markiert die Mitte und die aus der Fläche geschätzte Größe. Unter dem Bild stehen die Anzahl roter Pixel, X, Y und der Radius in Pixeln. Wird kein Rot gefunden, verschwindet die Markierung.

Das ist Farberkennung für **ein rotes Objekt**, keine Erkennung der Ballform und kein ML-Modell. Mehrere rote Gegenstände werden zusammengezählt. Die Erkennung löst keine Fahrbefehle aus.

## Roterkennung verstehen

Lies zuerst `BildAnalyse.erkenneRot`. Dort steht die gesamte Rechnung aus dem Skript:

1. `Bitmap.getPixels()` kopiert das Bild in ein Array. Der Pixel bei (x, y) steht an `y * breite + x`.
2. Aus jedem Pixel werden R, G und B gelesen. R muss größer als G und B sein.
3. Mit `min = Math.min(g, b)` und `unterschied = r - min` werden die drei Bedingungen geprüft:
   - `r > V_LIMIT`
   - `unterschied > S_LIMIT * r`
   - `(H_DELTA / 60f) * unterschied > Math.abs(g - b)`
4. Bei Rot werden Anzahl, x und y aufsummiert. Andere Pixel bekommen den Grauwert `255 - (r + g + b) / 8`.
5. Mitte = Koordinatensumme / Anzahl. Radius = `sqrt(Anzahl / PI)`.
6. `X = 2 * mitteX / breite - 1` und `Y = -2 * mitteY / hoehe + 1`. Links ist X negativ, rechts positiv. Oben ist Y positiv, unten negativ.

Bei 0 roten Pixeln wird nicht dividiert und kein Kreis gezeichnet. Der Radius beschreibt die Fläche aller roten Pixel; er ist keine Entfernung in Zentimetern.

Oben in `BildAnalyse.java` stehen die Startwerte: **H_DELTA = 20 Grad**, **S_LIMIT = 0,5**, **V_LIMIT = 50** (bei RGB 0–255). Diese Werte müssen eventuell an eure Beleuchtung angepasst werden.

`analyze` holt das Kamerabild, ruft die Rechnung auf, schreibt die Pixel mit `setPixels` zurück und zeichnet den Kreis mit `Canvas.drawCircle`. CameraX dreht das Bild vorher aufrecht. Die Analyse läuft im Hintergrund; nur die fertige Anzeige wechselt auf den UI-Thread. `imageProxy.close()` gibt jedes Kamerabild auch bei einem Fehler wieder frei.

Die normale Vorschau bleibt zum Vergleichen erhalten, bis die Erkennung auf dem Handy geprüft ist.

## Den Code lesen

| Datei / Methode | Aufgabe |
| --- | --- |
| `MainActivity2.java` | Bedienung, Bluetooth und Fahrbefehle. |
| `onClick` | Verbinden oder Kamera öffnen/schließen. |
| `onTouch` | Gedrückte Fahrbuttons und Loslassen behandeln. |
| `onProgressChanged` | Auf Regleränderungen reagieren. |
| `vorwaerts`, `rueckwaerts`, `linksDrehen`, `rechtsDrehen` | Jeweils eine Fahrtrichtung setzen. |
| `mitReglernFahren` | Werte für beide Ketten berechnen. |
| `motoren` | Die Werte an die ORB-Bibliothek übergeben. |
| `fahrWiederholung` | Etwa alle 100 ms den aktiven Fahrbefehl erneuern. |
| `anhalten` | Wiederholung beenden und Fahrt zurücksetzen. |
| `kameraOeffnen`, `kameraStarten`, `kameraSchliessen` | Bildschirm wechseln und Berechtigung prüfen. |
| `CameraPreviewController.java` | Rückkamera öffnen, Livebild anzeigen und Kamera freigeben. |
| `BildAnalyse.java` | Bild einlesen, rote Pixel finden und Ergebnis zeichnen. |
| `activity_main2.xml` | Vier Tasten und zwei Regler. |
| `camera_preview.xml` | Kameraansicht. |
| `ORB/` | Verbindung und Motorprotokoll aus dem Kursmaterial. |

Es gibt keine zusätzliche RobotController-Schicht. Die Fahrfunktionen stehen weiterhin direkt in der Activity. Die Kamera hat eine eigene Klasse, weil sie eine andere Aufgabe erfüllt.

## Die Rechnung

`(Reglerwert - 50) / 50f` ergibt einen Faktor von −1 bis +1.

- Rechtskurve: links = Tempo, rechts = Tempo × (1 − Lenkung).
- Linkskurve: links = Tempo × (1 + Lenkung), rechts = Tempo.

Beide Werte werden mit `DRIVE_SPEED` multipliziert. Beispiel: Geschwindigkeit 80 und Lenkung 75 ergeben links 60 Prozent und rechts 30 Prozent. Bei voller Lenkung steht die innere Kette. Im Stand führt der Lenkregler allein zu keiner Bewegung.

## Prüfen

Stand 2. Dezember 2026: Alle 9 Pixeltests bestanden, APK gebaut und Android-Testklassen kompiliert. Android Lint: 0 Fehler und 17 Warnungen im Offline-Lauf. Die Bildverarbeitung wurde mit künstlichen Bildern getestet; ein Live-Kameratest und ein Fahrtest am Gerät stehen noch aus.

Die Rechnung lässt sich mit künstlichen Bildern direkt auf dem Rechner prüfen. Dafür ist kein Emulator nötig. `BildAnalyseTest` prüft Farbgrenzen, Mittelwert, Radius, Koordinaten, Graubild, große Bilder und den Fall ohne Rot. Zusätzlich wird die Multiplikationsregel mit den ursprünglichen HSV-Formeln verglichen.

Im Terminal dieses Projektordners:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestJavaWithJavac :app:lintDebug
```

Die APK liegt anschließend in `app/build/outputs/apk/debug/app-debug.apk`.

Die Tests in `MainActivity2TouchTest` prüfen Halten, Loslassen, Reglerwerte und Unterbrechungen mit simulierter Bluetooth-Verbindung. Zwei zusätzliche Tests prüfen, dass der Wechsel zur Kamera sowohl eine Reglerfahrt als auch einen gehaltenen Fahrbutton beendet und die Rückkehr keine Fahrt startet. Die Tests benötigen ein Android-Gerät; das bloße Kompilieren führt sie nicht aus.

`DriveTouchTest` gehört zum alten Stand und verwendet dortige feste Motorwerte.

Für den Test am Handy:

1. Kamera ohne verbundenen Roboter öffnen und Berechtigung erlauben. Einen roten Ball vor einen möglichst nicht roten Hintergrund halten. Unten muss Rot farbig bleiben; Kreis und Kreuz müssen am Ball liegen.
2. Kamera schließen und erneut öffnen. Auch die Android-Zurück-Taste prüfen.
3. Kamera-Berechtigung in den App-Einstellungen verweigern; die Fahrsteuerung muss weiterhin nutzbar sein.
4. Jede Fahrtrichtung halten und loslassen; Regler einschließlich Geschwindigkeit 50 prüfen.
5. Während einer Reglerfahrt die Kamera öffnen: Die Motoren müssen stoppen. Nach dem Zurückwechseln müssen beide Regler bei 50 bleiben.
6. App in den Hintergrund schicken und wieder öffnen: keine selbstständige Fahrt.
7. Ball nach links, rechts, oben und unten bewegen: X und Y müssen die passenden Vorzeichen haben. Ball entfernen: „Kein Rot erkannt“, kein alter Kreis.
8. Handy hochkant und quer halten: bearbeitetes Bild und Koordinaten müssen aufrecht bleiben. Kamera mehrfach öffnen und schließen; es darf kein altes Ergebnis nachgeladen werden.

Die Motorberechnung und Motorzuordnung wurden unverändert aus `Fernsteuerung-Einfach` übernommen. Ein neuer Fahr- oder Kameratest am echten Gerät wurde bei der Zusammenführung nicht ausgeführt.

Grundlage sind die Kursblätter „Camera feature integration“ und „Image processing“ sowie die [CameraX-Dokumentation](https://developer.android.com/media/camera/camerax/analyze).

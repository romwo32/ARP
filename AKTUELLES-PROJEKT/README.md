# ARP – Fernsteuerung mit Kamera

Diese Version verbindet die einfache Fahrsteuerung mit Kamerabild und Roterkennung nach der Kursvorlage und anschließender Konturprüfung mit OpenCV.

## Öffnen und starten

1. In Android Studio diesen Ordner mit `settings.gradle` öffnen: `AKTUELLES-PROJEKT`.
2. Gradle synchronisieren. Benötigt werden JDK 21 und Android SDK 36.
3. Handy per USB anschließen, USB-Debugging erlauben und **app** starten.
4. Auf dem Handy **Roboter 4 Tasten** öffnen. Die ältere `MainActivity` bleibt zusätzlich vorhanden.

## Fahren

Den Roboter zuerst in den Bluetooth-Einstellungen koppeln, dann in der App **Verbinden** wählen.

- **Joystick:** gedrückt halten und ziehen. Oben fährt vorwärts, unten rückwärts, links/rechts lenkt.
- Je weiter der Punkt von der Mitte weg ist, desto größer ist der Fahrbefehl.
- Die kleine Fläche in der Mitte ist eine Ruhezone: beide Motoren stehen.
- **Loslassen stoppt sofort** und setzt den Punkt in die Mitte.
- Seitlich auf Höhe der Mitte drehen die Ketten gegeneinander: Der Roboter dreht auf der Stelle.
- **Vorwärts, Rückwärts, Links, Rechts:** Die vier Tasten bleiben zusätzlich erhalten. Halten fährt, Loslassen stoppt.
- Ein zweiter Finger, Touch-Abbruch, Fokusverlust, Verlassen der App oder erkannter Verbindungsverlust beendet die Fahrt. Danach ist eine neue Berührung nötig.

Die Geschwindigkeits- und Lenkregler sind entfernt. Alle Fahrbefehle werden während des Haltens etwa alle 100 ms erneuert, auch wenn der Finger stillliegt.

M1 ist die linke Kette, M4 die rechte. Die lokal eingestellte Grenze **`DRIVE_SPEED = 1000`** gilt für Joystick und Tasten. Nach einem Funkabbruch kann die App keinen Stopp mehr zuverlässig übertragen; das Verhalten des Boards muss am Roboter geprüft werden.

## Kamera

**Kamera öffnen** zeigt oben das normale Kamerabild und unten das bearbeitete Bild. Dafür ist keine Bluetooth-Verbindung nötig. Beim ersten Öffnen fragt Android nach der Kamera-Berechtigung.

Vor dem Wechsel stoppt die App die Fahrt und setzt den Joystick in die Mitte. **Zurück zur Steuerung** oder die Android-Zurück-Taste beendet die Vorschau. Die Fahrt startet danach nicht von selbst.

Bei verweigerter Berechtigung oder Kamerafehler erscheint eine Meldung mit **Erneut versuchen**. Falls Android nicht erneut fragt, die Kamera-Berechtigung in den App-Einstellungen erlauben. CameraX pausiert das Kamerabild im Hintergrund.

Rote Pixel bleiben farbig. Alle anderen Pixel werden grau. Ein gelber Kreis mit einem Kreuz markiert den größten passenden Ballkandidaten im bearbeiteten Kamerabild. Unter dem Bild stehen die gesamte Anzahl roter Pixel sowie X, Y und der Durchmesser dieses Balls in Pixeln. Wird kein passender Ball gefunden, verschwindet die Markierung.

Die Farbprüfung ist unverändert. OpenCV prüft anschließend jede äußere Kontur auf Größe und Kreisförmigkeit. Es wird nur der größte passende Kandidat markiert; eine rote kreisförmige Scheibe kann ebenfalls passen. Die Erkennung allein bewegt den Roboter nicht. Erst der eingeschaltete Modus **Am Ball ausrichten** darf langsam links/rechts drehen.

## Am Ball ausrichten

1. Roboter verbinden und die Kamera öffnen.
2. Sobald das erste Bild ausgewertet wurde, wird bei bestehender Bluetooth-Verbindung der Schalter **Am Ball ausrichten** freigegeben.
3. Schalter einschalten. Erst das nächste Analyseergebnis darf eine Drehung auslösen.
4. Ball links: langsam links drehen. Ball rechts: langsam rechts drehen. Im Bereich **X = -0,1 bis +0,1** stehen beide Motoren.
5. Ohne Ball stehen beide Motoren. Solange der Schalter eingeschaltet bleibt, kann ein neu erkannter Ball wieder ausgerichtet werden.
6. Schalter ausschalten oder Kamera schließen beendet die Ausrichtung. Nach Fokusverlust, Verlassen der App oder erkanntem Verbindungsverlust muss der Modus neu eingeschaltet werden.

Vorwärts- und Rückwärtsfahren sind in diesem Modus nicht vorgesehen. `DREH_SPEED = 200` und `MITTE_TOLERANZ = 0.1f` stehen oben in `MainActivity2.java`. Die Drehrichtung und ein passendes langsames Tempo müssen am Roboter geprüft werden.

Die Umsetzung bleibt einfach: `BildAnalyse` meldet nach jedem angezeigten Ergebnis über `BallListener`, ob ein Ball gefunden wurde, und seine normalisierte X-Position. `CameraPreviewController` reicht diesen Rückruf an `MainActivity2.ballAusrichten` weiter. Dort entscheidet eine `if/else`-Abfrage zwischen links, rechts und Stopp. Es gibt keine wartende `while`-Schleife.

Bleibt ein neues Analyseergebnis **500 ms** aus, stoppt ein Timer die Motoren und schaltet den Modus aus. Ein später eintreffendes Ergebnis startet ihn nicht von selbst. Während der Ausrichtung bleibt der Bildschirm an.

## Roterkennung verstehen

Lies zuerst `BildAnalyse.erkenneRot`. Dort steht die gesamte Rechnung aus dem Skript:

1. `Bitmap.getPixels()` kopiert das Bild in ein Array. Der Pixel bei (x, y) steht an `y * breite + x`.
2. Aus jedem Pixel werden R, G und B gelesen. Nur wenn R größer als G und B ist, wird weitergerechnet. Dadurch gibt es keine Division durch null.
3. Die HSV-Werte für diesen roten Farbbereich werden direkt berechnet:
   - H: `farbton = 60.0 * (g - b) / (r - Math.min(g, b))`. Rot liegt bei 0 Grad; negative und positive Werte beschreiben die beiden Seiten von Rot.
   - S: `saettigung = (double) (r - Math.min(g, b)) / r`. 0 ist grau, 1 ist volle Farbsättigung.
   - V: `helligkeit = r`, hier auf der RGB-Skala von 0 bis 255.
   - Ein Pixel gilt als rot, wenn `Math.abs(farbton) < H_DELTA`, `saettigung > S_LIMIT` und `helligkeit > V_LIMIT` gelten.
4. Bei Rot werden Anzahl, x und y aufsummiert. Andere Pixel bekommen den Grauwert `255 - (r + g + b) / 8`.
5. Mitte = Koordinatensumme / Anzahl. Radius = `sqrt(Anzahl / PI)`.
6. `X = 2 * mitteX / breite - 1` und `Y = -2 * mitteY / hoehe + 1`. Links ist X negativ, rechts positiv. Oben ist Y positiv, unten negativ.

Bei 0 roten Pixeln wird nicht dividiert. Diese bisherigen Farbwerte bleiben intern erhalten. Die Ballmarkierung verwendet jetzt den Umkreis einer einzelnen passenden Kontur, statt die Fläche aller roten Pixel zu einem Kreis zusammenzufassen.

Oben in `BildAnalyse.java` stehen die Startwerte: **H_DELTA = 20 Grad**, **S_LIMIT = 0,5**, **V_LIMIT = 50** (bei RGB 0–255). Diese Werte müssen eventuell an eure Beleuchtung angepasst werden.

`analyze` holt das Kamerabild, ruft die Rechnung auf, schreibt die Pixel mit `setPixels` zurück und zeichnet den Kreis mit `Canvas.drawCircle`. CameraX dreht das Bild vorher aufrecht. Die Analyse läuft im Hintergrund; nur die fertige Anzeige wechselt auf den UI-Thread. `imageProxy.close()` gibt jedes Kamerabild auch bei einem Fehler wieder frei.

Die normale Vorschau bleibt zum Vergleichen erhalten, bis die Erkennung auf dem Handy geprüft ist.

## Ballerkennung verstehen

`erkenneRot` schreibt zusätzlich eine Binärmaske: bereits akzeptierte rote Pixel sind 255, alle anderen 0. Die Farbformeln und die drei HSV-Grenzwerte bleiben unverändert.

`BildAnalyse.erkenneBall` verarbeitet nur diese Maske:

1. `findContours(..., RETR_EXTERNAL, CHAIN_APPROX_SIMPLE)` findet getrennte äußere Konturen.
2. `contourArea` liefert die Fläche, `arcLength(..., true)` den geschlossenen Umfang.
3. `4 * Math.PI * flaeche / (umfang * umfang)` berechnet die Kreisförmigkeit. Akzeptiert werden Werte **über 0,85** und Flächen **ab 200 Pixel²**. Linien und kleine Flecken fallen heraus.
4. Bei mehreren passenden Konturen wird die mit der größten Fläche ausgewählt.
5. `minEnclosingCircle` liefert Mittelpunkt und Radius. Der Durchmesser ist `2 * radius`.
6. Kreis und Kreuz werden nur für diesen Kandidaten gezeichnet. Ohne Treffer gibt es keine Markierung und keine alten Ballkoordinaten.

`KREIS_LIMIT` und `MIN_BALL_FLAECHE` sind die beiden Formgrenzen. Es gibt keine zusätzliche Farbfilterung, Glättung oder Morphologie. Die Formprüfung beweist nicht, dass der Gegenstand eine Kugel ist.

OpenCV wird als einzige neue direkte Abhängigkeit mit `org.opencv:opencv:4.13.0` eingebunden und beim Öffnen der Bildanalyse mit `OpenCVLoader.initLocal()` geladen. Gradle lädt es beim Synchronisieren aus Maven Central. Die OpenCV-Matrizen werden nach jedem Kamerabild freigegeben.

## Den Code lesen

| Datei / Methode | Aufgabe |
| --- | --- |
| `MainActivity2.java` | Bedienung, Bluetooth, Fahrbefehle und die einfache Ballausrichtung. |
| `onClick` | Verbinden oder Kamera öffnen/schließen. |
| `onTouch` | Drücken, Ziehen und Loslassen bei Joystick und Tasten behandeln. |
| `vorwaerts`, `rueckwaerts`, `linksDrehen`, `rechtsDrehen` | Jeweils eine Fahrtrichtung setzen. |
| `updatePad` | Berührungsposition in X/Y umrechnen und den Fahrbefehl aktualisieren. |
| `DriveMixer.java` | Ruhezone, linke/rechte Kette und gemeinsame Geschwindigkeitsbegrenzung berechnen. |
| `DrivePadView.java` | Hintergrund, Achsen und Punkt des Joysticks zeichnen. |
| `motoren` | Die Werte an die ORB-Bibliothek übergeben. |
| `fahrWiederholung` | Etwa alle 100 ms den aktiven Fahrbefehl erneuern. |
| `anhalten` | Wiederholung und Ballausrichtung beenden, Motoren stoppen und Fahrt zurücksetzen. |
| `ballAusrichten` | Aus der X-Position links/rechts drehen oder stoppen. |
| `kameraOeffnen`, `kameraStarten`, `kameraSchliessen` | Bildschirm wechseln und Berechtigung prüfen. |
| `CameraPreviewController.java` | Rückkamera öffnen, Livebild anzeigen und Kamera freigeben. |
| `BildAnalyse.java` | Bestehende Farbprüfung, Konturen prüfen und den größten Ballkandidaten markieren. |
| `activity_main2.xml` | Joystick und vier Richtungstasten. |
| `camera_preview.xml` | Kameraansicht. |
| `ORB/` | Verbindung und Motorprotokoll aus dem Kursmaterial. |

Es gibt keine zusätzliche RobotController-Schicht. Die Fahrfunktionen stehen weiterhin direkt in der Activity. Die Kamera hat eine eigene Klasse, weil sie eine andere Aufgabe erfüllt.

## Die Joystick-Rechnung

`updatePad` rechnet die Berührungsposition um:

```java
x = 2 * touchX / width - 1;
y = 1 - 2 * touchY / height;
```

Die Mitte ist (0, 0), oben ist y = +1, rechts ist x = +1. Vor dem Teilen wird geprüft, ob Breite und Höhe größer als null sind.

`DriveMixer.axis` begrenzt auf −1 bis +1. Bis einschließlich 0,08 gilt die Ruhezone. Außerhalb wird `(Betrag - 0.08) / 0.92` gerechnet und das Vorzeichen wieder eingesetzt. Aus 0,54 wird beispielsweise 0,5.

`DriveMixer.mix` mischt beide Achsen:

```java
left = forward + turn;
right = forward - turn;
scale = max(1, abs(left), abs(right));
```

Beide Werte werden durch denselben `scale` geteilt und mit `DRIVE_SPEED` multipliziert. So bleibt ihr Verhältnis erhalten und keine Kette überschreitet die eingestellte Grenze.

Beispiel: Nach der Ruhezone ergeben vorwärts 0,6 und drehen 0,2 links 800 und rechts 400. `motoren` berücksichtigt die Montage: **M1 = −800, M4 = +400**.

Bei Rechtsdrehung wird die linke Kette schneller als die rechte. Die Drehvorgabe gilt auch beim Rückwärtsfahren. Anders als bei der früheren Reglersteuerung dürfen die Ketten gegeneinander laufen.

`DrivePadView` zeichnet nur. Die Activity verarbeitet die Berührung. Beim Ziehen verhindert sie, dass die ScrollView den Joystick übernimmt. Jeder neue Bewegungswert entfernt den bisher geplanten Timer-Aufruf und plant genau eine neue Wiederholung. Beim Loslassen wird diese gelöscht und ein Stoppbefehl gesetzt.

## Prüfen

`MainActivity2TouchTest` prüft zusätzlich die Ausrichtung mit simuliertem Bluetooth: Drehrichtungen, Mittelbereich, Ballverlust, Ausschalten, Kamera schließen, Pause, Fokusverlust, Verbindungsverlust, fehlende Bilder, manuelle Übernahme und den Rückruf der Bildanalyse.

Die Formtests stehen in `BallErkennungTest` und benötigen Android mit der nativen OpenCV-Bibliothek. Sie prüfen Kreisposition und Durchmesser, Rechtecke, Linien, kleine Flecken, Auswahl des größten passenden Kreises und das Entfernen alter Treffer. Die lokale Farbprüfung enthält zusätzlich einen Test für die unveränderte Auswahl in der Binärmaske.

Nur die neuen OpenCV-Tests auf einem angeschlossenen Gerät ausführen:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.hbrs.BallErkennungTest
```


Stand 16. Dezember 2026: Android-Build und lokale Tests erfolgreich, einschließlich aller 10 Farbtests. Alle 41 Android-Tests auf einem Emulator bestanden: 6 OpenCV-Formtests und 35 Steuerungs-/Rückruftests mit simuliertem Bluetooth ([Prüflauf](https://github.com/romwo32/ARP/actions/runs/49836617898)). Darin sind 12 neue Tests für Ausrichtung, Stoppfälle und Bildrückruf enthalten. Ein Live-Kameratest und ein Fahrtest am verwendeten Handy mit Roboter stehen weiterhin aus.

Die Rechnungen lassen sich direkt auf dem Rechner prüfen. Dafür ist kein Emulator nötig. `BildAnalyseTest` prüft Farbgrenzen, Mittelwert, Radius, Koordinaten, Graubild, große Bilder und den Fall ohne Rot. Zusätzlich wird die Erkennung mit einer unabhängigen HSV-Berechnung verglichen. `DriveMixerTest` prüft Ruhezone, Richtungen, Ecken, Rückwärtsfahrt, Verhältnis und Geschwindigkeitsgrenze.

Im Terminal dieses Projektordners:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestJavaWithJavac :app:lintDebug
```

Die APK liegt anschließend in `app/build/outputs/apk/debug/app-debug.apk`.

Die Tests in `MainActivity2TouchTest` prüfen Halten, Loslassen, Ziehen ohne Scrollen, Motorzuordnung, Ruhezone, Zweifinger-Abbruch und Unterbrechungen mit simulierter Bluetooth-Verbindung. Die Kameratests prüfen, dass der Wechsel sowohl eine Joystickfahrt als auch einen gehaltenen Fahrbutton beendet und die Rückkehr keine Fahrt startet. Die Ausrichtungstests prüfen zusätzlich die beschriebenen Dreh- und Stoppfälle. Die Tests benötigen ein Android-Gerät; das bloße Kompilieren führt sie nicht aus.

`DriveTouchTest` gehört zum alten Stand und verwendet dortige feste Motorwerte.

Für den Test am Handy:

1. Kamera ohne verbundenen Roboter öffnen und Berechtigung erlauben. Einen roten Ball vor einen möglichst nicht roten Hintergrund halten. Unten muss Rot farbig bleiben; Kreis und Kreuz müssen am Ball liegen.
2. Kamera schließen und erneut öffnen. Auch die Android-Zurück-Taste prüfen.
3. Kamera-Berechtigung in den App-Einstellungen verweigern; die Fahrsteuerung muss weiterhin nutzbar sein.
4. Joystick zehn Sekunden oben still halten: Der Roboter muss weiterfahren. Loslassen: Stopp. Auch Rückwärtsfahrt, seitliches Drehen und die vier Tasten prüfen.
5. Im Joystick ziehen: Die Seite darf dabei nicht scrollen. Einen zweiten Finger aufsetzen: Stopp. Kamera öffnen und wieder schließen: Der Joystick muss in der Mitte stehen.
6. App in den Hintergrund schicken und wieder öffnen: keine selbstständige Fahrt. Das auch bei eingeschalteter Ballausrichtung prüfen.
7. Ball nach links, rechts, oben und unten bewegen: X und Y müssen die passenden Vorzeichen haben. Ball entfernen: „Kein Rot erkannt“, kein alter Kreis.
8. Handy hochkant und quer halten: bearbeitetes Bild und Koordinaten müssen aufrecht bleiben. Kamera mehrfach öffnen und schließen; es darf kein altes Ergebnis nachgeladen werden.

Die Motorzuordnung und Fahrbuttons bleiben erhalten. Die Joystickmischung ersetzt die Reglerberechnung. Ein neuer Fahr- oder Kameratest am echten Gerät wurde nicht ausgeführt.

Grundlage sind die Kursblätter „Camera feature integration“ und „Image processing“ sowie die [CameraX-Dokumentation](https://developer.android.com/media/camera/camerax/analyze).

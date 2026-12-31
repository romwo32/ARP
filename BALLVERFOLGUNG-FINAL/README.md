# ARP · Ballverfolgung

Diese Version lässt einen Kettenroboter einem roten Ball folgen. Die Rückkamera des Handys liefert das Bild. Das Handy entscheidet, wie schnell die linke und die rechte Kette laufen sollen, und sendet die Werte per Bluetooth an das Open Robotic Board (ORB).

Die App heißt **ARP Ballverfolgung**. Startpunkt für alle Betriebsarten ist `MainActivity2`. [Entscheidungen, Datenfluss und Nachweise](BALLSIMULATION.md)

**Tutorial starten** zeigt dir direkt auf der Startseite die wichtigsten Funktionen und führt dich zu Fahrtempo und Kameraoptionen. Du kannst die Tour jederzeit beenden.

**Ohne Roboter testen** · Im Debug-Build gibt es auf der Startseite den Bereich **Simulation**. Für den Joystick wähle **Steuerung simulieren**, für die Kamera im Testfeld [Ballverfolgung simulieren](#ballverfolgung-simulieren). Bei verbundenem echten Roboter zuerst **Roboter trennen** wählen.

## In Android Studio starten

1. In Android Studio das bestehende Projekt verwenden. Der App-Code liegt in **BALLVERFOLGUNG-FINAL/app**.
2. Gradle synchronisieren. Getestet wurde der Build mit JDK 21 und Android SDK 36. Gradle lädt CameraX und OpenCV 4.13.0.
3. Das Handy als Gerät auswählen und **app ▶** starten. Mit drahtlosem Debugging oder der fertig gebauten APK geht das auch ohne USB-Kabel.
4. Zum manuellen Installieren die Datei `app/build/outputs/apk/debug/app-debug.apk` nach dem Build auf das Handy übertragen und öffnen.

## Steuerung und Tempo

**Roboter steuern** öffnet die manuelle Steuerung des verbundenen ORB. Unter **Steuerung simulieren** bewegst du mit demselben Joystick und denselben Tasten das Fahrzeug im Testfeld. Die Draufsicht zeigt den Weg. Loslassen stoppt die Ketten. **Zurück** beendet die Simulation und trennt das virtuelle Board.

Unter **Roboter-Einstellungen → Fahrtempo** stellst du den Faktor in Zehntelschritten von 0,5× bis 1,5× ein. Der Standard ist 1,0×. Der Faktor gilt auch für Kurven, Suchdrehung und Ballverfolgung. Änderungen werden sofort gespeichert. Auch ein erhöhtes Tempo bleibt nach der Simulation und nach einem Neustart für den echten Roboter aktiv. Mit **Standard · 1,0×** setzt du den Faktor zurück. Oben siehst du den aktiven Faktor.

## Ballverfolgung simulieren

1. Starte **app** in der Variante **debug**. Tippe auf **Ballverfolgung simulieren**. Das Feld zeigt den Roboter von oben, darunter siehst du die vom Roboter verarbeiteten Kamerapixel.
2. Wähle **Kalibrierung starten**. Lass den Ball in der Mitte oder ziehe ihn gerade vor den Roboter auf deinen gewünschten Stoppabstand. Tippe auf **Zielabstand speichern**.
3. Wähle **Einmal hinfahren** oder **Weiter verfolgen**. Tippe auf **Timer starten**. Ziehe den Ball im oberen Feld weiter nach rechts, weg vom Roboter. Nach 15 Sekunden richtet er sich selbst aus und fährt bis zum gespeicherten Abstand. Liegt der Ball schon am Ziel, bleiben M1 und M4 null.
4. **Einmal hinfahren** endet nach fünf Sekunden Stillstand am Ziel. **Weiter verfolgen** bleibt dort aktiv. Ziehe den Ball deutlich weiter weg und der Roboter fährt erneut los. **Stopp** beendet die Automatik. **Startbild** setzt die Szene zurück. **Ball aus** und **Störobjekte** helfen beim Prüfen der Suche und der Bilderkennung.
5. **Zurück** beendet die Simulation, trennt das virtuelle Board und verwirft den gespeicherten Zielabstand.

## Handy-Trockentest

Wähle unter **Simulation** den Eintrag **Handykamera ohne Roboter testen**. Die App startet mit echter Kamera und virtuellem ORB. Gib den Kamerazugriff frei. Tippe auf **Kalibrierung starten**. Speichere den Zielabstand mit dem echten Ball. Wähle den Modus, tippe auf **Timer starten** und spanne das Handy innerhalb von 15 Sekunden ein. Im Monitor und in Logcat unter `ARP-ORB` siehst du die resultierenden Befehle. Es werden keine Befehle per Funk gesendet. Der Suchwinkel ändert sich nur, wenn du das Handy tatsächlich drehst.

Zum Wechsel auf den Roboter **Zurück** drücken und **Roboter verbinden** wählen. Im Release gibt es nur die echte Kamera und die physische Verbindung.

## So testest du mit Kamera und Roboter

### 1 · Zuerst das Bild prüfen

Dafür kannst du den Roboter ausgeschaltet lassen. Wähle **Ballverfolgung starten** und erlaube die Kamera. Halte den Ball ins Bild. Der gelbe Kreis markiert seinen Rand, das Kreuz seinen Mittelpunkt. Die beiden blauen Linien begrenzen den Bereich für die Geradeausfahrt.

Unter **Roboter-Einstellungen** kannst du das Bild bei einer kopfüber eingebauten Kamera um 180° drehen. Die App kehrt dann auch die Links-rechts-Auswertung des Bildes um. Prüfe mit dem Ball auf der linken Seite des Roboters, ob die App „Links“ anzeigt.

Mit **Nur Rot farbig anzeigen** wird der Hintergrund grau. Beide Optionen bleiben beim nächsten Start erhalten. Die Farberkennung nutzt die Standardwerte aus `BallErkennung.STANDARD`.

### 2 · Stoppabstand festlegen

Tippe auf **Kalibrierung starten**. Halte das Handy so, wie es später eingespannt sein wird. Lege den roten Ball mittig in den gewünschten Stoppabstand. Tippe auf **Zielabstand speichern**, sobald der Kreis stabil ist und die Ballmitte zwischen den Linien liegt.

Bewege den Ball weiter weg. Die Anzeige vergleicht seine Größe mit der gespeicherten Größe. Zum Wechsel des Balls gehe mit **Zurück** ins Hauptmenü und öffne die Kamera erneut.

### 3 · Drehrichtung der Ketten prüfen

Stell den Roboter zum ersten Motortest so auf, dass beide Ketten frei laufen können. Kopple das ORB in den Bluetooth-Einstellungen des Handys. Gehe in der App zurück und tippe auf **Roboter verbinden**. Wähle das bereits gekoppelte Board aus.

- **M1** ist die linke Kette, **M4** die rechte, jeweils in Fahrtrichtung gesehen.
- Halte kurz **Vorwärts**. Lass los. Beide Motoren sollen stoppen. Dasselbe mit **Links drehen** prüfen.
- Fährt er verkehrt herum, aktiviere **Vorwärts und rückwärts tauschen**. Dreht er zur falschen Seite, nutze **Links und rechts tauschen**. Die Schalter unter **Roboter-Einstellungen** gelten für Tasten, Joystick und Automatik und bleiben gespeichert.

Die manuelle Steuerung erneuert den Fahrbefehl alle 100 ms, auch bei ruhigem Finger. Loslassen, ein zweiter Finger, der Wechsel zur Kamera oder das Verlassen der App beenden die manuelle Fahrt.

### 4 · Ausrichten und folgen

Öffne die Kamera mit verbundenem Roboter. Richte das bereits montierte Handy auf den Ball. Die Kamera allein startet keine Fahrt.

1. Tippe auf **Kalibrierung starten**, speichere den Zielabstand mit dem Ball in der Bildmitte und lege ihn anschließend weiter weg.
2. Wähle **Einmal hinfahren** oder **Weiter verfolgen**. Die Auswahl ist vor dem Start und nach dem Stoppen möglich. **Timer starten** lässt 15 Sekunden zum Einspannen. Erst danach sucht der Roboter den Ball, richtet sich aus und fährt auf ihn zu.
3. Bei **Einmal hinfahren** zählt der Roboter fünf Sekunden am Ziel. Drehen, Weiterfahren oder Ballverlust unterbrechen diese Zeit. Nach dem Ende ist ein neuer Start nötig. Bei **Weiter verfolgen** wartet er auch länger am Ziel und fährt bei größerem Abstand wieder an.
4. Prüfe zuerst bei frei laufenden Ketten, was passiert, wenn der Ball verschwindet. Erst danach auf einer freien, ebenen Fläche testen. Halte den Ausschalter des Boards erreichbar.

**Stopp** reagiert beim Berühren, auch im Countdown. Bei fehlenden Bildern ab 500 ms, Bildfehler, Fokusverlust oder erkannter Trennung beendet die App die Automatik.

### 5 · Suche bei Zielverlust

Bei aktuellen Bildern ohne Ball dreht sich der Roboter im gewählten Modus auf der Stelle. Er kann auch ohne sichtbaren Ball starten, wenn die Drehmessung bereit ist. Der Timer erfordert einen gespeicherten Zielabstand. Sobald die Bilderkennung den Ball wieder meldet, setzt die App den gewählten Modus fort. Nach einer erfolglosen gemessenen Runde stoppt sie und wartet auf einen neuen Start.

Das Handy muss fest sitzen und die Rückkamera ungefähr waagerecht nach vorne zeigen. Die App ermittelt die Richtung aus dem Android-Sensor [Game Rotation Vector](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position#sensors-pos-gamerot), ersatzweise aus dem Rotation Vector. Sie summiert die Winkeländerungen über den Übergang von +180° zu −180° hinweg. Messdrift und Nachlauf können den tatsächlichen Drehwinkel verändern.

Die Suche bricht bei fehlender oder veralteter Messung, einem Winkelsprung über 60°, weniger als 4° Fortschritt in zwei Sekunden oder nach 20 Sekunden ab. Das sind vorläufige Softwaregrenzen. Bei aufgebocktem Roboter bleibt das Handy stehen, daher ist ein Abbruch wegen fehlender Drehung zu erwarten. Die vollständige Runde und den Nachlauf am Fahrzeug separat prüfen.

Die App kennt keine Hindernisse oder Tischkanten. Über eine abgerissene Funkverbindung kann sie keinen Stoppbefehl mehr zustellen. Prüfe das Abschaltverhalten der ORB-Firmware bei frei laufenden Ketten. Kamera und Bluetooth ersetzen keinen hardwareseitigen Stopp.

## Wie die Rechnung funktioniert

### Welches Objekt ist der Ball?

Die HSV-Prüfung verwendet anfangs Rot ±20°, Sättigung über 50 % und Helligkeit über 50 von 255. Die Grenzwerte werden durch Multiplikation geprüft. So entfallen zwei Divisionen pro Pixel. Die App verwendet weder zusätzliche Sensoren noch ARCore oder ein trainiertes Modell.

Ein 3×3-Medianfilter entfernt einzelne Störpixel aus der Maske. OpenCV sucht äußere Konturen mit mindestens 200 Pixel² Fläche. Der Kreisfaktor ist `4 · π · Fläche / Umfang²`. Ein perfekter Kreis hätte den Wert 1. Die App vergleicht die Brüche über Kreuz und nimmt den höchsten Wert über 0,85. Nur bei Gleichstand gewinnt die größere Fläche. Ein Randtreffer wird verworfen, weil ein angeschnittener Ball zu klein erscheinen kann.

OpenCV bestimmt den kleinsten umschließenden Kreis. Sein Mittelpunkt liefert die Position, sein Durchmesser die Entfernungsschätzung. Auch eine runde rote Scheibe kann als Ball erkannt werden. Bei mehreren roten Bällen kann das Ziel wechseln.

### Wann hält der Roboter an?

Bei derselben Kamera, Vergrößerung und Ballgröße gilt näherungsweise `Abstand / Zielabstand ≈ gespeicherter Durchmesser / aktueller Durchmesser`. Die App benötigt dafür keine Zentimeterangabe.

Beispiel mit 80 Pixeln bei der Referenzmessung

| Durchmesser | Auswertung |
| --- | --- |
| 40 px | Ball weiter weg, Vorwärtsfahrt möglich |
| 80 px | Zielabstand erreicht |
| 100 px | Ball näher als der Zielabstand, keine Vorwärtsfahrt |

Sobald der aktuelle Durchmesser mindestens so groß ist wie der gespeicherte, endet die Vorwärtsfahrt. Damit der Antrieb bei kleinen Bildschwankungen ruhig bleibt, startet er erst wieder unter 8/9 des Referenzdurchmessers. Das entspricht ungefähr 12,5 % mehr Abstand. Der tatsächliche Abstand zur Roboterfront hängt von der Montage und vom Bremsweg ab.

### Was machen die Motoren?

`x = 2 · BallmitteX / Bildbreite − 1` ergibt links −1, mittig 0 und rechts +1. Die Tabelle zeigt die logischen Kettengeschwindigkeiten bei 1,0× vor der Anpassung an die Montage.

| Situation beim Folgen | Links | Rechts |
| --- | ---: | ---: |
| Ziel erreicht und mittig oder Suche beendet | 0 | 0 |
| Suche auf der Stelle | 150 | −150 |
| Weit links, x unter −0,35 | −200 | 200 |
| Leicht links, x unter −0,10 | 175 | 350 |
| Mitte, −0,10 bis +0,10 | 350 | 350 |
| Leicht rechts, x über +0,10 | 350 | 175 |
| Weit rechts, x über +0,35 | 200 | −200 |

Beim Drehen auf der Stelle laufen die Ketten gegeneinander. In der Kurve laufen beide vorwärts. Liegt der Ball im Zielabstand seitlich, dreht sich der Roboter noch zur Mitte.

## Den Code lesen

| Datei | Aufgabe |
| --- | --- |
| [MainActivity2.java](app/src/main/java/com/hbrs/MainActivity2.java) | Bluetooth, Tasten, Joystick, Motoranschlüsse und Richtungswechsel |
| [KameraEinstellungen.java](app/src/main/java/com/hbrs/KameraEinstellungen.java) | Graudarstellung und Montage |
| [CameraPreviewController.java](app/src/main/java/com/hbrs/CameraPreviewController.java) | CameraX öffnen und schließen, nur das neueste Bild auswerten |
| [BildAnalyse.java](app/src/main/java/com/hbrs/BildAnalyse.java) | Pixel holen, Markierung zeichnen und die Position melden |
| [BallErkennung.java](app/src/main/java/com/hbrs/BallErkennung.java) | HSV-Maske und Auswahl der rundesten Kontur |
| [BallFahrt.java](app/src/main/java/com/hbrs/BallFahrt.java) | Abstände, Geschwindigkeiten und einfache Wenn-dann-Regeln |
| [BallModus.java](app/src/main/java/com/hbrs/BallModus.java) | Start, Countdown, Referenz, Stopp und Überwachung der Kamerabilder |
| [Drehsensor.java](app/src/main/java/com/hbrs/Drehsensor.java) | Blickrichtung der Rückkamera aus den Sensoren des Handys |
| [Rundumsuche.java](app/src/main/java/com/hbrs/Rundumsuche.java) | Gemeinsame Messung der Suchrunde und Abbruchbedingungen |

## Tests

In PowerShell aus diesem Ordner

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug
```

Unter Linux und macOS ersetzt du `.\gradlew.bat` durch `./gradlew`. Die Debug-APK liegt unter `app/build/outputs/apk/debug/app-debug.apk`.

Die lokalen Tests prüfen unter anderem HSV-Grenzen, Farbkalibrierung, Joystick, Countdown, Abstand und beide Toleranzbereiche. Für die gesamte Testsuite einen Emulator mit virtueller Rückkamera oder ein Android-Handy mit Kamera auswählen und das Board ausgeschaltet lassen. Die Tests simulieren die Bluetooth-Verbindung.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Für [BallSimulationTest.java](app/src/androidTest/java/com/hbrs/BallSimulationTest.java) reicht ein Emulator. Ohne Rückkamera prüft der Trockentest den Hinweis und die Startsperre. Für die Prüfung mit echten Kamerabildern muss eine Rückkamera vorhanden und der Zugriff freigegeben sein.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.hbrs.BallSimulationTest"
```

[Testergebnisse und offene Hardwareversuche](BALLSIMULATION.md#testprotokoll)

[BallErkennungTest.java](app/src/androidTest/java/com/hbrs/BallErkennungTest.java) enthält auch eine Messreihe mit 300 künstlichen Bildern bei 640 × 480 Pixeln. Position, Größe und Helligkeit ändern sich, dazu kommen je 200 zufällig gesetzte rote Störpixel. Im PC-Versuch mit OpenCV 4.9 wurden alle 300 Bälle innerhalb der Testtoleranz erkannt. Gemessen wurden rund 1 ms im Median für Farbmaske und Kontursuche. Aufnahme, Anzeige, Bluetooth und Motoren sind in dieser Zeit nicht enthalten.

Die Android-App nutzt OpenCV 4.13.0. Der reale Fahrtest steht aus. Prüft mit eurem Handy besonders die Bildrate, die Drehrichtung, Schatten, Reflexionen, den Bremsweg und den Verbindungsabbruch. Die Startwerte in `BallFahrt.java` lassen sich danach anpassen.

Die ORB-Klassen stammen aus dem Kursmaterial von Thomas Breuer. Die Herkunftshinweise stehen in den Dateien. [Lizenz](../LICENSE)

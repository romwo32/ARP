# ARP · Ballverfolgung

Diese Version lässt einen Kettenroboter einem roten Ball folgen. Die Rückkamera des Handys liefert das Bild. Das Handy entscheidet, wie schnell die linke und die rechte Kette laufen sollen, und sendet die Werte per Bluetooth an das Open Robotic Board (ORB).

Die App heißt **ARP Ballverfolgung**. Dank eigener Android-Paketkennung kannst du sie zusammen mit der [bisherigen Version](../AKTUELLES-PROJEKT) installieren. Die beiden Apps sollten den Roboter jeweils einzeln bedienen.

**Ohne Roboter testen** · Starte die Debug-Version und wähle [Ball simulieren](#ball-simulieren). Dafür reichen ein Android-Handy oder ein Emulator.

## In Android Studio starten

1. Das Repository klonen und über **File → Open** den Ordner **BALLVERFOLGUNG-FINAL** öffnen. Hier liegt `settings.gradle`.
2. Gradle synchronisieren. Getestet wurde der Build mit JDK 21 und Android SDK 36. Gradle lädt CameraX und OpenCV 4.13.0.
3. Das Handy als Gerät auswählen und **app ▶** starten. Mit drahtlosem Debugging oder der fertig gebauten APK geht das auch ohne USB-Kabel.
4. Zum manuellen Installieren die Datei `app/build/outputs/apk/debug/app-debug.apk` nach dem Build auf das Handy übertragen und öffnen.

## Ball simulieren

1. Öffne in Android Studio **BALLVERFOLGUNG-FINAL**. Wähle im Fenster **Build Variants** für **app** die Variante **debug**.
2. Wähle ein Android-Handy oder starte unter **Device Manager** ein virtuelles Handy. Getestet wurde ein emuliertes Pixel 5 mit Android 11 (API 30, x86_64). Klicke auf **app ▶**. Alternativ kannst du die [Debug-APK selbst bauen](#tests) und auf dem Handy öffnen.
3. Tippe auf dem Startbildschirm direkt auf **Ball simulieren**. Du brauchst keine Berechtigungen. Der gelbe Balken **SIMULATION · keine Motorverbindung** bleibt sichtbar. Eine laufende oder bestehende Roboterverbindung sperrt den Einstieg. In der Release-Version fehlt der Knopf.
4. Lass den roten Ball mittig bei **80 px** und tippe auf **50 cm merken**. Schiebe **Durchmesser** auf **40 px**. Die Erkennung sollte jetzt etwa **100 cm** anzeigen.
5. Tippe auf **Folgen**. Drei Sekunden lang bleiben M1 und M4 bei 0. Dann fahren beide logisch mit 350. Ziehe den Ball mit Maus oder Finger nach links und rechts. Die Anzeige unter dem Bild zeigt die vorgegebene Position in Pixeln. Die fett gedruckte Zeile zeigt die Messung der Bilderkennung.
6. Tippe auf **Stopp**, dann auf **Nur ausrichten**. Mittig stehen beide Motoren. Außerhalb der blauen Linien drehen die Ketten gegeneinander. **Stopp** funktioniert auch während des Countdowns.

[Beispiel aus dem Emulator mit einer Rechtskurve](docs/ballsimulation.png)

### Versuche für das Protokoll

Beginne jeden Fahrversuch mit sichtbarem Ball und aktiver virtueller Verbindung. Verwende die 80-px-Referenz und starte **Folgen**. Notiere jeweils die Eingabe, die erkannte Seite, den gemessenen Durchmesser, den simulierten Abstand, den Fahrzustand und M1 / M4. Die [Abnahmetabelle](BALLSIMULATION.md#abnahme) enthält die Sollwerte.

| Eingabe | Beobachtung |
| --- | --- |
| Bei 40 px den Ball über x = 100, 250, 320, 390 und 540 ziehen | Die Fahrt wechselt von Linksdrehung über Linkskurve, Geradeausfahrt und Rechtskurve zur Rechtsdrehung. |
| Mittig den Durchmesser auf 67, 105, 93 und 83 px stellen | Etwa 60, 38, 43 und 48 cm. Bei 38 cm hält die Fahrt an, bei 43 cm bleibt sie stehen, bei 48 cm geht es weiter. |
| **Ball ausblenden**, Ball über den Rand ziehen oder die **Helligkeit** auf 50 oder weniger setzen | Bilder treffen weiter ein. Beim ersten Bild ohne vollständige Erkennung endet die Fahrt. |
| **Bilder pausieren** | Es kommen keine Bilder mehr an. 500 ms nach dem letzten Bild endet die Fahrt. |
| **Verbindung trennen** oder zu einer anderen App wechseln | Die Automatik stoppt und beide Werte fallen auf 0. |

Nach einem Abbruch zuerst die Ursache beheben und dann die gewünschte Automatik neu starten. **Zurücksetzen** stellt den hellen 80-px-Ball in die Mitte, aktiviert die virtuelle Verbindung und löscht die Referenz. **Zurück** beendet die Simulation. Die Kamera braucht eine eigene Messung.

### Wie die Simulation funktioniert

[BallSimulation.java](app/src/debug/java/com/hbrs/BallSimulation.java) erzeugt auch bei ruhendem Ball fortlaufend RGB-Bilder mit 640 × 480 Pixeln und einem Zeitstempel der monotonen Android-Uhr. Die Regler verändern nur das Bild. Wie im Kamerabetrieb erstellt `BildAnalyse` mit `BallErkennung` die HSV-Maske und sucht mit OpenCV die Kontur. Erst danach zeichnet die App die Markierungen ein. Für den Versuch gelten die Standardfarbwerte.

`BallModus` und `BallFahrt` bestimmen aus den erkannten Werten die logischen Kettengeschwindigkeiten. Die virtuelle Ausgabe schreibt diese Werte ausschließlich in die Anzeige. Eine Änderung der Motorwerte bewegt den Ball im Bild nicht. Die Simulation prüft damit die Erkennung und die Befehle. Ob sich der Roboter wie erwartet bewegt und rechtzeitig bremst, muss am Fahrzeug gemessen werden.

## So testest du mit Kamera und Roboter

### 1 · Zuerst das Bild prüfen

Dafür kannst du den Roboter ausgeschaltet lassen. Öffne **Kamera und Ballverfolgung** und erlaube die Kamera. Halte den Ball ins Bild. Der gelbe Kreis markiert seinen Rand, das Kreuz seinen Mittelpunkt. Die beiden blauen Linien begrenzen den Bereich für die Geradeausfahrt.

Unter **Bild und Farbe** kannst du das Bild bei einer kopfüber eingebauten Kamera um 180° drehen. Die App kehrt dann auch die Links-rechts-Auswertung des Bildes um. Prüfe mit dem Ball auf der linken Seite des Roboters, ob die App „Links“ anzeigt.

Mit **Nur Rot farbig anzeigen** wird der Hintergrund grau. Bleibt der Ball im Schatten grau, senke die Mindesthelligkeit etwas. Erscheinen zu viele orange Dinge rot, verkleinere den Farbtonbereich. **Standard** setzt die drei Farbwerte zurück. **OK** speichert sie auf dem Handy und startet die Bildanalyse neu.

### 2 · Entfernung messen

Montiere das Handy fest mit Blick in Fahrtrichtung. Lege denselben Ball, dem der Roboter folgen soll, mittig vor die Kamera. Miss **50 cm von der Kamera bis zur Ballmitte**. Tippe auf **50 cm merken**, sobald der Kreis stabil ist. Der Knopf wird aktiv, wenn die Ballmitte zwischen den blauen Linien liegt.

Bewege den Ball auf 75 und 100 cm und vergleiche die Anzeige mit dem Maßband. Wenn du die Kameraansicht neu öffnest oder die Bildeinstellungen bestätigst, misst du die Referenz erneut. Bei einem anderen Ball ebenfalls neu messen.

### 3 · Drehrichtung der Ketten prüfen

Stell den Roboter zum ersten Motortest so auf, dass beide Ketten frei laufen können. Kopple das ORB in den Bluetooth-Einstellungen des Handys. Gehe in der App zurück und tippe auf **Verbinden**. Wähle das bereits gekoppelte Board aus.

- **M1** ist die linke Kette, **M4** die rechte, jeweils in Fahrtrichtung gesehen.
- Halte kurz **Vorwärts**. Lass los. Beide Motoren sollen stoppen. Dasselbe mit **Links drehen** prüfen.
- Fährt er verkehrt herum, aktiviere **Vorwärts und rückwärts tauschen**. Dreht er zur falschen Seite, nutze **Links und rechts tauschen**. Diese Schalter gelten für Tasten, Joystick und Automatik. Prüfe sie nach jedem App-Start.

Die manuelle Steuerung erneuert den Fahrbefehl alle 100 ms, auch bei ruhigem Finger. Loslassen, ein zweiter Finger, der Wechsel zur Kamera oder das Verlassen der App beenden die manuelle Fahrt.

### 4 · Ausrichten und folgen

Öffne die Kamera mit verbundenem Roboter. Richte das bereits montierte Handy auf den Ball. Die Kamera allein startet keine Fahrt.

1. Wähle **Nur ausrichten**. Es beginnt ein Countdown von drei Sekunden. Der Roboter dreht, bis der Ball zwischen den Linien liegt. In diesem Modus fährt er nie vorwärts.
2. Tippe **Stopp**, miss die 50-cm-Referenz und lege den Ball weiter weg.
3. Wähle **Folgen**. Nach drei Sekunden richtet sich der Roboter aus und fährt auf den Ball zu. Leichte Abweichungen korrigiert er während der Fahrt.
4. Prüfe zuerst bei frei laufenden Ketten, was passiert, wenn der Ball verschwindet. Erst danach auf einer freien, ebenen Fläche testen. Halte den Ausschalter des Boards erreichbar.

**Stopp** reagiert beim Berühren, auch im Countdown. Bei Ballverlust, fehlenden Bildern ab 500 ms, Bildfehler, Fokusverlust oder Abbruch der Verbindung beendet die App die Automatik. Ein wieder auftauchender Ball startet sie erst nach einem erneuten Tastendruck. Am Ziel bleibt die Automatik dagegen aktiv. Entfernt sich der Ball wieder über 45 cm, fährt der Roboter weiter.

Die App kennt keine Hindernisse oder Tischkanten. Über eine abgerissene Funkverbindung kann sie keinen Stoppbefehl mehr zustellen. Prüfe das Abschaltverhalten der ORB-Firmware bei frei laufenden Ketten. Kamera und Bluetooth ersetzen keinen hardwareseitigen Stopp.

## Wie die Rechnung funktioniert

### Welches Objekt ist der Ball?

Die HSV-Prüfung verwendet anfangs Rot ±20°, Sättigung über 50 % und Helligkeit über 50 von 255. Die Grenzwerte werden durch Multiplikation geprüft. So entfallen zwei Divisionen pro Pixel. Die App verwendet weder zusätzliche Sensoren noch ARCore oder ein trainiertes Modell.

Ein 3×3-Medianfilter entfernt einzelne Störpixel aus der Maske. OpenCV sucht äußere Konturen mit mindestens 200 Pixel² Fläche. Der Kreisfaktor ist `4 · π · Fläche / Umfang²`. Ein perfekter Kreis hätte den Wert 1. Die App vergleicht die Brüche über Kreuz und nimmt den höchsten Wert über 0,85. Nur bei Gleichstand gewinnt die größere Fläche. Ein Randtreffer wird verworfen, weil ein angeschnittener Ball zu klein erscheinen kann.

OpenCV bestimmt den kleinsten umschließenden Kreis. Sein Mittelpunkt liefert die Position, sein Durchmesser die Entfernungsschätzung. Auch eine runde rote Scheibe kann als Ball erkannt werden. Bei mehreren roten Bällen kann das Ziel wechseln.

### Wie weit ist der Ball weg?

`Abstand in cm ≈ 50 · Referenzdurchmesser in Pixeln / aktueller Durchmesser in Pixeln`

Beispiel mit 80 Pixeln bei der Referenzmessung

| Durchmesser | Geschätzter Abstand |
| --- | --- |
| 40 px | 100 cm |
| 80 px | 50 cm |
| 100 px | 40 cm |

Für die Anzeige wird einmal geteilt. Für den Stopp reicht der Vergleich `50 · Referenzdurchmesser ≤ 40 · aktueller Durchmesser`. Die Schätzung setzt dieselbe Ballgröße, Kamera und Vergrößerung voraus. Die 40 cm sind ein Richtwert für die Kamera. Der Abstand zur Roboterfront hängt von der Montage und vom Bremsweg ab.

### Was machen die Motoren?

`x = 2 · BallmitteX / Bildbreite − 1` ergibt links −1, mittig 0 und rechts +1. Die Tabelle zeigt die logischen Kettengeschwindigkeiten vor der Anpassung an die Montage.

| Situation beim Folgen | Links | Rechts |
| --- | ---: | ---: |
| Ziel erreicht oder kein Ball | 0 | 0 |
| Weit links, x unter −0,35 | −200 | 200 |
| Leicht links, x unter −0,10 | 175 | 350 |
| Mitte, −0,10 bis +0,10 | 350 | 350 |
| Leicht rechts, x über +0,10 | 350 | 175 |
| Weit rechts, x über +0,35 | 200 | −200 |

Beim Drehen auf der Stelle laufen die Ketten gegeneinander. In der Kurve laufen beide vorwärts. Der Abstand hat beim Folgen Vorrang. Ab 40 cm und näher halten beide Ketten an. Die zweite Grenze bei 45 cm vermeidet ständiges Anfahren durch kleine Messfehler.

## Den Code lesen

| Datei | Aufgabe |
| --- | --- |
| [MainActivity2.java](app/src/main/java/com/hbrs/MainActivity2.java) | Bluetooth, Tasten, Joystick, Motoranschlüsse und Richtungswechsel |
| [KameraEinstellungen.java](app/src/main/java/com/hbrs/KameraEinstellungen.java) | Farbwerte, Graudarstellung und Montage |
| [CameraPreviewController.java](app/src/main/java/com/hbrs/CameraPreviewController.java) | CameraX öffnen und schließen, nur das neueste Bild auswerten |
| [BildAnalyse.java](app/src/main/java/com/hbrs/BildAnalyse.java) | Pixel holen, Markierung zeichnen und die Position melden |
| [BallErkennung.java](app/src/main/java/com/hbrs/BallErkennung.java) | HSV-Maske und Auswahl der rundesten Kontur |
| [BallFahrt.java](app/src/main/java/com/hbrs/BallFahrt.java) | Abstände, Geschwindigkeiten und einfache Wenn-dann-Regeln |
| [BallModus.java](app/src/main/java/com/hbrs/BallModus.java) | Start, Countdown, Referenz, Stopp und Überwachung der Kamerabilder |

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

Für die fünf Simulator-Tests allein reicht ein Emulator. [BallSimulationTest.java](app/src/androidTest/java/com/hbrs/BallSimulationTest.java) öffnet die Simulation über den Startknopf, bedient die Regler, zieht den Ball und überwacht jeden Aufruf von `ORB.setMotor` einschließlich Nullbefehlen.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.hbrs.BallSimulationTest"
```

[Testergebnisse und offene Hardwareversuche](BALLSIMULATION.md#testprotokoll)

[BallErkennungTest.java](app/src/androidTest/java/com/hbrs/BallErkennungTest.java) enthält auch eine Messreihe mit 300 künstlichen Bildern bei 640 × 480 Pixeln. Position, Größe und Helligkeit ändern sich, dazu kommen je 200 zufällig gesetzte rote Störpixel. Im PC-Versuch mit OpenCV 4.9 wurden alle 300 Bälle innerhalb der Testtoleranz erkannt. Gemessen wurden rund 1 ms im Median für Farbmaske und Kontursuche. Aufnahme, Anzeige, Bluetooth und Motoren sind in dieser Zeit nicht enthalten.

Die Android-App nutzt OpenCV 4.13.0. Der reale Fahrtest steht aus. Prüft mit eurem Handy besonders die Bildrate, die Drehrichtung, Schatten, Reflexionen, den Bremsweg und den Verbindungsabbruch. Die Startwerte in `BallFahrt.java` lassen sich danach anpassen.

Die ORB-Klassen stammen aus dem Kursmaterial von Thomas Breuer. Die Herkunftshinweise stehen in den Dateien. [Lizenz](../LICENSE)

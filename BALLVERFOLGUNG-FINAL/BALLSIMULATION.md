# Interaktive Ballsimulation

**Stand 29.12.2026** · In der Debug-Variante umgesetzt. [Startanleitung](README.md#ball-simulieren) · [Screenshot](docs/ballsimulation.png) · [Testprotokoll](#testprotokoll)

## Ursprünglicher Auftrag

Implementiere im Android-Projekt `BALLVERFOLGUNG-FINAL` auf einem eigenen Branch einen Debug-Modus **Ball simulieren**. Auf dem Android-Emulator oder einem Android-Handy soll man ohne Kamera, Bluetooth, ORB und echten Ball sehen, was die Bildanalyse erkennt und welche Fahrbefehle daraus entstehen. Die Simulation läuft innerhalb der App. Für den Start auf einem PC braucht man weiterhin einen funktionierenden Android-Emulator.

## Bedienung

1. Öffne **Ball simulieren** auf dem Startbildschirm. Zeige durchgehend **SIMULATION · keine Motorverbindung**. Keine Berechtigungsdialoge öffnen. Starte mit einem roten Ball mittig auf neutralem Hintergrund bei 640 × 480 Pixeln und 80 px Durchmesser. Die virtuelle Verbindung ist anfangs aktiv, beide Motorwerte sind null.
2. Der Ball lässt sich mit Finger oder Maus verschieben. Ein Regler ändert seinen Durchmesser, ein zweiter die Helligkeit. Biete **Ball ausblenden**, **Bilder pausieren**, **Verbindung trennen / herstellen** und **Zurücksetzen** an. Beim Ausblenden laufen leere Bilder weiter. Beim Pausieren kommen keine Bilder mehr an.
3. Zeige Kontur, Mittelpunkt, Mittellinien und erkannte Seite, gemessenen Durchmesser, geschätzten Abstand nach Referenzmessung, Fahrzustand sowie die beiden logischen Motorwerte M1 und M4. Zeige den Grund, wenn **Folgen** gesperrt ist.
4. Verwende die vorhandenen Aktionen **50 cm merken**, **Nur ausrichten**, **Folgen** und **Stopp**. Nach einem Reset ist eine neue Referenz nötig. Kennzeichne den Abstand als simuliert. Übernimm keine simulierten Messwerte in den Kamerabetrieb.

## Umsetzung und Trennung vom Roboter

- Verwende Java und die vorhandenen Views. Begrenze Einstieg und Simulator auf den Debug-Build. Lass die echte Kamerasteuerung und die ORB-Klassen funktionsfähig. Sperre den Einstieg bei aktiver oder laufender echter Verbindungsaufnahme.
- Erzeuge laufend synthetische RGB-Bilder mit monotonen Zeitstempeln, auch wenn der Ball stillsteht. Nutze die gemeinsame Verarbeitung aus `BildAnalyse` und `BallErkennung` einschließlich HSV-Maske und OpenCV-Kontursuche. Zeichne Markierungen erst nach der Analyse. Die Fahrlogik darf ausschließlich die erkannten Messwerte erhalten, keine vorgegebenen Ballkoordinaten.
- Nutze `BallModus` und `BallFahrt` für Countdown, Messung, Fahrbefehle und Abbruch. Trenne die virtuelle Verbindung und die Anzeige der Befehle von der Hardwareausgabe. Im Simulator darf kein Aufruf an Bluetooth, USB oder ORB gelangen, auch kein Stoppbefehl. Beim Verlassen die Bilderzeugung beenden, ausstehende Rückrufe verwerfen und den Zustand löschen.
- Orientiere dich an [BallErkennungTest.java](app/src/androidTest/java/com/hbrs/BallErkennungTest.java) für synthetische Bilder und an [MainActivity2TouchTest.java](app/src/androidTest/java/com/hbrs/MainActivity2TouchTest.java) für die Bedienung. Die Konstanten in [BallFahrt.java](app/src/main/java/com/hbrs/BallFahrt.java) bleiben maßgeblich.

## Abnahme

| Versuch | Erwartung |
| --- | --- |
| Mittig 80 px, dann **50 cm merken**, anschließend 40 px | Etwa 100 cm. Ohne gültige Referenz, aktuelle Erkennung oder virtuelle Verbindung bleibt **Folgen** gesperrt. |
| **Folgen** starten, Ball mittig und weit entfernt | Drei Sekunden lang 0 / 0, danach 350 / 350. **Stopp** wirkt auch während des Countdowns. |
| Bei 640 px Bildbreite und fernem Ball nacheinander x = 100, 250, 320, 390, 540 px | Linksdrehung, Linkskurve, geradeaus, Rechtskurve, Rechtsdrehung. M1 / M4 zeigen nacheinander −200 / 200, 175 / 350, 350 / 350, 350 / 175, 200 / −200. |
| **Nur ausrichten** mit mittigem Ball | Beide Werte null. Außerhalb der Mitte nur auf der Stelle drehen. |
| Im Folgemodus Abstand von 60 auf 38, dann 43 und 48 cm ändern | Bei 38 cm halten, bei 43 cm stehen bleiben, bei 48 cm weiterfahren. Exakte Grenzen im Logiktest prüfen. Halt bei ≤ 40 cm, Weiterfahrt erst bei > 45 cm. |
| Ball ausblenden, am Rand abschneiden oder zu dunkel machen | Bei fehlender Erkennung stoppen. Ein sichtbarer Ball allein startet die Fahrt nicht erneut. |
| Bilder pausieren, Verbindung trennen oder App in den Hintergrund schicken, jeweils während der Fahrt | Bildausfall ab 500 ms, Verbindungsverlust und Fokusverlust beenden die Automatik. Die Motoranzeige fällt auf 0 / 0. Neustart nur per Tastendruck. |
| Simulation schließen, Kamera öffnen, Release-Build prüfen | Keine simulierte Referenz, keine laufenden Bildquellen aus der Simulation und kein Simulator im Release-Build. |

## Übergabe

Ergänze automatische Tests für die obigen Übergänge und prüfe mit einer überwachten Hardware-Schnittstelle, dass kein echter Motoraufruf erfolgt. Führe im App-Ordner mit JDK 21 die folgenden Befehle aus. Der zweite Befehl benötigt ein Android-Gerät oder einen laufenden Emulator.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Aktualisiere die README mit dem tatsächlichen Startweg und liefere im Pull Request einen Screenshot oder eine kurze Aufnahme mit sichtbarer Simulationskennzeichnung. Dokumentiere ausgeführte, fehlgeschlagene und übersprungene Tests getrennt. Kalibrierung, Bremsweg und Fahrversuche am echten Roboter bleiben offen.

## Testprotokoll

Testumgebung am 29.12.2026 · JDK 21, Gradle 8.13, Android SDK 36, OpenCV 4.13.0 und Android-Emulator mit dem Geräteprofil Pixel 5 (Android 11, API 30, x86_64). Die Gradle-Aufrufe aus dem Abschnitt „Übergabe“ liefen unter Linux mit `./gradlew`.

### Ausgeführt und bestanden

- **Build** · Debug-APK, unsignierte Release-APK und Test-APK erstellt. Lint meldete 0 Fehler und 25 Warnungen. Eine davon betrifft die Touch-Bedienung des Simulationsbilds. Das Bild besitzt zusätzlich eine Klickaktion zum Zentrieren.
- **Lokale Tests** · 22 Tests bestanden. Die Logiktests schließen die exakten Grenzen von 40 und 45 cm, die drei Sekunden Countdown und den Bildausfall bei 500 ms ein.
- **Simulator** · Die fünf Tests in [BallSimulationTest.java](app/src/androidTest/java/com/hbrs/BallSimulationTest.java) liefen auch separat erfolgreich. Bei der Fahrt, beim Stopp und beim Verlassen verzeichnete die überwachte ORB-Ausgabe insgesamt 0 Motoraufrufe.
- **APK-Vergleich** · In der Debug-APK sind die Klasse `BallSimulation`, ihr Manifest-Eintrag, das Layout, der Einstiegstext und die Kennzeichnung vorhanden. In der Release-APK fehlen alle fünf.
- **Gesamter Gerätelauf** · 54 von 54 Tests bestanden, 0 übersprungen. Darin enthalten sind die fünf Simulator-Tests sowie die bisherigen Tests für OpenCV, Kamera, Joystick, Tasten und Motorprotokoll.
- **Manuelle Kontrolle** · Die Simulation startete ohne Kameraberechtigung. Bei 40 px und x = 392 zeigte sie etwa 100 cm, Rechtskurve und M1 / M4 = 350 / 175. Nach dem Wechsel zum Android-Startbildschirm und zurück blieb sie bei 0 / 0. Anschließend zeigte CameraX das Bild der emulierten Rückkamera und verlangte eine neue Referenz.
- **Messreihe im Emulator** · Bei 300 Bildern mit jeweils 200 roten Störpixeln lagen alle Erkennungen in der Testtoleranz. Der Median betrug 0,59 ms, das 95. Perzentil 0,62 ms. Diese Zeiten umfassen Farbmaske und Kontursuche auf dem Emulator. Die tatsächliche Bildrate des Handys muss separat gemessen werden.

### Fehlgeschlagene oder abgebrochene Läufe

Der erste Gerätelauf brach nach 22 von 49 Tests ab, als der Emulator beendet wurde. Ein Zwischenbuild scheiterte an einem veralteten Verweis auf eine umbenannte Textressource. Nach dem unabhängigen Start des Emulators und der Korrektur des Verweises wurden Build und Tests wiederholt.

### Übersprungen und offen

Ohne Roboter und echte Handykamera bleiben die Kalibrierung mit Maßband, die Drehrichtung der Ketten, die reale Bluetooth-Verbindung einschließlich Funkabbruch, der Bremsweg und die Fahrversuche offen. Die angezeigten Werte sind logische Befehle vor der Anpassung an die Motormontage.

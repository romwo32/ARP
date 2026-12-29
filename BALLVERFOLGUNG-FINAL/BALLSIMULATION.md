# Auftrag für den Coding-Agenten · Interaktive Ballsimulation

**Status am 29.12.2026** · Geplant. Die aktuelle App braucht für das Livebild eine Kamera. Die künstlichen Ballbilder in den Android-Tests sind bisher nur während der Tests verfügbar.

## Ziel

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

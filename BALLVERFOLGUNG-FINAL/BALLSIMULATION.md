# ARP · Simulation und Trockentest

**Stand 30.12.2026** · [Bedienung](README.md) · [Testprotokoll](#testprotokoll)

## Echter Roboter und Simulation

| Auswahl | Bild und Blickrichtung | Ziel der ORB-Pakete |
| --- | --- | --- |
| Roboter steuern | Joystick oder Richtungstaste | Gekoppeltes Board über Bluetooth |
| Ballverfolgung starten | CameraX-Rückkamera und Drehsensor | Gekoppeltes Board über Bluetooth |
| Steuerung simulieren | Joystick oder Richtungstaste | Virtuelles Board und Draufsicht |
| Handykamera ohne Roboter testen | CameraX-Rückkamera und Drehsensor | Paketmonitor ohne Funk |
| Ballverfolgung simulieren | Pixelbild und Kamerarichtung aus dem Testfeld | Paketmonitor und Kettenmodell ohne Funk |

Die drei unteren Optionen gibt es nur in Debug. Android Studio startet **app**. Der zweite Gradle-Einstieg `ARP-Android-Test` bindet denselben Modulordner als **handy** ein. Beide verwenden `com.hbrs.arp.ballverfolgung`. Die frühere separate Installation `com.hbrs.arp.virtuell` ist für diesen Stand überflüssig.

Auf dem lokalen Emulator **Medium Phone API 37** ist die virtuelle 3D-Rückkamera abgeschaltet (`hw.camera.back=none`). Diese Einstellung gilt für das ganze virtuelle Gerät. Die App prüft die verfügbaren Kameras. Fehlt die Rückkamera, erscheint ein Hinweis im Kameramodus. Wähle im Hauptmenü **Ballverfolgung simulieren** für das Testfeld. Auf einem Handy fordert CameraX die physische Rückkamera an.

## Welche Entscheidungen trifft die App?

1. [MainActivity2](app/src/main/java/com/hbrs/MainActivity2.java) verwaltet die Eingaben, Kameraberechtigung, manuelle Steuerung und Verbindung. [StartExtras](app/src/debug/java/com/hbrs/StartExtras.java) ergänzt in Debug die Hardwareauswahl und den Monitor. Die App verwendet in allen Betriebsarten dieselben Listener für Referenzmessung, Automatik, Kameraeinstellungen, Zurück und Stopp. Der Joystick nutzt weiterhin `DriveMixer`.
2. Der [CameraPreviewController](app/src/main/java/com/hbrs/CameraPreviewController.java) übergibt denselben Analyzer an die [BildQuelle](app/src/main/java/com/hbrs/BildQuelle.java). [CameraXQuelle](app/src/main/java/com/hbrs/CameraXQuelle.java) liefert CameraX-Bilder. [Fahrversuch](app/src/debug/java/com/hbrs/Fahrversuch.java) verpackt die Pixel aus `Testfeld.kamerabild()` in ein `ImageProxy`. Beide laufen durch `BildAnalyse.analyze()` und die OpenCV-Konturprüfung in `BallErkennung`. Das Fahrprogramm erhält nur den erkannten Mittelpunkt, Durchmesser und Zeitstempel. Die Position im Testfeld ist kein Eingang für die Fahrentscheidung.
3. [BallModus](app/src/main/java/com/hbrs/BallModus.java) führt durch Vorschau, **Kalibrierung starten**, **Zielabstand speichern** und die Moduswahl. Erst nach gültiger Messung kann der Timer starten. [BallFahrt](app/src/main/java/com/hbrs/BallFahrt.java) enthält die beiden Zeitwerte `EINSPANN_SEKUNDEN = 15` und `ZIELHALT_SEKUNDEN = 5`. Der Countdown nutzt die monotone Uhr. Die Motoren bleiben bis zum ersten frischen Bild nach Ablauf auf null. Die Anzeige verwendet dieselben Zeitwerte. Im Einmalmodus zählen nur aufeinanderfolgende Bilder mit mittigem Ball und Halt am Ziel. Bei einer Drehung, einer Suche oder Vorwärtsfahrt beginnt die Wartezeit von vorn. Nach Ablauf beendet die App die Fahrt. Im Dauermodus beginnt die Weiterfahrt, wenn der Ball weniger als 8/9 des gespeicherten Durchmessers einnimmt. Liegt der Ball `STILLSTAND_SEKUNDEN = 15` Sekunden lang unverändert im Bild (Lage und Größe innerhalb von `RUHE_LAGE` und `RUHE_GROESSE`), endet auch die Dauerverfolgung mit einer Erfolgsmeldung. Das gilt unabhängig vom gerade gesendeten Fahrbefehl.
4. Eine neue Position im Feld ändert ausschließlich das Eingangsbild. Das Testfeld liefert die Bilder mit einem eigenen Zeittakt, unabhängig von den Zeichenanforderungen der Oberfläche. Die Schaltfläche **Startbild** setzt die Szene zurück. Die Kalibrierung wird weder durch einen Tipp noch durch das Öffnen des Felds eingetragen. **Störobjekte** fügt einen roten Kasten und eine längliche Dose direkt in das Kamerabild ein, vor HSV-Maske und Kreisfaktorprüfung. Der Test belegt nur das Verhalten bei diesen Formen und Lichtwerten.
5. [Rundumsuche](app/src/main/java/com/hbrs/Rundumsuche.java) misst eine Drehung über die Änderung der Kamerarichtung. Das montierte Handy verwendet den [Game Rotation Vector](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position), ersatzweise den Rotation Vector. Das Testfeld liefert die Ausrichtung der virtuellen Kamera. Ein Bildvergleich wäre bei bewegten Motiven oder ähnlichen Wänden mehrdeutig. Die Zeit allein erfasst Schlupf und Stillstand nicht. Die 20 Sekunden sind deshalb eine Abbruchgrenze. Ohne 4° messbaren Fortschritt innerhalb von zwei Sekunden bricht die Suche ebenfalls ab.
6. Bei frischem Bild ohne Ball ist eine Suchdrehung möglich. Fehlt ein frisches Bild für 500 ms, endet die Automatik. Bei Verlust von Fokus oder Verbindung stoppt die App ebenfalls. Die Übertragung des Stopps bei Funkabbruch und das Bremsverhalten müssen am Fahrzeug überprüft werden.

## Fahrtempo

`MainActivity2.motoren` skaliert beide Kettenwerte über `DriveMixer.mitTempo` vor `ORB.setMotor`. Die Einstellung verändert auch die automatische Suche. Die Simulation liest die skalierten Werte erst aus dem fertigen Paket und bewegt damit das Testfeld. Der Faktor verändert Sollwerte. Die tatsächliche Geschwindigkeit des Fahrzeugs hängt unter anderem von Antrieb, Akku und Untergrund ab.

Unter **Roboter-Einstellungen** wird der Faktor in Zehntelschritten sofort lokal gespeichert. Das Profil gilt für Simulation und Hardware. Der Test `tempoBleibtNachNeustartUndAendertStrecke` vergleicht die Fahrstrecke pro Sekunde bei gleichem Joystickausschlag mit 1,0× und 1,5× nach einem Neustart der Activity.

Das Testfeld bewegt den Roboter bis zum Zeitstempel des nächsten Pakets mit den bisherigen Motorwerten. So geht bei verzögerter Anzeige keine Fahrzeit zwischen zwei Bildern verloren. Nach einer längeren Unterbrechung wird höchstens die Dauer des Bild-Timeouts nachgeholt. Der Bildausfallschutz in der App bleibt aktiv.

## Was belegt der Monitor?

Der Weg für die automatische Fahrt ist `BildAnalyse → BallModus / BallFahrt → MainActivity2.motoren → ORB.setMotor → ORB.fill`. Nur der Transport nach der Serialisierung wird ersetzt. Das [virtuelle Board](app/src/debug/java/com/hbrs/VirtuellesBoard.java) verzichtet auf den Funkthread, quittiert das Einstellungspaket und verarbeitet die Konfiguration. Nach jedem Wertepaar liest es das Eigenschaftspaket synchron. Das erfasst auch kurz aufeinanderfolgende Befehle.

Im Puffer von `ORB.fill` sind Byte 0 und 1 für die spätere Prüfsumme reserviert. Byte 2 enthält die Paketart 1. M1 und M4 nutzen Geschwindigkeitsmodus 2 an Offset 4 und 25. Die vorzeichenbehafteten Little-Endian-Werte beginnen an Offset 5 und 26. Weil die linke Kette gespiegelt ist, steht bei normaler Geradeausfahrt im Paket **M1 = −350, M4 = +350**. Die Draufsicht bewegt sich nur aus diesen decodierten Werten. Die Anzeige zeigt Sollwerte vor dem Funktransport, keine gemessenen Motordrehzahlen.

Im Kameramodus zeigt der Monitor die Phase aus `BallModus`. Im Hauptmenü können auch manuelle Befehle gesendet werden. Die letzten zwei Pakete stehen auf dem Bildschirm. Logcat erfasst jeden Eintrag unter `ARP-ORB`. Das Kettenmodell verwendet angenommene Geometrie und Geschwindigkeit. Es ersetzt keine Messung der tatsächlichen Bewegung.

## Testprotokoll

Am 30.12.2026 bestanden 23 lokale Tests. Auf Medium Phone API 37 liefen die fünf Fälle aus `BallSimulationTest` und `MainActivity2TouchTest.followNeedsReferenceAndStopsOnLoss`. Vier der sechs Tests bestanden im gemeinsamen Lauf nach der Installation. Der Countdown brach wegen einer Bildpause ab und der Touch-Test erhielt null statt eines Fahrbefehls. Beide bestanden im separaten Wiederholungslauf mit demselben Build. Der Kamerafall prüfte den Hinweis bei fehlender Rückkamera. Ein Handy mit echter Kamera und das ORB waren an diesem Lauf nicht beteiligt. Die Debug- und die unsignierte Release-APK wurden gebaut.

### Gemessene Paketfolge

Im Wiederholungslauf von `countdownUndMotorpaketeAusEchterBildpipeline` lag das erste Fahrpaket 15.017 ms nach der Startanforderung. Während des Countdowns blieben beide Motorwerte null.

| Uhrzeit auf dem Emulator | Phase | M1 | M4 |
| --- | --- | ---: | ---: |
| 18:11:20.492 | GESTOPPT | 0 | 0 |
| 18:11:21.001 | EINSPANNEN | 0 | 0 |
| 18:11:36.017 | VERFOLGEN | −350 | 350 |
| 18:11:36.106 | SUCHE | −150 | −150 |
| 18:11:36.155 | GESTOPPT | 0 | 0 |

Im früheren manuellen Versuch vor Einführung der Moduswahl wurde der Ball vor der Kalibrierung verschoben. Bei 54 px Durchmesser wurde der Zielabstand gespeichert. Nach dem Start fuhr der Roboter zum weiter entfernten Ball und meldete `ZIEL_HALT` mit M1 = M4 = 0. Beim erneuten Verschieben nach vorne zeigte der Monitor `VERFOLGEN` mit M1 = −350 und M4 = 350, anschließend wieder `ZIEL_HALT` mit beiden Werten auf null.

[Frühere Oberfläche beim manuellen Versuch mit Kasten und Dose](docs/arp-monitor.png). Der gelbe Kreis markiert den Ball. Im selben Bild sind die ausgelesenen Rohwerte beim Geradeausfahren zu sehen.

### Beobachtete Grenzen

Bei ausgelastetem Emulator wurden auch während des Einspannens Bildpausen über 500 ms beobachtet. Dann beendet die App den Startversuch und hält die Motoren auf null. Sobald aktuelle Bilder eintreffen, kann man den Timer bewusst neu starten. Die Abschaltgrenze ist für Kamera und Simulation gleich.

### Wiederholen

Im aktiven Projekt mit entsperrtem Emulator ausführen. Für die automatischen Tests das physische Board ausgeschaltet lassen. Den Kamerazugriff bei vorhandener Rückkamera vorher freigeben.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.hbrs.BallSimulationTest"
```

Der [Android-Test](app/src/androidTest/java/com/hbrs/BallSimulationTest.java) öffnet die echte MainActivity2 und löst die normalen Schaltflächen aus. Er verändert die virtuelle Szene und liest die ausgegebenen Bytes. Er setzt keine Referenz, Fahrzustände oder Motoren direkt.

| Fall | Geprüfte Beobachtung |
| --- | --- |
| Kalibrierung | Vor der Referenz bleibt der Timer gesperrt. Selbst ein programmatischer Klick startet keine Fahrt. Nach **Zurück** und erneutem Öffnen ist eine neue Messung nötig. |
| Fahrmodi | Der Einmalmodus endet nach fünf Sekunden am Ziel und bleibt bei einer Ballbewegung beendet. Im Dauermodus fährt der Roboter nach längerer Wartezeit wieder an. |
| Paketfolge | Das virtuelle Board erfasst alle Wertepaar-Übergaben. Während des Countdowns gibt es nur Nullwerte. Danach folgen Geradeausfahrt, Suchdrehung nach Ausblenden des Balls und Stopp. Der Test liest die Rohbytes zusätzlich unabhängig und prüft die Aufrufkette über `MainActivity2.motoren`, bei Bewegung auch `BildAnalyse.zeigeBild` und `BallModus.neuesBild`. Er vergleicht die Geradeausfahrt mit `BallFahrt.Befehl.GERADE`. |
| Störobjekte | Ohne Ball bleiben Referenzmessung und Fahrt gesperrt. Nach gültiger Kalibrierung sucht der Roboter bei ausgeblendetem Ball eine Runde und endet mit M1 und M4 auf null. |
| Trockentest | Mit Rückkamera und Freigabe muss ein CameraX-Bild ohne Testfeld und ohne Funk erscheinen. Ohne Freigabe wird dieser Fall übersprungen. Auf einem Gerät ohne Rückkamera prüft der Test stattdessen den Hinweis und die gesperrte Kalibrierung. |

Das sind Prüfungen konkreter Abläufe. Der Initialisierungsstopp kommt aus der Verbindungskonfiguration, manuelle Pakete kommen aus den manuellen Eingaben. Sie passieren alle dieselbe Methode `MainActivity2.motoren`. Eine Fahrt am Fahrzeug, die Funkübertragung und die physische Genauigkeit der Drehmessung sind damit nicht nachgewiesen.

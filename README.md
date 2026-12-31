# ARP – Android Robotic Project

## Aktueller Entwicklungsstand · 31.12.2026

**[BALLVERFOLGUNG-FINAL](BALLVERFOLGUNG-FINAL)** ist der aktuelle, vollständige Stand der Android-App (**ARP Ballverfolgung**, Material-3-Oberfläche, Tutorial, Simulation, Trockentest, 360°-Suche, Einmal-/Dauerverfolgung und Anleitung in `BALLVERFOLGUNG-FINAL/docs/`).

### Schnellstart in Android Studio

1. Repository klonen oder als ZIP herunterladen und entpacken.
2. In Android Studio den Unterordner **`BALLVERFOLGUNG-FINAL`** öffnen.
3. Gradle synchronisieren (JDK 21 und Android SDK 36 verwenden).
4. Android-Handy oder Emulator auswählen und **`app`** starten.

Weitere Details stehen in [BALLVERFOLGUNG-FINAL/README.md](BALLVERFOLGUNG-FINAL/README.md) und [BALLVERFOLGUNG-FINAL/BALLSIMULATION.md](BALLVERFOLGUNG-FINAL/BALLSIMULATION.md).

**Geprüft am 31.12.2026** · Debug-Build (`:app:assembleDebug`) und 24 lokale Unit-Tests (`:app:testDebugUnitTest`) im frischen Stand bestanden. Die Prüfung am Fahrzeug steht aus. [Aufgabenplan für Roman und Daniel](PROJEKTPLAN.md)

Ein Android-Handy steuert über Bluetooth einen Kettenroboter mit Open Robotic Board (ORB).

**[ARP-Android-Test](ARP-Android-Test)** bleibt als virtueller Fahrtest-Einstieg erhalten. **[AKTUELLES-PROJEKT](AKTUELLES-PROJEKT)** bleibt als bisherige gemeinsame App erhalten. Die folgenden Abschnitte beschreiben diese frühere Version mit automatischer Ausrichtung.

## Was schon funktioniert

- Vier Richtungstasten: halten zum Fahren, loslassen zum Stoppen.
- Joystick für Geschwindigkeit und Drehen: gedrückt halten, Loslassen stoppt.
- Bluetooth-Verbindung zum ORB: M1 links, M4 rechts.
- Livebild der Handykamera in einer eigenen Ansicht.
- Rote Pixel erkennen und den größten ausreichend runden Ballkandidaten mit Mittelpunkt und Durchmesser markieren.
- Beim Öffnen der Kamera stoppt die Fahrt. Nach dem Zurückwechseln bleibt der Roboter stehen.
- Optional am Ball ausrichten: langsam links/rechts drehen und innerhalb der Bildmitte stoppen.

Die HSV-Farbprüfung bleibt erhalten. OpenCV prüft die Konturen der Farbmaske auf Kreisförmigkeit über 0,85 und mindestens 200 Pixel² Fläche. Von den passenden Kandidaten wird der größte ausgewählt. Das ist eine einfache Formprüfung: Eine rote kreisförmige Scheibe kann ebenfalls passen. Nur der bewusst eingeschaltete Modus **Am Ball ausrichten** darf Drehbefehle auslösen. Er stoppt in der Bildmitte oder ohne erkannten Ball; vorwärts fährt der Roboter dabei nicht. Kamera und Fahrt müssen auf dem verwendeten Handy mit dem Roboter geprüft werden.

## Frühere Version AKTUELLES-PROJEKT in Android Studio öffnen

1. Repository klonen oder herunterladen.
2. Den Unterordner **AKTUELLES-PROJEKT** öffnen.
3. Gradle synchronisieren; JDK 21 und Android SDK 36 verwenden.
4. Handy per USB verbinden und **app** starten.
5. Auf dem Handy **Roboter 4 Tasten** öffnen.

Die [App-Anleitung](AKTUELLES-PROJEKT/README.md) erklärt Bedienung, Code, Motorberechnung und Gerätetests.

## Wo steht was?

| Pfad | Inhalt |
| --- | --- |
| [AKTUELLES-PROJEKT/](AKTUELLES-PROJEKT) | Aktuelle gemeinsame App. |
| [MainActivity2.java](AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/MainActivity2.java) | Fahrbuttons, Joystick, Bluetooth und Wechsel zur Kamera. |
| [DriveMixer.java](AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/DriveMixer.java) | Joystickwerte in Geschwindigkeiten der beiden Ketten umrechnen. |
| [DrivePadView.java](AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/DrivePadView.java) | Joystick zeichnen. |
| [CameraPreviewController.java](AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/CameraPreviewController.java) | Kameravorschau öffnen und schließen. |
| [BildAnalyse.java](AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/BildAnalyse.java) | Pixelrechnung und Markierung des roten Objekts. |
| `AKTUELLES-PROJEKT/app/src/main/java/com/hbrs/ORB/` | Kommunikation mit dem Board. |
| `ButtonDemo/`, `Fernsteuerung-2026-11-23/` | Frühere Versionen; bei der Zusammenführung unverändert gelassen. |
| [PROJEKTPLAN.md](PROJEKTPLAN.md) | Arbeitsteilung, offene Tests und Abgabe. |
| Die beiden ZIP-Dateien | Frühere Projektstände und Kursmaterial. |

## Weiterarbeiten

Neue Funktionen auf einem Branch entwickeln, prüfen und anschließend in die gemeinsame App übernehmen. Die alten Ordner dienen als Vergleich; neue Änderungen zur Ballverfolgung gehören nach `BALLVERFOLGUNG-FINAL`. Der [frühere ML-Entwurf](docs/Projektplan-2026-11-18.md) bleibt als historische Planung erhalten.

Die ORB-Klassen stammen aus dem Kursmaterial von Thomas Breuer. Herkunftshinweise stehen in den Dateien. [MIT-Lizenz](LICENSE)

# ARP – Android Robotic Project

## Aktueller Entwicklungsstand · 30.12.2026

**[ARP-Android-Test](ARP-Android-Test)** ist der Ausgangspunkt für die weitere Entwicklung des virtuellen Fahrtests. Das ganze Repository klonen und in Android Studio den Ordner `ARP-Android-Test` öffnen. Das Modul **handy** auf einem virtuellen Android-Gerät starten. Die Startklasse heißt `TestActivity`.

Der Roboter folgt dem Ball ohne Countdown, sucht ihn bei Verlust bis zu 360° und hält nach einer erfolglosen Runde an. Diese Erweiterungen laufen im Fahrtest. Die gemeinsame Android-App liegt in [BALLVERFOLGUNG-FINAL](BALLVERFOLGUNG-FINAL). Beide Ordner zusammen behalten.

**Geprüft am 30.12.2026** · Debug-Build und lokale Tests. Die Prüfung am Fahrzeug steht aus. [Aufgabenplan für Roman und Daniel](PROJEKTPLAN.md)

Ein Android-Handy steuert über Bluetooth einen Kettenroboter mit Open Robotic Board (ORB).

**[BALLVERFOLGUNG-FINAL](BALLVERFOLGUNG-FINAL)** ist die separat installierbare Version zum Testen der autonomen Fahrt. Sie wählt den rundesten roten Kandidaten, schätzt den Abstand nach einer Messung bei 50 cm und folgt dem Ball. [Zur Anleitung und zum Testablauf](BALLVERFOLGUNG-FINAL/README.md)

**[AKTUELLES-PROJEKT](AKTUELLES-PROJEKT)** bleibt als bisherige gemeinsame App erhalten. Die folgenden Abschnitte beschreiben diese Version mit automatischer Ausrichtung.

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

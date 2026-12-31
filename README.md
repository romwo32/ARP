# ARP – Android Robotic Project

Autonome Ballverfolgung für einen Kettenroboter (**mBot Ranger** mit **Open Robotic Board / ORB**) gesteuert über ein Android-Smartphone — entstanden im Rahmen des **Android Robotic Project (ARP)** an der Hochschule Bonn-Rhein-Sieg (H-BRS).

Die Rückkamera des Smartphones erkennt einen roten Ball mithilfe von HSV-Farbfilterung und OpenCV-Konturanalyse, schätzt den Abstand über eine kalibrierbare Referenzgröße und berechnet die Geschwindigkeiten der linken (`M1`) und rechten (`M4`) Kette. Die Befehle werden per Bluetooth an das ORB übertragen — oder im Debug-Build komplett ohne Roboter in der eingebauten Simulation getestet.

---

## Projektstruktur

| Pfad | Inhalt |
| --- | --- |
| [`BALLVERFOLGUNG-FINAL/`](BALLVERFOLGUNG-FINAL/) | Aktuelles, startfertiges Android-Studio-Projekt (**ARP Ballverfolgung**) inkl. Gradle-Wrapper, Unit-Tests, Debug-Simulation und App-Anleitung |
| [`docs/`](docs/) | Ablageort für Projektdokumentation, PDFs, Berichte und weitere Unterlagen (wird laufend ergänzt) |
| [`LICENSE`](LICENSE) | MIT-Lizenz |

---

## Schnellstart in Android Studio

### Voraussetzungen

- **Android Studio** (mit Android SDK **36**)
- **JDK 21** (wichtig für Gradle 8.13; unter *Settings → Build, Execution, Deployment → Build Tools → Gradle* prüfen)
- Android-Smartphone (ab Android 6.0 / API 23) **oder** Android-Emulator

### In 4 Schritten starten

1. **Repository herunterladen** — entweder per Git klonen (`git clone https://github.com/romwo32/ARP.git`) oder über **Code → Download ZIP** herunterladen und entpacken.
2. **Projekt öffnen** — in Android Studio **File → Open** wählen und den Ordner **`BALLVERFOLGUNG-FINAL`** öffnen.
3. **Gradle synchronisieren** — warten, bis Gradle CameraX und OpenCV 4.13.0 heruntergeladen und das Projekt synchronisiert hat.
4. **App starten** — Smartphone oder Emulator auswählen und **`app` ▶** starten.

> **Kein Roboter zur Hand?** Im **Debug-Build** stehen direkt auf der Startseite unter **Simulation** drei Testmodi bereit:
> - **Steuerung simulieren** (Joystick & Tasten auf virtuellem Testfeld)
> - **Ballverfolgung simulieren** (komplette Bildanalyse- & Fahrpipeline im virtuellen Testfeld)
> - **Handykamera ohne Roboter testen** (echte Kamera + virtuelles ORB mit Paketmonitor)

---

## Funktionsumfang der App

- **Manuelle Steuerung:** Richtungstasten und Joystick (`DriveMixer` / `DrivePadView`), sofortiger Stopp beim Loslassen, einstellbares Fahrtempo (`0,5×` bis `1,5×`) sowie Richtungstausch für Montageanpassungen.
- **Autonome Ballverfolgung:** HSV-Farbmaske + 3×3-Medianfilter + OpenCV-Kontur- und Kreisfaktorprüfung (`> 0,85`, mindestens `200 px²`), Auswahl des rundesten Kandidaten ohne Randanschnitt.
- **Abstandskalibrierung & Fahrmodi:** Referenzmessung am gewünschten Stoppabstand, 15-Sekunden-Einspann-Timer, Wahl zwischen **Einmal hinfahren** (5 s Zielhalt) und **Weiter verfolgen** (mit Hysterese und Stillstandserkennung).
- **360°-Rundumsuche & Sicherheit:** Automatische Suchdrehung bei Ballverlust über den Android-Drehsensor (`Game Rotation Vector`), automatischer Stopp bei Bildausfall (`> 500 ms`), Fokusverlust oder Verbindungsabbruch.
- **Benutzeroberfläche:** Material-3-Design, interaktives In-App-Tutorial und Sprachumschaltung (**Deutsch / Englisch**).

---

## Dokumentation & Unterlagen

### Bereits im Repository

- **App-Handbuch (Markdown):** [`BALLVERFOLGUNG-FINAL/README.md`](BALLVERFOLGUNG-FINAL/README.md)
- **Simulation, Architektur & Testprotokoll:** [`BALLVERFOLGUNG-FINAL/BALLSIMULATION.md`](BALLVERFOLGUNG-FINAL/BALLSIMULATION.md)
- **App-Anleitung als PDF / DOCX:** [`BALLVERFOLGUNG-FINAL/docs/ARP-Ballverfolgung-Anleitung.pdf`](BALLVERFOLGUNG-FINAL/docs/ARP-Ballverfolgung-Anleitung.pdf) · [`ARP-Ballverfolgung-Anleitung.docx`](BALLVERFOLGUNG-FINAL/docs/ARP-Ballverfolgung-Anleitung.docx)
- **Tutorial-Screenshots:** [`BALLVERFOLGUNG-FINAL/docs/ARP-Tutorial-Screenshots.zip`](BALLVERFOLGUNG-FINAL/docs/ARP-Tutorial-Screenshots.zip)

### Projektdokumentation & weitere PDFs

Weitere Projektdokumente (Abschlussbericht, PDFs, Konstruktions- und Versuchsbelege) werden im Ordner [`docs/`](docs/) abgelegt.

---

## Build & Tests (Kommandozeile)

Im Ordner `BALLVERFOLGUNG-FINAL` mit **JDK 21**:

```powershell
# Windows (PowerShell)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

```bash
# macOS / Linux
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Die erzeugte Debug-APK liegt anschließend unter `BALLVERFOLGUNG-FINAL/app/build/outputs/apk/debug/app-debug.apk`.

---

## Hinweise & Lizenz

- Die ORB-Kommunikationsklassen unter `BALLVERFOLGUNG-FINAL/app/src/main/java/com/hbrs/ORB/` stammen aus dem Kursmaterial von Prof. Dr. Thomas Breuer (Herkunftshinweise stehen in den jeweiligen Quelldateien).
- Frühere Entwicklungsstände und Archivdateien wurden aus dem aktuellen Branch entfernt, bleiben aber über die Git-Historie vollständig erhalten.
- Lizenz: [MIT-Lizenz](LICENSE)

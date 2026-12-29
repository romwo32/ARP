# Ballverfolgung – Aufgabenplan für Roman und Daniel

**Hochschule Bonn-Rhein-Sieg · Android Robotic Project · 29.12.2026**

Roman übernimmt Aufbau, Dokumentation und Abgabe. Daniel übernimmt App, Tests und Bildschirmaufnahmen. Beide können sofort parallel anfangen. Die Kalibrierung und die Fahrversuche folgen erst am gemeinsamen Hardwaretermin.

## Gemeinsamer Stand

- [x] Die Abgabe besteht laut LEA-Abgleich aus der Projektdokumentation als PDF und den übrigen Unterlagen als geordnetem ZIP-Archiv.
- [x] Beide haben den Projektstand gesichtet. Die 20-seitige Dokumentation liegt als Arbeitsfassung vor.
- [x] Die App [BALLVERFOLGUNG-FINAL](https://github.com/romwo32/ARP/tree/461bd98152c1694f61a72d04dcb7e02ae357045b/BALLVERFOLGUNG-FINAL) entspricht dem Projektordner READY bei Roman. Basis ist Commit 461bd98. Für neue Änderungen verwenden wir diesen App-Ordner.
- [x] Fotos, zwei Konstruktionsansichten, das 3MF-Modell und das Quellenarchiv des Halters liegen bei Roman.
- [x] Roman hat Gradle synchronisiert und die Testbefehle laut Tagesplan ausgeführt. Die Ergebnisse sind noch zu belegen.

## Daniel · App und Tests ohne Fahrzeug

- [ ] **Zuerst den Build sichern.** Im App-Ordner einen eigenen Branch anlegen. Debug-Build, Unit-Tests und Lint ausführen. Commit, Datum, Ergebnis und gegebenenfalls erste Fehlermeldung festhalten.
- [ ] **Bedienung verbessern.** In der Kameraansicht verständlich anzeigen, warum „Folgen“ gesperrt ist. Fehlende Verbindung, fehlenden Ball und fehlende Referenz unterscheiden. Vorhandene Startsperren unverändert lassen.
- [ ] **Änderung testen.** Mit simuliertem Bluetooth prüfen, dass „Folgen“ erst mit Verbindung, aktuellem Ball und Referenz verfügbar ist. Nach Kamera-Neustart muss eine neue Referenz erforderlich sein.
- [ ] **Gerätetests dokumentieren.** Android-Tests im Emulator oder auf einem Testhandy durchführen. Bestanden, fehlgeschlagen und übersprungen getrennt zählen. Die 41 Tests vom 16.12. gehören zur früheren App.
- [ ] **Drei Screenshots und eine kurze Demo liefern.** Startansicht, Kamera ohne Verbindung sowie „Bild und Farbe“ aufnehmen. Falls ein Kamerabild fehlt, den tatsächlichen Zustand zeigen. Simulationen kennzeichnen.
- [ ] **An Roman übergeben.** Änderungen als Pull Request einreichen. Testbericht, bereinigte Screenshots und Demo dem geprüften Commit zuordnen.

## Roman · Aufbau, Bericht und Abgabe

- [ ] **Kapitel 5 aktualisieren.** Die bisherige Aussage über fehlende Modelle korrigieren. Platte mit 80 × 32 × 5 mm, acht 4-mm-Bohrungen und verstellbarem Kugelgelenk als Konstruktionsdaten beschreiben. Die Passform am Roboter ist noch ungeprüft.
- [ ] **Abbildungen auswählen.** Halter, Draufsicht auf das Board und Explosionsansicht beschriften. Personen und private Bildschirminhalte ausschließen. KI-Entwürfe getrennt von Fotos kennzeichnen.
- [ ] **Druckquellen prüfen.** Eigenen Adapter und übernommene Originalteile unterscheiden. Modellquelle und Lizenz der Fremdteile vor öffentlicher Weitergabe klären. Druckprofil, Material und Dauer nur aus belegten Angaben übernehmen.
- [ ] **Repository aufräumen.** Im Haupt-README den Arbeitsordner richtig benennen. Den früheren ML-Plan als historischen Entwurf kennzeichnen. Plan und geprüfte Projektdaten übernehmen, ohne lokale Pfade, Schlüssel, Caches oder Chatprotokolle zu veröffentlichen.
- [ ] **Nach Daniels Übergabe** Bedienung, Testergebnisse und Screenshots einarbeiten. Kapitel 8, Quellen, Bildnummern, Datum und Commit abgleichen. Das aktuelle Prüfblatt steht im Anhang C auf Seite 20.
- [ ] **Abgabepaket erstellen.** PDF separat exportieren. Android-Projekt inklusive Wrapper, zulässige Druckdateien, Belege und Demo ins ZIP legen. ZIP probeweise entpacken und Projekt öffnen.

## Gemeinsam · Abschluss ohne Roboter

- [ ] Roman prüft Daniels App-Änderung. Daniel prüft Romans Kapitel zu Aufbau und Tests. Den gemeinsamen Abgabestand erst nach der Gegenprüfung festlegen.
- [ ] Vorführung aufteilen. Roman erklärt Aufbau, Referenz und Grenzen. Daniel zeigt Bedienung, Kreisfaktor, Lenkung und Abbruch bei Zielverlust.
- [ ] Roman bestätigt Frist und Vorführtermin in LEA. Falls die Hardware erst danach verfügbar ist, die Nachreichung mit Prof. Breuer klären. Upload und Bestätigung nach gemeinsamer Freigabe sichern.

## Erst mit Pixel 7, Ball und mBot Ranger

- [ ] **Roman** montiert das Smartphone und protokolliert Ballgröße, Kameraausrichtung, Stromversorgung und Motoranschlüsse. Bei 50 cm die Referenz aufnehmen und bei 75 und 100 cm gegenprüfen.
- [ ] **Daniel** prüft am aufgebockten Fahrzeug Kettenrichtung, Stopp, Zielverlust und Funkabbruch. Bei ungeklärtem Abschaltverhalten keine Bodenfahrt beginnen.
- [ ] **Beide** testen den ruhenden und den rollenden Ball. Endabstand, Bremsweg, Rutschen und Stabilität erfassen. Das externe Prüfteam bewertet die tatsächlichen Versuche.

Die 50-cm-Funktion ist bereits programmiert. Eine reale Zuordnung von Pixelbreite und Abstand fehlt. Die Werte 40 und 45 cm sind Schaltschwellen im Code. Sie belegen keinen gemessenen Anhalteweg.

# ARP · Android-Fahrtest

**Arbeitsstand vom 30.12.2026** · Für die Weiterentwicklung das gesamte Repository klonen. In Android Studio diesen Ordner öffnen, Gradle synchronisieren, das Modul **handy** und ein virtuelles Android-Gerät auswählen und **Run** drücken. Die Startklasse ist [TestActivity](handy/src/main/java/com/hbrs/TestActivity.java). Der Emulator benötigt kein verbundenes Handy.

Die Simulation liegt in [versuch](versuch/com/hbrs). Für gemeinsame Änderungen an der Bildverarbeitung und Fahrlogik bearbeitet ihr die [Originalklassen](../BALLVERFOLGUNG-FINAL/app/src/main/java/com/hbrs). Das Modul `handy` kompiliert sie direkt mit.

Hier steckt die Simulation an den beiden Enden der Android-App. Eine virtuelle Kamera erzeugt Pixel. Ein virtueller Kettenroboter liest die Motorpakete. Dazwischen laufen die Android-Klassen der App einschließlich OpenCV, Kalibrierung und Stopp.

## Die installierte Original-App testen

1. Den echten Roboter ausschalten. Das Handy entsperren und über USB-Debugging oder drahtloses Debugging mit dem PC verbinden. Es darf genau ein Handy verbunden sein.
2. **Original-App-testen.cmd** auf dem PC doppelklicken. Das Fenster offen lassen.
3. Der Starter prüft das Paket `com.hbrs.arp.ballverfolgung`. Fehlt es, installiert er die vorhandene Debug-APK aus `BALLVERFOLGUNG-FINAL`. Eine abweichende Installation wird nicht überschrieben. Der SHA-256-Wert muss mit der lokalen APK übereinstimmen.
4. Eine kleine, separat signierte Android-Testinstallation mit demselben Entwicklungsschlüssel öffnet die echte `MainActivity2` im Prozess dieser App. Der Test tauscht die Hardwareverbindung zur Laufzeit aus. Die originale APK bleibt unverändert.
5. Mit der Android-Zurück-Taste den Test beenden. Ein normaler Start der App über ihr Symbol verwendet wieder die echte Hardware.

**Automatischer-Test.cmd** prüft auf demselben Weg die Referenzmessung, den direkten Fahrtbeginn, den Zielstopp, das Wiederanfahren und den Suchstopp nach einer Umdrehung. Das Ergebnis erscheint im Windows-Fenster. Das Handy währenddessen entsperrt lassen und nicht bedienen.

Beide Starter installieren oder aktualisieren nur das separate Testpaket, falls die Original-App bereits vorhanden ist. Die Testinstallation braucht kein eigenes Startsymbol. Die Einstellungen unter „Bild und Farbe“ werden beim Test der Original-App wie gewohnt in dieser App gespeichert.

## Ohne PC auf dem Handy

Die Datei [handy-debug.apk](handy/build/outputs/apk/debug/handy-debug.apk) aufs Handy übertragen und installieren. **ARP Fahrtest** läuft neben der echten App. Das ist eine eigene Android-App, die dieselben Quelldateien direkt aus dem Projekt kompiliert. Sie benötigt weder Kamera- noch Bluetooth-Rechte. Für den Test der bereits installierten Original-APK verwende den Windows-Starter oben.

## Den Ball setzen

- Das Testfeld misst zuerst mit der echten Funktion „50 cm merken“ einen mittigen Ball. Danach erscheint er weiter weg.
- Tippe im Feld auf die gewünschte Position. Außerhalb des blauen Sichtfelds beginnt eine Suche. War die Automatik aus, drückt der Test bei erfolgreicher Erkennung einmal die echte Taste „Folgen“. Die Fahrt beginnt sofort. Du kannst auch direkt „Folgen“ oder „Nur ausrichten“ drücken.
- Ziehe den Ball während der Fahrt in eine Kurve. Der enge hellblaue Bereich markiert die Mitte. Der gestrichelte Kreis zeigt den gewünschten Abstand von 40 cm. Das kleine Kamerabild darunter zeigt die Auswertung von OpenCV.
- Erreicht der Roboter den Zielabstand, verfolgt er den Ball seitlich durch Drehen und fährt bei über 45 cm weiter.
- Verschwindet der Ball beim Folgen, dreht sich der Roboter auf der Stelle. Erkennt OpenCV den Ball wieder, folgt der Roboter ihm sofort weiter. Nach einer vollen Drehung ohne Treffer erscheint „Ball nicht im Sichtfeld“. Mit „Suche“ oder einem neuen Tipp startest du wieder. „Ball aus“ und „Ball ein“ simulieren den Verlust.
- Die Suchfunktion im Fahrtest liest den simulierten Drehwinkel aus. Die normale App für den echten Roboter bleibt unverändert.
- „Stopp“ hält an. „Reset“ stellt den Versuch an den Anfang und misst erneut. „Manuell“ gibt Joystick und Tasten frei. Die Schaltfläche für die Kamera kehrt zum Versuch zurück.
- Die Werte M1 und M4 sind die Rohwerte im ORB-Paket. Bei normaler Vorwärtsfahrt ist M1 wegen der Montage negativ und M4 positiv.

## Welche Teile laufen wirklich?

| Teil | Im Versuch |
| --- | --- |
| Handy-Kamera und CameraX-Aufnahme | Ein Testbild mit 640 × 300 Pixeln ersetzt die Aufnahme. |
| Bildanalyse | Die echte `BildAnalyse.analyze()` liest das Bild über `ImageProxy.toBitmap()`. Die App erkennt die Farbe und sucht die rundeste Kontur mit OpenCV. |
| Steuerung | Der echte `BallModus` und `BallFahrt` bestimmen den Fahrbefehl. Die App erzeugt über `MainActivity2.motoren()` die ORB-Werte. |
| Bluetooth und Board | Der Funkweg bleibt aus. Der Test liest die Daten aus `ORB.fill()` vor dem Bluetooth-Transport. |
| Mechanik | Das Modell rechnet mit 22 cm Spurweite, 80° horizontalem Sichtfeld und etwa 26 cm/s bei Motorwert 350. Schlupf, Verzögerungen und Bremsweg sind nicht vermessen. |

Ein Test mit realer Kamera, wechselndem Licht und echten Ketten bleibt erforderlich. Wenn die Bilddrehung in der Original-App eingeschaltet ist, wirkt sie auch im Test. Zum Probieren einer normalen Montage in „Bild und Farbe“ die Drehung ausschalten.

## Quellcode und Build

- [Fahrversuch.java](versuch/com/hbrs/Fahrversuch.java) verbindet Testbild, originale Oberfläche und echte Motorpakete.
- [Testfeld.java](versuch/com/hbrs/Testfeld.java) berechnet die virtuelle Welt und die Kamerapixel.
- [OriginalAppTest.java](test/com/hbrs/OriginalAppTest.java) startet die installierte APK interaktiv oder automatisch.

Den Ordner `ARP-Android-Test` in Android Studio öffnen. Das Originalprojekt muss in `../ARP-Final/BALLVERFOLGUNG-FINAL` oder `../BALLVERFOLGUNG-FINAL` liegen. Für einen direkten Start ohne Original-APK das Modul `handy` wählen. Die Ausgaben des Tests bleiben im Testprojekt.

```powershell
.\gradlew.bat :handy:assembleDebug :original:assembleDebugAndroidTest :original:testDebugUnitTest :handy:lintDebug
```

Der Windows-Starter erwartet die APK aus dem normalen Debug-Build der fertigen App. Wenn ihr die App ändert, baut auch diese Debug-APK und den Test neu. Auf dem Handy muss genau diese Version installiert sein.

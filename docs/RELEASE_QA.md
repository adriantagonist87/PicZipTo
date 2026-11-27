# Abnahme für PicZipTo 1.0.0

## Ergebnis

Die signierte Release-APK wurde auf zwei ARM64-Emulatoren installiert. Als unabhängiger Empfänger diente eine Test-App mit eigener Android-UID. Sie öffnete das über das System-Teilen-Menü erhaltene JPG und verglich den SHA-256-Wert mit der MediaStore-Ausgabe. Der SHA-256-Wert der Eingabedatei blieb in diesen Läufen gleich. Alle Bildquellen waren synthetisch.

| Umgebung | Geprüfte Strecke |
| --- | --- |
| Android 14, API 34, Galaxy-S24-Ultra-AVD, arm64-v8a | JPG aus SAF und fremdem Sharesheet, EXIF, Stempel, MediaStore, Teilen, benanntes Profil, Zielgröße, Prozesswiederherstellung, Rotation, 50-MP-Quelle |
| Android 17, API 37, Medium-Phone-AVD, arm64-v8a | Echtes HEIC aus SAF und fremdem Sharesheet bis zum JPG im Testempfänger, Profile, Overlay/Leiste, SDR-Ausgabe, Rotation sowie 12- und 200-MP-JPG bei begrenzter Ausgabekante |
| ARM64 ohne Jpegli-Bibliothek | Zweiter signierter Build mit `-PsystemJpegOnly=true`, Profil Ausgewogen gewählt. Angezeigter System-Fallback, Zielgröße, Neustart und Export auf API 34 erfolgreich |
| Physisches Android-Gerät | Keines angeschlossen. Kameralieferanten, thermisches Verhalten, Mail-/Messenger-Apps und OEM-spezifische HEIC-Varianten bleiben auf Hardware zu prüfen |
| API 29 und Nicht-ARM64 | Mindest-SDK und System-Fallback im Paket. Kein Gerät mit diesen konkreten Konfigurationen getestet |

## Reproduzieren

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest assembleRelease
shasum -a 256 -c BRANDING_SHA256.txt
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
zipalign -c -P 16 4 app/build/outputs/apk/release/app-release.apk
```

Sechs JVM-Tests und sechs Instrumentationstests pro Emulator bestanden. Android Lint meldete bei der Abnahme keine Fehler. Die Warnungen betreffen unter anderem neuere Bibliotheksversionen, ein inkompatibles Lint-Prüfmodul einer AndroidX-Abhängigkeit und Icon-Konventionen. Der Markenauftrag gibt das unveränderte, farbige Motiv vor. Das Release-Manifest enthält die app-eigene signaturgeschützte AndroidX-Empfängerberechtigung. Internet-, Standort- und pauschale Medienberechtigungen sind im Release nicht enthalten.

Für die interaktive Systemprüfung die Release-APK und das Test-APK installieren. Der externe Testempfänger ist ausschließlich im Testpaket enthalten. Beispiel mit einem englischsprachigen Android-Emulator:

```sh
adb -s emulator-5554 install -r app/build/outputs/apk/release/app-release.apk
adb -s emulator-5554 install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
python3 tools/emulator_smoke.py "$(command -v adb)" emulator-5554 app/src/androidTest/assets/label.heic --probe --encoder Jpegli --rotate --restore
```

Zusätzliche synthetische Quellen lassen sich mit `java tools/Fixture.java test.jpg 8192 6144` erzeugen. Der Testname im geprüften MediaStore-Album beginnt mit dem voreingestellten Präfix `PicZipTo`. Für die Systemprüfung einen Test-AVD verwenden. Der Ablauf ändert dessen aktives App-Profil und entfernt die von ihm angelegten Testmedien.

## Anforderungsmatrix

| ID | Nachweis |
| --- | --- |
| P-01 | Launcher- und SEND-Filter, Label und freigegebenes Icon im Paket. Start über Activity und Auswahl aus dem System-Sharesheet |
| P-02 | Fremde Test-App teilt eine Content-URI mit temporärem Leserecht |
| P-03 | Android-Dateiwähler geöffnet, synthetisches Bild aus Downloads ausgewählt und verarbeitet |
| P-04 | SHA-256 der Eingabe vor und nach Speichern/Teilen identisch |
| P-05 | Synthetische EXIF-Aufnahmezeit und Koordinaten mit negativem Längengrad geprüft. GPS-freie Eingabe ebenfalls geprüft |
| P-06 | Orientierungen 1, 2, 3, 6 und 8 anhand von Dimensionen und Pixelpositionen geprüft |
| P-07 | Proportionale Kantenbegrenzung, Originalgröße, Rundung, kein Hochskalieren. 3200 × 2400 wurde zu 2560 × 1920 |
| P-08 | Qualität 40–100, Standard 88. Reale Ergebnisse mehrerer Qualitätsstufen im Benchmark |
| P-09 | Datum, Uhrzeit, GPS und Freitext getrennt. Tests für leere Werte, Datenschutzschalter und Unicode |
| P-10 | Gemeinsamer Renderer für Editor und Ausgabe. Ergebnisansicht aus dem encodierten JPEG. Verschiebbarer Originalpixel-Ausschnitt |
| P-11 | Neue JPG-Datei unter Pictures/PicZipTo über MediaStore, temporäres IS_PENDING während des Schreibens |
| P-12 | Externer Empfänger liest das JPG aus FileProvider mit befristeter Freigabe, prüft Hash und Decoder |
| P-13 | Einzelner Verarbeitungsworker, Abbruch zwischen Verarbeitungsschritten und Encodes, Ergebnis nach Rotation und Prozesswiederherstellung |
| P-14 | Beide Marken-SHA-256 geprüft, README-/App-Header proportional, Launcher-Ressource aus dem Icon abgeleitet |
| P-15 | Synthetische echte HEIC-Datei auf beiden Plattformen verarbeitet. Fehlerpfade für ungültige Quelle und fehlende Freigabe geprüft |
| P-16 | Lokale PNG-Kopie bleibt nach Entfernen der Quell-URI nutzbar. Alphakanal und Seitenverhältnis geprüft |
| P-17 | Mehrzeiliger Text und Platzhalter, Umlaute und Sonderzeichen im Token- und Render-Test |
| P-18 | Bild plus zusätzliche Leiste mit umbrochenem Text und Logo. Fotohöhe bei deaktiviertem Stempel unverändert |
| P-19 | Drei Voreinstellungen und benutzerdefinierte Profile, Duplizieren, Umbenennen, Zurücksetzen. Persistenz nach App-Neustart geprüft |
| P-20 | Jpegli aus festem Commit mit NDK r30 für ARM64 gebaut. Encode auf zwei Emulatoren, unabhängige Dekodierung und Detailcrops |
| P-21 | Echter Build ohne Native-Bibliothek mit sichtbarem Android-JPEG-Fallback geprüft |
| P-22 | Ziel in KB/MB mit Mindestqualität, maximal acht Versuche, erreichbares und unerreichbares Ziel per Dateilänge geprüft |
| P-23 | Eingabe-/Ausgabe-Bytes, Prozent, Auflösungen, Encoder, Einstellung, Versuche und Verarbeitungsdauer werden aus dem Lauf angezeigt |
| P-24 | JVM-, Instrumentation-, UI- und Encodertests mit reproduzierbarer synthetischer Fixture und Rohmessungen im Repository |

## Grenzen der Prüfung

- HEIC hängt vom installierten Decoder ab. Getestet wurden ein reguläres HEIC sowie synthetische Display-P3-/Gainmap-Eingaben für den SDR-Ausgabepfad. Eine farbmetrische Vermessung von HDR-Kamerafotos steht aus.
- Originalauflösung ist auf den verfügbaren Arbeitsspeicher begrenzt. Zu große Ausgaben werden mit einem Hinweis auf eine kleinere Kante abgewiesen. Getestet wurden Größenlimit, ungültige Daten, Cache-Alterung und Abbruch. Ein komplett gefülltes Speichermedium wurde nicht simuliert.
- Abbruch während eines laufenden Plattform- oder JNI-Aufrufs greift nach dessen Rückkehr. Geteilte Dateien bleiben während der Freigabe verfügbar. Alte temporäre Dateien werden beim nächsten Start nach 48 Stunden bereinigt.
- Mehrfachimport ist eine spätere Erweiterung. Version 1.0.0 verarbeitet ein Foto pro Vorgang.

## GPS-Korrektur in 1.0.1

Auf API 34 reproduzierte Version 1.0.0 den Befund bei einer fremden MediaStore-Freigabe mit einem synthetischen, geotaggten JPEG. Die übergebene Version enthielt für die App keine lesbaren Koordinaten. Beim Import der unveränderten gemeldeten Originaldatei aus dem privaten Testcache las derselbe EXIF-Reader die Koordinaten. Persönliche Aufnahmen und Koordinaten gehören nicht zum Testkorpus.

Auf API 34 und 37 wurde der Weg von „GPS in dieser Freigabe nicht lesbar“ über den Android-Berechtigungsdialog bis „GPS vorhanden“ geprüft. Außerdem geprüft wurden die Ablehnung und die erneute Verarbeitung mit bereits erteilter Freigabe. Das Manifest der Version 1.0.1 deklariert dafür `ACCESS_MEDIA_LOCATION`. Das Lesen bezieht sich auf Standortmetadaten des Fotos. Der sichtbare GPS-Stempel wird weiterhin separat im Profil aktiviert.

Für die Wiederholung auf einem Test-AVD die Release-App installieren und die Aufnahmeortberechtigung zunächst entziehen. Dann eine synthetische Datei über den MediaStore einer anderen UID teilen:

```sh
python3 tools/emulator_smoke.py "$(command -v adb)" emulator-5556 app/src/androidTest/assets/label-gps.jpg --photo-gps allow
python3 tools/emulator_smoke.py "$(command -v adb)" emulator-5556 app/src/androidTest/assets/label-gps.jpg --photo-gps granted
```

Für den Ablehnungsfall die Berechtigung auf dem Test-AVD zurücksetzen und `--photo-gps deny` verwenden. Alle drei Varianten prüfen anschließend Speichern und Teilen. Herstellerspezifische Galerie-Freigaben wurden nicht auf einem physischen Smartphone getestet.

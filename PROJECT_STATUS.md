# PicZipTo 1.6.2

Das [GitHub-Repository](https://github.com/adriantagonist87/PicZipTo) ist öffentlich. Die [bebilderte Anleitung](README.md) zeigt die Einstellungen, den Original/Export-Vergleich und die fertigen Wasserzeichen.

| Meilenstein | Ergebnis | Nachweis |
| --- | --- | --- |
| M0 · Android und Branding | Natives Projekt mit verifizierten PNG-Mastern, Launcher-Icon, Compose und Material 3 | [Build-Anleitung](README.md) |
| M1 · JPG-Schnellworkflow | Share-Eingang, EXIF, Skalierung, Stempel, MediaStore und Weiterteilen auf Emulator geprüft | [Abnahme](docs/RELEASE_QA.md) |
| M2 · Editor und Profile | HEIC, Benutzer-PNG, Platzhalter, Overlay/Leiste, Profilverwaltung, Live-Vorschau und 100-%-Ansicht | [Anforderungsmatrix](docs/RELEASE_QA.md) |
| M3 · Jpegli | ARM64 selbst gebaut und auf Android 14 und 17 gemessen. System-Fallback separat geprüft | [Native-Build](docs/NATIVE_BUILD.md) · [Messungen](docs/BENCHMARK.md) |
| M4 · Zielgröße | Begrenzte Qualitätssuche, Mindestqualität und nachvollziehbare Zielverfehlung | [Prüfprotokoll](docs/RELEASE_QA.md) |
| M5 · Release | Signierte APK, lokaler Build, JVM-Tests, Lint und Emulatorabnahme | [Release](https://github.com/adriantagonist87/PicZipTo/releases/latest) |

Die Release-APK ist für Android ab API 29 vorgesehen. Getestet wurden ARM64-Emulatoren mit API 34 und 37. Ein physischer Kamera-/Galerietest ist offen. Änderungen verteilen sich auf `app/` für die Anwendung und Tests, `native/` und `tools/` für den Encoder und die Systemprüfung, `docs/` für die Abnahme sowie `.github/workflows/` für den CI-Build. Die Bild- und Übergabedateien sind unter den ursprünglichen Namen erhalten. `MANIFEST_SHA256.txt` beschreibt den Stand des gelieferten ZIPs vor Fortschreibung der Projektdokumente.

Version 1.0.1 ergänzt die optionale Android-Freigabe für Aufnahmeorte. Die Vorschau unterscheidet die Lesbarkeit der übergebenen Daten vom Inhalt des Originals. [GPS-Abnahme](docs/RELEASE_QA.md#gps-korrektur-in-101)

Der lokale WLAN-Updater hat auf einem physischen Galaxy S24 Ultra dieselbe APK-Prüfsumme wie beim stabilen GitHub-Release v1.0.1 bestätigt. Die bereits installierte Version konnte auf dem Gerät bleiben. [Release-Ablauf](docs/11_PROJECT_GOVERNANCE.md#stabile-releases-auf-dem-galaxy-s24)

Version 1.1.0 ergänzt Mehrfachfreigaben, den synchronen Original/JPG-Vergleich, direkt bedienbare Umwandlungseinstellungen und die schwarze Beschriftungsleiste. PNG und WebP können als JPG exportiert werden. [Abnahme](docs/13_ACCEPTANCE.md#version-110)

Version 1.2.0 verarbeitet die komplette Galerieauswahl mit einem Profil und übergibt alle JPGs in einem gemeinsamen Share-Intent. Der Vergleich bietet direkte Zoomstufen für 100 % und 1.500 %. Die optionale Schärfung auf Originalpixeln wirkt auch im Stapel. [Abnahme](docs/13_ACCEPTANCE.md#version-120)

Version 1.2.1 unterscheidet die drei Schärfungsstufen auch nach der Verkleinerung und JPEG-Kodierung. Messwerte an einer weichen Kante und an feiner Textur stehen in der [Abnahme](docs/13_ACCEPTANCE.md#version-121).

Version 1.3.0 ergänzt die automatische Übergabe eingehender Galerieauswahlen, vier kompakte Einstellungsbereiche und eine bildschirmfüllende Ansicht mit Zwei-Finger-Zoom. [Abnahme](docs/13_ACCEPTANCE.md#version-130)

Version 1.3.1 erhält beim Speichern und Weiterteilen den ursprünglichen Bildnamen. Präfix und Suffix sind je Profil frei kombinierbar. [Abnahme](docs/13_ACCEPTANCE.md#version-131)

Version 1.3.2 erhält beim Speichern und Teilen die verfügbaren GPS-, Aufnahmezeit- und Kameradaten jedes Fotos. Die EXIF-Übernahme ist pro Profil abschaltbar. [Abnahme](docs/13_ACCEPTANCE.md#version-132)

Version 1.4.0 ergänzt JPEG XL und AVIF als Eingabe- und Ausgabeformate mit Qualität, Kodieraufwand bzw. Tempo und AVIF-Farbabtastung. Vorhandene Profile behalten JPG. [Abnahme](docs/13_ACCEPTANCE.md#version-140)

Version 1.4.1 bietet JPG und JPEG XL. Die native JPEG-XL-Bibliothek wird separat gebaut. Vorhandene AVIF-Profile verwenden nach dem Update JPEG XL. [Abnahme](docs/13_ACCEPTANCE.md#version-141)

Version 1.5.0 ergänzt die Ordnerwahl, bestätigte Original-Ersetzung, Updateprüfung und JSON-Profilsicherung. [Anleitung](README.md#update--backup)

Version 1.6.0 ergänzt den optionalen Android-Zugriff auf alle Dateien und eine eigene Auswahl für beschreibbare Geräteordner bis zur Speicherwurzel. Der Download-Hauptordner steht auch ohne Sonderzugriff zur Verfügung. Beide Wege funktionieren als Standardziel und für einen einzelnen Export. [Abnahme](docs/13_ACCEPTANCE.md#version-160)

Version 1.6.1 berücksichtigt den Filepicker auch beim automatischen Weiterteilen. Das Exportmenü verwendet den fertig verarbeiteten Stapel für alle vier Aktionen. [Abnahme](docs/13_ACCEPTANCE.md#version-161)

Version 1.6.2 zeigt im manuellen und automatischen Exportmenü vier gleich gestaltete Schaltflächen. [Screenshot](docs/anleitung/exportaktionen.png)

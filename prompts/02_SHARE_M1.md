# Codex-Auftrag 02: M1, Bild aus Android teilen, beschriften, wieder teilen

Lies `AGENTS.md`, `docs/01_PRODUCT_REQUIREMENTS.md`, `docs/02_TECHNICAL_ARCHITECTURE.md`, `docs/03_IMAGE_PIPELINE.md`, `docs/05_METADATA_STAMPS_FRAMES.md`, `docs/07_ANDROID_IO_PRIVACY.md`, `docs/09_ROADMAP.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Implementiere für ein echtes JPEG eine vollständig funktionierende Android-Strecke: Galerie/Kamera -> Android `Teilen` -> PicZipTo -> EXIF -> 2560-px-Resize und JPEG-Qualität 88 -> sichtbarer Datum-/GPS-Stempel -> Vorschau -> als JPG speichern oder direkt weiterteilen.

## Funktionale Arbeitsschritte

1. Registriere eine exportierte Share-Empfänger-Activity mit korrektem `ACTION_SEND`-Intent-Filter für Bilder, Empfang via `EXTRA_STREAM` und `ClipData`.
2. Nutz `ContentResolver` für `content://`; keine vermeintlichen Dateipfade erfinden. URI-Berechtigungen respektieren und erforderlichen Cache sauber verwalten.
3. Ergänze einen direkten `Foto auswählen`-Weg über System-Photo-Picker oder SAF.
4. Lies mit AndroidX `ExifInterface` vor dem Encoding Aufnahmezeit, GPS und Orientierung. Fehlende Werte `null`, keine Gerätezeit als Ersatz.
5. Dekodiere große Fotos mit `ImageDecoder` speicherbewusst. Orientation/EXIF genau einmal berücksichtigen, nicht unbeabsichtigt hochskalieren.
6. Biete zwei einfache Einstellungen an: maximale Bildkante (Default 2560 px, inklusive `Originalgröße`) und JPEG-Qualität 40 bis 100 (Default 88). Einstellungen lokal merken.
7. Rendere optionales Aufnahmedatum und optionales GPS lesbar auf dem Bild. Erstes Stempellayout darf fest vorgegeben sein; lege die Trennung für einen späteren Editor an.
8. Encode als valides JPG mit Android-Systemencoder, zeige finalen Wert Original-/Exportgröße und tatsächliche Laufzeit.
9. Erstelle eine klare Compose-Vorschau mit erreichbaren Aktionen `Speichern` und `Teilen`.
10. Speichern via MediaStore im separaten Album/Ordner, Teilen via `FileProvider` oder geeignetem `content://`, MIME `image/jpeg`, Leseberechtigung und Sharesheet.
11. Verhindere Bildverarbeitung auf UI-Thread; Abbruch-/Fehlersituation und Zustandswechsel dürfen kein defektes Ergebnis melden.

## Ausdrücklich noch nicht nötig

Freier Rahmeneditor, PNG-Logowahl, mehrere Bilder, Jpegli-Native-Integration, Ziel-KB-Modus, KI-Bildanalyse. Diese sind in späteren Phasen verbindlich eingeplant, dürfen die erste App nicht blockieren.

## Prüfungen

- Bild mit EXIF Datum/GPS, Bild ohne GPS, Hochkantfoto mit EXIF Orientierung.
- Ausgabe ist korrekt lesbares JPG und Original ist unverändert.
- Eingang per echter Android-Share-Funktion und Export an Mail-/Messenger-Ziel.
- Build, Unit Tests und Lint ausführen. Echte Gerätetests oder Emulator ausdrücklich als getestet oder ausstehend kennzeichnen.

## Abgabe

Gib APK-Pfad, Testergebnisse, Bearbeitungszeit eines Beispielbildes (falls messbar), offene Defizite und die nächsten Schritte laut `prompts/03_EDITOR_M2.md` an. Keine ungetesteten Erfolgsbehauptungen.

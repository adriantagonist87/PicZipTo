# PicZipTo: Produktanforderungen und Scope

## Vision

PicZipTo ist eine schnelle, native Android-App mit lokaler Bildverarbeitung, die ein gerade aufgenommenes Foto innerhalb weniger Bedienhandlungen für Baudokumentation, E-Mail und Messenger vorbereitet. Sie reduziert Bildabmessungen und Dateigröße, kann Aufnahmedaten sichtbar einbrennen, individuelle Texte und Logos hinzufügen, einen Rahmen erzeugen und das Ergebnis sofort weiterteilen.

Die Android-App wird **eigenständig** entwickelt. Eine komplexe KI-gestützte Stapelverarbeitung am PC ist ein anderes Produkt und gehört ausdrücklich nicht in dieses Repository. Die Android-App soll nicht mit einer Desktop-Engine, Serverdiensten oder einem KI-Modell gekoppelt werden.

## Primärer Anwenderfall

1. Nutzer fotografiert eine technische Installation, etwa Verteilung, Typenschild, Leitungen oder Mangelstelle.
2. Er wählt in Galerie oder Kamera das Android-Teilen-Menü und dann `PicZipTo`.
3. PicZipTo übernimmt das Bild ohne zerstörerischen Originalzugriff, erkennt Aufnahmezeit und gegebenenfalls GPS, lädt das zuletzt verwendete Profil.
4. PicZipTo reduziert die Datei ohne unnötige Wartezeit, erzeugt Stempel/Rahmen und zeigt eine lesbare Vorschau.
5. Nutzer tippt auf `Teilen` und wählt zum Beispiel die E-Mail-App, oder tippt auf `Speichern`.
6. Eine spätere erneute Verwendung soll das zuletzt aktive Profil nicht jedes Mal neu abfragen.

## MVP, verbindlich

| ID | Anforderung | Akzeptanz |
| --- | --- | --- |
| P-01 | Native Android-App mit `PicZipTo` als Label | Im Launcher und Android-Teilen-Menü sichtbar |
| P-02 | JPG via `ACTION_SEND` importieren | Geteiltes JPG auch über `content://` erfolgreich empfangen |
| P-03 | Alternative Fotoauswahl aus App | System-Photo-Picker bzw. SAF funktioniert |
| P-04 | Quellschutz | Standardexport erzeugt eine neue Datei. Nur die doppelt bestätigte Original-Ersetzung darf das vorhandene Foto ändern. |
| P-05 | Aufnahmedatum, Uhrzeit und GPS lesen | EXIF-Werte korrekt bzw. fehlende Werte neutral behandelt |
| P-06 | Orientierung korrigieren | Hochformat nicht doppelt gedreht |
| P-07 | Einstellbare maximale Bildkante | Standard 2560 px, Originalgröße wählbar |
| P-08 | Einstellbare JPEG-Qualität | Standard 88, Ausgabe-Größe sichtbar |
| P-09 | Sichtbarer Stempel aus EXIF-Datum/GPS | Position, Lesbarkeit, Leerwerte geprüft |
| P-10 | Vorschau aus denselben Rendering-Regeln | Position und Text stimmen mit Export überein |
| P-11 | Als JPG speichern | MediaStore, eigener Zielname, keine Überschreibung |
| P-12 | Fertiges JPG weiterteilen | Native Android Sharesheet, lesbare URI-Rechte |
| P-13 | Hintergrundarbeit | UI bleibt während Decoding/Encoding reaktionsfähig |
| P-14 | Logo/Branding korrekt | Originalassets unverändert, Launcher-Icon abgeleitet |

## Erweiterter Funktionsumfang vor stabilem v1.0, verbindlich

| ID | Anforderung | Akzeptanz |
| --- | --- | --- |
| P-15 | HEIC/HEIF-Eingabe | Verarbeitung auf unterstützten Geräten; sonst explizite Meldung |
| P-16 | Frei wählbares PNG-Logo für Stempel | Alpha korrekt, nicht mit App-Icon verwechselt |
| P-17 | Frei editierbarer Stempeltext | Sonderzeichen/Umlaute und Zeilenumbrüche korrekt |
| P-18 | Optionale Rahmen/Beschriftungsleiste | Unten oder ohne Rahmen, kein abgeschnittener Inhalt |
| P-19 | Gespeicherte Profile | Schnell, Ausgewogen, Maximale Kompression, benutzerdefiniert |
| P-20 | Moderner JPEG-Encoder Jpegli | Nachweislich ARM64-fähig integriert oder dokumentierter Blocker; Vergleichsmessungen vorhanden |
| P-21 | Auswahl des tatsächlich verfügbaren Encoders | Fallback auf System-JPEG, keine falschen Anzeigen |
| P-22 | Ziel-Dateigröße KB/MB | Suchalgorithmus stoppt regelkonform und meldet nicht erreichbare Ziele |
| P-23 | Echte Kompressionsdaten | Vorher/Nachher in Byte, Ersparnis %, Bearbeitungszeit |
| P-24 | Reproduzierbare Tests | Checks für GPS, Texte, Rotation, Größe, Kodierung und Export |
| P-25 | JPEG XL öffnen, speichern und teilen | JPEG XL mit libjxl erzeugt, MIME-Typ, EXIF, Zielgröße und Empfang einer Mehrfachfreigabe geprüft |

## Optionale, spätere Erweiterungen

- Mehrfachauswahl und `ACTION_SEND_MULTIPLE`, mehrere Fotos nacheinander bearbeiten.
- Weitere Stempel-Positionen, frei verschiebbare Textblöcke, Zeit- und Koordinatenformate.
- Selektives Übernehmen oder Entfernen einzelner EXIF-Felder.
- Optionale lokale OCR-gestützte Prüfung kleiner Schriften, nicht als generativer Bildfilter.
- Erweiterte Farbprofil- und HDR-Ausgabeoptionen.
- Automatisches Namensschema und externe Vorlagenportabilität.

## Nicht-Ziele

- Keine Web-App, keine Cloud, kein Abo, keine Login-Pflicht.
- Keine Desktop-Stapelverarbeitung innerhalb dieses Projekts.
- Keine KI-generierten Details, kein „Super-Resolution“-Nachzeichnen von Typenschildern als Nachweis.
- Kein Zwang zur Galerie-/Dateiberechtigung für alle Fotos.
- Keine garantierte Dateigröße oder Ersparnis ohne tatsächliche Messung.
- Kein Überschreiben des Originals, keine automatische Veröffentlichung.

## Produktprinzipien

- Tempo des Standardworkflows hat Vorrang vor maximaler Kompressionsrate.
- Maximale Kompression ist ein gesonderter Modus mit explizit akzeptierter Wartezeit.
- Wichtige technische Bildinhalte und Beschriftungen sind wichtiger als aggressive Dateieinsparung.
- Echte Messwerte statt Werbeversprechen.
- Datenschutz bei Geokoordinaten und Fotoinhalt ist Standard, sichtbares GPS muss abschaltbar sein.

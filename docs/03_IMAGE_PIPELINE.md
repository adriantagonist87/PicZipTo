# PicZipTo: Bildverarbeitungspipeline

## Ziel

Eine reproduzierbare Pipeline, die Bildaussage, Orientierung, relevante Farben und kleine Beschriftungen möglichst gut bewahrt. Skalierung, Rahmen und Kompression müssen getrennt parametrierbar sein. Das exportierte JPG muss durch ein unabhängiges JPEG-Lesewerkzeug als valides JPEG gelesen werden können.

## Reihenfolge

1. `Uri` via `ContentResolver` öffnen. Metadaten und Bildkopf auslesen, ohne das Original zu verändern.
2. EXIF: Datum/Uhrzeit, optional Offset, GPS, Ausrichtung, Hersteller/Modell; Werte normalisieren. Fehlende Werte `null`.
3. Bildformat und Decoderfähigkeit prüfen. JPG oder unterstütztes HEIC/HEIF dekodieren. Dateiendung allein reicht nicht als Formatbeweis.
4. Größe und Orientierung ermitteln; EXIF-Rotation **genau einmal** anwenden. Prüfen, ob Android-Decoder bereits orientierte Pixel ausgibt, bevor zusätzlich rotiert wird.
5. Zielmaße aus `maxEdgePx` ableiten, proportional und ohne Hochskalierung. Foto-Zielauflösung bezieht sich auf das Foto, nicht auf den unten angehängten Rahmen.
6. Speicheroptimiert mit `ImageDecoder.setTargetSize`/Subsampling dekodieren bzw. auf Zielauflösung skalieren. Bei kleinen technischen Schriften keine aggressive Glättung oder destruktive Rauschreduktion.
7. Farben für den JPEG-Ausgabepfad explizit und konsistent behandeln. Bei HDR/Display-P3 nicht unbemerkt ungewollte Farbstiche oder ausgebrannte Tonwerte erzeugen; gegebenenfalls korrektes SDR-Tonemapping und Farbkonvertierung oder deutliche Limitierungsmeldung.
8. Ausgabefläche bestimmen. Optional zusätzlichen Rahmen, z. B. untere Beschriftungsleiste, anlegen.
9. Platzhalter aus den bereits eingelesenen Metadaten auflösen. Text, Logo, Stempel und Rahmen in Ausgabeauflösung rendern.
10. Passenden tatsächlichen Encoder wählen. Standard: System-JPEG, später Jpegli. JPEG-Qualität oder Ziel-Bytes-Modus anwenden.
11. Bei aktivierter EXIF-Übernahme verfügbare Aufnahme- und GPS-Felder in jeden JPEG-Kandidaten schreiben. Abmessungen und Orientierung auf das gerenderte Bild beziehen. Für die Zielgrößensuche die fertige Datei einschließlich EXIF messen. JPEG-Bytefolge validieren, tatsächliche Größe und Laufzeit messen. Bei Fehler keine defekte Ausgabedatei als Erfolg behandeln.
12. Temporäres Ergebnis für Preview und Share bereitstellen. Erst beim expliziten `Speichern` im MediaStore ablegen; beim `Teilen` sichere `content://`-URI gewähren.

## Geometrie

Sei `W × H` die korrekt ausgerichtete Quellgröße und `L` die gewählte maximal lange Bildkante. Wenn `L` gesetzt ist: `s = min(1.0, L / max(W,H))`, danach `Wout = max(1, round(W*s))`, `Hout = max(1, round(H*s))`. Wenn `L` nicht gesetzt ist, Originalgröße beibehalten. Ein Rahmen fügt anschließend optional Randpixel hinzu.

Für Ausgabetext, Logo und Rahmen konsistente relative Größen verwenden, sodass eine 1280-px-Ausgabe und eine 3840-px-Ausgabe vergleichbar aussehen. Breite und Höhe von Rahmen kontrollieren, keine Wort- oder Logobeschneidung.

## Vorschau und fertiger Export

- Interaktive Vorschau darf aus Performancegründen skaliert sein, muss aber dieselben Stempelpositionen und Layoutregeln benutzen.
- Eine optisch gleiche Vorschau bedeutet nicht automatisch identische JPEG-Artefakte. Nach finalem Export für den sichtbaren Endzustand das tatsächlich encodierte JPG einlesen oder den Unterschied korrekt kommunizieren.
- Keine mehrfache unnötige JPEG-Neukodierung bei jedem UI-Änderungsschritt, erst bei bestätigtem Export.

## Robustheit

- Ungültige, beschädigte, passwortgeschützte, 0-Byte- und nicht unterstützte Eingaben mit verständlicher Fehlermeldung abweisen.
- Bei HEIC-Fehler kein stilles Schwarzbild oder leere Datei erzeugen.
- Mobile Arbeitsspeichergrenzen beachten. Für 50-MP-Fotos nicht mehrere vollständige ARGB-Bitmaps und Varianten dauerhaft gleichzeitig halten.
- Vorzeitiges Verlassen der App, Abbruch, Profilwechsel, Rotation und Wiederherstellung des UI-Zustands berücksichtigen.
- Kein generatives Deblurring, OCR-Ersetzen oder Erfinden von Details an Typenschildern.

## Testfälle

- EXIF-Rotation 1, 3, 6 und 8; Frontkamera/gespiegelte Bilder.
- Landschaft, Portrait und quadratisches Foto.
- JPEG ohne EXIF, HEIC mit EXIF, HEIC ohne GPS.
- Beschriftung am Rand und Stempel mit langem Text.
- Große 12-, 50- und soweit möglich 200-MP-Quellen.
- Display-P3/Ultra HDR Quellen mit dokumentiertem Ausgabeergebnis.
- Bild mit bereits vorhandener unterer Beschriftung, Rahmen darf Quellpixel nicht verdecken.

# PicZipTo: Spezifikation der modernen JPEG-Kompression

## Zielkonflikt

Android soll zuerst **schnell** und zuverlässig Bilder mit hoher dokumentarischer Brauchbarkeit liefern. Die optional starke Kompression darf mehr CPU-Zeit verwenden. Kleine Schrift, Typenschilder, Kennzeichnungen, Kanten und Farbdifferenzen sind wichtiger als ein maximal aggressiver Reduktionswert. Dateigröße darf nie als alleinige Qualitätskennzahl dienen.

## Pflichtparameter in der UI

- `maxEdgePx`: Auswahl 1280, 1600, 2048, **2560 (Standard)**, 3840, Originalgröße, ggf. benutzerdefiniert.
- `jpegQuality`: Regler von 40 bis 100, **Standard 88**, im manuellen Modus.
- `encoder`: Android-System-JPEG als anfänglicher Default; Jpegli nur wenn nachweislich integriert und funktionsfähig. Immer tatsächlichen Encoder im Ergebnis nennen.
- `compressionProfile`: Schnell, Ausgewogen, Maximale Kompression, Benutzerdefiniert. Kein Profil darf unsichtbar gesetzte Parameter verschleiern.
- `compressionMode`: Manuelle Qualität oder, nach Meilenstein M4, Ziel-Dateigröße.
- `targetBytes`: nach M4 numerische Zielgröße in KB/MB, mit Grenzen/Validierung.
- Vorher/Nachher: Original-Bytes, Export-Bytes, Ersparnis Prozent (auch negative Ersparnis möglich), Ausgangs- und Zielauflösung, Encoder und Laufzeit.

## Voreinstellungen

| Profil | Erstes Ziel | Verhalten |
| --- | --- | --- |
| Schnell | Kurze Wartezeit | Android-System-JPEG, max. 2560 px, Qualität 88, **ein** Encode-Durchgang |
| Ausgewogen | Gute Qualität bei kleiner Datei | Jpegli nach M3, sonst systembasierter, sichtbar gekennzeichneter Fallback; max. 2560 px |
| Maximale Kompression | Kleine Datei bei bewahrter Lesbarkeit | Jpegli nach M3, optional Ziel-Bytes-Suche nach M4, bewusst höhere Laufzeit |
| Benutzerdefiniert | Kontrolle | Alle verfügbaren Parameter anpassbar; Parameter transparent anzeigen |

Die Profile sind Startvorgaben, keine zugesagten Kompressionsraten. Die vordefinierten 88 Qualitäts-Punkte des Systemencoders dürfen nicht als 1:1 gleichwertig mit Jpegli-Distanz oder internen Qualitätsparametern ausgegeben werden. Jpegli benötigt eine dokumentierte, getestete Zuordnung oder einen eigenen Regler.

## Encoderstufe A: Android-System-JPEG, M1

- Verwende den nativen Android-JPEG-Encodepfad als verlässlichen ersten Encoder.
- Qualität 40 bis 100 einstellen, `Bitmap.CompressFormat.JPEG` bzw. aktuelle stabile Android-API.
- Originale nie anfassen; Ausgabedatei prüfen.
- Für schnelle Share-Workflows nur einen Encoder-Durchlauf und passende Auflösung.
- Encoder über Interface kapseln, Kennung `android-jpeg` mit Gerät/Android-Version erfassbar (ohne Nutzerdaten in Logs).

## Encoderstufe B: Jpegli, verbindlicher Integrationsmeilenstein M3

- Offiziellen Quellcode und Build-Hinweise von `https://github.com/google/jpegli` prüfen, konkrete Revision/Release pinnen.
- Android-ARM64 `arm64-v8a` per NDK/CMake oder anderer belegbar stabiler nativer Integration bauen. JNI-Wrapper schmal halten.
- Nicht durch Ersetzen einer Android-Systembibliothek integrieren; eigene eindeutig benannte Native-Bibliothek verwenden, Abhängigkeiten und ABI-Konflikte vermeiden.
- Native Abstürze, falsche Pixelstrides, Farbkonvertierungen, Speicherleck, Abbrüche und unbekannte Zeichenformate testen.
- `x86_64` für Emulator optional nach Aufwand. Ist Jpegli dort nicht verfügbar, muss der Systemencoder ohne Absturz einspringen.
- Größe der APK, native Lizenztexte, transitive Dependencies und mögliche C/C++-Runtime dokumentieren.
- Funktionierend nur melden, wenn mindestens ein ARM64-Encode samt decodierbarem JPEG und Vergleichstest erfolgreich ist.
- Vor Entscheidung für den Standardencoder beide Encoder an echten, freigegebenen Vergleichsbildern messen. Kein unbelegter pauschaler Qualitätsgewinn.

## Zielgröße in KB/MB, M4

Nur nach expliziter Aktivierung im Profil. Empfohlener Algorithmus:

1. Originalauflösung bzw. gewählte maximale Kante festlegen, Nutzerschutzgrenzen berücksichtigen.
2. JPEG in einigen Qualitätskandidaten encodieren, mit begrenzter binärer Suche oder adaptiver Suche. Messwert ist **tatsächliche Bytezahl**, nicht geschätzte Prozentzahl.
3. Höchste noch zur Zielgröße passende Qualitätsstufe auswählen. Qualität nicht unter eine dokumentierte Mindestschwelle drücken, es sei denn der Nutzer erlaubt es ausdrücklich.
4. Optional erst nach ausdrücklicher Nutzerfreigabe in einen Modus mit weiterer Auflösungsreduktion wechseln, falls Zielgröße nicht erreichbar ist.
5. Wenn kein akzeptabler Kandidat die Zielgröße erreicht, Ergebnis ehrlich anzeigen: `Zielgröße nicht erreichbar unter gewählten Qualitätsgrenzen`.
6. Mehrfach-Encodes nicht im Standardprofil `Schnell` ausführen.

Qualitätssuche ist wegen encoderabhängiger Bytegrößen nicht zwingend streng monoton. Nicht endlos wiederholen, Kandidaten begrenzen, Abbrüche und Speicherverbrauch kontrollieren.

## Lesbarkeit und Informationsgehalt

- In v1 kein OCR-basiertes Entfernen von Bilddetails und keine generative Rekonstruktion.
- Qualitätstests mit kleinen gedruckten Schriften, Etiketten, Leitungskennzeichnungen und flächenhaften Farben.
- Visuelle Gegenüberstellung von 100-%-Crops, Dateigröße und Zeit. Optional später SSIMULACRA2 und lokale OCR für Regressionen in Benchmarks, nicht als Echtzeitpflicht der Android-App.
- Farb- und Kontrastunterschiede können beweisrelevant sein, deshalb keine automatische aggressive Entrauschung oder Glättung als Default.

## Qualitätsanzeigen

Die Benutzeroberfläche muss ehrlich unterscheiden zwischen:

- **unterstützt und implementiert**, wählbar;
- **nicht verfügbar**, mit Grund (z. B. Jpegli-Bibliothek fehlt auf ABI);
- **geplant**, noch nicht auswählbar.

Keine gefälschten Vergleichszahlen oder Prozentversprechen. Benchmarks dokumentieren Quelle, Gerätehardware, Encoder-Build, Bildsatz, Profil, Laufzeit und Dateigröße. Siehe `08_TEST_BENCHMARK.md`.

## Optionale Schärfung

Die Einstellung gilt je Profil und für alle Bilder einer Freigabe. Seit Version 1.2.1 arbeitet eine Unscharfmaske auf der gewichteten Helligkeit der sRGB-Originalpixel. Zur Berechnung des lokalen Mittelwerts laufen zwei quadratische Mittelwertfilter hintereinander. Ihr jeweiliger Radius in Quellpixeln entspricht dem gerundeten 1,45-Fachen des Verkleinerungsfaktors und liegt zwischen 2 und 16. Die Filter gewichten nähere Pixel stärker und arbeiten mit laufenden Summen.

Vom Betrag der Differenz zwischen Pixel und Mittelwert zieht der Filter 1,25 Helligkeitsstufen ab. Den darüber liegenden Anteil verstärkt er für Leicht, Mittel und Stark mit 65, 145 bzw. 260 Prozent. Die maximale Korrektur beträgt 12, 28 bzw. 48 von 255 Tonwertstufen. Das lässt an Kanten ein begrenztes Aufhellen und Abdunkeln zu. Eine gemeinsame Korrektur innerhalb des verfügbaren RGB-Spielraums erhält die Kanaldifferenzen.

Die Verarbeitung erfolgt in Streifen mit überlappenden Filterrändern. Beim anschließenden Verkleinern gewichtet ein Flächenfilter jeden Quellpixel nach seinem Anteil am Zielpixel. Stempel, Rahmen, Logo und JPEG-Encoder arbeiten auf dem Ergebnis. Bei ausgeschalteter Schärfung nutzt die App die bestehende direkte Skalierung des Android-Decoders.

## JPEG XL und AVIF ab 1.4.0

JXL verwendet libjxl mit der Qualitätsabbildung `JxlEncoderDistanceFromQuality`, Aufwand 1–9 (Standard 5) und explizit verlustfreier Kodierung der gerenderten Pixel bei Qualität 100. AVIF verwendet libavif mit libaom, 8-Bit-SDR/sRGB, Qualität 40–100 und Tempo 1–9 (Standard 6). Das Profil wählt 4:2:0 oder 4:4:4. Das fertig kodierte Bild einschließlich EXIF bestimmt die Zielgrößensuche. Der Vergleich zeigt Pixel der dekodierten Ausgabe.

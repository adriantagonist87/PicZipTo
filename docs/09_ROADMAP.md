# PicZipTo: Roadmap und verbindliche Meilensteine

## Entwicklungsgrundsätze

Reihenfolge nach technisch verifizierten Verticals statt paralleler Featureattrappen. Jeder Meilenstein endet mit einer prüfbaren APK oder funktionierenden Komponenten, echten Testergebnissen und dokumentierten offenen Punkten. Alle Entwicklungsaufträge liegen unter `prompts/`.

## M0: Projektfundament und Branding

Codex-Auftrag: `prompts/01_BOOTSTRAP_M0.md`

- Android-Studio-Projekt im übergebenen Ordner mit Gradle Wrapper, Kotlin, Compose/Material 3.
- `applicationId` und Namespace `dev.piczipto.android`, `minSdk 29` als Startannahme.
- Die zwei freigegebenen Original-PNGs unverändert bewahren; Android-Icons daraus ableiten.
- Kompilierender leerer/startbarer PicZipTo-Screen, Dokumentation und Teststruktur.
- Git lokal initialisieren; privates Remote nur bei expliziter Autorisierung verbinden oder erstellen.

Gate: `assembleDebug` erfolgreich oder klar dokumentierter, nicht vom Quellcode verursachter SDK-Blocker; App-Icon / Name überprüfbar.

## M1: Echtes JPG aus Android teilen und wieder versenden

Codex-Auftrag: `prompts/02_SHARE_M1.md`

- Eingabe über `ACTION_SEND`, `content://`, alternativ Photo Picker.
- EXIF-Aufnahmedatum, optional GPS und korrekte Bildorientierung.
- Maximal-Kante, Standard 2560 px; JPEG-Qualität, Standard 88.
- Simpler Datum-/GPS-Textstempel und Vorschau.
- JPG-Speicherung via MediaStore und Weiterteilen via Sharesheet/FileProvider.
- UI während Verarbeitung reaktionsfähig, Bildquelle unberührt.

Gate: Ein echtes JPG kann vom Teilen-Menü bis zum exportierten JPG durchlaufen. Fehlendes GPS und EXIF-Rotation funktionieren. Ein echter Gerätetest wird ausdrücklich nachgewiesen oder als ausstehend markiert.

## M2: Fotoeditor, HEIC, Profilverwaltung

Codex-Auftrag: `prompts/03_EDITOR_M2.md`

- HEIC-/HEIF-Import auf unterstützten Geräten und klare Fehlermeldung bei fehlendem Decoder.
- Benutzer-PNG-Logo, freie Texte, zusätzliche Rahmenleiste und Stempelpositionen.
- Kontrast, skalierte Schrift/Logo, dynamische Vorschau.
- Profile und Voreinstellungen, einfache helle Material-3-Oberfläche.
- Vorher/Nachher-Größe, Bildabmessungen und tatsächliche Encoding-Zeit anzeigen.

Gate: Vollständiger Android-Foto-Schnellworkflow mit Logo und Rahmen, Einstellungen über App-Neustart erhalten. JPEG und HEIC auf geeigneter Hardware geprüft.

## M3: Moderne JPEG-Kompression via Jpegli

Codex-Auftrag: `prompts/04_JPEGLI_M3.md`

- Offiziellen Jpegli-Code und Buildsystem prüfen, Version pinnen.
- Android `arm64-v8a` native Integration in eigenem ABI-geeignetem Modul/JNI-Wrapper.
- Capability-Erkennung, Fallback auf System-JPEG, Encoder-Auswahl und dokumentiertes Qualitätsmapping.
- Valide JPEG-Ausgabe, Stabilitäts- und Performance-/Qualitätsvergleich mit System-JPEG.
- Binärgröße, Third-Party-Lizenzen und transitive Abhängigkeiten dokumentieren.

Gate: Mindestens ein ARM64-Build und ein nachweislich mit Jpegli encodiertes, extern dekodierbares JPEG; Benchmarks mit Dateigröße, Zeit, mindestens einem lesbaren Detailcrop. Falls technisch blockiert, M3 ausdrücklich `BLOCKED`, keine Scheinintegration oder UI-Freischaltung.

## M4: Kompressionsprofile, Zielgröße und Qualitätssicherung

Codex-Auftrag: `prompts/05_TARGET_SIZE_M4.md`

- Drei Profile: Schnell, Ausgewogen, Maximale Kompression, zusätzlich Benutzerdefiniert.
- Nach M3 Encoderwahl passend zu Verfügbarkeit und Ziel.
- Ziel-KB/MB-Modus mit begrenzten Encodeversuchen, sauberer Mindestqualität und ehrlicher Fehlermeldung.
- Empirische Lesbarkeitstests, feste Benchmark-Fixtures, dokumentierte Qualitäts-/Laufzeitwerte.
- Optional lokale 100-%-Vergleichsansicht für kleine Beschriftungen.

Gate: Zielgröße wird erreicht, wenn innerhalb zulässiger Grenzen möglich; bei Nicht-Erreichbarkeit korrekte Rückmeldung. Standardmodus führt nicht ungewollt Mehrfach-Encodes aus.

## M5: Robustheit, QA, erstes stabiles Android-Release

Codex-Auftrag: `prompts/06_RELEASE_QA_M5.md`

- Verschiedene Android-Quellen, 12-/50-MP-Aufnahmen, echte HEICs, Color-/HDR-Sonderfälle testen.
- Bedienung, Berechtigungen, Cache-Bereinigung, Lebenszyklus, Fehler, Barrierefreiheit prüfen.
- Unit-/UI-/Instrumentation-Tests und Android-Lint soweit möglich ausführen.
- Detaillierte Dokumentation: Build, Testumgebung, Komponenten, Lizenzen und bekannte Einschränkungen.
- Optional privates Tag/Release erst nach Freigabe. Kein Play-Store-Publishing ohne gesonderten Auftrag.

Gate: Prüfliste `docs/13_ACCEPTANCE.md` für die gewählte Version erfüllt oder Abweichungen offen dokumentiert. Build-APK erzeugt, keine bekannte Datenzerstörung oder ungewollte Veröffentlichung.

## Langfristig, außerhalb dieser ersten Übergabe

- Erweiterte Exportliste für mehrere Bilder.
- Zusätzliche Ausgabeformate und Encoder nach unabhängiger Kompatibilitätsprüfung.
- Erweiterte Vorlagen und optional nichtgenerative OCR-gestützte Qualitätswarnung.
- Eigenständige KI-gestützte Desktop-App, **separates Repository und separates Konzept**.

## Durchlauf M0/M1

Debug-Build, Unit-Tests und Lint erfolgreich. Import per ACTION_SEND, Vorschau, MediaStore und Sharesheet auf API 34 mit synthetischem JPG geprüft. Weitere Prüfungen im Abnahmeprotokoll.

## Durchlauf M2 bis M5

Editor und HEIC, Jpegli auf ARM64, Zielgrößensuche und Release-Prüfung wurden in dieser Reihenfolge bearbeitet. Die Ergebnisse und Grenzen sind im [Release-Protokoll](RELEASE_QA.md) und in den [Encoder-Messungen](BENCHMARK.md) erfasst.

### Wartung 1.0.1

Import geteilter Fotos um den optionalen Originalzugriff für EXIF-GPS erweitert. Der Ablauf für Freigabe und Ablehnung ist im Release-Protokoll beschrieben.

Stabile GitHub-Releases werden auf dem zugeordneten Galaxy S24 per WLAN bereitgestellt. Der Abgleich der vorhandenen Version 1.0.1 ist in der [Abnahme](13_ACCEPTANCE.md#wlan-verteilung) dokumentiert.

### Version 1.1.0

Android-Bildfreigaben für ein und mehrere Bilder, direkter Zugriff auf Umwandlungsoptionen und synchron gezoomter Original/JPG-Vergleich sind umgesetzt. [Abnahme](13_ACCEPTANCE.md#version-110)

### Version 1.2.0

Gemeinsamer Stapelversand mit einem Android-Teilen-Menü, direkte Zoomstufen für 100 und 1.500 Prozent und optionale Schärfung vor der Verkleinerung. [Abnahme](13_ACCEPTANCE.md#version-120)

### Version 1.2.1

Schärfungsstufen für das fertige JPG neu abgestimmt. Eine Unscharfmaske mit skalierungsabhängigem Radius ersetzt den bisherigen Kantenfilter. [Abnahme](13_ACCEPTANCE.md#version-121)

### Version 1.3.0

Optionaler automatischer Stapelversand, kompakte Profil- und Exporteinstellungen sowie zoombares Vollbild für Original und JPG. [Abnahme](13_ACCEPTANCE.md#version-130)

### Version 1.3.1

Originalbasierter JPG-Dateiname mit optionalem Präfix und Suffix beim Speichern und Teilen. [Abnahme](13_ACCEPTANCE.md#version-131)

### Version 1.3.2

Gespeicherte und geteilte JPGs übernehmen die standardisierten Aufnahme- und Standortdaten der jeweiligen Quelle. Der Profilstandard gilt auch beim Update bestehender Installationen. [Abnahme](13_ACCEPTANCE.md#version-132)

### Version 1.4.0

JPEG XL und AVIF sind in Editor, Profilen und automatischem Stapelversand verfügbar. [Abnahme](13_ACCEPTANCE.md#version-140)

### Version 1.4.1

Die öffentliche [Anleitung](../README.md) führt anhand von Screenshots durch die vier Einstellungsreiter und den Bildvergleich und zeigt fertige Stempelbeispiele.

AVIF und seine nativen Abhängigkeiten wurden entfernt. Bestehende AVIF-Profile werden mit ihren Bild- und Exporteinstellungen auf JPEG XL übernommen. [Abnahme](13_ACCEPTANCE.md#version-141)

### Version 1.5.0

Vier Exportaktionen für Stapel, dauerhafte Zielordnerfreigabe, wöchentliche oder manuelle Prüfung auf stabile GitHub-Releases und JSON-Sicherung der Einstellungen. [Anleitung](../README.md#ordner-auswählen-oder-weiterteilen)

### Version 1.6.0

Optionalen Android-Speicherzugriff erteilen oder entziehen, das Hauptverzeichnis und Unterordner im Geräteordnerwähler auswählen und Fotos einzeln oder im Stapel speichern. Die Downloads-Sammlung und einzeln freigegebene Dokumentordner sind weiterhin eigenständige Exportziele. [Anleitung](../README.md#ordner-auswählen-oder-weiterteilen)

### Version 1.6.1

Der Automatikmodus öffnet nach der Verarbeitung das gemeinsame Exportmenü, wenn „Filepicker beim Teilen aufrufen“ aktiv ist. [Anleitung](../README.md#ordner-auswählen-oder-weiterteilen)

### Version 1.6.2

Die vier Exportaktionen haben dieselbe Breite, Kontur und Schrift. Der aktuelle Zielordner steht direkt unter „Standardpfad verwenden“. [Screenshot](anleitung/exportaktionen.png)

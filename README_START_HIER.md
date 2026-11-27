# PicZipTo: vollständige Übergabe an Codex

![PicZipTo, Resize. Watermark. Share.](assets/branding/piczipto-readme-setup-logo.png)

Stand: 27. November 2026. Produkt: **PicZipTo**, native Android-App. Die später geplante KI-gestützte Desktop-Anwendung gehört **nicht** zu diesem Repository.

## Was dieses Paket ist

Dies ist eine vollständige, umsetzungsorientierte Projektspezifikation mit Codex-Arbeitsaufträgen, Produktanforderungen, Architektur, Bildkompression, Android-Integration, Stempeln/Rahmen, Branding, Tests und Abnahmekriterien. Die Android-Studio-Projektdateien und APK sind **noch nicht** erstellt. Diese erzeugt Codex in dem entpackten Ordner.

Das ZIP enthält zwei verbindliche Original-Logos. Sie bleiben bytegenau erhalten. Unter `BRANDING_SHA256.txt` stehen ihre Prüfsummen.

## Schnellstart

1. Das ZIP vollständig entpacken, beispielsweise als Ordner `PicZipTo-Android`.
2. In Android Studio **diesen Ordner** mit `File > Open` öffnen, nicht einen neuen Ordner daneben erstellen.
3. Codex mit Zugriff auf das geöffnete Projekt starten.
4. Den Inhalt von [`CODEX_START_PROMPT.md`](CODEX_START_PROMPT.md) in Codex einfügen, alternativ: Codex ausdrücklich anweisen, diese Datei vollständig zu lesen und auszuführen.
5. Codex soll zunächst **M0 und M1** aus [`docs/09_ROADMAP.md`](docs/09_ROADMAP.md) implementieren und die verfügbaren Tests wirklich ausführen.
6. Danach nacheinander die weiteren Einzelaufträge unter `prompts/` verwenden. Jeder Auftrag verweist auf die zugehörigen Spezifikationen.
7. Zum Testen ein echtes Android-Smartphone verbinden. Die Android-Teilen-Funktion, Kamera-EXIF und HEIC müssen am Gerät geprüft werden.

Falls Android Studio beim Öffnen meldet, dass `settings.gradle.kts` fehlt: Das ist vor dem ersten Codex-Durchlauf erwartbar. Codex legt das Gradle-Projekt im vorhandenen Ordner an.

## Welche Dateien Codex lesen soll

| Datei | Zweck |
| --- | --- |
| `CODEX_START_PROMPT.md` | Verbindlicher gesamter Startauftrag |
| `CODEX_PROMPTS_GESAMT.md` | Alle sieben Codex-Prompts zusätzlich in einer Kopiersammlung |
| `PROMPTS_INDEX.md` | Abfolge und Abhängigkeiten der Prompts |
| `PROJECT_STATUS.md` | Von Codex fortzuführender Projektstatus |
| `AGENTS.md` | Dauerhafte Entwicklungsregeln für jede Codex-Sitzung |
| `docs/01_PRODUCT_REQUIREMENTS.md` | Vollständiger Funktionsumfang und Prioritäten |
| `docs/02_TECHNICAL_ARCHITECTURE.md` | Modulstruktur, Schnittstellen und Datenmodelle |
| `docs/03_IMAGE_PIPELINE.md` | Korrekte Verarbeitung von Bild, EXIF und Farbe |
| `docs/04_COMPRESSION_SPEC.md` | Qualitätsregler, Auflösung, Jpegli und Zielgröße |
| `docs/05_METADATA_STAMPS_FRAMES.md` | Stempel, Logos, Text, GPS, Rahmen |
| `docs/06_ANDROID_UX.md` | Konkreter Bedienablauf und Oberflächen |
| `docs/07_ANDROID_IO_PRIVACY.md` | Import, Speichern, Teilen, Datenschutz |
| `docs/08_TEST_BENCHMARK.md` | Automatische, manuelle und Performance-Tests |
| `docs/09_ROADMAP.md` | Reihenfolge, verbindliche Phasen und Gates |
| `docs/10_BRANDING.md` | Verbindliche Grafiken und Verwendung |
| `docs/11_PROJECT_GOVERNANCE.md` | GitHub, CI, Freigaben, Dokumentation |
| `docs/12_SOURCES.md` | Technische Primärquellen und Prüfpunkte |
| `docs/13_ACCEPTANCE.md` | Definition of Done pro Meilenstein |
| `docs/ORIGINAL_BRANDING_HANDOFF.md` | Originale Freigabe der zwei Markenbilder |
| `prompts/01_...` bis `prompts/06_...` | Einzelaufträge für nacheinander folgende Meilensteine |

## Verbindliche Prioritäten

1. Android-Teilen-Menü, Originaldatei sicher übernehmen, EXIF-Datum/GPS, schnelle Vorschau, Speichern und Weiterteilen.
2. JPG/HEIC-Eingabe, Auflösung, Kompression, Logos, dynamischer Stempel, Rahmen und Profile.
3. **Jpegli wird als verbindlicher Integrationsmeilenstein geplant und getestet**, nicht als bloßer optionaler Hinweis. Bis zur nachgewiesenen Integration ist der Android-JPEG-Encoder aktiv.
4. Ziel-Dateigröße und qualitätsbewusste, wiederholte Encodierung, nur auf Wunsch, nicht als Bremse im Schnellmodus.
5. Harte Grenze: keine generative Veränderung von Fotoinhalten; keine Cloud oder Desktop-Komponenten in dieser App.

## Als erstes erkennbares Ergebnis

Eine installierbare `app-debug.apk`, die ein JPG aus dem Android-Teilen-Menü übernimmt, dessen Metadaten korrekt auswertet, das Bild skaliert, Datum/GPS sichtbar einarbeitet und es als JPG wieder speichern oder teilen kann. Das Ergebnis muss wirklich auf einem Gerät oder Emulator geprüft oder ausdrücklich als nicht getestet gekennzeichnet sein.

## Dateien nicht verwechseln

Das quadratische PicZipTo-Icon ist das App-Branding und nicht automatisch das vom Nutzer auswählbare Firmenlogo für Fotostempel. Für Wasserzeichen soll der Nutzer ein beliebiges transparentes PNG wählen können.

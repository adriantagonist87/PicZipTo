# CODEX: vollständiger Startauftrag zur Entwicklung von PicZipTo

Du arbeitest im vollständig entpackten Ordner `PicZipTo-Android`. Es handelt sich um den verbindlichen Projektstart einer nativen Android-Anwendung. **Beginne jetzt mit echter Implementierung, nicht nur mit einem Konzept.**

## 1. Dokumente vor Code lesen

Lies vollständig:

1. `AGENTS.md`
2. `README_START_HIER.md`
3. `docs/01_PRODUCT_REQUIREMENTS.md`
4. `docs/02_TECHNICAL_ARCHITECTURE.md`
5. `docs/03_IMAGE_PIPELINE.md`
6. `docs/04_COMPRESSION_SPEC.md`
7. `docs/05_METADATA_STAMPS_FRAMES.md`
8. `docs/06_ANDROID_UX.md`
9. `docs/07_ANDROID_IO_PRIVACY.md`
10. `docs/08_TEST_BENCHMARK.md`
11. `docs/09_ROADMAP.md`
12. `docs/10_BRANDING.md`
13. `docs/11_PROJECT_GOVERNANCE.md`
14. `docs/13_ACCEPTANCE.md`

Lies `docs/12_SOURCES.md` bei Entscheidungen zu Android-APIs, EXIF, Jpegli und Builds. Die Dokumente bilden zusammen die verbindliche Spezifikation. `docs/ORIGINAL_BRANDING_HANDOFF.md` dokumentiert die freigegebenen Originalgrafiken.

## 2. Produktziel

PicZipTo ist ein vollständig lokal arbeitendes Android-Werkzeug zum schnellen Verkleinern, Komprimieren und Beschriften von JPG- und HEIC-Fotos. Die wichtigste Benutzerhandlung lautet: Foto mit der Kamera aufnehmen -> Android-Teilen-Menü -> PicZipTo -> Profil anwenden -> Vorschau -> als JPG speichern oder direkt an E-Mail/Messenger weiterteilen.

Nutze native Android-Entwicklung: Kotlin, Jetpack Compose, Material 3, AndroidX, Gradle Kotlin DSL, Coroutines. **Keine Flutter-App, keine Rust-/Desktop-App und keine Cloud-Infrastruktur.**

Name exakt `PicZipTo`, Untertitel `Resize. Watermark. Share.`, vorläufige `applicationId` und Namespace `dev.piczipto.android`. `minSdk 29` als Startannahme. Aktuelle stabile kompatible Toolchain auswählen, Versionen dokumentieren, keine Beta-/Canary-Abhängigkeiten ohne nachgewiesenen Bedarf.

## 3. Markengrafiken

Die finalen Originalbilder liegen hier:

- `assets/branding/piczipto-app-icon.png`, 1254 × 1254 px
- `assets/branding/piczipto-readme-setup-logo.png`, 2508 × 627 px

Beide Originaldateien sind mit `BRANDING_SHA256.txt` abzugleichen und unverändert zu übernehmen. Launcher-/Adaptive-Icons nur als abgeleitete Dateien anlegen, ohne Gestaltung, Farben, Welle, Rahmen, Bildausschnitt oder Schriftzug neu zu interpretieren. Die README-Grafik proportional einbinden. Das App-Icon ist **nicht** automatisch das Nutzer-Wasserzeichen.

## 4. Technische Kernanforderungen

- `ACTION_SEND` für `image/*`, `content://` und `EXTRA_STREAM`/`ClipData` korrekt behandeln, Dateiauswahl als alternativen Import anbieten. Später `ACTION_SEND_MULTIPLE`.
- Metadaten vor Dekodierung/Export lesen, EXIF-Aufnahmedatum, GPS und Orientierung. Fehlende Werte auslassen statt erfinden.
- JPG und geräteabhängig HEIC/HEIF importieren, sichere Fehlermeldung falls nicht unterstützt.
- Einstellbare maximale Bildkante, Seitenverhältnis beibehalten, niemals ungewollt hochskalieren.
- Einstellbare JPEG-Qualität, zunächst Android-JPEG mit Standardqualität 88 und standardmäßig maximaler Bildkante 2560 Pixel.
- Dynamische Stempel mit Datum, Uhrzeit, optionalem GPS, Freitext, Benutzer-PNG-Logo, Stempelposition und zusätzlichem Rahmen unterhalb des Bildes.
- Helle, direkte Oberfläche mit Live-Vorschau, gespeichertem Profil, `Speichern` und `Teilen`.
- Ausgabe echtes JPG über MediaStore bzw. FileProvider und Android Sharesheet, Originalbilder niemals verändern.
- Modulare Encoder-Schnittstelle für den **verbindlichen Folge-Meilenstein Jpegli** samt ARM64-Build, Messung und Fallback.
- Danach Ziel-Dateigröße in KB/MB mit mehreren Qualitätsversuchen nur auf Wunsch sowie Kompressionsprofile Schnell, Ausgewogen, Maximale Kompression.
- Farben, ICC/HDR-Eigenschaften soweit möglich korrekt behandeln; fehlende Unterstützung niemals stumm als identischen Export darstellen.
- Kleine Schriften und technische Beschriftungen möglichst lesbar halten, keine generativen Rekonstruktionen.

## 5. Direkt auszuführender Arbeitsauftrag

Implementiere zunächst **M0 und M1** aus `docs/09_ROADMAP.md`:

M0:

- Bestandsaufnahme der lokalen Toolchain und der zwei Master-Assets.
- Ein vollständiges Android-Studio-Projekt **in diesem bestehenden Ordner** erstellen, mit Gradle Wrapper, Kotlin, Jetpack Compose, Material 3, AndroidX, gültigem Android-Manifest.
- App-Name `PicZipTo`, freigegebenes Launcher-Icon, README mit breitem Logo.
- `.gitignore`, README, Testskelett, modulare Package-Struktur, ggf. private Git-Initialisierung.
- Bei bereits verbundenem privatem GitHub-Repository dessen Einstellungen respektieren. Ohne explizite Zustimmung nicht öffentlich anlegen und nicht pushen.

M1:

- Erstes wirkliches Ende-zu-Ende-Szenario für **ein JPG** implementieren: Android Sharesheet -> PicZipTo -> Metadaten prüfen -> auf maximal 2560 px verkleinern -> Aufnahmedatum/GPS optional als klar lesbaren Stempel rendern -> JPEG mit einstellbarer Qualität encodieren -> Vorschau -> Speichern oder erneutes Teilen.
- Vorhandene EXIF-Rotation korrekt genau einmal anwenden. Bild ohne GPS problemlos verarbeiten.
- Foto aus dem privaten Cache / gegebener URI behandeln, Datei nicht beschädigen, freigegebene temporäre Dateien nicht zu früh löschen.
- JPEG-Qualität und maximale lange Kante über einfache Einstellungen veränderbar machen, Werte persistent halten.
- Während der Verarbeitung nicht den UI-Thread blockieren, Fehler sauber anzeigen.

Nach M0/M1 keinesfalls eine bloße Designstudie als Erfolg melden. Tatsächliche funktionierende App und auswertbare Builds liefern. Für spätere Phasen sind nach M0/M1 die Aufträge `prompts/03_EDITOR_M2.md` bis `prompts/06_RELEASE_QA_M5.md` vorgesehen. Die Einzelaufträge für M0/M1 liegen zusätzlich unter `prompts/01_BOOTSTRAP_M0.md` und `prompts/02_SHARE_M1.md`.

## 6. Selbstprüfung

Führe soweit in der Umgebung verfügbar tatsächlich aus:

- Gradle-Sync
- `./gradlew assembleDebug`
- `./gradlew testDebugUnitTest`
- `./gradlew lintDebug`
- Emulator-Test, falls Emulator vorhanden
- Test auf einem echten Android-Gerät, falls verbunden

Wenn Geräte oder SDKs fehlen: nicht behaupten, sie getestet zu haben. Bericht mit ausgeführten Befehlen, Ergebnis und offenem Blocker erstellen. Nach Möglichkeit kompilierbare APK mit Pfad nennen. Fehlende SDKs nur innerhalb einer autorisierten Umgebung installieren.

## 7. Abschlussbericht

Aktualisiere `PROJECT_STATUS.md` nach belegtem Abschluss der Arbeit. Gib nach dem ersten Durchlauf genau an:

1. Welche Funktionen tatsächlich laufen.
2. Welche Dateien du angelegt/geändert hast.
3. Ergebnis von Build, Unit Tests, Lint, Emulator und Gerätetest.
4. APK-Pfad, falls eine gebaut wurde.
5. Technische Entscheidungen samt Abweichungen zur Spezifikation.
6. Offene Punkte und konkreten nächsten Auftrag laut `prompts/03_...` bzw. Roadmap.

Beginne jetzt mit dem Lesen der genannten Dateien und der Implementation von M0/M1.

# PicZipTo: alle Codex-Arbeitsaufträge in einer Datei

Dies ist eine **Lese- und Kopiersammlung**. Für tatsächliche Umsetzung nur jeweils den Startauftrag oder genau einen Folge-Meilenstein ausführen. Die einzelnen Dateien und die Dokumentation im Projektordner sind maßgeblich.


---

## DATEI: `CODEX_START_PROMPT.md`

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


---

## DATEI: `prompts/01_BOOTSTRAP_M0.md`

# Codex-Auftrag 01: M0, Android-Projekt und Branding

Du arbeitest im vorhandenen `PicZipTo-Android`-Ordner. Lies vor Beginn `AGENTS.md`, `docs/02_TECHNICAL_ARCHITECTURE.md`, `docs/09_ROADMAP.md`, `docs/10_BRANDING.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Eine tatsächlich kompilierbare native Android-App mit dem Namen `PicZipTo` und exakt den gelieferten Master-Logos. Android Studio soll das Projekt nach Gradle-Sync öffnen, als Debug-APK bauen und auf Emulator oder Gerät starten können.

## Umsetzung

1. Prüfe Android SDK, JDK, Gradle und vorhandene Toolchain. Wähle stabile kompatible Versionen und dokumentiere sie.
2. Initialisiere ein echtes Kotlin-Android-Projekt im **bereits entpackten Ordner**, ohne neue verschachtelte Projektwurzel.
3. Verwende Jetpack Compose, Material 3, Gradle Kotlin DSL, Gradle Wrapper und zunächst `minSdk 29`.
4. Name `PicZipTo`, vorläufige `applicationId` und Namespace `dev.piczipto.android`.
5. Erzeuge einfache Startansicht mit primärer Aktion `Foto auswählen` und sauberem Platzhalterzustand, noch keine funktionslosen falschen Versprechen.
6. Erzeuge Android-Launcher-/Adaptive-Icons aus dem Original `assets/branding/piczipto-app-icon.png`, ohne es zu verändern. Lies die Markenbeschreibung vollständig.
7. Füge das breite Original-Logo im `README.md` ein und beschreibe Installation, Gradle-Build, ausstehende Features.
8. Erzeuge sinnvolle Packages entsprechend `docs/02_TECHNICAL_ARCHITECTURE.md`, Testgerüst und `.gitignore`.
9. Initialisiere Git nur wenn nötig. Keine öffentliche Repository-Erstellung und kein Remote-Push ohne Freigabe.
10. Schreibe stabile Test-/Buildbefehle in README, optional einfache GitHub-Actions-CI für Debug-/Unit-Build.

## Tests

- SHA-256 der beiden Masterdateien mit `BRANDING_SHA256.txt` vergleichen.
- `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, `./gradlew lintDebug` tatsächlich versuchen.
- Emulator oder Android-Gerät starten, wenn vorhanden.
- Prüfung im Launcher: Name und Icon korrekt, keine alte Logo-Variante.

## Abgabe

Nenne geänderte Dateien, Testbefehle und deren Ergebnisse, APK-Pfad, fehlende SDKs/Geräte, technische Entscheidungen. Markiere M0 nur bei tatsächlichem Erfolg in `docs/13_ACCEPTANCE.md` als abgeschlossen. Fahre im Anschluss mit `prompts/02_SHARE_M1.md` fort, sofern freigegeben.


---

## DATEI: `prompts/02_SHARE_M1.md`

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


---

## DATEI: `prompts/03_EDITOR_M2.md`

# Codex-Auftrag 03: M2, HEIC, Stempel-/Rahmeneditor, Logo und Profile

Lies `AGENTS.md`, `docs/03_IMAGE_PIPELINE.md`, `docs/05_METADATA_STAMPS_FRAMES.md`, `docs/06_ANDROID_UX.md`, `docs/07_ANDROID_IO_PRIVACY.md`, `docs/09_ROADMAP.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Erweitere die funktionierende M1-App zu einem alltagstauglichen schnellen Foto-Tool. Die Bedienung soll nach Auswahl aus Android `Teilen` ohne unnötige Zwischenmenüs funktionieren.

## Implementierung

1. HEIC/HEIF via vorhandenen Android-Systemdecoder unterstützen, Fähigkeit pro Gerät prüfen und fehlende Unterstützung verständlich melden.
2. Beliebiges Nutzer-PNG als transparentes Wasserzeichen-Logo auswählen und stabil für wiederkehrende Nutzung speichern. App-Icon und Firmenlogo strikt trennen.
3. Freitext, Datum, Uhrzeit und GPS separat schaltbar. Platzhalterregeln aus `docs/05_METADATA_STAMPS_FRAMES.md` implementieren.
4. Wahlweise Overlay auf dem Foto oder unter dem Bild angehängte Beschriftungsleiste. Text/Logo proportional skalieren, kein Beschnitt.
5. Stempel-/Rahmenfarbe, Kontrast, Randabstände und zwei bis vier vordefinierte Positionen anbieten. Umfang bewusst auf nutzbare Optionen begrenzen.
6. Gespeicherte Kompressions-/Stempelprofile erstellen, umbenennen, wählen und bearbeiten. Default zuletzt genutztes Profil.
7. Hauptvorschau, schnelle Einstellungen und `Speichern`/`Teilen` entsprechend UI-Spezifikation optimieren.
8. Ausgabedateigröße, prozentuale Ersparnis, Ausgabepixel und Verarbeitungszeit mit echten Werten anzeigen.
9. Android-Hintergrundverhalten, Profilwechsel, mehrmalige Bearbeitung und temporären URI-Zugriff stabil halten.
10. Fehlende EXIF-Standortwerte sauber behandeln und die Datenschutzfolge sichtbarer GPS-Angaben nachvollziehbar darstellen.

## Tests und Abgabe

- Echtes HEIC auf unterstütztem Smartphone, HEIC ohne verwertbare EXIF-Daten.
- PNG mit transparentem Hintergrund, langer Text, Umlaute, Hoch-/Querformat, Stempel im Rahmen, geändertes Profil nach Neustart.
- Build, Unit Tests und Lint; Gerätetest kenntlich machen.
- Technische Änderungen, APK-Pfad und offene Probleme dokumentieren; danach `prompts/04_JPEGLI_M3.md` als nächsten Auftrag vorschlagen.


---

## DATEI: `prompts/04_JPEGLI_M3.md`

# Codex-Auftrag 04: M3, Jpegli als moderner Android-JPEG-Encoder

## Vorbedingungen

M1/M2 laufen nachweislich. Lies vollständig `AGENTS.md`, `docs/02_TECHNICAL_ARCHITECTURE.md`, `docs/04_COMPRESSION_SPEC.md`, `docs/08_TEST_BENCHMARK.md`, `docs/09_ROADMAP.md`, `docs/12_SOURCES.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Integriere einen tatsächlich funktionsfähigen, austauschbaren Jpegli-Encoder in PicZipTo für Android `arm64-v8a`. Android-System-JPEG bleibt als schneller Fallback verfügbar. Die resultierenden Dateien bleiben gewöhnliche kompatible JPG-Dateien.

## Zwingende technische Arbeit

1. Prüfe den offiziellen Jpegli-Quellcode/Release und die tatsächlichen Lizenz- und Build-Anforderungen. Pinne eine reproduzierbare Version/Commit. Nutze keine ungeprüften Drittanbieter-Binaries.
2. Implementiere eine minimal gehaltene NDK/CMake-/JNI-Schicht, sofern erforderlich. Baue Jpegli für `arm64-v8a` innerhalb des Projekts oder mit dokumentierter reproduzierbarer Buildpipeline.
3. Nutze eigene Native-Library-Namen und vermeide unkontrolliertes Überschreiben des Android-System-JPEG.
4. Dokumentiere Eingabepixel-Format, Farbkonvertierung, Qualitätseinstellung/Jpegli-Distanz, Strides, Ownership, Freigabe und Fehlerbehandlung.
5. Implementiere `ImageEncoder`-Schnittstelle mit `ANDROID_JPEG` und `JPEGLI`; Capability/ABI-Erkennung und expliziter System-Fallback. `Jpegli` erst nach real erfolgreichem Encode im UI freigeben.
6. Kalibriere Qualitäts-/Distanzparameter an messbaren Vergleichsbilddateien. Zeige nicht fälschlich numerisch identische Qualitätsstufen als visuell identisch an.
7. Führe Echtgerät-Test eines Jpegli-JPEG durch. Überprüfe JPEG-Signatur und unabhängige Dekodierung. Prüfe ungewöhnliche Farbbilder, große Fotos und wiederholte Encodes auf Speicher-/JNI-Probleme.
8. Miss mindestens 3 Warmläufe je Testbild: Dateigröße, Laufzeit, Bildqualität mit lesbaren technischen Beschriftungen, APK-/ABI-Mehrgröße.
9. Dokumentiere native Lizenztexte, transitive Abhängigkeiten und Einschränkungen. Kein Anbieten nicht lizenzkonform paketierter Komponenten.

## Wichtige Grenzen

- Jpegli ist der verbindlich zu prüfende und zu implementierende nächste Encoder, seine Machbarkeit auf den Zielgeräten muss aber **nachgewiesen** werden. Bei Blockade ehrlich dokumentieren, keine Scheinintegration.
- Der Schnellmodus soll weiterhin ohne wiederholte teure Encodes funktionieren.
- Keine KI-generative Bildmanipulation, kein Wechsel des Ausgabeformats weg von JPG.
- Eine nicht nachgewiesene `x86_64`-Emulatorintegration darf als Fallback existieren, darf aber die ARM64-Akzeptanz nicht ersetzen.

## Abgabe

Gib Jpegli-Commit/Version, NDK/ABI, Buildbefehle, APK-Pfad, ausgeführte Tests und eine echte Benchmarktabelle. Bei fehlendem SDK/NDK Blocker und mögliche Lösungswege belegen. Kennzeichne Jpegli in der UI nur dann als verfügbar, wenn erfolgreich getestet.


---

## DATEI: `prompts/05_TARGET_SIZE_M4.md`

# Codex-Auftrag 05: M4, Ziel-Dateigröße und automatische Qualitätswahl

Lies `AGENTS.md`, `docs/04_COMPRESSION_SPEC.md`, `docs/06_ANDROID_UX.md`, `docs/08_TEST_BENCHMARK.md`, `docs/09_ROADMAP.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Ergänze einen wählbaren Modus, der auf eine Ziel-Dateigröße in KB oder MB optimiert, ohne automatisch unter definierte Mindestqualität oder Auflösung zu fallen. Das Standardprofil Schnell muss weiterhin nur einen schnellen Encode-Durchlauf nutzen.

## Umsetzung

1. Stelle Profile `Schnell`, `Ausgewogen`, `Maximale Kompression` und `Benutzerdefiniert` bereit, mit transparenten tatsächlich verwendeten Parametern.
2. Implementiere zwei voneinander klar getrennte Betriebsarten: `Manuelle JPEG-Qualität` und `Ziel-Dateigröße`.
3. Im Zielgrößenmodus Eingabe in KB/MB mit Validierung und sinnvoller Ober-/Untergrenze. Benutzerdefinierte Mindestqualität als Schutz. Grenzen/Default dokumentieren.
4. Führe eine begrenzte Qualitätskandidatensuche durch, ermittle echte Dateilänge, wähle den besten gültigen Kandidaten, unterstütze Abbruch. Kein unendliches oder unkontrolliertes Encodieren.
5. Verändere die gewählte Auflösung nicht stillschweigend; zusätzliche Verkleinerung nur mit eigener expliziter Option.
6. Wenn die Zieldateigröße unter den erlaubten Grenzen unerreichbar ist, zeige eine klare Warnung mit tatsächlich erreichtem Ergebnis und Option, Anforderungen manuell zu ändern.
7. Behalte exakten Stempel/Logo/Rahmen und die Lesbarkeit kleiner Schriften im Blick. Erlaubte Verschlechterung nicht frei erfunden quantifizieren.
8. Nutze den real aktiven System- oder Jpegli-Encoder, Kennzeichnung und Fallback wie dokumentiert.
9. Zeige Original- und Ausgabegröße, Ersparnis, Auflösung, Encoder, Qualitätseinstellung und Dauer korrekt an.
10. Teste mit fixer Testbildsammlung und dokumentierten Benchmarks. In schnellen Profilen keine Mehrfach-Encodes.

## Tests

- Erreichbare/unerreichbare Zielgrößen, verschiedene Ausgangsgrößen, Sonderfälle bei sehr kleinen Bildern.
- Abort mitten in der Suche, Profilwechsel, System-JPEG-Fallback, keine defekten Ausgabedateien.
- Testbilder mit Typenschildern und Farbdetails, visuelle Gegenprüfung.
- Builds, Unit Tests und Lint mit dokumentiertem Status.

## Abgabe

Liefere Testnachweise und nachvollziehbare Benchmarkwerte statt pauschaler Kompressionsversprechen. Aktualisiere Dokumentation und Abnahmecheckliste.


---

## DATEI: `prompts/06_RELEASE_QA_M5.md`

# Codex-Auftrag 06: M5, Robustheit, Sicherheitsreview und Release-Kandidat

Lies vollständig `AGENTS.md`, `docs/01_PRODUCT_REQUIREMENTS.md`, `docs/07_ANDROID_IO_PRIVACY.md`, `docs/08_TEST_BENCHMARK.md`, `docs/09_ROADMAP.md`, `docs/11_PROJECT_GOVERNANCE.md` und `docs/13_ACCEPTANCE.md`.

## Ziel

Mache die funktionsfähige Android-App PicZipTo robust genug für den alltäglichen Einsatz. Keine zusätzliche neue Produktfunktion vor den offenen Fehlern der bisherigen Meilensteine priorisieren.

## Aufgaben

1. Prüfe die Abnahmecheckliste vollständig. Fehlschläge mit Reproduktionsschritten dokumentieren und wichtige Bugs beheben.
2. Prüfe ImageDecoder- und EXIF-Verhalten für JPG, HEIC/HEIF, Rotation, große Bilder, verschiedene Farbprofile und fehlende Metadaten.
3. Prüfe Android Sharesheet, ausgehende FileProvider-URIs, Berechtigungsdauer, MediaStore, Dateinamenskonflikte und Cachebereinigung.
4. Prüfe Profilpersistenz, App-Neustart, Hintergrundwechsel, Bildschirmrotation, Start aus fremden Apps.
5. Teste große Fotos, unterbrochene Encodes, Abbruch, Speicherknappheit und ungültige Dateien. UI darf nicht einfrieren.
6. Prüfe das tatsächliche Verhalten von Jpegli/Android-Fallback auf allen unterstützten ABIs; liefere keine funktionslose Auswahl.
7. Vergleiche Stempelposition und Randmaße zwischen Vorschau und Export, sowie Lesbarkeit mit kleinen technischen Beschriftungen.
8. Prüfe Launcher-Icon und README-Logo gegen die bestätigten Masterdateien und SHA-256.
9. Entferne unnötige Berechtigungen, Netzwerkschnittstellen, harte Pfade und ungewollte Debug-Logs mit GPS/Privatdaten.
10. Führe Build, Unit Tests, Lint, möglichst Instrumentation und echte Gerätetests aus. Dokumentiere exakt die Umgebungen und Testergebnisse.
11. Pflege `README.md`, Versionierung, ggf. Drittbibliotheken-/Lizenzinformationen und Liste bekannter Einschränkungen.
12. Erzeuge eine installierbare APK zum internen Test. Keine automatische Veröffentlichung, kein Remote-Push oder Release ohne explizite Freigabe.

## Abschlussbericht

- Funktionsmatrix je Anforderung P-01 bis P-24: erledigt, offen, blockiert.
- Exakte Build- und Testbefehle mit Resultat.
- Geräte-/Android-OS-/ABI-Testmatrix.
- APK-Pfad, Versionsname, Paketname, Debug-/Release-Status.
- Testlauf der Hauptstrecke: Foto -> Teilen -> PicZipTo -> Stempel/Kompression -> Speichern/Weiterteilen.
- Bekannte Einschränkungen und notwendige Nutzerentscheidungen vor einem offiziellen Release.

Keinen „Release-fertig“-Status behaupten, solange die kritischen Abnahmekriterien nicht erfüllt sind.

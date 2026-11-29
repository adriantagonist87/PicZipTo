# AGENTS.md: dauerhafte Codex-Regeln für PicZipTo

## Projektidentität und Umfang

- Name exakt `PicZipTo`, Untertitel `Resize. Watermark. Share.`
- Ausschließlich native Android-App in Kotlin, Jetpack Compose, Material 3. Keine Flutter- oder Rust-Abhängigkeit, kein Desktop-Projekt, keine KI-Modelle in dieser App ohne späteren ausdrücklichen Auftrag.
- Produktziel: Kamera/Galerie -> Android Teilen -> PicZipTo -> automatische Bearbeitung -> Speichern oder Weiterteilen, mit möglichst wenigen Bedienhandlungen.
- Fotos und Exporte vollständig lokal verarbeiten. Die optionale Versionsprüfung darf die öffentliche GitHub-Releases-API abfragen. Keine Nutzerkonten, Werbung oder Tracking-SDKs.

## Sources of Truth und Reihenfolge

- Lies zuerst `CODEX_START_PROMPT.md` und `docs/09_ROADMAP.md` sowie die jeweils betroffenen Spezifikationen.
- `docs/01_PRODUCT_REQUIREMENTS.md` definiert das Produkt, `docs/02_TECHNICAL_ARCHITECTURE.md` die Modulgrenzen, `docs/04_COMPRESSION_SPEC.md` die Bildkompression, `docs/10_BRANDING.md` das Branding.
- Wenn Spezifikationen einander widersprechen, weise konkret auf den Widerspruch hin und entscheide nicht stillschweigend gegen eine verbindliche Vorgabe. Bei Details ohne Produktwirkung eine dokumentierte, sichere Standardannahme treffen.
- Meilensteine nacheinander umsetzen. Nicht mehrere große Features unfertig nebeneinander beginnen.

## Technische Regeln

- Kotlin, Jetpack Compose, Kotlin Coroutines, Gradle Kotlin DSL, AndroidX, aktuelle stabile kompatible Abhängigkeiten; Versionen und Bezugsquellen dokumentieren.
- Verwende `ContentResolver`/`content://` statt angenommener Dateipfade für geteilte Medien.
- Originale nur über die ausdrückliche Aktion „Originalfotos überschreiben“ mit zweiter Bestätigung und gültiger OS-Schreibfreigabe ersetzen. Metadaten vor der Bildverarbeitung auslesen. GPS oder Aufnahmedaten niemals erfinden.
- Bilddekodierung, Skalierung und JPEG-Encodierung nicht auf dem UI-Thread ausführen; große Fotos speicherbewusst behandeln.
- Trenne UI, Datei-/Android-Adapter, Metadaten, Rendering, Encoder, Profile und Export. Keine unnötigen Schichten oder Frameworks.
- Vorschau und Export müssen dieselben Stempel-/Rahmenregeln nutzen. Klar kennzeichnen, wenn die Vorschau keine pixelgenaue Enddatei ist.
- Die Encoder-Abstraktion muss Android-JPEG und später Jpegli unterstützen. Jpegli nicht als funktionsfähig ausgeben, bevor ARM64-Build, Integration und Messung nachweisbar sind.
- Keine vermeintlich intelligenten Methoden einsetzen, die technische Details synthetisch ergänzen oder die Bildaussage verfälschen.
- UI hell, kontrastreich, gut lesbar, direkt, Material 3. Keine überflüssigen Breadcrumbs, Badges oder Platzhalterfunktionen.

## Logos

- Die beiden Masterdateien in `assets/branding/` unverändert lassen. Prüfsummen in `BRANDING_SHA256.txt` beachten.
- Bei Icon-Größen/Adaptive Icons nur abgeleitete Dateien erzeugen, niemals Masterbilder ersetzen, freistellen oder neu erfinden.
- `docs/10_BRANDING.md` und `docs/ORIGINAL_BRANDING_HANDOFF.md` beachten.

## Sicherheit, Git und Qualität

- Keine persönlichen GPS-Werte, Bildinhalte oder Dateipfade in Logs, Telemetrie oder Tests einchecken.
- Für öffentliche App-Screenshots die freigegebenen Motive aus dem lokalen Ordner `screenshot-vorlagen/` verwenden: `Schalung.jpg` für den Bildvergleich, `Bedienfeld.jpg` und `Bewehrung.jpg` für Stempel und Leiste. Quelldateien lokal aufbewahren. Veröffentlichte Beispiele liegen unter `docs/anleitung/`.
- Keine echten privaten Baustellenfotos committen. Tests nur mit synthetischen oder ausdrücklich freigegebenen Fixtures.
- Für beauftragte PicZipTo-Entwicklung sind Push, Tags und stabile APK-Releases im öffentlichen Repository `adriantagonist87/PicZipTo` dauerhaft freigegeben. Nach jedem stabilen Release den WLAN-Updater für das hinterlegte Galaxy S24 ausführen. Ablauf siehe [Projekt-Governance](docs/11_PROJECT_GOVERNANCE.md). Eine Play-Veröffentlichung bedarf eines eigenen Auftrags.
- Nur nachvollziehbare Commits, keine eigenmächtigen massiven Versionsupdates oder unnötigen Abhängigkeiten.
- Pro Meilenstein verfügbaren Build, Tests und Lint ausführen und Ergebnis mit konkreten Befehlen festhalten. Nicht ausgeführte Geräte-/Buildtests als `nicht getestet` ausweisen.
- Pflege `PROJECT_STATUS.md`, `docs/09_ROADMAP.md`, `docs/13_ACCEPTANCE.md` und die Projektdokumentation bei jeder realisierten Änderung. Verfügbarkeit nie nur aufgrund geplanter Schnittstellen behaupten.

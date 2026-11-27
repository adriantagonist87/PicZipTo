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

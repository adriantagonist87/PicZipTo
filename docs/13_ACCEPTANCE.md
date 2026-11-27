# PicZipTo: Definition of Done und Abnahmecheckliste

Diese Liste ist als fortlaufendes Prüfprotokoll gedacht. Codex soll einen Punkt nur nach realem Nachweis als erledigt markieren. Ausstehende Geräteprüfungen bleiben offen.

## M0

- [x] Android-Studio-Projekt liegt direkt im übergebenen Ordner.
- [x] Kotlin, Compose, Material 3, Gradle Wrapper und kompatible Versionen dokumentiert.
- [x] `PicZipTo` erscheint im Launcher.
- [x] Abgeleitetes App-Icon entspricht dem Original, Master-SHA-256 unverändert.
- [x] `./gradlew assembleDebug` liefert eine valide APK.
- [x] `README.md` mit breitem Original-Logo, Buildanleitung und Scope vorhanden.

## M1

- [x] Android Share -> PicZipTo nimmt ein JPG über `content://` entgegen.
- [x] Bildauswahl aus PicZipTo per Systempicker möglich.
- [ ] EXIF-Datum/GPS ermittelt, fehlende Werte korrekt ausgelassen.
- [ ] EXIF-Rotation korrekt genau einmal berücksichtigt.
- [x] Max-Kante und JPEG-Qualität sind einstellbar, 2560 px / 88 als Default.
- [x] Vorschau und Textstempel sichtbar.
- [x] JPG unter neuem Namen via MediaStore gespeichert.
- [x] Ergebnis sicher per Sharesheet an andere App übergeben.
- [x] Originaldatei bleibt unverändert.
- [x] Build, Tests, Lint, Emulator und echter Gerätetest jeweils eindeutig berichtet.

## M2

- [ ] Unterstütztes HEIC/HEIF wird eingelesen; nicht unterstütztes Format verständlich gemeldet.
- [ ] Transparente PNG-Logos aus Benutzerauswahl bleiben proportional.
- [ ] Freitext, Datum, Uhrzeit und GPS separat konfigurierbar.
- [ ] Stempel auf Bild oder unterer Rahmen mit fehlerfreiem Umbruch.
- [ ] Profil persistiert über App-Neustart.
- [ ] Ergebnis zeigt echte Dateigrößen, Ersparnis und Verarbeitungszeit.

## M3

- [ ] Konkrete Jpegli-Revision und NDK-Version dokumentiert.
- [ ] Erfolgreicher Jpegli-ARM64-Build und JNI-Encode auf Gerät nachgewiesen.
- [ ] Ergebnis ist ein gewöhnliches extern decodierbares JPEG.
- [ ] Jpegli-Encoderoption nur bei echter Verfügbarkeit aktiv.
- [ ] Fallback auf System-JPEG bei fehlender Native-Library.
- [ ] Performance-, Qualitäts- und APK-Größenvergleich dokumentiert.
- [ ] Lizenzen und Drittkomponenten erfasst.

## M4

- [ ] Profile Schnell, Ausgewogen und Maximale Kompression nachvollziehbar hinterlegt.
- [ ] Ziel-KB/MB-Modus mit Mindestqualität und begrenzten Durchläufen implementiert.
- [ ] Nicht erreichbare Zielgröße wird explizit angezeigt.
- [ ] Schneller Share-Workflow führt standardmäßig nicht mehrere Encodes aus.
- [ ] Feste Testbilder für kleine Schriften und Farben geprüft.

## M5

- [ ] Keine Crash-/OOM-Probleme in vereinbarter Testmatrix bekannt oder als Einschränkung ausgewiesen.
- [ ] Datei-/URI-Berechtigungen, Cache- und Share-Lebensdauer getestet.
- [ ] GPS-/Metadaten-Datenschutz verständlich und korrekt.
- [ ] Tests/Builds/Lint laufen, offene Befunde dokumentiert.
- [ ] APK installierbar, release-geeignet nach Freigabe.
- [ ] Keine Veröffentlichung oder Remote-Änderung ohne Nutzerfreigabe.

## Blocker-Protokoll

Bei nicht erfülltem Gate notieren: `Was scheitert? Auf welcher Hardware/Version? Reproduktionsschritte? Logs ohne Nutzerdaten? Workaround? Verantwortlicher nächster Schritt?`. Danach keine Erfolgsmeldung mit alleiniger Behauptung `sollte funktionieren`.

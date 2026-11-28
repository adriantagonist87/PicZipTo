# PicZipTo: GitHub, Entwicklung und Freigaben

## Repository

- Das Projekt verwendet das private Repository `adriantagonist87/PicZipTo`.
- Ein Repository für die native Android-App. Die geplante Desktop-App erhält später ein eigenes Repository.
- Branch `main`, kleine Feature-Branches für größere Änderungen, Änderungen nachvollziehbar committen.
- Wenn ein privates Repository bereits existiert, es verwenden, kein zweites automatisch erstellen.
- Ein neues GitHub-Remote nur mit ausdrücklicher Nutzerfreigabe anlegen oder verbinden; niemals öffentlich machen.
- Die dauerhafte Freigabe umfasst Commits, Pushes, Tags und stabile signierte APK-Releases für beauftragte Änderungen an PicZipTo. Google Play erfordert eine separate Freigabe.

## Stabile Releases auf dem Galaxy S24

Nach dem Veröffentlichen eines stabilen Releases auf dem Entwicklungs-Mac `python3 tools/update_s24.py update` ausführen. Der lokale macOS-Dienst prüft zusätzlich alle fünf Minuten, solange der Benutzer angemeldet und der Mac wach ist. Sobald das hinterlegte S24 per WLAN-Debugging wieder erreichbar ist, gleicht er die installierte APK mit dem neuesten stabilen Release ab.

1. Mac und S24 in dasselbe WLAN bringen. Am Telefon unter **Entwickleroptionen → WLAN-Debugging → Gerät über Kopplungscode koppeln** den Dialog öffnen. Am Mac `adb pair IP:KOPPLUNGSPORT` ausführen und den angezeigten Code am Prompt eingeben.
2. Das gekoppelte Telefon in `adb devices -l` identifizieren. Android meldet den aktuellen Verbindungsport per mDNS. Bei Bedarf `adb connect IP:VERBINDUNGSPORT` mit der Adresse von der WLAN-Debugging-Hauptseite ausführen.
3. Das bestätigte Ziel einmalig mit `python3 tools/update_s24.py enroll ADB-WLAN-ADRESSE` hinterlegen. Bei mehreren lokalen ADB-Servern mit `--server-port PORT` den des gekoppelten Geräts angeben. Der Mac speichert diesen lokalen Serverport und einen Hash der Gerätekennung im Benutzerprofil. Der WLAN-Port des Telefons darf wechseln.
4. Mit angemeldeter GitHub CLI einmal `python3 tools/install_s24_agent.py` ausführen. Diesen Befehl nach Änderungen am Updater wiederholen. `python3 tools/update_s24.py verify-release` prüft den GitHub-Download unabhängig von der Geräteverbindung.

Der Updater prüft den GitHub-SHA-256-Wert, das Release-Zertifikat, den Paketnamen und die Version. Er aktualisiert mit `adb install -r` und prüft die installierte APK anhand ihrer Prüfsumme. Ein Signaturkonflikt oder Downgrade bricht die Installation ab. Den Dienst über `launchctl bootout "gui/$(id -u)/dev.piczipto.s24-update"` stoppen und für die dauerhafte Deaktivierung die zugehörige Datei `~/Library/LaunchAgents/dev.piczipto.s24-update.plist` entfernen.

Die letzte Prüfung steht in der letzten Zeile von `~/Library/Application Support/PicZipTo/update.log`. Fehler stehen in `update-errors.log` im selben Ordner.

## Arbeitsweise für Codex

1. Zielmeilenstein und abhängige Dokumente lesen.
2. Kurzen Umsetzungsplan mit technischen Entscheidungen liefern.
3. Kleinsten testbaren Abschnitt implementieren.
4. Build und verfügbare Tests ausführen, Fehlermeldungen nicht nur paraphrasieren, sondern beheben.
5. Dokumentation, Tests und Roadmap/Checkliste synchron halten.
6. Tatsächliche Testergebnisse melden und nächsten Schritt benennen.

## Build-/Toolchain-Management

- Android Studio und Gradle nutzen; stabile kompatible Versionen pinnen.
- Einchecken: Gradle Wrapper einschließlich Wrapper JAR, Wrapper Properties, Gradle Builddateien, Quellcode und Testcode. Wrapper-Checksums nach Möglichkeit prüfen.
- Nicht einchecken: lokale SDK-Pfade, Logcat-Dumps, Cache, APKs/APKs aus Arbeitssessions, Schlüssel, echte Privatfotos oder temporäre Build-Artefakte.
- Ab M3 notwendige NDK/CMake-Versionen und Jpegli-Revision exakt dokumentieren.
- Lizenzhinweise aller tatsächlich eingebundenen Drittabhängigkeiten pflegen.

## CI

Ziel ist GitHub Actions mit Android SDK auf Runner, mindestens `assembleDebug`, `testDebugUnitTest`, `lintDebug`. Instrumentation-Gerätetests können separat/optional laufen, wenn ein Emulatorrunner eingerichtet wurde. Keinen grünen CI-Status behaupten, ohne Workflowlauf gesehen zu haben.

## Datenschutz und Sicherheitsreview

- Prüfen: erforderliche Android-Berechtigungen, Exported Components, FileProvider-Pfade, geteilte URI-Rechte, In-App-Cache.
- Kein `INTERNET`-Permission im Release, sofern kein neuer expliziter Produktauftrag.
- Keine API-Schlüssel oder Upload-/Analyse-Funktionen hinzufügen.
- Bilder und GPS nicht an Codex oder GitHub übertragen, außer ausdrücklich zur Testdatennutzung freigegeben.

## Statusbericht pro Meilenstein

```text
Meilenstein:
Implementiert:
Dateien/Module geändert:
Build: bestanden / fehlgeschlagen / nicht getestet, mit Befehl
Unit Tests: bestanden / fehlgeschlagen / nicht getestet
Lint: bestanden / fehlgeschlagen / nicht getestet
Emulator: bestanden / fehlgeschlagen / nicht getestet
Echtes Android-Gerät: bestanden / fehlgeschlagen / nicht getestet
APK-Pfad (falls vorhanden):
Offene Probleme:
Technische Abweichungen und Begründung:
Nächster freigegebener Meilenstein:
```

Keinen Fortschritt als erreicht kennzeichnen, wenn nur die API oder Oberfläche ohne funktionsfähigen Verarbeitungsweg existiert.

# PicZipTo: GitHub, Entwicklung und Freigaben

## Repository

- Bevorzugter Name `PicZipTo-Android`, Sichtbarkeit **private**.
- Ein Repository für die native Android-App. Die geplante Desktop-App erhält später ein eigenes Repository.
- Branch `main`, kleine Feature-Branches für größere Änderungen, Änderungen nachvollziehbar committen.
- Wenn ein privates Repository bereits existiert, es verwenden, kein zweites automatisch erstellen.
- Ein neues GitHub-Remote nur mit ausdrücklicher Nutzerfreigabe anlegen oder verbinden; niemals öffentlich machen.
- Kein automatischer Push, kein Tag/Release, kein Google-Play-Publishing ohne ausdrücklich erteilte Freigabe.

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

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

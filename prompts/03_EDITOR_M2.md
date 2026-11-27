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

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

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

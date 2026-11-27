# PicZipTo: Test- und Benchmarkplan

## Grundsatz

Keine Leistung oder Qualität als erreicht melden, bevor eine reproduzierbare Messung existiert. Tests müssen zwischen Emulator, echtem Smartphone und nicht ausführbaren Prüfschritten unterscheiden. Keine echten privaten Baustellenaufnahmen in öffentliche oder private Repositories committen, wenn sie nicht ausdrücklich freigegeben sind.

## Automatische Tests

### Unit Tests
- `ProcessingProfile`: Default, Grenzwerte, ungültige Qualität, Migration von Profilversionen.
- Maximal-Kante: Seitenverhältnis, keine Hochskalierung, Rundung, Rahmenhöhe separat.
- Stempel-Parser: `{date}`, `{time}`, `{gps}`, negative Koordinaten, leere Werte, Unicode und Zeilenumbrüche.
- Qualitäts-/Zielgrößenlogik: Grenzwerte, Abbruch, nicht erreichbare Ziele, keine Endlosschleife.
- Encoder-Resolver: Android-Encoder verfügbar, Jpegli nur wenn echte Capability, Fallback gekennzeichnet.

### Instrumentation/UI Tests
- Launcher-Start, Bildauswahl, Share-Intent, Vorschau, `Speichern`, `Teilen`.
- Nach einem Konfigurationswechsel werden die letzten Einstellungen beim nächsten Bild wiederverwendet.
- Berechtigung verweigert, fehlendes GPS, Beschädigung und HEIC-Decoderfehler.
- Rotation/Neuerstellung der Activity, Abbruch, große Schriftgröße.

### Build-Prüfungen

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew connectedDebugAndroidTest
```

Letzter Befehl nur, wenn Emulator/Gerät verfügbar. Auf Windows gegebenenfalls `gradlew.bat` verwenden. Wenn SDK/NDK fehlt, Fehler offen dokumentieren. CI sollte reproduzierbar einen Android-Debug-Build und Unit Tests erzeugen.

## Reale Geräte-Tests

- Hauptzielgerät: echtes modernes Android-Smartphone, etwa Samsung Galaxy mit aktueller Android-Version.
- JPG aus Galerie, HEIC aus Kamera/Fotoarchiv, Share aus verschiedenen Apps.
- 12-MP- und 50-MP-Aufnahme, Portrait, Landscape, JPEG mit EXIF-Rotation.
- GPS vorhanden, GPS nicht vorhanden, Quelle hat GPS nach Teilen bereits redigiert.
- Stempel auf Foto und als separate Leiste; Logo mit transparenten Bereichen.
- Mail-App übernimmt und kann das JPG öffnen, Speicherzugriff nach dem Sharesheet bleibt ausreichend lange vorhanden.

## Testbilder für Dokumentation

Erzeuge oder beschaffe mit Freigabe einen kleinen festen Testkorpus:

1. Typenschild mit kleiner dunkler Schrift auf hellem Grund.
2. Verteilung mit feinen Beschriftungen/Leitungskennzeichnungen.
3. Gleichmäßige Wandfläche mit Rauschen und Texturen.
4. Dunkle Innenaufnahme mit hellen Leuchten.
5. Farbcodierte Leitungen/Anzeigen.
6. Motiv mit Schrift bis zum Bildrand.
7. Foto mit synthetischen Test-EXIF-Daten einschließlich negativem Längengrad.
8. Hochaufgelöstes JPEG, HEIC, gegebenenfalls Display-P3/HDR-Sonderfall.

Synthetische Testbilder dürfen automatisch ins Repository; reale Firmen- oder Kundenbilder nur mit ausdrücklicher Freigabe.

## Benchmarks für Encoder

Jede Messreihe hat dieselbe Eingangsversion, dokumentierte Zielabmessungen und ein reproduzierbares Verarbeitungsprofil. Mindestens drei warme Messdurchgänge pro Konfiguration, Median berichten. Hardware, Android-Version, Akku-/Thermalzustand, Encoder-Version und ggf. ABI notieren.

CSV-Vorschlag:

```text
image_id,device,android_version,encoder,encoder_version,max_edge_px,quality_setting,source_bytes,output_bytes,elapsed_ms,output_width,output_height,notes
```

- `output_bytes` ist die tatsächliche Dateilänge.
- `reduction_pct = 100 * (1 - output_bytes/source_bytes)`; negative Werte sind erlaubt.
- Gleiche numerische Qualitätswerte unterschiedlicher Encoder sind nicht zwangsläufig vergleichbar. Zur Fairness möglichst bei ähnlicher visuell geprüfter Qualität vergleichen.
- Für technische Details zusätzlich feste 100-%-Crops und eine dokumentierte manuelle Lesbarkeitsbewertung; OCR später als ergänzende Metrik, nicht alleinige Qualitätswahrheit.
- SSIMULACRA2 oder vergleichbare Metriken können später außerhalb des Android-Quickpaths als Benchmarkwerkzeug hinzukommen.
- Kompressionsgeschwindigkeit und Paketgrößeneffekt von Jpegli immer mitmessen.

## Mindest-Abnahmebeispiele

- Zwei Fotos gleicher Auflösung, einmal mit/ohne GPS: kein erfundener Standort.
- Bei 2560 px Limit darf die längste Fotokante maximal 2560 px sein; zusätzlicher unterer Rahmen wird separat gezählt.
- JPEG `quality=40` und `quality=95` werden wirklich unterschiedlich an Encoder übergeben und führen in geeigneten Testbildern zu erwarteten Größenunterschieden, ohne feste Einsparung zu versprechen.
- Export-JPG wird erfolgreich extern dekodiert.
- Bei nicht erreichbarer Zielgröße meldet die App die Unterschreitung einer Qualitätsgrenze statt still die Bildqualität zu ruinieren.
- Jpegli-Option wird nicht als implementiert angezeigt, bevor der reale ARM64-Test bestanden ist.

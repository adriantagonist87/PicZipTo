# PicZipTo: verbindliches Branding

## Final und freigegeben

| Datei | Zweck | Abmessungen | SHA-256 |
| --- | --- | --- | --- |
| `assets/branding/piczipto-app-icon.png` | Quadratisches App-Icon | 1254 × 1254 Pixel, RGB | `3f19e3a5277bcb12548a79be530a84c167d81ab47ddd88bb2a19d7ef707fe542` |
| `assets/branding/piczipto-readme-setup-logo.png` | Breites README-/Setup-Logo | 2508 × 627 Pixel, RGB | `095ff114cd9fa7c95d2645b7cc91cfa08d8fc648bf183e8748cda43668169ead` |

Die Grafiken stammen aus der zuvor freigegebenen PicZipTo-Logoübergabe und sind unverändert in diesem Paket enthalten. Als Referenz siehe `docs/ORIGINAL_BRANDING_HANDOFF.md`. Die dort in Beispielen genannten historischen Pfade `assets/...` sind auf den nun gültigen Ordner `assets/branding/...` abzubilden.

## Bildbeschreibung

- App-Icon: eine Schraubzwinge komprimiert ein Bild und dieses wird über Bewegungslinien an einen Briefumschlag weitergegeben.
- Grün-/Türkis-Flächen mit hellgrüner Welle unten, dunkle Konturen und reduzierte helle Metallelemente.
- Das breite Logo enthält `PicZipTo` und `Resize. Watermark. Share.`.
- Keine ältere Variante mit `PZT`, kein Text im quadratischen Icon.

## Bindende Integrationsregeln

- Masterdateien nicht beschneiden, modifizieren, in andere Farben konvertieren, neu zeichnen, freistellen oder überschreiben.
- Für Android-Mipmap/Adaptive-Icon abgeleitete Ressourcen erzeugen und auf sichere Maskierungsbereiche achten; keine weißen Bildbestandteile versehentlich als transparent behandeln.
- Hintergrund und hellgrüne Welle des quadratischen Icons erhalten, keine zusätzliche weiße Umrandung.
- Keine neuen Verläufe, 3D-, Glanz-, Schatten- oder Unschärfeeffekte.
- README-Beispiel: `![PicZipTo, Resize. Watermark. Share.](assets/branding/piczipto-readme-setup-logo.png)`.
- Im Android-Launcher Label exakt `PicZipTo` und bestätigtes abgeleitetes Icon.
- Das PicZipTo-App-Icon ist **kein** implizites Firmenlogo für Fotowasserzeichen. Benutzer wählt sein eigenes PNG.

## Prüfen

```bash
sha256sum assets/branding/piczipto-app-icon.png assets/branding/piczipto-readme-setup-logo.png
```

Auf macOS alternativ `shasum -a 256 ...`. Die Werte müssen mit `BRANDING_SHA256.txt` übereinstimmen. Grafiken nur im von Android erzeugten App-Icon-Format transformieren, Originalprüfung darf nicht abweichen.

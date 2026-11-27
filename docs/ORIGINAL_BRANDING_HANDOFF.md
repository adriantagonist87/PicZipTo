# PicZipTo, Übergabe der finalen Markenbilder an Codex

## Verbindliche Dateien

- `assets/piczipto-app-icon.png`, finales App-Icon, **1254 × 1254 px**, PNG, RGB.
- `assets/piczipto-readme-setup-logo.png`, finaler breiter Schriftzug für GitHub-README und Setup, **2508 × 627 px**, PNG, RGB.

Diese beiden Dateien sind die vom Auftraggeber bestätigten Versionen. Sie sind die einzige maßgebliche Bildquelle. Ältere Logoentwürfe und frühere Versuche dürfen nicht weiterverwendet werden.

## Gestaltungsvorgaben

- Produktname exakt: **PicZipTo**, Groß-/Kleinschreibung beibehalten.
- Icon ohne Buchstaben oder Text. Ein Bild wird durch eine Schraubzwinge komprimiert und anschließend über Bewegungslinien zum Briefumschlag geschickt.
- Grün-/Türkis-Farbwelt mit hellgrüner Welle im unteren Iconbereich, dunkelgrüne Umrisse, reduzierte silbergraue Flächen.
- Flache, klare Formsprache mit bewusst gezeichneten Hell-/Dunkel-Flächen. Keine zusätzlich erzeugten 3D-, Glanz-, Schatten-, Unschärfe- oder Verlaufseffekte.
- Runde äußere Ecken wie in der gelieferten Iconvorlage. Den grünen Hintergrund und die helle Welle **beibehalten**. Die Bildbestandteile nicht freistellen und den Hintergrund nicht entfernen.
- Bitte **keinen** weißen Rahmen oder neue Schrift im App-Icon ergänzen. Keine Neuinterpretation oder Neugenerierung der Logos.
- Das README-/Setup-Logo enthält den vollen Schriftzug **PicZipTo** und den Untertitel **Resize. Watermark. Share.**

## Verwendung durch Codex

1. Beide PNGs unverändert und verlustfrei als Master-Assets in das Repository übernehmen, vorzugsweise unter `assets/branding/`.
2. App-Icon: als Quelle für Launcher-Icon und erforderliche plattformspezifische Größen benutzen. Proportionen, Bildausschnitt und Farbgebung unverändert lassen, nicht verzerren. Bei Android Adaptive Icons sichere Maskierungsränder und Launcher-Masken berücksichtigen, ohne den Kern des Motivs abzuschneiden.
3. README: den breiten Schriftzug vollständig, proportional und ohne Beschnitt anzeigen. Beispiel bei unveränderter ZIP-Struktur:

   ```markdown
   ![PicZipTo, Resize. Watermark. Share.](assets/piczipto-readme-setup-logo.png)
   ```

4. Setup/Installer: den breiten Schriftzug, wo sinnvoll, für Header/Branding verwenden; für Programmsymbol und Fenster-Icon das quadratische App-Icon nutzen. Erforderliche Ausgabeformate (`.ico`, `.icns`, Android-Mipmap) **aus dem bestätigten PNG ableiten**, nicht durch eigene Neuentwürfe ersetzen.
5. Die PNG-Dateien sind **RGB** und besitzen keinen Alphakanal. Falls eine Plattform transparente Varianten oder spezielle Masken benötigt, diese als **zusätzliche abgeleitete Dateien** erzeugen. Originaldateien nicht überschreiben. Insbesondere den vorhandenen grünen Icon-Hintergrund nicht entfernen.

## Akzeptanzkriterien

- Auf App/Startbildschirm ist das bestätigte quadratische Icon ohne Text zu sehen.
- Im GitHub-README und im Setup erscheint der ausgeschriebene Name `PicZipTo` im bestätigten Bild.
- Farben, Formen und Komposition sind gegenüber den zwei gelieferten PNGs unverändert.
- Keine alte Variante mit `PZT`, keine zusätzliche 3D-Optik und kein freigestelltes Motiv.

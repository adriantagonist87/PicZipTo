# PicZipTo: Android-UI/UX-Spezifikation

## Bedienziel

Nach einmaliger Einrichtung soll der Hauptablauf möglichst nur aus `Teilen -> PicZipTo -> Weiterteilen` bestehen. PicZipTo darf keine Bestätigungsdialoge einblenden, die nicht zur Sicherheit oder Dateiauswahl nötig sind. Die weitere Bildverarbeitung startet mit dem letzten aktiven Profil automatisch. Der Nutzer kann die Verarbeitung vor dem Versand prüfen und ändern.

## Design

- Native Android-Oberfläche mit Jetpack Compose, Material 3, zunächst helles Layout.
- Klare, gut lesbare Kontraste, deutliche Primäraktionen, ausreichend große Touch-Ziele, sichtbarer Tastaturfokus.
- Farben anhand des gelieferten grün/türkisen PicZipTo-Brandings ableiten, aber Branding-Dateien nicht verändern.
- Keine unnötigen Breadcrumbs, Deko-Badges, mehrstufigen Einführungsdialoge oder graue Schriften auf hellem Untergrund.
- Deutsch als primäre Oberflächensprache; Texte in Android-Ressourcen, damit Englisch später ergänzt werden kann.

## 1. Einstieg und Home

Bei normalem Launcher-Start:

- App-Name `PicZipTo`, schlanke Hauptansicht ohne große irrelevante Introfläche.
- Große Aktion `Foto auswählen` (Photo Picker), zuletzt verwendetes Profil sichtbar.
- Option `Einstellungen`/`Profile` in erreichbarer Navigation.
- Bei erstmaligem Start kurze unaufdringliche Erklärung, wie PicZipTo im Android-Teilen-Menü erscheint.

Bei Share-Eingang:

- Geteiltes Foto sofort übernehmen, EXIF und Miniatur laden, letzte Voreinstellungen anwenden.
- Bei ungültiger Quelle eine verständliche, lösbare Fehlermeldung statt leerer Ansicht.
- Keine unnötige zweite Importbestätigung.

## 2. Ergebnisvorschau

- Großes Foto mit sichtbarem Stempel und Rahmen.
- Unten dauerhaft gut erreichbare Hauptaktionen `Speichern` und `Teilen`.
- Kleine, gut lesbare Ergebniszeile `Original 5,2 MB -> JPG 840 KB (84 % kleiner)` mit echten Werten; falls Ausgabe größer ist, entsprechend anzeigen.
- Deutlich sichtbare Möglichkeit `Bearbeiten`/`Einstellungen`, die einen Bottom Sheet oder eigenen Einstellungsbereich öffnet.
- Ladezustand mit Fortschritt oder Aktivitätsanzeige, jederzeit abbrechbar, Oberfläche nicht blockieren.
- Erfolgreiches Teilen nicht behaupten, nur weil der Android-Sharesheet geöffnet wurde. PicZipTo kann nicht garantieren, dass die Empfänger-App die Nachricht gesendet hat.

## 3. Einstellungen

Unterteilung in logisch benannte Bereiche:

### Kompression
- Profil: Schnell, Ausgewogen, Maximale Kompression, Benutzerdefiniert.
- Maximale Bildkante: 1280, 1600, 2048, 2560, 3840, Originalgröße, ggf. Benutzerwert.
- Qualität 40 bis 100, Standard 88; aktuelle Zahl sichtbar.
- Encoder-Auswahl `Android-JPEG` bzw. `Jpegli`, aber nur aktiv, wenn wirklich integriert.
- Später Zielgröße KB/MB als alternative Betriebsart, nicht zugleich blind mit Qualitätsregler konkurrierend.

### Stempel
- Aktivieren/Deaktivieren.
- Datum, Uhrzeit und GPS separat einschalten.
- Frei formulierbarer Text, Logoauswahl, Kontrast, Text-/Logo-Größe.
- Stempelposition: auf Foto oder im Rahmen darunter.
- Rahmenfarbe/Abstände und gegebenenfalls zusätzliche Randbreite.

### Export
- JPG-Ausgabe, Ausgabename, Standard-Speicherort `Pictures/PicZipTo`.
- Gespeicherte Profile auswählen, duplizieren, umbenennen, zurücksetzen.
- Unter Export lässt sich die Übernahme von EXIF-Aufnahmedaten und GPS pro Profil ein- oder ausschalten. Der sichtbare GPS-Stempel wird unter Stempel eingestellt.

## 4. Zustände und Sonderfälle

- Kein Aufnahmedatum/GPS: eindeutig anzeigen, was fehlt, ohne falsche Werte einzublenden.
- Datei ungültig oder HEIC auf Gerät nicht lesbar: verständliche Rückmeldung, Option anderes Foto.
- Aktuelles Profil enthält Jpegli, Bibliothek fehlt auf ABI: gekennzeichneter Fallback, nicht unbemerkt als Jpegli ausgeben.
- Keine Speicherberechtigung notwendig für sicheren Picker-/Share-Flow: nicht vorsorglich pauschale Medienbibliothek anfordern.
- Beim Wechsel zwischen Porträt und Landscape Zustand möglichst erhalten.
- Große Bilder mit sichtbarem Ladezustand, nicht mit eingefrorenem UI.

## 5. Bedienbarkeit und Barrierefreiheit

- Touch-Ziele ausreichend groß, TalkBack-Beschriftungen für Icons und Regler.
- Unterstützte Schriftgrößen/Display-Skalierung und System-Back.
- Kein verborgenes Pflichtmenü für den Kernablauf.
- Vorschau zoombar für Lesbarkeit von technischen Beschriftungen, zumindest als spätere vorgezogene Funktion vor grafischem Editor.

## Bedienablauf ab Version 1.3.0

Unter Einstellungen → Export lässt sich das automatische Weiterteilen für eingehende Bildfreigaben aktivieren. Der Normalwert bei Installation oder Update ist aus, sofern noch kein Wert gespeichert wurde. Im Automatikmodus zeigt PicZipTo den Fortschritt für die gesamte Galerieauswahl. Bei aktiviertem Filepicker erscheint danach das Popup mit den vier Exportaktionen. „Teilen“ öffnet den Android-Chooser mit den bereits verarbeiteten Dateien. Bei ausgeschaltetem Filepicker öffnet sich der Chooser direkt. Ein Fehler oder eine unerreichbare Zielgröße nennt das betroffene Bild und bietet den Wechsel in den Editor an.

Bild, Stempel, Layout und Export verwenden kompakte Zeilen mit links ausgerichteten Bezeichnungen. Profilverwaltung ist über das Menü neben der Profilwahl erreichbar. Bei großer Systemschrift, offener Tastatur und kleinen Fenstern kann der Inhalt bei Bedarf scrollen.

Antippen der JPG-Vorschau oder einer Vergleichshälfte öffnet die jeweilige Datei bildschirmfüllend auf Schwarz. Zwei Finger vergrößern oder verkleinern am Berührungspunkt, ein Finger verschiebt. Ein weiteres Antippen und Android-Zurück schließen die Ansicht. Für starken Zoom wird der sichtbare Ausschnitt aus der Datei nachgeladen.

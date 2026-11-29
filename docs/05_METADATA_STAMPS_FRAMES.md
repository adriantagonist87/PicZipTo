# PicZipTo: Metadaten, Stempel, Logo und Rahmen

## Vorbemerkung

Ein Fotostempel ist eine **sichtbare Pixelbeschriftung**, keine bloße EXIF-Textänderung. Die Werte werden vor dem Rendern aus der Quellaufnahme gelesen. Die Vorschau und das Erzeugen des Stempels arbeiten auf einer Kopie. Sichtbar eingebrannte GPS-Koordinaten können aus der fertigen JPG-Datei nicht durch bloßes Entfernen von EXIF-Daten gelöscht werden.

## Unterstützte Quellen

- EXIF `DateTimeOriginal`, soweit vorhanden Offset-Zeitstempel und Subseconds.
- GPS Latitude/Longitude; Vorzeichen und Himmelsrichtungen beachten.
- Dateiname oder vom Content Provider gelieferter Display Name, falls vorhanden.
- Kamera-Hersteller und Modell, soweit vorhanden.
- Vom Nutzer eingetragene Zeichenfolgen und eigenes PNG-Logo.

Keine automatische Ermittlung des aktuellen Gerätestandorts als Ersatz für fehlendes EXIF-GPS. Kein Netzwerk-Reverse-Geocoding als Voraussetzung.

## Platzhalter und Verhalten

| Token | Beispiel | Fehlt der Quellwert |
| --- | --- | --- |
| `{date}` | `27.11.2026` | Zeile/Token optional auslassen |
| `{time}` | `14:35` | Zeile/Token optional auslassen |
| `{datetime}` | `27.11.2026 14:35` | Nicht durch heutige Zeit ersetzen |
| `{gps}` | `52.55000° N, 13.44000° E` | Auslassen oder neutral `GPS nicht verfügbar` nur auf Wunsch |
| `{latitude}` | `52.55000° N` | Auslassen |
| `{longitude}` | `13.44000° E` | Auslassen |
| `{filename}` | `IMG_0001.HEIC` | Auslassen |
| `{cameraMake}` | `Samsung` | Auslassen |
| `{cameraModel}` | `...` | Auslassen |
| `{text}` | Nutzertext | Leerer Wert erlaubt |

Die Token-Syntax und der Fall fehlender Werte müssen in Tests fixiert werden. EXIF-Datumsangaben können lokale Zeit ohne Zeitzoneninformation enthalten. Solche Werte nicht stillschweigend nach UTC konvertieren. Nur bekannte Offsets berücksichtigen.

## Stempel als Overlay auf Foto

- Position zunächst unten links, unten rechts oder in einer frei wählbaren der vier Ecken.
- Textfarbe, Hintergrundfläche und Transparenz; wenn nötig halbtransparenter Kontrasthintergrund.
- Skalierte Schriftgröße und Randabstände, dynamisch passend zur Ausgabebildkante.
- Mehrzeilige Texte umbrechen statt abschneiden. Unicode, Umlaute und Sonderzeichen berücksichtigen.
- Logo im Original-Seitenverhältnis erhalten, transparentes PNG mit Alpha korrekt verarbeiten, keine erzwungene Verzerrung.
- Stempel darf relevante Bildbereiche überdecken. Nutzer muss deshalb alternativ den separaten Rahmen nutzen können.

## Zusätzlicher Rahmen / Beschriftungsleiste

- Standardvariante: unterhalb des Fotos angehängter rechteckiger Beschriftungsbereich, ohne Quellpixel zu beschneiden.
- Rahmenbreite und Hintergrundfarbe einstellbar. Geplante feinere Optionen: rundum, nur unten, Rahmenstärke und Polsterabstände.
- Bildkante aus Kompression bezieht sich zunächst auf den Fotoinhalt. Zusätzlich angehängter Rahmen kann die JPEG-Gesamtpixelhöhe vergrößern. Zeige die finale Auflösung an.
- Maximal verfügbare Breite/Zeilenhöhe abhängig von Text und Logo. Inhalt muss in die Leiste passen, andernfalls gut lesbar vergrößern oder begründet begrenzen.
- Stempel im Rahmen und auf dem Foto dürfen identisch aufgelöste Metadaten verwenden.

## Benutzerlogo

- Nutzer wählt lokal ein PNG. Datei wird, nach Zugriffsentscheidung, in sicherem app-internem Profil gespeichert oder langfristig zugreifbar gehalten.
- Profil darf nach Neustart keine kaputte Referenz auf eine temporäre fremde `content://`-URI enthalten.
- Optional Größe/Maximalbreite und Position innerhalb des Stempels einstellen.
- Das vorgegebene PicZipTo-App-Icon ist **nicht** das Firmenlogo und wird nicht automatisch in Fotos eingebrannt.

## Editor und Vorschau

- Stempel aktivieren/deaktivieren, Vorlage auswählen, Text anpassen, Datum/GPS je separat toggeln, Logo auswählen, Rahmentyp wählen.
- Änderungen in Vorschau möglichst sofort und ohne mehrfaches Original-JPEG-Encoding anzeigen.
- Enddatei muss die tatsächlich festgelegte Stempelgröße, Position, Schrift und Farbe übernehmen.
- Anzahl von Textfeldern im MVP begrenzt, später komplexere Bausteine möglich. Keine Notwendigkeit für einen vollständigen Drag-and-drop-Grafikeditor in v0.1.

## Testfälle

- Fehlendes Datum, fehlendes GPS, allein vorhandener Breitengrad, negative Koordinaten, Nullwerte und ungewöhnliche EXIF-Werte.
- Hoch-/Querformat mit Logo, langer Text, mehrzeiliger Text, Unicode und Umlaute.
- Stempel auf Bild versus unten im Rahmen; sichtbare Differenz zum Original muss nachvollziehbar sein.
- Sehr schmales Foto, niedrig aufgelöste Quelle, transparentes Logo.
- Schrift/Hintergrundkontrast in heller und dunkler Fotoecke.

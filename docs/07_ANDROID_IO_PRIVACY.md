# PicZipTo: Android-Dateizugriff, Share-Intents, Datenschutz

## Eingabe über Android

- Für `ACTION_SEND` die unterstützten Bildtypen im Intent-Filter registrieren, `Intent.EXTRA_STREAM` und ggf. `ClipData` lesen.
- `ACTION_SEND_MULTIPLE` mit `image/*` annehmen. Bild-URIs aus `EXTRA_STREAM` und `ClipData` in Reihenfolge zusammenführen und doppelte Einträge auslassen. Das angezeigte Bild dient als Vorschau. Beim Weiterteilen alle Bild-URIs mit dem aktiven Profil verarbeiten.
- `content://`-URIs via `ContentResolver.openInputStream` oder `openFileDescriptor` lesen; **niemals** ein lokales Dateisystem aus URI-String ableiten.
- MIME über `ContentResolver.getType` und/oder Inhaltsprüfung bestimmen, nicht ausschließlich anhand Dateiendung.
- Von einer fremden App übergebene URI-Rechte sind häufig temporär. Falls der Verarbeitungsauftrag längere Zeit benötigt, rechtzeitig kontrolliert in den eigenen Cache kopieren oder persistente Rechte nur bei dafür berechtigten Picker-URIs einholen.
- Direkter Start per Launcher: Photo Picker oder SAF, ohne Zugriff auf komplette Mediensammlung anzufordern.

## EXIF und GPS

- AndroidX `ExifInterface` aus Datei-Handle/Stream verwenden.
- `DateTimeOriginal` bevorzugt, Original-Offset nur wenn vorhanden; sonst ursprüngliche lokale Zeit nicht in eine neue Zeitzone erfinden.
- Android kann Standortmetadaten bei bestimmten Medienzugriffen redigieren. `ACCESS_MEDIA_LOCATION` nur nach konkreter Prüfung und situationsbezogen erfragen, falls für das Original-GPS notwendig und technisch zulässig.
- Manche geteilten Fotos haben durch Quell-App entfernte EXIF-Daten. Das korrekt als `nicht vorhanden` darstellen, nicht über Geräte-GPS ersetzen.
- Koordinaten und Aufnahmezeit sind potenziell personenbezogen. Sichtbare GPS-Stempel sind standardmäßig optional abschaltbar.

## Verarbeitung und temporäre Dateien

- Importkopien liegen unter zufälligen internen Namen. Jedes Ausgabe-JPG liegt in einem separat angelegten, zufälligen Cache-Unterordner. Nur der letzte Pfadbestandteil enthält den sichtbaren Dateinamen.
- Cache nach sicherem Zeitpunkt bereinigen, aber geteiltes Ergebnis nicht sofort nach Start des Sharesheets löschen.
- Nur die ausdrücklich doppelt bestätigte Original-Ersetzung darf Quelldateien ändern. Vor der ersten Änderung den gesamten Stapel vorbereiten und die Originalbytes sichern.
- Fehler und Speicherknappheit behandeln; keine stillen Teil-Dateien als gültiges JPG übermitteln.
- Bei großen Dateien Speicherverbrauch durch Downsampling und begrenzte parallele Arbeit kontrollieren.

## Export

- `Speichern`: `MediaStore` mit Dateinamenkonfliktbehandlung und geeignetem Ziel wie `Pictures/PicZipTo`, keine unnötigen globalen Speicherrechte.
- **Teilen** öffnet nach vollständiger Verarbeitung den Android-Chooser. Ein Bild nutzt `ACTION_SEND`, mehrere Bilder nutzen `ACTION_SEND_MULTIPLE` mit dem MIME-Typ des gewählten Ausgabeformats. `EXTRA_STREAM` und `ClipData` enthalten alle FileProvider-URIs in derselben Reihenfolge. Temporäre Leserechte gelten für sämtliche Anhänge. Bei Abbruch oder Fehler werden neu vorbereitete Stapeldateien verworfen.
- `Intent.createChooser` bzw. Android Sharesheet, keine eigenen inoffiziellen E-Mail-/Messenger-Schnittstellen.
- Der Anzeigename besteht aus optionalem Präfix, Basisnamen der Quelle, optionalem Suffix und `.jpg`. Abgeleitet wird er aus `OpenableColumns.DISPLAY_NAME`. Ohne gelieferten Namen verwendet PicZipTo `Foto`. Bei gleichen Namen innerhalb eines Stapels steht eine laufende Nummer in Klammern vor dem Suffix. MediaStore löst Kollisionen beim erneuten Speichern auf.
- Die finale JPEG-Datei muss zu der beworbenen MIME-Angabe passen.
- Die Profiloption „EXIF mit Aufnahmezeit und GPS behalten“ ist für neue und bestehende Profile standardmäßig aktiv. Die gespeicherte und die geteilte JPG-Datei enthalten die verfügbaren Aufnahmezeit-, Positions- und Kamerafelder der jeweiligen Quelle. Abschalten entfernt diese Metadaten aus dem Export. Der sichtbare Stempel hat eigene Einstellungen.
- Der Export schreibt die fertigen Abmessungen einschließlich Leiste und die aufrechte Orientierung. Das eingebettete Originalvorschaubild, herstellerspezifische MakerNotes und Seriennummern werden ausgelassen.

## Sicherheits- und Datenschutzregeln

- Die Internetberechtigung dient der optionalen GitHub-Versionsprüfung. Bildverarbeitung, Export und Sicherung benötigen keinen Netzwerkdienst.
- Kein automatischer Upload, keine Hintergrund-Synchronisation, keine automatisch gesammelten Bildbestände.
- Keine echten GPS-Werte, Bildinhalte oder privaten Pfade in Logcat, Crashreports oder Test-Repositories protokollieren.
- Keine API-Schlüssel, Passwörter oder Signing-Keys committen.
- Ein Debug-Build ist keine Play-Store-Veröffentlichung. Release-Signing erst nach konkreter Benutzerfreigabe einrichten.
- Keine unnötigen `exported=true`-Komponenten. Für Share-Receiver erforderliche Intent-Filter korrekt eingrenzen und Content-Provider sicher konfigurieren.

## Testfälle

- URI aus Galerie-App und Files/SAF, URI ohne realen Dateipfad, URI ohne dauerhaftes Leserecht.
- Externer Content Provider meldet unerwartete MIME oder Dateigröße.
- Share an zwei E-Mail-/Messenger-Apps, temporäre Rechte bei App-Wechsel überprüfen.
- Exportdatei bleibt bei späterer Ansicht gültig, auch wenn PicZipTo in Hintergrund geht.
- GPS-Rückgabe mit/ohne Standortfreigabe und aus Quelle ohne EXIF.
- Cachebereinigung, Abbruch, Speicherknappheit, doppelter Dateiname.

### JPEG XL

Ein Profil bestimmt Format und Endung aller Dateien einer Freigabe. Intent, ClipData und FileProvider liefern für JPEG XL `image/jxl`. Erkennt der Android-Bilderindex den Typ nicht, legt die App die fertig kodierte Datei im öffentlichen Download-Ordner unter `PicZipTo` ab. Ältere Medienindizes können sie dort als generische Datei führen. Die Originalendung bleibt erhalten. PicZipTo prüft die Dateisignatur beim Öffnen. Die vorhandene EXIF-Option gilt ebenso für die TIFF-Daten im JXL-Exif-Container.

## Ordner und Updateprüfung ab 1.5.0

Für „Download“ legt PicZipTo eigene Einträge mit dem relativen Pfad `Download/` in `MediaStore.Downloads` an. Der Android-Ordnerwähler liefert für einen Standardordner eine persistente Baum-URI. Bei „Ziel auswählen“ gilt das Ziel für einen Vorgang. Der Export-Reiter prüft die gewährte Schreibberechtigung und die Fähigkeit des Providers, Dokumente anzulegen. MediaStore fordert erforderlichenfalls zusätzlich eine Freigabe für die ausgewählten Originale an. Im Automatikmodus öffnet sich bei aktiviertem Filepicker nach der Verarbeitung das Exportmenü. Die fertigen Dateien dienen anschließend zum Speichern oder Weiterteilen. Vor dem Ersetzen prüft PicZipTo die Originale gegen die bei der Verarbeitung ermittelten Prüfsummen. [Android-Ordnerfreigaben](https://developer.android.com/training/data-storage/shared/documents-files) · [MediaStore-Schreibfreigaben](https://developer.android.com/training/data-storage/shared/media#manage-groups-files)

Ab 1.6.0 kann der Nutzer über die Android-Systemeinstellungen `MANAGE_EXTERNAL_STORAGE` für den gemeinsamen Gerätespeicher gewähren. Auf Android 10 verwendet die App die Laufzeitberechtigung für den gemeinsamen Speicher. Der Geräteordnerwähler zeigt eingebundene Speichermedien. Vor dem Schreiben prüft PicZipTo die aktuelle Freigabe und den kanonischen Zielpfad. Die fertig geschriebene Datei erhält einen freien Namen und wird dem Medienindex gemeldet. Die Oberfläche aktualisiert den Freigabestatus nach der Rückkehr aus Android. Im JSON-Backup steht der gewählte Zielpfad. Das Erteilen und Entziehen der Berechtigung verwaltet Android. [Zugriff auf den gemeinsamen Speicher](https://developer.android.com/training/data-storage/manage-all-files)

Die freiwillige Versionsprüfung ruft per HTTPS den neuesten stabilen Release im öffentlichen Projekt ab. Die JSON-Sicherung enthält die Einstellungen sowie referenzierte PNG-Logos. Android-Schreibfreigaben sind an die App-Installation gebunden. [GitHub Releases API](https://docs.github.com/en/rest/releases/releases#get-the-latest-release)

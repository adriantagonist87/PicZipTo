![PicZipTo – Resize. Watermark. Share.](assets/branding/piczipto-readme-setup-logo.png)

# PicZipTo für Android

PicZipTo verkleinert und beschriftet Fotos für Dokumentation, E-Mail und Messenger. Es öffnet JPG, unterstütztes HEIC/HEIF, PNG, WebP und JPEG XL und exportiert als JPG oder JPEG XL. Die Verarbeitung läuft auf dem Gerät. Die App benötigt Android 10 oder neuer.

[Stabile APK herunterladen](https://github.com/adriantagonist87/PicZipTo/releases/latest) · [Einstellungen](#einstellungen) · [Bildvergleich](#original-und-export-vergleichen) · [Wasserzeichen und Balken](#wasserzeichen-und-balken)

## Installieren und verwenden

1. Im [aktuellen GitHub-Release](https://github.com/adriantagonist87/PicZipTo/releases/latest) die APK herunterladen und auf Android öffnen. Android fragt bei Bedarf nach der Installationsfreigabe für die verwendete Quelle.
2. In der Galerie alle gewünschten Fotos markieren und **Teilen → PicZipTo** wählen. PicZipTo zeigt das erste Bild mit dem aktiven Profil.
3. Wenn die Einstellungen passen, direkt **3 Bilder teilen** (bzw. die angezeigte Anzahl) antippen und die Ziel-App wählen. PicZipTo komprimiert und stempelt die gesamte Auswahl und übergibt alle Bilder zusammen in der ursprünglichen Reihenfolge. Die temporären Dateien liegen im privaten App-Cache.
4. **Weiter** und **Zurück** dienen zur Kontrolle einzelner Bilder. **Bild speichern** legt das angezeigte Bild im gewählten Zielordner ab, ab Werk in `Pictures/PicZipTo`. Erkennt der Android-Bilderindex ein neues Format noch nicht, verwendet die App `Download/PicZipTo` und zeigt den Ordner nach dem Speichern an.

**Automatisch weiterteilen** ist unter **Einstellungen → Export** zuschaltbar. Mit **Übernehmen** gilt die Option für alle Profile. Bei der nächsten Bildfreigabe aus der Galerie zeigt PicZipTo sofort den Fortschritt. Sobald alle Bilder fertig sind, öffnet sich bei aktiviertem **Filepicker beim Teilen aufrufen** das Popup **Aktion für die Auswahl**. Dort kannst du den ganzen Stapel speichern oder über **Teilen** an die Ziel-App übergeben. Bei ausgeschaltetem Filepicker öffnet sich direkt die Android-App-Auswahl. **Foto auswählen** auf dem Startbildschirm führt weiterhin in den Editor.

## Einstellungen

Öffne **Einstellungen** und wähle oben das Profil, das du bearbeiten möchtest. Über **⋮ → Duplizieren** kannst du ein eigenes Profil für einen Einsatz anlegen, etwa „Baudoku“. Wechsle zwischen den fünf Reitern und tippe zum Speichern auf **Übernehmen**.

| Bild | Stempel |
| --- | --- |
| ![Reiter Bild mit JPEG XL, maximaler Bildkante, Qualität, Schärfung und Kodieraufwand](docs/anleitung/einstellungen-bild.png) | ![Reiter Stempel mit Platzierung, Aufnahmedatum, Uhrzeit, eigenem Text und PNG-Logo](docs/anleitung/einstellungen-stempel.png) |
| Wähle Dateiformat, maximale Bildkante und Qualität. Für ein Größenlimit wechsle unter **Verfahren** auf **Ziel-Dateigröße**. | Lege über **Platzierung** fest, wo die Beschriftung erscheint. **Eigener Text** enthält deinen Wortlaut. Über **PNG-Logo auswählen** fügst du ein transparentes Logo hinzu. |

| Layout | Export |
| --- | --- |
| ![Reiter Layout mit Ausrichtung, Logobreite, Farben, Schriftgröße, Innenabstand und Deckkraft](docs/anleitung/einstellungen-layout.png) | ![Reiter Export mit aktivem Zugriff auf alle Dateien, gewähltem Zielordner und Dateinamenvorschau](docs/anleitung/einstellungen-export.png) |
| Stelle Ecke, Farben, Schriftgröße und Innenabstand ein. Bei einem Stempel auf dem Foto bestimmt **Deckkraft** die Stärke seines Hintergrunds. | **Automatisch weiterteilen** überspringt den Editor bei Galerie-Freigaben. **EXIF mit Aufnahmezeit und GPS behalten** steuert die Metadaten in der fertigen Datei. |

Unter **Export** kannst du pro Profil ein **Dateinamen-Präfix** und ein **Dateinamen-Suffix** eintragen. Beide Felder sind optional. Bei leerem Präfix und dem Suffix `_verkleinert` wird aus `IMG_1234.HEIC` der Anhang `IMG_1234_verkleinert.jpg`. Die Namensvorschau zeigt das Ergebnis. Speichern, manuelles Teilen und automatisches Weiterteilen verwenden dieselbe Benennung. Ein bereits gespeichertes Präfix wird beim Update übernommen.

### Ordner auswählen oder weiterteilen

Unter **Einstellungen → Export** kannst du einen festen Zielordner für einzelne Fotos und ganze Stapel angeben. Vorhandene Dateien mit gleichem Namen bleiben beim Speichern erhalten.

| Gewünschtes Ziel | Auswahl |
| --- | --- |
| Öffentlicher Download-Hauptordner | **Ordner wählen → Download**. Für neue JPG- und JPEG-XL-Dateien genügt die Android-Downloads-Sammlung. |
| Hauptverzeichnis des Gerätespeichers, Unterordner oder beschreibbare Speicherkarte | **Vollen Zugriff anfragen** antippen und den Zugriff in Android aktivieren. Zurück in PicZipTo **Ordner wählen → Geräteordner …** öffnen, zum Ziel navigieren und **Diesen Ordner verwenden** antippen. |
| Einzelne Ordnerfreigabe oder externer Dokumentanbieter | **Ordner wählen → Anderer Ordner …** öffnet den Android-Ordnerwähler. Eine bestehende Ordnerfreigabe lässt sich über **Schreibrechte anfragen** erneuern. |

Im Export-Reiter zeigen zwei Anzeigen getrennt an, ob PicZipTo den allgemeinen Speicherzugriff hat und ob das gewählte Ziel beschreibbar ist. Über **Zugriff verwalten** lässt sich die Freigabe wieder entziehen. Seit Android 11 bleibt die Ordnerwahl im Systemdialog auch bei vollem Zugriff eingeschränkt. Für die Speicherwurzel deshalb **Geräteordner …** verwenden. Android schützt weiterhin private App- und Systemverzeichnisse. [Android-Speicherfreigabe](https://developer.android.com/training/data-storage/manage-all-files)

Aktiviere **Filepicker beim Teilen aufrufen** und tippe auf **Übernehmen**. Im Editor öffnet **Teilen** das Popup. Bei **Automatisch weiterteilen** erscheint es von selbst nach der Verarbeitung. Alle vier Aktionen gelten für die gesamte Auswahl.

<a href="docs/anleitung/exportaktionen.png"><img src="docs/anleitung/exportaktionen.png" width="345" alt="Exportmenü mit vier gleich breiten Schaltflächen und dem Zielordner unter Standardpfad verwenden"></a>

| Aktion | Ergebnis |
| --- | --- |
| **Originalfotos überschreiben** | Erst nach **Ja, überschreiben** ersetzt PicZipTo die ausgewählten Originale. Android kann eine zusätzliche Freigabe verlangen. JPG kann ein JPG ersetzen, JPEG XL ein JXL. Für einen Formatwechsel oder eine schreibgeschützte Galerie-Kopie wähle einen Zielordner. |
| **Ziel auswählen** | Speichert die gesamte Auswahl einmalig in **Download**, einem **Geräteordner** oder einem über den Android-Ordnerwähler freigegebenen Ziel. |
| **Standardpfad verwenden** | Speichert sofort im Pfad, der unter dem Button steht. |
| **Teilen** | Öffnet die Android-App-Auswahl mit allen bearbeiteten Bildern. |

### Update & Backup

<a href="docs/anleitung/einstellungen-update-backup.png"><img src="docs/anleitung/einstellungen-update-backup.png" width="420" alt="Update &amp; Backup mit wöchentlicher Prüfung, manueller Updatesuche und JSON-Sicherung"></a>

Unter **Einstellungen → Update & Backup** kannst du **Beim Start wöchentlich prüfen** aktivieren und mit **Übernehmen** speichern. **Jetzt nach Updates suchen** prüft sofort. Bei einer neueren stabilen Version öffnet PicZipTo die zugehörige GitHub-Release-Seite. Dort lädst du die APK herunter und bestätigst das Update in Android.

**Einstellungen als JSON sichern** öffnet den Android-Dateidialog für Ordner und Dateinamen. Die Sicherung enthält das aktive Profil, alle weiteren Profile, die Export- und Update-Einstellungen sowie vorhandene PNG-Logos. Die ursprünglichen Fotos bleiben auf dem Gerät.

### Dateiformat wählen

Unter **Einstellungen → Bild → Dateiformat** oder direkt unter der Vorschau lässt sich das Format für das aktive Profil auswählen. Neue Profile verwenden standardmäßig JPG. Beim Update von 1.4.0 werden bisherige AVIF-Profile auf JPEG XL umgestellt.

| Format | Einstellungen |
| --- | --- |
| JPG | Android-JPEG oder Jpegli und Qualität 40–100 |
| JPEG XL (`.jxl`) | Qualität 40–100 und Kodieraufwand 1–9. Höherer Aufwand gibt dem Encoder mehr Rechenzeit. Qualität 100 erhält die gerenderten Pixel verlustfrei. |

Für beide Formate stehen Zielgröße, Stempel, EXIF-Übernahme, Vergleich und automatisches Stapelteilen zur Verfügung. Android bietet beim Weiterteilen Apps an, die den jeweiligen Bildtyp annehmen. Die Ziel-App benötigt zum Anzeigen einen passenden Decoder. JPEG XL verarbeitet Einzelbilder.

## Original und Export vergleichen

Tippe nach der Bildauswahl auf **Vergleichen**. Links siehst du das Original, rechts die dekodierte Ausgabedatei. Im Beispiel lässt sich an den Kanten der Schalung und den Bewehrungsstäben beurteilen, wie sich die gewählte Qualität auf feine Strukturen auswirkt. Bei Qualität 66 sinkt die Dateigröße hier von 243,1 auf 174,8 KB, bei unveränderten 1280 × 721 Pixeln.

<a href="docs/anleitung/vergleich.png"><img src="docs/anleitung/vergleich.png" width="500" alt="Dasselbe Schalungsdetail bei 100 Prozent, links das Original und rechts der JPEG-XL-Export. Darunter stehen Zoomstufen und die gemessene Dateigröße."></a>

- **100 %** zeigt einen Ausgabepixel pro Bildschirmpixel. **1.500 %** vergrößert diese Pixel fünfzehnfach. Beide Hälften verschieben und zoomen gemeinsam.
- Ändere unter dem Bild zum Beispiel **Qualität**, **Bildkante** oder **Schärfung**. Rechts siehst du das neue Ergebnis. Darunter stehen die tatsächliche Dateigröße und die Pixelmaße.
- Tippe eine Bildhälfte an, um sie im Vollbild zu öffnen. Mit zwei Fingern zoomst du, mit einem Finger verschiebst du den Ausschnitt. Ein weiterer Tipp schließt das Vollbild. Das funktioniert auch in der normalen Vorschau.

## Profile und Bildausgabe

| Profil bei Auslieferung | Fotokante | Encoder | Qualität |
| --- | ---: | --- | ---: |
| Schnell | 2560 px | Android-JPEG | 88 |
| Ausgewogen | 2560 px | Jpegli auf ARM64 | 85 |
| Maximale Kompression | 2048 px | Jpegli auf ARM64 | 78 |
| Benutzerdefiniert | 2560 px | Android-JPEG | 88 |

Änderungen direkt in der Umwandlung wirken sofort und werden im aktiven Profil gespeichert. Unter **Einstellungen** lassen sich Profile außerdem duplizieren und zurücksetzen. Eigene Profile können umbenannt werden. **Übernehmen** speichert die Einstellungen. Die gewählte Bildkante begrenzt das Foto, eine Beschriftungsleiste kommt zur Höhe hinzu. Kleine Fotos behalten ihre Auflösung.

Im manuellen Modus genügt ein Encode. Im Zielgrößenmodus sind 1 KB bis 100 MB zulässig, dezimal gerechnet. Die App misst bis zu acht Dateien im gewählten Format und wählt die höchste passende getestete Qualität. Die Mindestqualität und Auflösung bleiben wirksam. Ein unerreichbares Ziel wird mit der tatsächlichen Ergebnisgröße angezeigt. Auf Geräten ohne Jpegli übernimmt Android-JPEG. Die Ergebnisansicht nennt den verwendeten Encoder.

**Schärfung** wirkt vor dem Verkleinern und bietet die Stufen Aus, Leicht, Mittel und Stark. Der Filter hebt Kanten und feine Strukturen im Original hervor. Sein Radius richtet sich nach der gewählten Ausgabegröße. „Stark“ zeichnet Kanten kräftiger nach, „Leicht“ hält den Eingriff klein. Die Wirkung lässt sich rechts im Vergleich bei **100 %** am fertigen Bild beurteilen. Anschließend hinzugefügte Stempel und Logos behalten ihre eigene Kantenschärfe. Die Einstellung wird je Profil gespeichert und ist ab Werk ausgeschaltet.

## Wasserzeichen und Balken

Die Beispiele sind fertige JPGs aus PicZipTo. Tippe auf ein Bild, um die Beschriftung in voller Größe anzusehen.

| Wasserzeichen auf dem Foto | Weißer Text im schwarzen Balken |
| --- | --- |
| [![Bedienfeld mit gelbem Signet und der Beschriftung „Technik / Bedienfeld“ unten links im Bild](docs/anleitung/wasserzeichen.jpg)](docs/anleitung/wasserzeichen.jpg) | [![Bewehrung einer Betonwand mit zusätzlicher schwarzer Leiste für Signet und „Rohbau / Bewehrung“](docs/anleitung/balken.jpg)](docs/anleitung/balken.jpg) |
| **Stempel → Platzierung → Auf dem Foto** setzt Logo und Text in eine Bildecke. Im Beispiel bleibt das Bedienfeld frei. Unter **Layout** kannst du die Ecke und die Deckkraft des Hintergrunds ändern. | **Stempel → Platzierung → Leiste unter dem Foto** fügt unten Platz hinzu. So bleibt die Bewehrung bis zum Bildrand sichtbar. Wähle unter **Layout → Farben** die Darstellung **Weiß auf Schwarz** oder **Schwarz auf Weiß**. |

Für beide Varianten gibst du die Beschriftung unter **Stempel → Eigener Text** ein. **PNG-Logo auswählen** ergänzt ein eigenes Signet mit transparentem Hintergrund.

Über **Stempelvorlage** kannst du Inhalte kombinieren, etwa `{datetime}` und `{text}` auf zwei Zeilen. Auch `{filename}`, `{cameraModel}` und `{gps}` stehen zur Verfügung. Für sichtbare Koordinaten aktiviere zusätzlich **GPS im Bild**. Fehlende Werte lässt PicZipTo aus. Ein sichtbarer GPS-Stempel bleibt Teil des Bildes, auch wenn du die EXIF-Übernahme ausschaltest.

### EXIF beim Export

**Aufnahmeort und Aufnahmedaten** bleiben beim Speichern und Weiterteilen standardmäßig als EXIF in beiden Ausgabeformaten erhalten. Das gilt auch für bestehende Profile und jeden Anhang im Automatikmodus. Neben Datum und Uhrzeit übernimmt PicZipTo vorhandene GPS- und Kameradaten wie Modell, ISO, Blende, Belichtungszeit und Brennweite. Unter **Einstellungen → Export** lässt sich die Übernahme pro Profil ausschalten. Die sichtbare Beschriftung wird separat eingestellt. Falls die Galerie den Standort beim Teilen entfernt, kann die Originaldatei über „Originaldatei auswählen“ geöffnet werden.

### Wenn GPS in der Freigabe fehlt

Android und manche Galerien können ein Foto mit ausgeblendeten Standortdaten übergeben. Wenn PicZipTo für diese Quelle das Original anfordern kann, erscheint unter der Vorschau **Foto-GPS freigeben**. Nach deiner Zustimmung liest PicZipTo das gewählte Foto erneut. Bei einer bereits bereinigten Kopie hilft **Originaldatei auswählen** oder erneutes Teilen aus der Galerie mit eingeschlossenen Standortdaten. Für sichtbare Koordinaten im Bild zusätzlich im Profil **GPS im Bild** aktivieren. [Android-Dokumentation zum Aufnahmeort](https://developer.android.com/training/data-storage/shared/media#media-location-permission)

## Bauen und prüfen

Den Projektordner in Android Studio öffnen. Der Release wurde mit JBR 25.0.4, Gradle 9.6.0, Android Gradle Plugin 9.5.2, Kotlin/Compose-Plugin 2.2.10, Compose BOM 2026.02.01, Compile-/Target-SDK 37 und Build Tools 36.0.0 gebaut. Die kompatiblen Bibliotheksversionen stehen in `app/build.gradle.kts`.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest
./gradlew assembleRelease
```

Debug und Release können nebeneinander installiert werden. Die Release-ID lautet `dev.piczipto.android`, die Debug-ID `dev.piczipto.android.debug`. Gradle schreibt APKs nach `app/build/outputs/apk/`. Zum Signieren verwendet der Projektbesitzer den lokalen PKCS12-Schlüssel `.signing/piczipto.p12`, Alias `piczipto`, und die lokale Passwortdatei `.signing/password`. Beide Dateien müssen für spätere Updates gesichert werden. Ein frischer Checkout ohne Schlüssel erzeugt eine unsignierte Release-APK.

Die geprüften ARM64-Bibliotheken liegen im Repository. Für einen Neubau aus den gepinnten Quellen siehe [Native-Build und Lizenzen](docs/NATIVE_BUILD.md). Der Java-/Kotlin-Build benötigt dafür keinen NDK-Download.

[Abnahme und Gerätematrix](docs/RELEASE_QA.md) · [Encoder-Messungen](docs/BENCHMARK.md) · [Projektstatus](PROJECT_STATUS.md)

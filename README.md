![PicZipTo – Resize. Watermark. Share.](assets/branding/piczipto-readme-setup-logo.png)

# PicZipTo für Android

PicZipTo verkleinert und beschriftet Fotos für Dokumentation, E-Mail und Messenger. Es öffnet JPG, unterstütztes HEIC/HEIF, PNG, WebP, JPEG XL und AVIF und exportiert als JPG, JPEG XL oder AVIF. Die Verarbeitung läuft auf dem Gerät. Die App benötigt Android 10 oder neuer.

## Installieren und verwenden

1. Im [aktuellen GitHub-Release](https://github.com/adriantagonist87/PicZipTo/releases/latest) die APK herunterladen und auf Android öffnen. Android fragt bei Bedarf nach der Installationsfreigabe für die verwendete Quelle.
2. In der Galerie alle gewünschten Fotos markieren und **Teilen → PicZipTo** wählen. PicZipTo zeigt das erste Bild mit dem aktiven Profil.
3. Wenn die Einstellungen passen, direkt **3 Bilder teilen** (bzw. die angezeigte Anzahl) antippen und die Ziel-App wählen. PicZipTo komprimiert und stempelt die gesamte Auswahl und übergibt alle Bilder zusammen in der ursprünglichen Reihenfolge. Die temporären Dateien liegen im privaten App-Cache.
4. **Weiter** und **Zurück** dienen zur Kontrolle einzelner Bilder. **Bild speichern** legt das angezeigte Bild in `Pictures/PicZipTo` ab. Erkennt der Android-Bilderindex ein neues Format noch nicht, verwendet die App `Download/PicZipTo` und zeigt den Ordner nach dem Speichern an.

**Automatisch weiterteilen** ist unter **Einstellungen → Export** zuschaltbar. Mit **Übernehmen** gilt die Option für alle Profile. Bei der nächsten Bildfreigabe aus der Galerie zeigt PicZipTo sofort den Fortschritt. Sobald alle Bilder mit dem aktiven Profil fertig sind, öffnet sich die Android-App-Auswahl. **Foto auswählen** auf dem Startbildschirm führt weiterhin in den Editor.

Die Einstellungen sind in **Bild**, **Stempel**, **Layout** und **Export** gegliedert. Profilaktionen wie Duplizieren oder Umbenennen stehen im Menü neben dem Profilnamen.

Unter **Export** kannst du pro Profil ein **Dateinamen-Präfix** und ein **Dateinamen-Suffix** eintragen. Beide Felder sind optional. Bei leerem Präfix und dem Suffix `_verkleinert` wird aus `IMG_1234.HEIC` der Anhang `IMG_1234_verkleinert.jpg`. Die Namensvorschau zeigt das Ergebnis. Speichern, manuelles Teilen und automatisches Weiterteilen verwenden dieselbe Benennung. Ein bereits gespeichertes Präfix wird beim Update übernommen.

### Dateiformat wählen

Unter **Einstellungen → Bild → Dateiformat** oder direkt unter der Vorschau lässt sich das Format für das aktive Profil auswählen. Bestehende Profile verwenden beim Update weiterhin JPG.

| Format | Einstellungen |
| --- | --- |
| JPG | Android-JPEG oder Jpegli und Qualität 40–100 |
| JPEG XL (`.jxl`) | Qualität 40–100 und Kodieraufwand 1–9. Höherer Aufwand gibt dem Encoder mehr Rechenzeit. Qualität 100 erhält die gerenderten Pixel verlustfrei. |
| AVIF (`.avif`) | Qualität 40–100 und Kodiertempo 1–9. Höhere Werte kodieren schneller. 4:2:0 verkleinert die Farbauflösung, 4:4:4 erhält feine farbige Konturen in voller Auflösung. |

Für alle drei Formate stehen Zielgröße, Stempel, EXIF-Übernahme, Vergleich und automatisches Stapelteilen zur Verfügung. Android bietet beim Weiterteilen Apps an, die den jeweiligen Bildtyp annehmen. Die Ziel-App benötigt zum Anzeigen einen passenden Decoder. Die mobilen Codecs verarbeiten Einzelbilder. Bei AVIF-Inhalten mit erweiterten Farbprofilen oder Containertransformationen nutzt PicZipTo den Android-Systemdecoder, sofern verfügbar.

Unter der Vorschau lassen sich Profil, Bildkante, Qualität, Schärfung, Encoder und Zielgröße ändern. **Vergleichen** zeigt links das Original und rechts das fertige Bild. Beide Ausschnitte lassen sich gemeinsam zoomen und verschieben. **100 %** entspricht einem Bildschirmpixel pro Ausgabepixel. **1.500 %** zeigt denselben Ausschnitt mit fünfzehnfacher Pixelvergrößerung. Tippen auf das Bild öffnet es vor schwarzem Hintergrund im Vollbild. Im Vergleich öffnet die linke Hälfte das Original, die rechte das fertige Bild einschließlich einer etwaigen Beschriftungsleiste. Mit zwei Fingern zoomen, mit einem Finger den Ausschnitt verschieben. Erneutes Antippen oder Android-Zurück schließt das Vollbild.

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

**Stempel** können Aufnahmedatum, Uhrzeit, GPS, Dateinamen, Kameradaten, Freitext und ein eigenes transparentes PNG enthalten. Zur Auswahl stehen vier Ecken oder eine zusätzliche Beschriftungsleiste mit weißer Schrift auf Schwarz. Die alternative helle Darstellung kann im Profil gewählt werden. Fehlende Metadaten werden ausgelassen. Der sichtbare GPS-Stempel ist ab Werk ausgeschaltet. Eingebrannte Koordinaten bleiben in den Bildpixeln. Der Export verwendet SDR/sRGB. HEIC-Unterstützung hängt vom Systemdecoder ab.

**Aufnahmeort und Aufnahmedaten** bleiben beim Speichern und Weiterteilen standardmäßig als EXIF in allen drei Ausgabeformaten erhalten. Das gilt auch für bestehende Profile und jeden Anhang im Automatikmodus. Neben Datum und Uhrzeit übernimmt PicZipTo vorhandene GPS- und Kameradaten wie Modell, ISO, Blende, Belichtungszeit und Brennweite. Unter **Einstellungen → Export** lässt sich die Übernahme pro Profil ausschalten. Die sichtbare Beschriftung wird separat eingestellt. Falls die Galerie den Standort beim Teilen entfernt, kann die Originaldatei über „Originaldatei auswählen“ geöffnet werden.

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

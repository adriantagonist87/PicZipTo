# PicZipTo: Definition of Done und Abnahmecheckliste

Diese Liste ist als fortlaufendes Prüfprotokoll gedacht. Codex soll einen Punkt nur nach realem Nachweis als erledigt markieren. Ausstehende Geräteprüfungen bleiben offen.

## M0

- [x] Android-Studio-Projekt liegt direkt im übergebenen Ordner.
- [x] Kotlin, Compose, Material 3, Gradle Wrapper und kompatible Versionen dokumentiert.
- [x] `PicZipTo` erscheint im Launcher.
- [x] Abgeleitetes App-Icon entspricht dem Original, Master-SHA-256 unverändert.
- [x] `./gradlew assembleDebug` liefert eine valide APK.
- [x] `README.md` mit breitem Original-Logo, Buildanleitung und Scope vorhanden.

## M1

- [x] Android Share -> PicZipTo nimmt ein JPG über `content://` entgegen.
- [x] Bildauswahl aus PicZipTo per Systempicker möglich.
- [x] EXIF-Datum/GPS ermittelt, fehlende Werte korrekt ausgelassen.
- [x] EXIF-Rotation korrekt genau einmal berücksichtigt.
- [x] Max-Kante und JPEG-Qualität sind einstellbar, 2560 px / 88 als Default.
- [x] Vorschau und Textstempel sichtbar.
- [x] JPG unter neuem Namen via MediaStore gespeichert.
- [x] Ergebnis sicher per Sharesheet an andere App übergeben.
- [x] Originaldatei bleibt unverändert.
- [x] Build, Tests, Lint, Emulator und echter Gerätetest jeweils eindeutig berichtet.

## M2

- [x] Unterstütztes HEIC/HEIF wird eingelesen; nicht unterstütztes Format verständlich gemeldet.
- [x] Transparente PNG-Logos aus Benutzerauswahl bleiben proportional.
- [x] Freitext, Datum, Uhrzeit und GPS separat konfigurierbar.
- [x] Stempel auf Bild oder unterer Rahmen mit fehlerfreiem Umbruch.
- [x] Profil persistiert über App-Neustart.
- [x] Ergebnis zeigt echte Dateigrößen, Ersparnis und Verarbeitungszeit.

## M3

- [x] Konkrete Jpegli-Revision und NDK-Version dokumentiert.
- [x] Erfolgreicher Jpegli-ARM64-Build und JNI-Encode auf Gerät nachgewiesen.
- [x] Ergebnis ist ein gewöhnliches extern decodierbares JPEG.
- [x] Jpegli-Encoderoption nur bei echter Verfügbarkeit aktiv.
- [x] Fallback auf System-JPEG bei fehlender Native-Library.
- [x] Performance-, Qualitäts- und APK-Größenvergleich dokumentiert.
- [x] Lizenzen und Drittkomponenten erfasst.

## M4

- [x] Profile Schnell, Ausgewogen und Maximale Kompression nachvollziehbar hinterlegt.
- [x] Ziel-KB/MB-Modus mit Mindestqualität und begrenzten Durchläufen implementiert.
- [x] Nicht erreichbare Zielgröße wird explizit angezeigt.
- [x] Schneller Share-Workflow führt standardmäßig nicht mehrere Encodes aus.
- [x] Feste Testbilder für kleine Schriften und Farben geprüft.

## M5

- [x] Keine Crash-/OOM-Probleme in vereinbarter Testmatrix bekannt oder als Einschränkung ausgewiesen.
- [x] Datei-/URI-Berechtigungen, Cache- und Share-Lebensdauer getestet.
- [x] GPS-/Metadaten-Datenschutz verständlich und korrekt.
- [x] Tests/Builds/Lint laufen, offene Befunde dokumentiert.
- [x] APK installierbar, release-geeignet nach Freigabe.
- [x] Keine Veröffentlichung oder Remote-Änderung ohne Nutzerfreigabe.

## Blocker-Protokoll

Bei nicht erfülltem Gate notieren: `Was scheitert? Auf welcher Hardware/Version? Reproduktionsschritte? Logs ohne Nutzerdaten? Workaround? Verantwortlicher nächster Schritt?`. Danach keine Erfolgsmeldung mit alleiniger Behauptung `sollte funktionieren`.

## Nachweise für v1.0.0

[Prüfprotokoll mit P-01 bis P-24 und offenen Geräteprüfungen](RELEASE_QA.md) sowie [Messungen und 100-%-Ausschnitte](BENCHMARK.md). Der ARM64-Gerätenachweis bezieht sich auf zwei Emulatoren. Ein physisches Smartphone stand nicht zur Verfügung.

### Nachprüfung P-05 und P-09 für 1.0.1

Ein synthetisches JPG mit GPS über eine fremde MediaStore-URI öffnen, die Aufnahmeort-Freigabe erteilen und in derselben Vorschau „GPS vorhanden“ prüfen. Ablehnung und erneuten Import mit bereits erteilter Berechtigung separat prüfen. [Nachweis](RELEASE_QA.md#gps-korrektur-in-101)

### WLAN-Verteilung

Auf einem physischen Galaxy S24 Ultra bestätigte Android für `dev.piczipto.android` die Version 1.0.1 mit Versionscode 2. Der macOS-Hintergrunddienst bestätigte die Übereinstimmung der installierten APK mit der SHA-256-Prüfsumme des stabilen GitHub-Releases. Der Installationspfad für eine neuere Version wurde mit simuliertem Gerät geprüft. Der erste Versionswechsel auf dem Telefon steht beim nächsten stabilen Release an.

### Version 1.1.0

- Android 14 und 17 auf ARM64. Je neun Instrumentierungstests bestanden, darunter EXIF-orientierte Vergleichsausschnitte, die Pixel der weißen Schrift und des schwarzen Rahmens, transparente PNG-/WebP-Eingaben sowie Reihenfolge und Deduplizierung geteilter URIs.
- Android 14. Über das System-Teilen-Menü ein HEIC und ein JPG aus einer anderen App an die signierte Release-App übergeben. Beide Bilder geöffnet und zwischen ihnen gewechselt. Vergleich, Zoom, Verschieben, Größenänderung, Drehen, Speichern und JPG-Weitergabe an einen Empfänger mit eigener UID geprüft.
- Android 17. Einzelnes JPG in der Release-App geöffnet. Bei aktivem Vergleich und beibehaltenem Zoom von 2560 auf 1280 Pixel umgestellt. Der direkt bediente Qualitätsregler änderte die gemessene Dateigröße. Prozesswiederherstellung, Speichern, Sharesheet und Prüfsumme des Originals geprüft.

Die Bedienläufe sind mit `tools/emulator_smoke.py` wiederholbar. Für den Mehrfachtest `--probe --multi --compare --rotate` mit `label.heic` verwenden, für den Einzeltest `--compare` mit `label.jpg`.

### Version 1.2.0

- Android 14 und 17, jeweils ARM64. Alle zwölf Instrumentierungstests bestanden. Ein Stapel mit drei Bildern erhielt auf jedem JPG den vorgegebenen schwarzen Rahmen, den weißen Stempeltext und das PNG-Wasserzeichen. Ein absichtlich unlesbares viertes Bild führte zu einer Fehlermeldung mit Bildnummer. Die vorbereiteten zusätzlichen Dateien wurden entfernt. Abbruch und erneuter Start wurden geprüft.
- Android-Systemdialog und Empfänger mit eigener UID. Auswahlen mit 3, 15 und 30 Bildern wurden ohne Blättern und ohne vorheriges Speichern geteilt. Der Empfänger öffnete jedes JPG, prüfte die eindeutigen URI-Freigaben und verglich die Farbmarkierungen mit der Auswahlreihenfolge. Im öffentlichen PicZipTo-Ordner kamen beim Teilen keine Dateien hinzu. Auch ein einzelnes JPG wurde übergeben und beim Empfänger anhand seiner Prüfsumme geprüft.
- Die Zoomtasten wurden bei aktivem Vergleich bedient. Ein Bildschirmtest verglich die dargestellten Bildpixel beider Hälften vor und nach dem Wechsel von 100 auf 1.500 Prozent. Anschließend wurde auf 100 Prozent zurückgeschaltet.
- Die Filterprüfung verglich geschärfte Originalpixel mit dem flächengewichteten Ergebnis nach der Verkleinerung, auch über Streifengrenzen hinweg. Geprüft wurden konstante Flächen, Farbkanaldifferenzen, lokale Kontrastgrenzen, gedrehte JPGs und HEIC. Ein synthetisches JPG mit 4000 × 3000 Pixeln wurde auf 1280 Pixel lange Kante reduziert. In jeweils einem Emulatorlauf dauerte Schärfen und Skalieren 197 ms (API 34) bzw. 215 ms (API 37). Diese Messung enthält die Bilddekodierung und schließt JPEG-Kodierung und Dateiversand aus.

Der Kameralasttest ist mit `tools/emulator_smoke.py`, einer synthetischen Startdatei und `--probe --batch 30` wiederholbar. Der Testsender erzeugt die weiteren 29 Bilder jeweils mit 4000 × 3000 Pixeln.

### Version 1.2.1

Ein synthetisches Kamera-JPG mit 4000 Pixeln Breite enthält eine leicht unscharfe, schräge Graukante, eine periodische Textur mit geringem Kontrast und eine gleichmäßige Fläche. Der Test exportiert jede Stufe mit 2048 Pixeln langer Kante und Jpegli-Qualität 85 und dekodiert das fertige JPG erneut. An der Kante misst er den größten Helligkeitssprung zwischen zwei benachbarten Pixeln, gemittelt über die Bildzeilen. Für die Textur misst er die Standardabweichung der Helligkeit. Alle Werte beziehen sich auf 8-Bit-Helligkeitsstufen.

| Messung auf Android 14 | Aus | Leicht | Mittel | Stark |
| --- | ---: | ---: | ---: | ---: |
| Kantensprung in 1.2.0 | 25,2 | 25,1 | 25,1 | 25,1 |
| Kantensprung in 1.2.1 | 25,2 | 29,0 | 33,3 | 39,6 |
| Texturkontrast in 1.2.0 | 11,1 | 10,8 | 10,8 | 10,8 |
| Texturkontrast in 1.2.1 | 11,1 | 15,4 | 20,4 | 28,2 |

Alle 13 Instrumentierungstests bestanden auf ARM64 mit Android 14 und 17. Die Prüfung an der Streifengrenze vergleicht nach einer Verkleinerung im Verhältnis 3:2 die Pixel mit den unabhängig berechneten Flächenanteilen. Die Tests prüfen außerdem Farbkanaldifferenzen, konstante Flächen und die vollständige Stapelübergabe. Lokaler Build mit `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug`.

Auf beiden Emulatoren wechselte die signierte Release-App bei 100 % Zoom zwischen Aus, Stark und wieder Aus. Der rechte Bildausschnitt änderte sich und kehrte anschließend pixelgenau zum Ausgangszustand zurück. Der linke Ausschnitt blieb identisch. Ein JPG bzw. drei JPGs kamen über das Android-Teilen-Menü bei der Empfänger-App an. Reproduzierbar mit `tools/emulator_smoke.py`, `app/src/androidTest/assets/label.jpg`, `--probe --compare` und für den Stapel zusätzlich `--batch 3`.

### Version 1.3.0

- Android 14 und 17 auf ARM64. Je 16 Instrumentierungstests bestanden. Bei einer eingehenden Freigabe erscheint im Automatikmodus zunächst der Fortschritt. Ein unlesbares zweites Bild und eine unerreichbare Zielgröße führen zu einer Meldung und erlauben den Wechsel in den Editor. Der Test prüft außerdem Abbruch, das Verwerfen von Teilergebnissen, die Wiederherstellung einer unterbrochenen Auswahl und den manuellen Einstieg über den Dateiwähler.
- Die Vollbildansicht wurde über die JPG-Vorschau, die linke Originalhälfte und die rechte JPG-Hälfte geöffnet. Der Gerätetest hat bei allen drei Einstiegen die Bildschirmgrenzen gemessen, zwei gleichzeitige Fingerkontakte eingespeist, die Bildpixel vor und nach dem Zoom verglichen und das Bild durch erneutes Antippen geschlossen.
- Bei Standardschrift im Hochformat waren alle vier Einstellungsbereiche mit dem Standardprofil ohne Wischen bedienbar. Im S24-Ultra-Emulator (3120 Pixel Höhe) lag die Unterkante des Textes „Übernehmen“ je nach Bereich bei 1302 bis 1554 Pixeln. Auf dem zweiten Testgerät (2400 Pixel Höhe) waren es 979 bis 1167 Pixel. Bei langem Text, Tastatur oder vergrößerter Systemschrift steht zusätzlicher Scrollraum zur Verfügung.
- Die signierte Release-App übergab im Automatikmodus ein einzelnes JPG sowie Stapel von 15 und 30 JPGs über den Android-Chooser an eine zweite App. Der Empfänger konnte jeden Anhang öffnen und die Reihenfolge anhand synthetischer Farbmarkierungen bestätigen. Im öffentlichen Bilderordner wurden keine Dateien angelegt. Im manuellen Modus wurden drei JPGs mit Bildvergleich und expliziter Teilen-Schaltfläche übergeben.

Lokaler Build mit `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug`. Die Ende-zu-Ende-Prüfung verwendet `tools/emulator_smoke.py` mit `--probe --automatic`, für mehrere Bilder zusätzlich `--batch N`. Die Release-Signatur wurde mit `apksigner verify` und die Ausrichtung mit `zipalign -c -P 16 4` geprüft.

### Version 1.3.1

- Beim automatischen Weiterteilen auf Android 14 wurden in der signierten App ein leeres Präfix und das Suffix `_verkleinert` eingestellt. Eine Empfänger-App mit eigener UID öffnete alle sieben JPGs und prüfte den vollständigen Anzeigenamen jedes Anhangs anhand des jeweiligen Originalnamens und der Auswahlreihenfolge.
- Auf Android 17 wurde ein HEIC mit Präfix `QA_` und Suffix `_klein` manuell als JPG gespeichert und geteilt. Der Empfänger bestätigte den erwarteten Namen über `OpenableColumns.DISPLAY_NAME` und den letzten URI-Pfadbestandteil. Die gespeicherte Datei und der Anhang hatten dieselbe SHA-256-Prüfsumme.
- Je 18 Instrumentierungstests bestanden auf beiden ARM64-Emulatoren. Die Tests prüfen auch die Übernahme alter Profilpräfixe, das spätere Leeren des Feldes, zweimaliges Speichern mit gleichem Namen sowie die getrennte Lebensdauer gleichnamiger Exporte. Acht JVM-Tests bestanden, darunter die Namensbildung mit beiden, einzelnen oder leeren Zusätzen, langen Unicode-Namen und der Nummerierung im Stapel.

Geprüft mit `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug`. Der Systemtest ist mit `tools/emulator_smoke.py`, `--probe --automatic --batch 7 --affixes '' _verkleinert` und einer synthetischen JPG-Datei wiederholbar. Für den HEIC-Einzeltest `--probe --affixes QA_ _klein` verwenden.

### Version 1.3.2

- Auf Android 14 und 17 las ein unabhängiger EXIF-Reader die in MediaStore gespeicherten JPGs beider Encoder. Koordinaten, Höhe, Aufnahmezeit mit Zeitzone und Millisekunden, Modell, Hersteller, ISO, Blende, Belichtungszeit und Kleinbildbrennweite entsprachen den synthetischen Quellwerten. Auch die von Android für die Galerie indizierte Aufnahmezeit entsprach dem ursprünglichen Zeitpunkt.
- Die Tests prüfen die aufrechte Orientierung, fertige Maße mit Beschriftungsleiste, fehlende Quellfelder, die abschaltbare Übernahme, bestehende Profile und eine Zielgröße knapp unterhalb der Dateigröße bei Qualität 100.
- Eine separate Empfänger-App prüfte über das Android-Teilen-Menü jeden Anhang auf die Koordinaten der jeweiligen Quelle. Sie prüfte auch unterschiedliche Aufnahmezeiten und Kameramodelle im selben Stapel. Das erste Testfoto enthielt nur GPS. Der Test deckte manuelles Speichern und Teilen unter Android 17 sowie automatisches Weiterteilen auf Android 14 ab. Beim manuellen Speichern war die Datei bytegleich mit dem ersten Anhang.
- Acht JVM-Tests, je 19 Instrumentierungstests und der Release-Build bestanden. Lint meldete keine Fehler. Signatur und 16-KiB-Ausrichtung der APK wurden geprüft.

Build und Tests liefen mit `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug`. Für den Systemtest die Berechtigung für Foto-GPS im Testgerät gewähren und `tools/emulator_smoke.py` mit `label-gps.jpg --probe --capture-exif --multi` oder `label-gps.jpg --probe --capture-exif --automatic --batch 7` ausführen.

### Version 1.4.0

- Auf ARM64 mit Android 14 und 17 bestanden je 21 Instrumentierungstests. Die neuen Tests kodieren eine synthetische Aufnahme als JPEG XL und AVIF, öffnen sie als Eingabe und speichern sie mit Schärfung wieder als JPG. Die Tests prüfen Qualität und Zielgröße, Abschalten und Übernahme von EXIF, Kamera, GPS, Aufnahmezeit, Profilpersistenz, Vergleichsausschnitt, Dateinamen, ClipData und Provider-MIME. JPEG XL bei Q100 war pixelgleich mit den gerenderten Ausgangspixeln. Der native AVIF-Ersatzdecoder wurde zusätzlich zum Systemdecoder geprüft.
- Die signierte App verarbeitete mehrere Galerie-Freigaben über das Android-Teilen-Menü. Auf Android 17 kamen jeweils zwei JPEG-XL- bzw. AVIF-Dateien beim Empfänger an. Auf Android 14 wurden für jedes Format drei Dateien automatisch weitergeteilt. Eine Test-App mit eigener UID öffnete alle Anhänge über die temporären Leserechte. ExifTool prüfte an diesen empfangenen Bytes Format, Bildmaße, Koordinaten und die zum jeweiligen Original gehörende Aufnahmezeit. Ein parallel gespeichertes Ergebnis war bytegleich mit dem ersten manuell geteilten Anhang.
- Auf Android 14 verweigert die Bildersammlung den JXL-MIME-Typ. Der Export wird unter `Download/PicZipTo` als `.jxl` mit denselben Bytes gespeichert. Der ältere Medienindex führt ihn als `application/octet-stream`. Auf Android 17 akzeptierte die Bildersammlung `image/jxl`. Direkt über PicZipTo geteilte Anhänge erhalten auf beiden Systemen den passenden Bild-MIME-Typ.
- Acht JVM-Tests bestanden. Der lokale Build mit `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug` war erfolgreich, Lint meldete keine Fehler. Release-Signatur und 16-KiB-Ausrichtung wurden geprüft.

Die Systemprüfung für Version 1.4.0 verwendet das Skript aus diesem Release mit `label-gps.jpg --format 'JPEG XL' --probe --capture-exif --exiftool /pfad/zu/exiftool --multi`. Für den Automatiklauf `--format AVIF --automatic --batch 3` anstelle von Format und `--multi` angeben. Die Test-App benötigt auf dem Testgerät Freigabe für Foto-GPS.

### Version 1.4.1

- Die signierte APK ist 9.456.729 Byte groß (1.4.0: 14.695.441 Byte). Der Linkbefehl für `libpiczipto_jxl.so` und die Dateien im APK-Archiv wurden auf die Entfernung von libavif und libaom geprüft. Die neue JXL-Bibliothek enthält libjxl, JXL-Threads und deren Abhängigkeiten. Signatur und 16-KiB-Ausrichtung wurden verifiziert.
- Auf dem Android-14-Emulator wurde in Version 1.4.0 das aktive Profil auf AVIF eingestellt. Nach `adb install -r` war in der signierten Version 1.4.1 JPEG XL ausgewählt. Das Formatmenü bot JPG und JPEG XL. Der Migrationstest prüfte außerdem das Aufräumen gespeicherter Profile und die Übernahme von Qualität, Bildkante, EXIF, GPS-Stempel und Namenssuffix.
- Je 22 Instrumentierungstests auf Android 14 und 17 sowie acht JVM-Tests bestanden. Geprüft wurden beide Share-Aktionen mit expliziten unterstützten MIME-Typen und `image/*` für gemischte Auswahlen. Eine explizite Freigabe mit `image/avif` wurde beim Intent-Abgleich ausgeschlossen. Ein direkt zugestelltes synthetisches AVIF wurde in der Release-App auf Android 17 abgewiesen.
- Auf Android 14 wurden drei JPEG-XL-Fotos automatisch geteilt, auf Android 17 zwei JPEG-XL-Fotos manuell. Eine separate Empfänger-App öffnete alle Anhänge. ExifTool bestätigte an den empfangenen Bytes Bildtyp, Aufnahmedaten und die Koordinaten der jeweiligen Quelle.

Build mit `tools/build-formats.sh arm64-v8a` und `./gradlew --offline assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest lintDebug`. Lint meldete keine Fehler. Für die Sharesheet-Prüfung `tools/emulator_smoke.py` mit `label-gps.jpg --format 'JPEG XL' --probe --capture-exif --exiftool /pfad/zu/exiftool` sowie `--multi` oder `--automatic --batch 3` verwenden.

### Öffentliche Anleitung zu Version 1.4.1

Die vier Einstellungsreiter und der Side-by-Side-Vergleich stammen aus der signierten Release-App auf dem ARM64-Emulator mit Android 17. Beim Vergleich der Schalung zeigt die App links das Original und rechts den JPEG-XL-Export bei 100 %. Die beiden JPG-Beispiele wurden über **Speichern** aus PicZipTo exportiert. Das Bedienfeld zeigt ein PNG-Signet mit Text im Foto, die Bewehrung eine zusätzliche schwarze Leiste. [Bebilderte Anleitung](../README.md#einstellungen)

### Version 1.5.0

- Auf Android 14 und 17 bestand die Prüfung der Stapel-Ersetzung mit synthetischen JPGs. Bei einer ungültigen Quelle blieb der Stapel erhalten. Nach einem erzwungenen Schreibfehler bei Datei zwei stellte PicZipTo die Bytes beider Originale wieder her. Bei Erfolg entsprach jedes Original der vorgesehenen Ausgabe.
- Im Android-17-Editor wurden die vier Aktionen, das Abbrechen der blinkenden Warnung und die Android-Schreibfreigabe für ein fremdes Testfoto bedient. Sowohl der persistente Standardordner als auch ein einmalig ausgewählter Ordner erhielten die gewünschten JPGs. Über den vierten Button öffnete eine zweite App drei JPEG-XL-Anhänge in Auswahlreihenfolge.
- Auf Android 17 schrieb der Android-Dateidialog die JSON-Sicherung in den gewählten Ordner. Die gelesene Datei enthielt fünf Profile, ein PNG-Logo und die aktuellen Schalter sowie den Zielordner. Die Instrumentierung prüfte zusätzlich das Logo bytegenau.
- Die signierte Version meldete bei der manuellen Suche den aktuellen Stand. Ein Android-14-Prüfbuild mit älterer Versionsangabe startete den Browser nach dem wöchentlichen Abgleich mit dem echten GitHub-Endpunkt. Ein erneuter Kaltstart innerhalb der Woche übersprang die Anfrage, die manuelle Suche öffnete den Browser wieder.

Gerätetests mit `./gradlew connectedDebugAndroidTest`. Der manuelle Stapelversand ist im Testemulator mit `tools/emulator_smoke.py`, synthetischem JPG und `--format 'JPEG XL' --probe --batch 3 --export-menu` wiederholbar.

### Version 1.6.0

- Auf Android 17 wurde der Sonderzugriff im Android-Systemdialog einmal abgelehnt, anschließend erteilt und später entzogen. Der Export-Reiter zeigte die jeweiligen Zustände an. Nach dem Entzug meldete auch der als Ziel gespeicherte Geräteordner fehlendes Schreibrecht.
- In der signierten App ließ sich die Wurzel des gemeinsamen Gerätespeichers als Standardordner auswählen. Zwei Exporte derselben drei JPGs ergaben sechs vollständige Dateien. Die Prüfsummen beider Stapel stimmten paarweise überein. Ein einmalig ausgewählter Unterordner erhielt ebenfalls alle drei Bilder. Nach dem Neustart landete ein Einzelbild wieder im zuvor festgelegten Hauptverzeichnis.
- In der Downloads-Sammlung wurden JPG und JPEG XL ohne Sonderzugriff mit den erwarteten Bytes gespeichert. Die Tests prüfen außerdem Namenskollisionen, Fehler beim Kopieren sowie die Übernahme vorhandener Ordnerfreigaben und die Sicherung des gewählten Pfads in der JSON-Datei.
- Je 28 Instrumentierungstests bestanden auf ARM64-Emulatoren mit Android 14 und 17. Acht JVM-Tests, Release-Build und Lint bestanden. `apksigner verify` bestätigte das Release-Zertifikat, `zipalign -c -P 16 4` die Ausrichtung der APK.

### Version 1.6.1

- Mit beiden Exportschaltern aktiv erschien das Vier-Aktionen-Popup nach der automatischen Verarbeitung. Android 17 übergab drei JPGs, Android 14 ein JPEG XL über **Teilen** an eine separate Empfänger-App. Auf beiden Emulatoren ließ sich die Überschreibwarnung abbrechen und anschließend im Popup weiterarbeiten.
- Ein Instrumentierungstest änderte eines von zwei Originalen nach der Verarbeitung. Der Überschreibversuch wurde vor dem ersten Schreibzugriff abgewiesen. Nach Wiederherstellung der Quelle konnte derselbe Stapel beide Originale ersetzen. Ein weiterer Durchlauf übergab beide vorbereiteten Dateien auch nach Entfernen der Eingaben.
- Je 29 Instrumentierungstests auf Android 14 und 17 sowie acht JVM-Tests bestanden. Der signierte Build besteht die Prüfung mit `apksigner` und `zipalign`. Der Freigabeablauf ist mit `tools/emulator_smoke.py` und den Optionen `--probe --automatic --export-menu --batch 3` wiederholbar.

### Version 1.6.2

- Im manuellen Exportmenü auf dem Android-17-Emulator hatten die vier Schaltflächen bei Standardschrift dieselben gemessenen Abmessungen (714 × 126 Pixel). Der Ordnerpfad stand zwischen der dritten und vierten Aktion. Zielauswahl und Überschreibwarnung ließen sich öffnen und abbrechen. [Screenshot](anleitung/exportaktionen.png)
- Im Querformat mit 200 % Systemschrift ließ sich das Popup bis zur letzten Aktion scrollen und über „Teilen“ die Android-App-Auswahl öffnen. Auf Android 14 öffnete eine separate Empfänger-App drei JPEG-XL-Anhänge aus dem automatischen Exportmenü.
- `./gradlew --offline assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lintDebug connectedDebugAndroidTest` bestand mit acht JVM-Tests und je 29 Instrumentierungstests auf Android 14 und 17. Die signierte APK bestand die Prüfung mit `apksigner` und `zipalign`.

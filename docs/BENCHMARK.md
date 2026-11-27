# JPEG-Vergleich

Die synthetische Prüftafel enthält feine Schrift, Farbstreifen und verrauschte Flächen. Die identische Testdatei liegt unter `app/src/androidTest/assets/label.jpg` und lässt sich mit `tools/Fixture.java` neu erzeugen. Die Quelle misst 3200 × 2400 Pixel und 573.393 Byte. Beide Encoder erhielten dieselben orientierten SDR/sRGB-Pixel mit 1600 × 1200 Pixeln ohne Stempel.

Je Konfiguration lief ein Aufwärmdurchgang, gefolgt von drei Messungen. Zeiten sind Mediane für das Encoding in eine Datei auf dem Emulator. Import, Rendern und Vorschau sind in dieser Messung ausgeklammert. Beide Emulatoren nutzen ARM64. Aus den Emulatorzeiten lässt sich die Geschwindigkeit eines bestimmten Telefons nicht ableiten. Geräteakku und thermische Last wurden nicht erfasst.

| Encoder | Einstellung | JPG in Byte | Android 14 | Android 17 |
| --- | ---: | ---: | ---: | ---: |
| Android-JPEG | 78 | 132.742 | 5 ms | 5 ms |
| Jpegli | 78 | 132.722 | 6 ms | 6 ms |
| Android-JPEG | 85 | 164.200 | 5 ms | 5 ms |
| Jpegli | 85 | 162.764 | 6 ms | 6 ms |
| Android-JPEG | 88 | 188.884 | 5 ms | 6 ms |
| Jpegli | 88 | 187.674 | 6 ms | 7 ms |

Die beiden Einstellungen Q85 hielten im gleichen 510 × 94-Pixel-Ausschnitt die Beschriftung „Klemme X0“, die Ziffernfolge und die Umlaute lesbar. Der Unterschied in der Dateigröße betrug hier 1.436 Byte. Gegenprüfung über macOS ImageIO mit `sips` und über Android BitmapFactory. Die signierte Release-APK mit ARM64-Jpegli benötigt gegenüber der System-JPEG-Vergleichs-APK rund 240 KiB zusätzlich.

**Android-JPEG, Q85**

![Detail der synthetischen Prüftafel mit Android-JPEG](qa/detail-Android-JPEG.png)

**Jpegli, Q85**

![Dasselbe Detail mit Jpegli](qa/detail-Jpegli.png)

Rohmessungen: [API 34](qa/benchmark-api34.csv) und [API 37](qa/benchmark-api37.csv). Der Instrumentationstest `PipelineTest.compareEncoders` schreibt die Messreihe in das interne Testverzeichnis `files/qa-bench`.

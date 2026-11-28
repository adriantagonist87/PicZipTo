# Jpegli unter Android

Die Release-APK enthält `lib/arm64-v8a/libpiczipto_encoder.so`. Die JNI-Brücke bindet die statischen Upstream-Bibliotheken unter eigenem Namen ein. Auf anderen ABIs lädt die App den Systemencoder. Die ARM64-Datei im Repository ist 229.960 Byte groß. SHA-256: `2047a782aa0644e895d0c998fb48fb08090860fa4ca338cc091c30e61637b5b3`.

## Reproduzierbarer Build aus Quellcode

Benötigt werden Git, CMake 3.22.1, Ninja und Android NDK 30.0.16248370. Der reguläre App-Build verwendet das eingecheckte Ergebnis. Für einen Neubau auf Linux oder macOS:

```sh
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/30.0.16248370"
export CMAKE="$ANDROID_HOME/cmake/3.22.1/bin/cmake"
export NINJA="$ANDROID_HOME/cmake/3.22.1/bin/ninja"
tools/build-native.sh arm64-v8a
./gradlew assembleDebug connectedDebugAndroidTest
```

Das Skript baut für Android API 29 mit Clang, statischer C++-Laufzeit und dem Release-Ziel `piczipto_encoder`. Nur der erforderliche JNI-Einstiegspunkt wird exportiert. Für Vergleichsmessungen lässt sich mit `./gradlew assembleRelease -PsystemJpegOnly=true` eine APK ohne Jpegli herstellen. Vor dem produktiven Paketbau erneut `./gradlew assembleRelease` ohne diese Eigenschaft ausführen.

| Komponente | Gepinnte Revision | Verwendung |
| --- | --- | --- |
| [google/jpegli](https://github.com/google/jpegli/tree/c7d342c25d3587ac0110c915989ad94f414b6c8d) | `c7d342c25d3587ac0110c915989ad94f414b6c8d` | Standard-JPEG-Encoder, BSD-3-Clause |
| [google/highway](https://github.com/google/highway/tree/271a9a0ed9de1232d9117f1572c3fe28f8542ec1) | `271a9a0ed9de1232d9117f1572c3fe28f8542ec1` | SIMD, Lizenztext mit Einzelausnahmen im Paket |
| [libjpeg-turbo](https://github.com/libjpeg-turbo/libjpeg-turbo/tree/8ecba3647edb6dd940463fedf38ca33a8e2a73d1) | `8ecba3647edb6dd940463fedf38ca33a8e2a73d1` | Kompatibilitätsheader |
| [google/skcms](https://github.com/google/skcms/tree/96d9171c94b937a1b5f0293de7309ac16311b722) | `96d9171c94b937a1b5f0293de7309ac16311b722` | Vom Upstream-CMake zur Konfiguration verwendet |

## Pixel und Qualitätsparameter

Der Renderer liefert orientierte SDR/sRGB-Pixel. Der JNI-Einstieg erwartet RGBA_8888, respektiert den Zeilenabstand des Android-Bitmaps und kopiert jeweils eine RGB-Zeile zum Encoder. Java bleibt Eigentümer des Bitmaps und des Dateideskriptors. Die Brücke schließt ihr Duplikat und gibt Pixel-Lock, Zeilenpuffer und Encoderzustand auf dem Erfolgs- und Fehlerpfad frei. Eine temporäre Datei wird erst nach erfolgreicher Encodierung als Kandidat übernommen. Abbruch wird vor und nach jedem nativen Encode berücksichtigt.

Die Jpegli-Einstellung wird an `jpegli_set_quality` übergeben. Bei der gepinnten Revision entsprechen Q78, Q85 und Q88 den Jpegli-Distanzen 2,08, 1,45 und 1,18. Android-JPEG hat eine eigene Qualitätsskala. Die Werte der Voreinstellungen wurden an der synthetischen Prüftafel verglichen. [Messwerte und Detailausschnitte](BENCHMARK.md)

## Lizenzhinweise

This software is based in part on the work of the Independent JPEG Group. Die Lizenztexte, Patenthinweise und NDK-Notices werden in `assets/licenses/` in der APK mitgeliefert. AndroidX, Compose, Kotlin und kotlinx.coroutines werden unter Apache 2.0 verwendet. JUnit und AndroidX Test werden für die Entwicklung genutzt. Die beiden gelieferten Markenbilder sind projektgebundene Originale. [Mitgelieferte Hinweise](../app/src/main/assets/licenses/)

## JPEG XL und AVIF

`tools/build-formats.sh arm64-v8a` baut mit derselben NDK-, CMake- und Ninja-Konfiguration die zweite Bibliothek `libpiczipto_formats.so`. Das Skript prüft die Git-Revisionen und verwendet die zu libjxl gehörenden Submodule für Highway, Brotli und skcms. Die Builddatei schaltet Tools und Beispiele ab und bindet die Codecs und die C++-Laufzeit statisch ein. Die Release-APK enthält die Lizenz- und Patenttexte beider Codecs und ihrer mitgelieferten Bibliotheken.

| Komponente | Release | Revision |
| --- | --- | --- |
| [libjxl](https://github.com/libjxl/libjxl/releases/tag/v0.13.0) | 0.13.0 | `5a7da83447212fe4900fc29ce97430b881caa67e` |
| [libavif](https://github.com/AOMediaCodec/libavif/releases/tag/v1.4.2) | 1.4.2 | `c5240fc79fe5c2407e10afd35f5505ef6333ea49` |
| [libaom](https://aomedia.googlesource.com/aom/+/refs/tags/v3.14.1) | 3.14.1 | `03087864cf4bea6abb0d28f95cf7843511413d8f` |

Beide Encoder verwenden maximal zwei Worker pro Bild. Der Stapel verarbeitet Bilder nacheinander. JPEG XL nutzt das sRGB-Zielprofil des Decoders und die Orientierung des Codestreams. Für AVIF wird der Systemdecoder bevorzugt. Ohne passenden Systemdecoder kann die mitgelieferte Bibliothek gewöhnliche sRGB-Einzelbilder wie die eigenen Exporte öffnen. Der native Pfad prüft die Abmessungen vor der Bitmap-Allokation.

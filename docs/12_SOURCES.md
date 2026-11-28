# PicZipTo: technische Referenzen und Verifikationspflichten

Diese Links sind Entwicklungsreferenzen, keine festen Versionszusagen. Codex muss vor Implementation die zur konkreten stabilen Toolchain passenden APIs und aktuellen Lizenztexte überprüfen. Stand der Zusammenstellung: November 2026.

## Android

- Android Studio: https://developer.android.com/studio
- Kotlin/Compose: https://developer.android.com/develop/ui/compose
- Receive shared data: https://developer.android.com/training/sharing/receive
- Send files via Sharesheet: https://developer.android.com/develop/ui/compose/sharing/send
- Secure file sharing: https://developer.android.com/training/secure-file-sharing
- FileProvider: https://developer.android.com/reference/androidx/core/content/FileProvider
- Android intent API: https://developer.android.com/reference/android/content/Intent
- ImageDecoder: https://developer.android.com/reference/android/graphics/ImageDecoder
- Efficient Bitmap loading: https://developer.android.com/topic/performance/graphics/load-bitmap
- AndroidX ExifInterface 1.4.2 liest die Aufnahmefelder und schreibt rationale Kamerawerte wie die Belichtungszeit in das Ausgabe-JPG. [AndroidX-Versionshinweise](https://developer.android.com/jetpack/androidx/releases/exifinterface)
- Photo Picker: https://developer.android.com/training/data-storage/shared/photopicker
- MediaStore: https://developer.android.com/training/data-storage/shared/media
- Ultra HDR: https://developer.android.com/media/platform/hdr-image-format

## Moderne Kompression

- Jpegli, Quellcode und API: https://github.com/google/jpegli
- Jpegli-Buildhinweise: https://github.com/google/jpegli/blob/main/BUILDING.md

Für M3 vor dem Einbau konkret prüfen:

- Offizielle Bibliotheksversion/Commit und eventuelle veränderte Buildbefehle.
- ARM64/Android NDK-CMake-Kompilierung, benötigte Drittbibliotheken und Buildgrößen.
- Lizenztexte und Weiterverteilung der kompilierten Native-Bibliotheken.
- JPEG-Ausgabeformat und Verwendbarkeit durch normale Decoder.
- Quality-Mapping vs. Android-System-JPEG und Benchmarkmethodik.

Die Tatsache, dass Jpegli libjpeg-kompatible APIs anbietet, ist **kein** Beweis für einen ohne Anpassungen funktionierenden Android-ARM64-Build. Dieser muss im Meilenstein M3 praktisch nachgewiesen werden.

## Validierungsprinzip

Keine Abhängigkeit allein auf Grundlage von Blogbeiträgen auswählen. Aktuelle offizielle Release-Notes, APIs, Lizenztexte und Testmöglichkeit auf echtem Smartphone priorisieren.

Die Implementierung der zusätzlichen Formate verwendet die Encoder- und Decoder-APIs von [libjxl](https://github.com/libjxl/libjxl/tree/v0.13.0/lib/include/jxl) und [libavif](https://github.com/AOMediaCodec/libavif/blob/v1.4.2/include/avif/avif.h). Versionen und Buildschritte stehen im [Native-Build](NATIVE_BUILD.md#jpeg-xl-und-avif).

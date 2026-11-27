# PicZipTo: technische Architektur und Datenmodelle

## Stack und Projektaufbau

- Kotlin als Programmiersprache, Jetpack Compose + Material 3 für UI.
- Android Gradle Plugin, Gradle Wrapper, Kotlin DSL und versionierte Dependencies im Gradle Version Catalog oder vergleichbar dokumentiert.
- AndroidX `ExifInterface`, `ContentResolver`, `ImageDecoder`, `MediaStore`, `FileProvider`, Coroutines/Flow, DataStore für persistente Einstellungen.
- Start mit `minSdk 29`, Änderungen nur begründet und getestet.
- Keine Flutter- oder Rust-Anbindung, keine NDK-Abhängigkeit, bis das Jpegli-Meilenstein ausdrücklich beginnt.
- `targetSdk`/`compileSdk` für die tatsächlich vorhandene stabile Toolchain bestimmen, Versionen im README festhalten.

Codex darf anfangs ein einzelnes `:app`-Modul wählen. Klare Package-Grenzen sind wichtiger als viele leere Gradle-Module.

## Empfohlene Struktur nach erster Einrichtung

```text
PicZipTo-Android/
├── app/
│   ├── src/main/java/dev/piczipto/android/
│   │   ├── MainActivity.kt
│   │   ├── importphoto/             # Share Intent, URI, Picker
│   │   ├── metadata/                # EXIF, GPS, Aufnahmezeit
│   │   ├── processing/              # Pipeline und Renderer
│   │   ├── processing/codec/        # Encoder-Abstraktion
│   │   ├── profile/                 # Einstellungen, Profile
│   │   ├── exportphoto/             # MediaStore, FileProvider
│   │   └── ui/                      # Compose Screens und State
│   ├── src/main/res/
│   ├── src/test/
│   └── src/androidTest/
├── assets/branding/               # Nicht verändern!
├── docs/
├── prompts/
├── AGENTS.md
├── CODEX_START_PROMPT.md
├── README.md
├── settings.gradle.kts
└── gradlew
```

Technische Android-Paketnamen dürfen an Reservierungen und Sprache angepasst werden, sofern Verantwortlichkeiten und Dokumentation erhalten bleiben.

## Schichten und Grenzen

1. `ImportAdapter`: nimmt `ACTION_SEND`, Picker oder spätere Multi-URI entgegen; liefert eine lesbare Quelle, nicht blind einen Pfad.
2. `MetadataReader`: liest EXIF aus Quelle vor Bearbeitung und normalisiert fehlende Werte.
3. `DecodeService`: ermittelt Bildgröße und Farbraum, dekodiert speicherbewusst und behandelt Gerätefähigkeit/HEIC.
4. `ProcessingPipeline`: berechnet Zielgröße, orientiert, skaliert, rendert Stempel/Rahmen, übergibt Pixel an Encoder.
5. `ImageEncoder`: gekapseltes Interface für Android-JPEG und später Jpegli.
6. `ResultStore`: erzeugt neue Ausgabedatei, verwaltet temporäres Sharing und MediaStore.
7. `ProfileRepository`: hält Profile per DataStore oder stabil versionierter lokaler Speicherung.
8. `Compose UI`: zeigt Zustände, Fehler, Einstellungen und Vorschau; enthält keine eigenständige Bildlogik.

## Zentrale Datenobjekte

Vorgeschlagene Modelle, Kotlin-Strukturen oder äquivalente `data class`:

```kotlin
data class PhotoMetadata(
    val sourceDisplayName: String?,
    val sourceSizeBytes: Long?,
    val widthPx: Int,
    val heightPx: Int,
    val orientation: Int?,
    val capturedLocalDateTime: String?,
    val capturedOffset: String?,
    val latitude: Double?,
    val longitude: Double?,
    val cameraMake: String?,
    val cameraModel: String?,
    val colorSpaceDescription: String?
)

enum class CompressionMode { MANUAL_QUALITY, TARGET_BYTES }
enum class EncoderChoice { ANDROID_JPEG, JPEGLI }
enum class StampPlacement { NONE, ON_IMAGE, BOTTOM_FRAME }

data class ProcessingProfile(
    val schemaVersion: Int,
    val name: String,
    val maxEdgePx: Int?, // null = Originalabmessung
    val compressionMode: CompressionMode,
    val jpegQuality: Int,
    val targetBytes: Long?,
    val encoderChoice: EncoderChoice,
    val stampPlacement: StampPlacement,
    val showDate: Boolean,
    val showTime: Boolean,
    val showGps: Boolean,
    val customText: String,
    val logoUri: String?,
    val frameColorArgb: Long,
    val textColorArgb: Long
)
```

Typen und Felder dürfen bei konkreter Umsetzung erweitert werden. Die Daten müssen validiert, migrationsfähig und ohne invasive UI-Refactorings erweiterbar sein. Vermeide rohe, globale Singleton-Listen.

## Encoder-Vertrag

`encode(bitmap/pixelSource, qualityOrEffort, colorProfile, output): EncodeResult` mit eindeutigem `encoderId`, Version, realer Ausgabedatei und gemessener Dauer. Kein stiller Wechsel des Encoders, ohne das im Ergebnis zu kennzeichnen. Unterstützung/Fähigkeiten vor Auswahl prüfen. Bei Jpegli ist der Qualitätsparameter nicht ohne Kalibrierung dem Android-Wert 1:1 gleichzusetzen.

## Nebenläufigkeit und Caching

- Metadaten lesen und Encodierung in `Dispatchers.IO` oder geeignetem begrenzten Worker; CPU-intensive Verarbeitung mit begrenzter Parallelität.
- Job-Abbruch berücksichtigen; bei Profilwechsel laufende Preview-Jobs abbrechen und nur das neueste Ergebnis anzeigen.
- Unterschied zwischen kleiner UI-Vorschau und tatsächlich exportierter Datei klar halten; zur finalen Vorschau nach dem Export gern das echte Ausgabebild laden.
- Vorhandene temporäre Kopien nur so lange vorhalten, wie für Berechtigung und Teilen benötigt.
- Bei sehr großen Bildern Downsampling vor Vollauflösungs-Bitmap, OOM vermeiden.

## Dokumentation und Versionsdisziplin

Gradle-/Kotlin-/NDK-Versionen, Drittbibliotheken, Buildvarianten und Teststatus explizit dokumentieren. Neue Native-Bibliotheken nur aufnehmen, wenn der konkrete Meilenstein den Integrationsnutzen belegt. Keine ungetesteten Encoder-Optionen in der UI freischalten.

package dev.piczipto.android.metadata

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

fun readMetadata(file: File, name: String): PhotoMetadata {
    val exif = try { ExifInterface(file) } catch (_: java.io.IOException) { return PhotoMetadata(name) }
    val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.trim()
    val format = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
    val date = raw?.let { runCatching { LocalDateTime.parse(it, format) }.getOrNull() }
    val coords = exif.latLong?.takeIf { it[0] in -90.0..90.0 && it[1] in -180.0..180.0 }
    return PhotoMetadata(name, date, coords?.get(0), coords?.get(1),
        exif.getAttribute(ExifInterface.TAG_MAKE).orEmpty(), exif.getAttribute(ExifInterface.TAG_MODEL).orEmpty(),
        exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL),
        exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL),
        exif.captureAttributes(coords != null))
}

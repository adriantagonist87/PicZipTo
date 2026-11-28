package dev.piczipto.android.metadata

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class PhotoMetadata(
    val filename: String = "", val captured: LocalDateTime? = null,
    val latitude: Double? = null, val longitude: Double? = null,
    val make: String = "", val model: String = "", val offset: String? = null,
    val orientation: Int = 1, val captureExif: Map<String, String> = emptyMap(),
) {
    val date: String get() = captured?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: ""
    val time: String get() = captured?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: ""
    private fun coordinate(value: Double?, positive: String, negative: String): String =
        value?.let { String.format(Locale.ROOT, "%.5f° %s", abs(it), if (it < 0) negative else positive) }.orEmpty()
    val lat get() = coordinate(latitude, "N", "S")
    val lon get() = coordinate(longitude, "E", "W")
    val gps get() = if (lat.isEmpty() || lon.isEmpty()) "" else "$lat, $lon"
}

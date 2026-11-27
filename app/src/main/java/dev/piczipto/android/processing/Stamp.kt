package dev.piczipto.android.processing

import dev.piczipto.android.metadata.PhotoMetadata
import dev.piczipto.android.profile.Profile

private val token = Regex("\\{(date|time|datetime|gps|latitude|longitude|filename|cameraMake|cameraModel|text)\\}")
fun stampText(p: Profile, m: PhotoMetadata): String {
    val date = m.date.takeIf { p.date }.orEmpty()
    val time = m.time.takeIf { p.time }.orEmpty()
    val values = mapOf("date" to date, "time" to time, "datetime" to listOf(date, time).filter { it.isNotBlank() }.joinToString(" "),
        "gps" to m.gps.takeIf { p.gps }, "latitude" to m.lat.takeIf { p.gps }, "longitude" to m.lon.takeIf { p.gps },
        "filename" to m.filename, "cameraMake" to m.make, "cameraModel" to m.model, "text" to p.text)
    return token.replace(p.template) { values[it.groupValues[1]].orEmpty() }.lineSequence().map { it.trimEnd() }
        .filter { it.isNotBlank() }.joinToString("\n").take(3000)
}

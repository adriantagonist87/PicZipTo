package dev.piczipto.android.profile

enum class Placement(val title: String) { OFF("Aus"), OVERLAY("Auf dem Foto"), FRAME("Leiste unter dem Foto") }
enum class Corner(val title: String) { BL("Unten links"), BR("Unten rechts"), TL("Oben links"), TR("Oben rechts") }
data class Profile(
    val name: String = "Schnell", val edge: Int = 2560, val quality: Int = 88,
    val date: Boolean = true, val time: Boolean = true, val gps: Boolean = false,
    val placement: Placement = Placement.OVERLAY, val corner: Corner = Corner.BL,
    val text: String = "", val template: String = "{datetime}\n{gps}\n{text}", val logo: String = "",
    val light: Boolean = false, val opacity: Int = 80, val padding: Int = 2, val font: Int = 3,
    val outputPrefix: String = "", val outputSuffix: String = "",
    val logoSize: Int = 15, val native: Boolean = false, val targetBytes: Long = 0L, val minimum: Int = 60,
    val sharpening: Int = 0, val keepExif: Boolean = true,
    val format: PhotoFormat = PhotoFormat.JPEG, val jxlEffort: Int = 5, val avifSpeed: Int = 6, val avif444: Boolean = false,
) {
    companion object {
        val edges = listOf(1280, 1600, 2048, 2560, 3840, 0)
        val presets = listOf(Profile(), Profile("Ausgewogen", quality = 85, native = true),
            Profile("Maximale Kompression", edge = 2048, quality = 78, native = true), Profile("Benutzerdefiniert"))
    }
}

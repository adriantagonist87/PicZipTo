package dev.piczipto.android.profile

enum class PhotoFormat(val title: String, val extension: String, val mime: String) {
    JPEG("JPG", "jpg", "image/jpeg"),
    JXL("JPEG XL", "jxl", "image/jxl"),
    AVIF("AVIF", "avif", "image/avif");

    companion object {
        fun fromName(name: String): PhotoFormat? = entries.find {
            it.extension.equals(name.substringAfterLast('.', ""), ignoreCase = true)
        }
    }
}

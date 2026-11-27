package dev.piczipto.android.processing.codec

import android.graphics.Bitmap
import java.io.File

interface ImageEncoder {
    val label: String
    fun encode(bitmap: Bitmap, quality: Int, output: File)
}

object AndroidJpeg : ImageEncoder {
    override val label = "Android-JPEG"
    override fun encode(bitmap: Bitmap, quality: Int, output: File) {
        output.outputStream().buffered().use {
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it)) { "JPEG konnte nicht erstellt werden." }
        }
    }
}

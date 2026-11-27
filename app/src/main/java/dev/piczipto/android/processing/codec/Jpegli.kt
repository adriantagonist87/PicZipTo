package dev.piczipto.android.processing.codec

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import java.io.File

@Keep
object Jpegli : ImageEncoder {
    override val label = "Jpegli"
    val available: Boolean by lazy {
        try { System.loadLibrary("piczipto_encoder"); true } catch (_: LinkageError) { false }
    }

    private external fun encodePixels(bitmap: Bitmap, quality: Int, descriptor: Int): Boolean
    override fun encode(bitmap: Bitmap, quality: Int, output: File) {
        val rgba = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else
            requireNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
        try {
            ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_TRUNCATE).use {
                check(encodePixels(rgba, quality, it.fd)) { "Jpegli konnte dieses Bild nicht verarbeiten." }
            }
        } finally { if (rgba !== bitmap) rgba.recycle() }
    }
}

fun selectEncoder(requestNative: Boolean, nativeAvailable: Boolean): ImageEncoder =
    if (requestNative && nativeAvailable) Jpegli else AndroidJpeg

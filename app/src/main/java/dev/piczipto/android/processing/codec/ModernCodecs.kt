package dev.piczipto.android.processing.codec

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import dev.piczipto.android.processing.memoryCheck
import dev.piczipto.android.profile.PhotoFormat
import dev.piczipto.android.profile.Profile
import java.io.File

@Keep
internal object ModernCodecs {
    val available by lazy {
        try { System.loadLibrary("piczipto_formats"); true } catch (_: LinkageError) { false }
    }

    private external fun encodeNative(bitmap: Bitmap, fd: Int, jxl: Boolean, quality: Int, effort: Int,
                                      fullChroma: Boolean, tiff: ByteArray?): Boolean
    private external fun readNative(fd: Int, jxl: Boolean, bitmap: Bitmap?, metadata: Array<ByteArray?>?): Long

    fun encode(bitmap: Bitmap, file: File, profile: Profile, quality: Int, tiff: ByteArray?) {
        check(available) { "Dieser Bildencoder ist auf dem Gerät nicht verfügbar." }
        val jxl = profile.format == PhotoFormat.JXL
        val mode = ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE or ParcelFileDescriptor.MODE_WRITE_ONLY
        val rgba = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else requireNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
        try {
            ParcelFileDescriptor.open(file, mode).use { descriptor ->
                val effort = if (jxl) profile.jxlEffort else profile.avifSpeed
                check(encodeNative(rgba, descriptor.fd, jxl, quality, effort, profile.avif444, tiff)) {
                    "${profile.format.title} konnte nicht kodiert werden."
                }
            }
        } finally { if (rgba !== bitmap) rgba.recycle() }
    }

    fun decode(file: File, format: PhotoFormat, metadata: Array<ByteArray?>? = null): Bitmap {
        check(available) { "Dieser Bilddecoder ist auf dem Gerät nicht verfügbar." }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            val jxl = format == PhotoFormat.JXL
            val dims = readNative(fd.fd, jxl, null, null)
            require(dims > 0) { "Dieses Bild ist beschädigt oder kein unterstütztes Einzelbild." }
            val w = (dims ushr 32).toInt()
            val h = dims.toInt()
            memoryCheck(w, h)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                check(readNative(fd.fd, jxl, bitmap, metadata) == dims) { "Diese ${format.title}-Variante kann nicht dekodiert werden." }
                bitmap.setHasAlpha(false)
                bitmap
            } catch (e: Throwable) { bitmap.recycle(); throw e }
        }
    }

    fun avifExif(file: File): ByteArray? {
        if (!available) return null
        val metadata = arrayOfNulls<ByteArray>(1)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use {
            readNative(it.fd, false, null, metadata)
        }
        return metadata[0]
    }

    fun identify(file: File): PhotoFormat? {
        val header = file.inputStream().use { stream -> ByteArray(256).let { it.copyOf(stream.read(it).coerceAtLeast(0)) } }
        if (header.size >= 2 && header[0] == 0xff.toByte() && header[1] == 0x0a.toByte()) return PhotoFormat.JXL
        if (header.size >= 12 && header.copyOfRange(0, 12).contentEquals(
                byteArrayOf(0, 0, 0, 12, 74, 88, 76, 32, 13, 10, -121, 10))) return PhotoFormat.JXL
        if (header.size < 16 || String(header, 4, 4, Charsets.US_ASCII) != "ftyp") return null
        val size = java.nio.ByteBuffer.wrap(header).int
        for (offset in 8..minOf(header.size, size) - 4 step 4) {
            if (offset != 12 && String(header, offset, 4, Charsets.US_ASCII) in setOf("avif", "avis")) return PhotoFormat.AVIF
        }
        return null
    }
}

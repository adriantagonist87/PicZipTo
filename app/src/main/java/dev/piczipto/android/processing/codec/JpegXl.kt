package dev.piczipto.android.processing.codec

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import dev.piczipto.android.processing.memoryCheck
import java.io.File

@Keep
internal object JpegXl {
    val available by lazy {
        try { System.loadLibrary("piczipto_jxl"); true } catch (_: LinkageError) { false }
    }

    private external fun encodeNative(bitmap: Bitmap, fd: Int, quality: Int, effort: Int, tiff: ByteArray?): Boolean
    private external fun readNative(fd: Int, bitmap: Bitmap?, metadata: Array<ByteArray?>?): Long

    fun encode(bitmap: Bitmap, file: File, quality: Int, effort: Int, tiff: ByteArray?) {
        check(available) { "Dieser Bildencoder ist auf dem Gerät nicht verfügbar." }
        val mode = ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE or ParcelFileDescriptor.MODE_WRITE_ONLY
        val rgba = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else requireNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
        try {
            ParcelFileDescriptor.open(file, mode).use { descriptor ->
                check(encodeNative(rgba, descriptor.fd, quality, effort, tiff)) {
                    "JPEG XL konnte nicht kodiert werden."
                }
            }
        } finally { if (rgba !== bitmap) rgba.recycle() }
    }

    fun decode(file: File, metadata: Array<ByteArray?>? = null): Bitmap {
        check(available) { "Dieser Bilddecoder ist auf dem Gerät nicht verfügbar." }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            val dims = readNative(fd.fd, null, null)
            require(dims > 0) { "Dieses Bild ist beschädigt oder kein unterstütztes Einzelbild." }
            val w = (dims ushr 32).toInt()
            val h = dims.toInt()
            memoryCheck(w, h)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                check(readNative(fd.fd, bitmap, metadata) == dims) { "Diese JPEG-XL-Variante kann nicht dekodiert werden." }
                bitmap.setHasAlpha(false)
                bitmap
            } catch (e: Throwable) { bitmap.recycle(); throw e }
        }
    }

    fun matches(file: File): Boolean {
        val signature = byteArrayOf(0, 0, 0, 12, 74, 88, 76, 32, 13, 10, -121, 10)
        val header = ByteArray(signature.size)
        val count = file.inputStream().use { it.read(header) }
        return (count >= 2 && header[0] == 0xff.toByte() && header[1] == 0x0a.toByte()) ||
            (count == signature.size && header.contentEquals(signature))
    }
}

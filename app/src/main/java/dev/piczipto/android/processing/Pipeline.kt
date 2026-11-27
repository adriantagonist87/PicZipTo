package dev.piczipto.android.processing

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.processing.codec.AndroidJpeg
import dev.piczipto.android.profile.Profile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

data class ResultPhoto(val file: File, val preview: Bitmap, val original: Dimensions, val size: Dimensions,
                       val originalBytes: Long, val millis: Long, val encoder: String, val quality: Int,
                       val targetMet: Boolean = true, val attempts: Int = 1)

fun memoryCheck(width: Int, height: Int) {
    val budget = minOf(192L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 2)
    require(width.toLong() * height <= budget / 12 && width <= 65500 && height <= 65500) {
        "Diese Ausgabe ist zu groß für den Gerätespeicher. Bitte eine kleinere Bildkante wählen."
    }
}

suspend fun process(context: Context, source: SourcePhoto, profile: Profile): ResultPhoto {
    val start = SystemClock.elapsedRealtime()
    var original = Dimensions(1, 1)
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(source.file)) { decoder, info, _ ->
        require(info.mimeType in setOf("image/jpeg", "image/heic", "image/heif")) { "Bitte ein JPG oder unterstütztes HEIC/HEIF wählen." }
        original = Dimensions(info.size.width, info.size.height)
        val fit = original.fit(profile.edge)
        memoryCheck(fit.width, fit.height)
        decoder.setTargetSize(fit.width, fit.height)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        decoder.isMutableRequired = true
    }
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File.createTempFile("PicZipTo-", ".jpg", dir)
    try {
        currentCoroutineContext().ensureActive()
        val line = with(source.metadata) { listOf(date.takeIf { profile.date }, time.takeIf { profile.time },
            gps.takeIf { profile.gps }).filterNot { it.isNullOrBlank() }.joinToString("  ") }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = (bitmap.width / 38f).coerceAtLeast(1f) }
        if (line.isNotEmpty()) {
            val canvas = Canvas(bitmap)
            val pad = paint.textSize * .4f
            paint.color = 0xbb192821.toInt()
            canvas.drawRect(0f, bitmap.height - paint.textSize - 2 * pad, paint.measureText(line) + 2 * pad, bitmap.height.toFloat(), paint)
            paint.color = Color.WHITE
            canvas.drawText(line, pad, bitmap.height - pad, paint)
        }
        val size = Dimensions(bitmap.width, bitmap.height)
        AndroidJpeg.encode(bitmap, profile.quality, file)
        currentCoroutineContext().ensureActive()
        val preview = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val fit = Dimensions(info.size.width, info.size.height).fit(1440)
            decoder.setTargetSize(fit.width, fit.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return ResultPhoto(file, preview, original, size, source.file.length(), SystemClock.elapsedRealtime() - start,
            AndroidJpeg.label, profile.quality)
    } catch (error: Throwable) {
        file.delete()
        throw error
    } finally { bitmap.recycle() }
}

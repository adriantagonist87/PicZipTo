package dev.piczipto.android.processing

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.metadata.captureTiff
import dev.piczipto.android.profile.PhotoFormat
import dev.piczipto.android.metadata.writeCaptureExif
import dev.piczipto.android.processing.codec.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import dev.piczipto.android.profile.Profile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

data class ResultPhoto(val file: File, val preview: Bitmap, val original: Dimensions, val size: Dimensions,
                       val photoSize: Dimensions, val originalBytes: Long, val millis: Long, val encoder: String, val quality: Int,
                       val targetMet: Boolean = true, val attempts: Int = 1, val decodedOutput: Bitmap? = null) {
    val format: PhotoFormat get() = requireNotNull(PhotoFormat.fromName(file.name))
}

fun memoryCheck(width: Int, height: Int) {
    val budget = minOf(192L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 2)
    require(width.toLong() * height <= budget / 12 && width <= 65500 && height <= 65500) {
        "Diese Ausgabe ist zu groß für den Gerätespeicher. Bitte eine kleinere Bildkante wählen."
    }
}

suspend fun process(context: Context, source: SourcePhoto, profile: Profile): ResultPhoto {
    val start = SystemClock.elapsedRealtime()
    val job = currentCoroutineContext()
    val rendered = renderPhoto(context, source, profile, checkActive = job::ensureActive)
    val size = Dimensions(rendered.bitmap.width, rendered.bitmap.height)
    val encoded = encodePhoto(context, rendered.bitmap, profile, exportName(source.metadata.filename, profile), source.metadata.captureExif)
    val file = encoded.file
    try {
        val full = if (profile.format == PhotoFormat.JXL || profile.format == PhotoFormat.AVIF && !ImageDecoder.isMimeTypeSupported(profile.format.mime))
            ModernCodecs.decode(file, profile.format) else null
        val preview = if (full != null) {
            val fit = size.fit(1440)
            Bitmap.createScaledBitmap(full, fit.width, fit.height, true)
        } else ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val fit = Dimensions(info.size.width, info.size.height).fit(1440)
            decoder.setTargetSize(fit.width, fit.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        currentCoroutineContext().ensureActive()
        return ResultPhoto(file, preview, rendered.original, size, rendered.original.fit(profile.edge),
            source.file.length(), SystemClock.elapsedRealtime() - start, encoded.encoder,
            encoded.choice.quality, encoded.choice.targetMet, encoded.choice.attempts, full)
    } catch (error: Throwable) {
        deleteExportFile(file)
        throw error
    }
}

internal suspend fun encodeForShare(context: Context, source: SourcePhoto, profile: Profile, filename: String): File {
    val job = currentCoroutineContext()
    val rendered = renderPhoto(context, source, profile, checkActive = job::ensureActive)
    return encodePhoto(context, rendered.bitmap, profile, filename, source.metadata.captureExif).file
}

private data class Encoded(val file: File, val encoder: String, val choice: QualityResult)

private suspend fun encodePhoto(context: Context, bitmap: Bitmap, profile: Profile, filename: String,
                               captureExif: Map<String, String>): Encoded {
    var output: File? = null
    var scratch: File? = null
    try {
        val file = newExportFile(context, filename).also { output = it }
        val trial = File.createTempFile("trial-", ".tmp", File(context.cacheDir, "scratch").apply { mkdirs() })
            .also { scratch = it }
        currentCoroutineContext().ensureActive()
        val jpeg = profile.format == PhotoFormat.JPEG
        val encoder = if (jpeg) selectEncoder(profile.native, profile.native && Jpegli.available) else null
        val tiff = if (!jpeg && profile.keepExif) captureTiff(trial.parentFile!!, captureExif, bitmap.width, bitmap.height) else null
        val choice = chooseQuality(profile.quality, profile.minimum, profile.targetBytes, { quality ->
            currentCoroutineContext().ensureActive()
            if (encoder != null) {
                encoder.encode(bitmap, quality, trial)
                if (profile.keepExif) writeCaptureExif(trial, captureExif, bitmap.width, bitmap.height)
            } else ModernCodecs.encode(bitmap, trial, profile, quality, tiff)
            currentCoroutineContext().ensureActive()
            trial.length()
        }, { Files.move(trial.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) })
        currentCoroutineContext().ensureActive()
        val label = when (profile.format) {
            PhotoFormat.JPEG -> if (profile.native && encoder === AndroidJpeg) "Android-JPEG (Fallback)" else requireNotNull(encoder).label
            PhotoFormat.JXL -> "JPEG XL · Aufwand ${profile.jxlEffort}"
            PhotoFormat.AVIF -> "AVIF · Tempo ${profile.avifSpeed} · ${if (profile.avif444) "4:4:4" else "4:2:0"}"
        }
        return Encoded(file, label, choice)
    } catch (error: Throwable) {
        output?.let(::deleteExportFile)
        throw error
    } finally { scratch?.delete(); bitmap.recycle() }
}

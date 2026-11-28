package dev.piczipto.android.processing

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.importphoto.SourcePhoto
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
                       val targetMet: Boolean = true, val attempts: Int = 1)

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
    val encoded = encodeJpeg(context, rendered.bitmap, profile, exportName(source.metadata.filename, profile), source.metadata.captureExif)
    val file = encoded.file
    try {
        val preview = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val fit = Dimensions(info.size.width, info.size.height).fit(1440)
            decoder.setTargetSize(fit.width, fit.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        currentCoroutineContext().ensureActive()
        return ResultPhoto(file, preview, rendered.original, size, rendered.original.fit(profile.edge),
            source.file.length(), SystemClock.elapsedRealtime() - start, encoded.encoder,
            encoded.choice.quality, encoded.choice.targetMet, encoded.choice.attempts)
    } catch (error: Throwable) {
        deleteExportFile(file)
        throw error
    }
}

internal suspend fun encodeForShare(context: Context, source: SourcePhoto, profile: Profile, filename: String): File {
    val job = currentCoroutineContext()
    val rendered = renderPhoto(context, source, profile, checkActive = job::ensureActive)
    return encodeJpeg(context, rendered.bitmap, profile, filename, source.metadata.captureExif).file
}

private data class Encoded(val file: File, val encoder: String, val choice: QualityResult)

private suspend fun encodeJpeg(context: Context, bitmap: Bitmap, profile: Profile, filename: String,
                               captureExif: Map<String, String>): Encoded {
    var output: File? = null
    var scratch: File? = null
    try {
        val file = newExportFile(context, filename).also { output = it }
        val trial = File.createTempFile("trial-", ".tmp", File(context.cacheDir, "scratch").apply { mkdirs() })
            .also { scratch = it }
        currentCoroutineContext().ensureActive()
        val encoder = selectEncoder(profile.native, profile.native && Jpegli.available)
        val choice = chooseQuality(profile.quality, profile.minimum, profile.targetBytes, { quality ->
            currentCoroutineContext().ensureActive()
            encoder.encode(bitmap, quality, trial)
            if (profile.keepExif) writeCaptureExif(trial, captureExif, bitmap.width, bitmap.height)
            currentCoroutineContext().ensureActive()
            trial.length()
        }, { Files.move(trial.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) })
        currentCoroutineContext().ensureActive()
        val label = if (profile.native && encoder === AndroidJpeg) "Android-JPEG (Fallback)" else encoder.label
        return Encoded(file, label, choice)
    } catch (error: Throwable) {
        output?.let(::deleteExportFile)
        throw error
    } finally { scratch?.delete(); bitmap.recycle() }
}

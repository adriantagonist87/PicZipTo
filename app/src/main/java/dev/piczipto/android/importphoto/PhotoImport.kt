package dev.piczipto.android.importphoto

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import dev.piczipto.android.processing.codec.ModernCodecs
import dev.piczipto.android.profile.PhotoFormat
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import dev.piczipto.android.metadata.PhotoMetadata
import dev.piczipto.android.metadata.readMetadata
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.InputStream

data class SourcePhoto(
    val file: File, val metadata: PhotoMetadata,
    val inputUri: Uri? = null, val originalChecked: Boolean = false, val decoded: Bitmap? = null,
) {
    val canRequestGps get() = metadata.gps.isEmpty() && !originalChecked && supportsOriginal(inputUri)
}

private fun supportsOriginal(uri: Uri?): Boolean = uri?.scheme == "content" &&
    uri.authority in setOf(MediaStore.AUTHORITY, "com.android.providers.media.documents", "com.android.externalstorage.documents")

private fun openOriginal(context: Context, uri: Uri): InputStream? {
    return try {
        val media = if (uri.authority == MediaStore.AUTHORITY) uri else MediaStore.getMediaUri(context, uri)
        media?.let { context.contentResolver.openInputStream(MediaStore.setRequireOriginal(it)) }
    } catch (_: Exception) {
        // Some providers only honour the exact URI grant or cannot supply an original.
        null
    }
}

suspend fun copyContent(context: Context, uri: Uri, folder: File, limit: Long, preferOriginal: Boolean = false): File {
    require(uri.scheme == "content" && !uri.authority.isNullOrEmpty()) { "Bitte eine Datei mit Lesefreigabe auswählen." }
    require(folder.isDirectory || folder.mkdirs())
    val copy = File.createTempFile("import-", ".data", folder)
    try {
        val input = (if (preferOriginal) openOriginal(context, uri) else null)
            ?: context.contentResolver.openInputStream(uri) ?: error("Die Datei ist nicht lesbar.")
        input.use { source ->
            copy.outputStream().use { dest ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= limit) { "Die Eingabedatei überschreitet das Größenlimit." }
                    dest.write(buffer, 0, count)
                }
                require(total > 0) { "Die Datei ist leer." }
            }
        }
        return copy
    } catch (error: Throwable) {
        copy.delete()
        throw error
    }
}

suspend fun importPhoto(context: Context, uri: Uri): SourcePhoto {
    val original = supportsOriginal(uri) && context.checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED
    val file = copyContent(context, uri, File(context.cacheDir, "sources"), 256L * 1024 * 1024, original)
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0)?.take(255) else null
        }
    }.getOrNull().orEmpty()
    try { return sourceFromFile(file, name, uri, original) }
    catch (e: Throwable) { file.delete(); throw e }
}

internal fun sourceFromFile(file: File, name: String, uri: Uri?, original: Boolean): SourcePhoto {
    val format = ModernCodecs.identify(file)
    if (format == null) return SourcePhoto(file, readMetadata(file, name), uri, original)
    if (format == PhotoFormat.AVIF && ImageDecoder.isMimeTypeSupported(format.mime)) {
        val tiff = ModernCodecs.avifExif(file)
        val meta = if (tiff != null) readMetadata(tiff, name) else readMetadata(file, name)
        return SourcePhoto(file, meta, uri, original)
    }
    val tiff = arrayOfNulls<ByteArray>(1)
    val pixels = ModernCodecs.decode(file, format, tiff)
    return SourcePhoto(file, readMetadata(tiff[0], name), uri, original, pixels)
}

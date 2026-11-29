package dev.piczipto.android.exportphoto

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import dev.piczipto.android.profile.PhotoFormat
import androidx.core.content.FileProvider
import java.io.File
import java.nio.file.Files

class ExportProvider : FileProvider() {
    override fun getType(uri: Uri): String? = PhotoFormat.fromName(uri.lastPathSegment.orEmpty())?.mime ?: super.getType(uri)
}

fun saveImage(context: Context, file: File, downloadRoot: Boolean = false): Uri {
    val resolver = context.contentResolver
    val format = requireNotNull(PhotoFormat.fromName(file.name))
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
        put(MediaStore.Images.Media.MIME_TYPE, format.mime)
        put(MediaStore.Images.Media.RELATIVE_PATH, if (downloadRoot) android.os.Environment.DIRECTORY_DOWNLOADS else "Pictures/PicZipTo")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val row = if (downloadRoot) {
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
    } else try {
        resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    } catch (unsupported: IllegalArgumentException) {
        // Older media providers reject new image MIME types in the Images collection.
        if (format == PhotoFormat.JPEG) throw unsupported
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Download/PicZipTo")
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
    }
    val uri = row ?: error("Speichern fehlgeschlagen.")
    try {
        checkNotNull(resolver.openOutputStream(uri)).use { out -> file.inputStream().use { it.copyTo(out) } }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        check(resolver.update(uri, values, null, null) == 1)
        return uri
    } catch (error: Throwable) {
        resolver.delete(uri, null, null)
        throw error
    }
}

fun shareImage(context: Context, file: File): Intent = shareImages(context, listOf(file))

fun shareImages(context: Context, files: List<File>): Intent {
    require(files.isNotEmpty())
    val format = requireNotNull(PhotoFormat.fromName(files.first().name))
    require(files.all { PhotoFormat.fromName(it.name) == format })
    val uris = ArrayList(files.map { file ->
        check(file.isFile && file.length() > 0)
        file.setLastModified(System.currentTimeMillis())
        FileProvider.getUriForFile(context, context.packageName + ".exports", file)
    })
    val single = uris.size == 1
    return Intent(if (single) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
        type = format.mime
        if (single) putExtra(Intent.EXTRA_STREAM, uris.first())
        else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        clipData = ClipData(format.title, arrayOf(format.mime), ClipData.Item(uris.first())).apply {
            for (i in 1 until uris.size) addItem(ClipData.Item(uris[i]))
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

// A private, unique directory keeps two independent exports with the same public name readable.
internal fun newExportFile(context: Context, filename: String): File {
    val root = File(context.cacheDir, "exports").apply { mkdirs() }
    return File(Files.createTempDirectory(root.toPath(), "job-").toFile(), filename)
}

internal fun deleteExportFile(file: File) {
    file.delete()
    file.parentFile?.takeIf { it.parentFile?.name == "exports" }?.delete()
}

fun pruneCache(context: Context) {
    val cutoff = System.currentTimeMillis() - 48L * 60 * 60 * 1000
    for (name in listOf("sources", "exports", "scratch")) {
        File(context.cacheDir, name).listFiles()?.forEach { entry ->
            if (entry.isDirectory && name == "exports") {
                entry.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach(::deleteExportFile)
                if (entry.lastModified() < cutoff) entry.delete() // Empty directory left by an interrupted encode.
            } else if (entry.isFile && entry.lastModified() < cutoff) entry.delete()
        }
    }
}

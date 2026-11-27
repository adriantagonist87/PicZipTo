package dev.piczipto.android.importphoto

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dev.piczipto.android.metadata.PhotoMetadata
import dev.piczipto.android.metadata.readMetadata
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

data class SourcePhoto(val file: File, val metadata: PhotoMetadata)

suspend fun copyContent(context: Context, uri: Uri, folder: File, limit: Long): File {
    require(uri.scheme == "content" && !uri.authority.isNullOrEmpty()) { "Bitte eine Datei mit Lesefreigabe auswählen." }
    require(folder.isDirectory || folder.mkdirs())
    val copy = File.createTempFile("import-", ".data", folder)
    try {
        val input = context.contentResolver.openInputStream(uri) ?: error("Die Datei ist nicht lesbar.")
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
    val file = copyContent(context, uri, File(context.cacheDir, "sources"), 256L * 1024 * 1024)
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0)?.take(255) else null
        }
    }.getOrNull().orEmpty()
    return SourcePhoto(file, readMetadata(file, name))
}

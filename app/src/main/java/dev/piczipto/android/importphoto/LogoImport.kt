package dev.piczipto.android.importphoto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import dev.piczipto.android.processing.Dimensions
import java.io.File
import java.util.UUID

suspend fun importLogo(context: Context, uri: Uri): String {
    val input = copyContent(context, uri, File(context.cacheDir, "sources"), 16L * 1024 * 1024)
    try {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(input)) { decoder, info, _ ->
            require(info.mimeType == "image/png") { "Das Firmenlogo muss ein PNG sein." }
            val size = Dimensions(info.size.width, info.size.height).fit(1024)
            decoder.setTargetSize(size.width, size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val out = File(File(context.filesDir, "logos").apply { mkdirs() }, UUID.randomUUID().toString() + ".png")
        try {
            out.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            return out.name
        } catch (e: Throwable) { out.delete(); throw e } finally { bitmap.recycle() }
    } finally { input.delete() }
}

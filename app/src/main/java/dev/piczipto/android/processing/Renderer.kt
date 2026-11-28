package dev.piczipto.android.processing

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.profile.*
import java.io.File
import kotlin.math.roundToInt

data class Rendered(val bitmap: Bitmap, val original: Dimensions)

fun renderPhoto(context: Context, source: SourcePhoto, p: Profile, previewEdge: Int? = null,
                checkActive: () -> Unit = {}): Rendered {
    val edge = if (previewEdge == null) p.edge else if (p.edge == 0) previewEdge else minOf(previewEdge, p.edge)
    val decoded = if (p.sharpening > 0) sharpenBeforeResize(source, edge, p.sharpening, checkActive)
        else decodePhoto(source, edge)
    val bitmap = decoded.bitmap
    try {
        checkActive()
        val output = if (p.placement == Placement.OFF) bitmap else drawStamp(context, bitmap, p, stampText(p, source.metadata))
        if (output !== bitmap) bitmap.recycle()
        return Rendered(output, decoded.original)
    } catch (e: Throwable) { bitmap.recycle(); throw e }
}

private fun decodePhoto(source: SourcePhoto, edge: Int): Rendered {
    source.decoded?.let { pixels ->
        val original = Dimensions(pixels.width, pixels.height)
        val size = original.fit(edge)
        val resized = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        Canvas(resized).drawBitmap(pixels, null, Rect(0, 0, size.width, size.height), Paint(Paint.FILTER_BITMAP_FLAG))
        return Rendered(resized, original)
    }
    var original = Dimensions(1, 1)
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(source.file)) { decoder, info, _ ->
        require(info.mimeType in setOf("image/jpeg", "image/heic", "image/heif", "image/png", "image/webp", "image/avif")) { "Bitte ein unterstütztes Foto wählen." }
        original = Dimensions(info.size.width, info.size.height)
        val size = original.fit(edge)
        memoryCheck(size.width, size.height)
        decoder.setTargetSize(size.width, size.height)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        decoder.isMutableRequired = true
    }
    try {
        if (android.os.Build.VERSION.SDK_INT >= 34 && bitmap.hasGainmap()) bitmap.gainmap = null
        if (bitmap.hasAlpha()) {
            Canvas(bitmap).drawColor(Color.WHITE, PorterDuff.Mode.DST_OVER)
            bitmap.setHasAlpha(false)
        }
        return Rendered(bitmap, original)
    } catch (e: Throwable) { bitmap.recycle(); throw e }
}

private fun drawStamp(context: Context, photo: Bitmap, p: Profile, text: String): Bitmap {
    val logo = if (p.logo.isEmpty()) null else requireNotNull(BitmapFactory.decodeFile(File(context.filesDir, "logos/" + p.logo).path)) {
        "Das gespeicherte Logo fehlt. Bitte erneut auswählen."
    }
    try {
        if (text.isBlank() && logo == null) return photo
        val w = photo.width
        val h = photo.height
        val short = minOf(w, h)
        val pad = (short * p.padding / 100f).roundToInt().coerceIn(0, (w - 1) / 5)
        val font = maxOf(1f, short * p.font / 100f)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.light) Color.BLACK else Color.WHITE
            textSize = font
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val logoScale = if (logo == null) 0f else minOf(w * p.logoSize / 100f / logo.width, 3 * font / logo.height)
        val lw = logo?.let { (it.width * logoScale).roundToInt().coerceAtLeast(1) } ?: 0
        val lh = logo?.let { (it.height * logoScale).roundToInt().coerceAtLeast(1) } ?: 0
        val gap = if (lw > 0 && text.isNotEmpty()) pad else 0
        val available = (w - 2 * pad - lw - gap).coerceAtLeast(1)
        val tw = if (text.isEmpty()) 0 else kotlin.math.ceil(Layout.getDesiredWidth(text, paint).toDouble()).toInt().coerceIn(1, available)
        val layout = if (tw == 0) null else StaticLayout.Builder.obtain(text, 0, text.length, paint, tw)
            .setIncludePad(true).setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE).build()
        val boxH = maxOf(lh, layout?.height ?: 0) + 2 * pad
        val boxW = minOf(w, lw + gap + tw + 2 * pad)
        val frame = p.placement == Placement.FRAME
        require(frame || boxH <= h) { "Der Stempel ist höher als das Foto. Bitte Leiste, kleinere Schrift oder kürzeren Text wählen." }
        val out = if (frame) {
            memoryCheck(w, h + boxH)
            Bitmap.createBitmap(w, h + boxH, Bitmap.Config.ARGB_8888)
        } else photo
        val canvas = Canvas(out)
        val x = if (p.corner == Corner.BR || p.corner == Corner.TR) w - boxW else 0
        val y = if (frame) h else if (p.corner == Corner.BL || p.corner == Corner.BR) h - boxH else 0
        if (frame) canvas.drawBitmap(photo, null, Rect(0, 0, w, h), null)
        val bg = Paint().apply {
            color = if (p.light) Color.WHITE else Color.BLACK
            alpha = if (frame) 255 else (255 * p.opacity / 100)
        }
        canvas.drawRect(if (frame) 0f else x.toFloat(), y.toFloat(), if (frame) w.toFloat() else (x + boxW).toFloat(), (y + boxH).toFloat(), bg)
        if (logo != null) {
            val top = y + (boxH - lh) / 2
            canvas.drawBitmap(logo, null, Rect(x + pad, top, x + pad + lw, top + lh), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        if (layout != null) {
            canvas.translate((x + pad + lw + gap).toFloat(), y + (boxH - layout.height) / 2f)
            layout.draw(canvas)
        }
        return out
    } finally { logo?.recycle() }
}

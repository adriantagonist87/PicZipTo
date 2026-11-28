package dev.piczipto.android.processing

import android.graphics.*
import android.os.Build
import dev.piczipto.android.importphoto.SourcePhoto
import kotlin.math.abs
import kotlin.math.roundToInt

/** Filter native source samples, then integrate their area into the output grid. */
@Suppress("DEPRECATION")
internal fun sharpenBeforeResize(source: SourcePhoto, edge: Int, level: Int, checkActive: () -> Unit): Rendered {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(source.file.path, bounds)
    if (bounds.outMimeType == "image/jpeg") {
        val decoder = if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(source.file.path)
            else BitmapRegionDecoder.newInstance(source.file.path, false)
        requireNotNull(decoder) { "Das JPG konnte nicht geöffnet werden." }
        try {
            val raw = Dimensions(decoder.width, decoder.height)
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
            }
            val resized = sharpenStrips(raw, edge, level, checkActive) { rect ->
                requireNotNull(decoder.decodeRegion(rect, options)) { "JPG-Ausschnitt konnte nicht gelesen werden." }
            }
            val orientation = source.metadata.orientation
            val matrix = Matrix().apply {
                when (orientation) {
                    2 -> setScale(-1f, 1f)
                    3 -> setRotate(180f)
                    4 -> setScale(1f, -1f)
                    5 -> { setRotate(90f); postScale(-1f, 1f) }
                    6 -> setRotate(90f)
                    7 -> { setRotate(90f); postScale(1f, -1f) }
                    8 -> setRotate(-90f)
                }
            }
            if (matrix.isIdentity) return Rendered(resized, raw)
            try {
                val oriented = Bitmap.createBitmap(resized, 0, 0, resized.width, resized.height, matrix, false)
                return Rendered(oriented, if (orientation in 5..8) Dimensions(raw.height, raw.width) else raw)
            } finally { resized.recycle() }
        } finally { decoder.recycle() }
    }

    // ImageDecoder applies container orientation (including HEIF) before crop coordinates.
    val input = ImageDecoder.createSource(source.file)
    lateinit var dimensions: Dimensions
    ImageDecoder.decodeBitmap(input) { decoder, info, _ ->
        require(info.mimeType in setOf("image/heic", "image/heif", "image/png", "image/webp")) { "Dieses Bildformat wird nicht unterstützt." }
        dimensions = Dimensions(info.size.width, info.size.height)
        decoder.setTargetSize(1, 1)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }.recycle()
    val output = sharpenStrips(dimensions, edge, level, checkActive) { rect ->
        ImageDecoder.decodeBitmap(input) { decoder, _, _ ->
            decoder.crop = rect
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
    }
    return Rendered(output, dimensions)
}

private fun sharpenStrips(input: Dimensions, edge: Int, level: Int, checkActive: () -> Unit,
                          decode: (Rect) -> Bitmap): Bitmap {
    val output = input.fit(edge)
    memoryCheck(output.width, output.height)
    val result = Bitmap.createBitmap(output.width, output.height, Bitmap.Config.ARGB_8888)
    val radius = (input.width.toFloat() / output.width).roundToInt().coerceIn(2, 5)
    // About one megapixel of decoded samples plus the filter halo per strip.
    val rows = ((1_048_576L / input.width) * output.height / input.height).toInt().coerceIn(1, output.height)
    val resampler = AreaRows(input, output)
    try {
        for (top in 0 until output.height step rows) {
            checkActive()
            val bottom = minOf(output.height, top + rows)
            val first = (top.toLong() * input.height / output.height).toInt()
            val end = ((bottom.toLong() * input.height + output.height - 1) / output.height).toInt()
            val rect = Rect(0, maxOf(0, first - radius), input.width, minOf(input.height, end + radius))
            val tile = decode(rect)
            val pixels = IntArray(rect.width() * rect.height())
            try { tile.getPixels(pixels, 0, input.width, 0, 0, rect.width(), rect.height()) }
            finally { tile.recycle() }
            filterLuma(pixels, input.width, first - rect.top, end - rect.top, radius, level, checkActive)
            if (input == output) {
                result.setPixels(pixels, (first - rect.top) * input.width, input.width, 0, top, input.width, bottom - top)
            } else {
                resampler.write(result, pixels, rect.top, top, bottom)
            }
        }
        result.setHasAlpha(false)
        return result
    } catch (e: Throwable) { result.recycle(); throw e }
}

private fun filterLuma(pixels: IntArray, width: Int, first: Int, end: Int, radius: Int,
                       level: Int, checkActive: () -> Unit) {
    val luma = IntArray(pixels.size)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = p ushr 24
        var r = p ushr 16 and 255
        var g = p ushr 8 and 255
        var b = p and 255
        if (a != 255) {
            r = 255 - ((255-r)*a + 127)/255
            g = 255 - ((255-g)*a + 127)/255
            b = 255 - ((255-b)*a + 127)/255
            pixels[i] = Color.rgb(r, g, b)
        }
        luma[i] = (54*r + 183*g + 19*b + 128) shr 8
    }
    val last = pixels.size / width - 1
    for (y in first until end) {
        if (y % 32 == 0) checkActive()
        val row = y * width
        val up = maxOf(0, y-1) * width
        val down = minOf(last, y+1) * width
        val above = maxOf(0, y-radius) * width
        val below = minOf(last, y+radius) * width
        for (x in 0 until width) {
            val i = row + x
            val c = luma[i]
            val near = 4*c - luma[up+x] - luma[down+x] - luma[row+maxOf(0,x-1)] - luma[row+minOf(width-1,x+1)]
            val n = luma[above+x]
            val s = luma[below+x]
            val w = luma[row+maxOf(0,x-radius)]
            val e = luma[row+minOf(width-1,x+radius)]
            val detail = 2*near + (4*c - n - s - w - e)
            // Soft noise threshold; local extrema and RGB headroom constrain halos and colour clipping.
            val amplitude = ((abs(detail) - 20).coerceAtLeast(0) * level / 20).coerceAtMost(10 * level)
            if (amplitude == 0) continue
            val p = pixels[i]
            val r = p ushr 16 and 255
            val g = p ushr 8 and 255
            val b = p and 255
            val delta = if (detail > 0) minOf(amplitude, (maxOf(maxOf(n,s), maxOf(w,e))-c).coerceAtLeast(0), 255-maxOf(r,g,b))
                else -minOf(amplitude, (c-minOf(minOf(n,s), minOf(w,e))).coerceAtLeast(0), minOf(r,g,b))
            pixels[i] = Color.rgb(r+delta, g+delta, b+delta)
        }
    }
}

/** Exact box coverage, including fractional edges and strip boundaries. Weights are integer numerators. */
private class AreaRows(val src: Dimensions, val dst: Dimensions) {
    private val sums = LongArray(dst.width * 3)
    private val horizontal = IntArray(dst.width * 3)
    private val row = IntArray(dst.width)

    fun write(bitmap: Bitmap, pixels: IntArray, sourceTop: Int, top: Int, bottom: Int) {
        val area = src.width.toLong() * src.height
        var cached = -1
        for (y in top until bottom) {
            sums.fill(0)
            val start = y.toLong() * src.height
            val end = start + src.height
            for (sy in (start / dst.height).toInt()..((end - 1) / dst.height).toInt()) {
                if (sy != cached) {
                    horizontalRow(pixels, (sy - sourceTop) * src.width)
                    cached = sy
                }
                val boundary = sy.toLong() * dst.height
                val weight = minOf(end, boundary + dst.height) - maxOf(start, boundary)
                for (i in sums.indices) sums[i] += horizontal[i] * weight
            }
            for (x in row.indices) {
                val i = x*3
                row[x] = Color.rgb(((sums[i]+area/2)/area).toInt(), ((sums[i+1]+area/2)/area).toInt(),
                    ((sums[i+2]+area/2)/area).toInt())
            }
            bitmap.setPixels(row, 0, dst.width, 0, y, dst.width, 1)
        }
    }

    private fun horizontalRow(pixels: IntArray, offset: Int) {
        var sx = offset
        var remaining = dst.width
        for (x in 0 until dst.width) {
            var needed = src.width
            var red = 0
            var green = 0
            var blue = 0
            while (needed > 0) {
                val weight = minOf(remaining, needed)
                val pixel = pixels[sx]
                red += (pixel ushr 16 and 255) * weight
                green += (pixel ushr 8 and 255) * weight
                blue += (pixel and 255) * weight
                needed -= weight
                remaining -= weight
                if (remaining == 0) { remaining = dst.width; sx++ }
            }
            horizontal[x*3] = red
            horizontal[x*3+1] = green
            horizontal[x*3+2] = blue
        }
    }
}

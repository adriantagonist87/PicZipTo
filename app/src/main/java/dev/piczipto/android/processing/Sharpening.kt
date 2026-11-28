package dev.piczipto.android.processing

import android.graphics.*
import android.os.Build
import dev.piczipto.android.importphoto.SourcePhoto
import kotlin.math.abs
import kotlin.math.roundToInt

/** Filter native source samples, then integrate their area into the output grid. */
@Suppress("DEPRECATION")
internal fun sharpenBeforeResize(source: SourcePhoto, edge: Int, level: Int, checkActive: () -> Unit): Rendered {
    source.decoded?.let { pixels ->
        val dimensions = Dimensions(pixels.width, pixels.height)
        val filtered = sharpenStrips(dimensions, edge, level, checkActive) { region ->
            val tile = Bitmap.createBitmap(pixels, region.left, region.top, region.width(), region.height())
            if (tile === pixels) requireNotNull(pixels.copy(Bitmap.Config.ARGB_8888, false)) else tile
        }
        return Rendered(filtered, dimensions)
    }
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
        require(info.mimeType in setOf("image/heic", "image/heif", "image/png", "image/webp", "image/avif")) { "Dieses Bildformat wird nicht unterstützt." }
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
    val scale = maxOf(input.width, input.height).toDouble() / maxOf(output.width, output.height)
    val radius = (1.45 * scale).roundToInt().coerceIn(2, 16)
    val halo = 2 * radius
    // About one megapixel of decoded samples plus the filter halo per strip.
    val rows = ((1_048_576L / input.width) * output.height / input.height).toInt().coerceIn(1, output.height)
    val resampler = AreaRows(input, output)
    try {
        for (top in 0 until output.height step rows) {
            checkActive()
            val bottom = minOf(output.height, top + rows)
            val first = (top.toLong() * input.height / output.height).toInt()
            val end = ((bottom.toLong() * input.height + output.height - 1) / output.height).toInt()
            val rect = Rect(0, maxOf(0, first - halo), input.width, minOf(input.height, end + halo))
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
    // Two box passes produce a tent-weighted surround. Keep four fractional bits so
    // that a smooth ramp survives the blur without acquiring rounding patterns.
    val surround = IntArray(pixels.size)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = p ushr 24
        if (a != 255) {
            val r = 255 - ((255 - (p ushr 16 and 255)) * a + 127) / 255
            val g = 255 - ((255 - (p ushr 8 and 255)) * a + 127) / 255
            val b = 255 - ((255 - (p and 255)) * a + 127) / 255
            pixels[i] = Color.rgb(r, g, b)
        }
        surround[i] = luma16(pixels[i])
    }
    val firstPass = IntArray(pixels.size)
    boxBlur(surround, firstPass, width, radius, checkActive)
    boxBlur(firstPass, surround, width, radius, checkActive)
    val amountPercent = when (level) { 1 -> 65; 2 -> 145; else -> 260 }
    val limit = when (level) { 1 -> 12; 2 -> 28; else -> 48 }
    for (y in first until end) {
        if (y % 32 == 0) checkActive()
        val start = y * width
        for (i in start until start + width) {
            val p = pixels[i]
            val detail = luma16(p) - surround[i]
            // Ignore the first 1.25 luma levels, then scale the remaining detail.
            val magnitude = ((abs(detail) - 20) * amountPercent + 800) / 1600
            if (magnitude <= 0) continue
            val r = p ushr 16 and 255
            val g = p ushr 8 and 255
            val b = p and 255
            val correction = minOf(limit, magnitude)
            val delta = if (detail > 0) minOf(correction, 255 - maxOf(r, g, b))
                else -minOf(correction, minOf(r, g, b))
            pixels[i] = Color.rgb(r + delta, g + delta, b + delta)
        }
    }
}

private fun luma16(p: Int): Int =
    (54 * (p ushr 16 and 255) + 183 * (p ushr 8 and 255) + 19 * (p and 255) + 8) shr 4

/** Radius-independent work per pixel. Replicate edge samples outside the photograph. */
private fun boxBlur(source: IntArray, dest: IntArray, width: Int, radius: Int, checkActive: () -> Unit) {
    val height = source.size / width
    val diameter = 2 * radius + 1
    val area = diameter * diameter
    val columns = IntArray(width) { x -> (radius + 1) * source[x] }
    for (dy in 1..radius) {
        val row = minOf(height - 1, dy) * width
        for (x in columns.indices) columns[x] += source[row + x]
    }
    for (y in 0 until height) {
        if (y % 32 == 0) checkActive()
        val row = y * width
        var sum = (radius + 1) * columns[0]
        for (dx in 1..radius) sum += columns[minOf(width - 1, dx)]
        for (x in 0 until width) {
            dest[row + x] = (sum + area / 2) / area
            sum += columns[minOf(width - 1, x + radius + 1)] - columns[maxOf(0, x - radius)]
        }
        val add = minOf(height - 1, y + radius + 1) * width
        val remove = maxOf(0, y - radius) * width
        for (x in columns.indices) columns[x] += source[add + x] - source[remove + x]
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

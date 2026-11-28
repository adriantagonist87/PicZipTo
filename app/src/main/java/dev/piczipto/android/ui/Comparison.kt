package dev.piczipto.android.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.piczipto.android.R
import dev.piczipto.android.processing.Dimensions
import dev.piczipto.android.processing.ResultPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

// Bounds are fractions of the oriented photograph. The appended caption has no counterpart in the original.
internal fun comparisonCrop(file: File, photo: Dimensions, bounds: RectF, viewport: IntSize, decoded: Bitmap? = null): Bitmap {
    val visibleWidth = photo.width * bounds.width()
    val visibleHeight = photo.height * bounds.height()
    val scale = minOf(1f, viewport.width / visibleWidth, viewport.height / visibleHeight)
    if (decoded != null) {
        val left = (bounds.left * photo.width).roundToInt().coerceIn(0, photo.width - 1)
        val top = (bounds.top * photo.height).roundToInt().coerceIn(0, photo.height - 1)
        val rect = Rect(left, top, (bounds.right * photo.width).roundToInt().coerceIn(left + 1, photo.width),
            (bounds.bottom * photo.height).roundToInt().coerceIn(top + 1, photo.height))
        val tile = Bitmap.createBitmap((rect.width() * scale).roundToInt().coerceAtLeast(1),
            (rect.height() * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(tile).drawBitmap(decoded, rect, Rect(0, 0, tile.width, tile.height),
            android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        return tile
    }
    return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        val width = (info.size.width * scale).roundToInt().coerceAtLeast(1)
        val height = (info.size.height * scale).roundToInt().coerceAtLeast(1)
        decoder.setTargetSize(width, height)
        val photoHeight = (photo.height.toDouble() * height / info.size.height).roundToInt().coerceIn(1, height)
        val left = (bounds.left * width).roundToInt().coerceIn(0, width - 1)
        val top = (bounds.top * photoHeight).roundToInt().coerceIn(0, photoHeight - 1)
        decoder.crop = Rect(left, top, (bounds.right * width).roundToInt().coerceIn(left + 1, width),
            (bounds.bottom * photoHeight).roundToInt().coerceIn(top + 1, photoHeight))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
}

private fun halfExtent(pixels: Int, imagePixels: Int, scale: Float) =
    (pixels / (2f * imagePixels * scale)).coerceIn(0f, .5f)

@Composable fun Comparison(source: File, result: ResultPhoto, modifier: Modifier = Modifier, sourcePixels: Bitmap? = null, expand: (Boolean) -> Unit) {
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var requestedZoom by rememberSaveable(source.name) { mutableFloatStateOf(1f) }
    var centerX by rememberSaveable(source.name) { mutableFloatStateOf(.5f) }
    var centerY by rememberSaveable(source.name) { mutableFloatStateOf(.5f) }
    val original = result.original
    val fit = minOf(viewport.width.toFloat() / original.width, viewport.height.toFloat() / original.height)
    val pixelZoom = if (fit > 0f) result.photoSize.width.toFloat() / original.width / fit else 1f
    val minZoom = minOf(1f, pixelZoom)
    val maxZoom = 15f * pixelZoom
    val zoom by remember(source.name, minZoom, maxZoom) {
        derivedStateOf { requestedZoom.coerceIn(minZoom, maxZoom) }
    }
    val changeView = { centroid: Offset, pan: Offset, factor: Float ->
        if (fit > 0) {
            val nextZoom = (zoom * factor).coerceIn(minZoom, maxZoom)
            val oldScale = fit * zoom
            val newScale = fit * nextZoom
            val halfW = halfExtent(viewport.width, original.width, newScale)
            val halfH = halfExtent(viewport.height, original.height, newScale)
            val dx = centroid.x - viewport.width / 2f
            val dy = centroid.y - viewport.height / 2f
            centerX = (centerX + (dx / oldScale - (dx + pan.x) / newScale) / original.width).coerceIn(halfW, 1f - halfW)
            centerY = (centerY + (dy / oldScale - (dy + pan.y) / newScale) / original.height).coerceIn(halfH, 1f - halfH)
            requestedZoom = nextZoom
        }
    }
    val transform by rememberUpdatedState(changeView)
    var images by remember(source) { mutableStateOf<Pair<Bitmap, Bitmap>?>(null) }
    var failed by remember(source) { mutableStateOf(false) }
    LaunchedEffect(source, result.file, viewport) {
        if (viewport.width <= 0 || viewport.height <= 0) return@LaunchedEffect
        snapshotFlow {
            val halfW = halfExtent(viewport.width, original.width, fit * zoom)
            val halfH = halfExtent(viewport.height, original.height, fit * zoom)
            val x = centerX.coerceIn(halfW, 1f - halfW)
            val y = centerY.coerceIn(halfH, 1f - halfH)
            RectF(x - halfW, y - halfH, x + halfW, y + halfH)
        }.conflate().collect { bounds ->
            try {
                images = withContext(Dispatchers.IO) {
                    comparisonCrop(source, original, bounds, viewport, sourcePixels) to
                        comparisonCrop(result.file, result.photoSize, bounds, viewport, result.decodedOutput)
                }
                failed = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { images = null; failed = true }
            catch (_: OutOfMemoryError) { images = null; failed = true }
        }
    }

    Column(modifier) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (left in listOf(true, false)) {
                val label = if (left) stringResource(R.string.original) else result.format.title
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                    Box(Modifier.fillMaxSize().background(Color.White)
                        .onSizeChanged { if (left) viewport = it }
                        .clickable(onClickLabel = stringResource(R.string.open_detail)) { expand(left) }
                        .pointerInput(source) {
                            detectTransformGestures { centroid, pan, factor, _ -> transform(centroid, pan, factor) }
                        }, contentAlignment = Alignment.Center) {
                        val bitmap = images?.let { if (left) it.first else it.second }
                        if (bitmap != null) Image(bitmap.asImageBitmap(), label, Modifier
                            .fillMaxWidth((original.width * fit * zoom / viewport.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            .fillMaxHeight((original.height * fit * zoom / viewport.height.coerceAtLeast(1)).coerceIn(0f, 1f)),
                            filterQuality = if (zoom >= pixelZoom) FilterQuality.None else FilterQuality.Low)
                        else if (failed) Text(stringResource(R.string.comparison_error), style = MaterialTheme.typography.bodySmall)
                        else CircularProgressIndicator(Modifier.size(22.dp))
                    }
                }
            }
        }
        val middle = Offset(viewport.width / 2f, viewport.height / 2f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { changeView(middle, Offset.Zero, .5f) }, enabled = zoom > minZoom,
                modifier = Modifier.semanticsLabel(stringResource(R.string.zoom_out))) { Text("−") }
            val percent = (zoom / pixelZoom * 100).roundToInt()
            Text(String.format(Locale.GERMANY, "%,d %%", percent), Modifier.semanticsLabel("Zoom $percent %"))
            TextButton(onClick = { changeView(middle, Offset.Zero, 2f) }, enabled = zoom < maxZoom,
                modifier = Modifier.semanticsLabel(stringResource(R.string.zoom_in))) { Text("+") }
            TextButton(onClick = {
                if (fit > 0) changeView(middle, Offset.Zero, pixelZoom / zoom)
            }) { Text(stringResource(R.string.actual_pixels)) }
            TextButton(onClick = { if (fit > 0) changeView(middle, Offset.Zero, maxZoom / zoom) }) {
                Text(stringResource(R.string.zoom_max))
            }
        }
    }
}

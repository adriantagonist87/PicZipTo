package dev.piczipto.android.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.piczipto.android.R
import dev.piczipto.android.processing.Dimensions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable fun DetailView(file: File, photo: Dimensions, label: String, decoded: Bitmap? = null, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.let {
                val bars = WindowCompat.getInsetsController(it, view)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose { }
        }
        var viewport by remember { mutableStateOf(IntSize.Zero) }
        var zoom by rememberSaveable(file.name) { mutableFloatStateOf(1f) }
        var cx by rememberSaveable(file.name) { mutableFloatStateOf(.5f) }
        var cy by rememberSaveable(file.name) { mutableFloatStateOf(.5f) }
        val fit = minOf(viewport.width.toFloat() / photo.width, viewport.height.toFloat() / photo.height)
        val whole = remember { RectF(0f, 0f, 1f, 1f) }
        var base by remember(file, viewport) { mutableStateOf<Bitmap?>(null) }
        var tile by remember(file, viewport) { mutableStateOf<Pair<RectF, Bitmap>?>(null) }
        var failed by remember(file, viewport) { mutableStateOf(false) }
        // Center and visible area use oriented image coordinates for JPG and HEIC alike.
        fun bounds(): RectF {
            val halfW = (viewport.width / (2f * photo.width * fit * zoom)).coerceAtMost(.5f)
            val halfH = (viewport.height / (2f * photo.height * fit * zoom)).coerceAtMost(.5f)
            val x = cx.coerceIn(halfW, 1f - halfW)
            val y = cy.coerceIn(halfH, 1f - halfH)
            return RectF(x - halfW, y - halfH, x + halfW, y + halfH)
        }
        LaunchedEffect(file, viewport) {
            if (fit <= 0f) return@LaunchedEffect
            try {
                base = withContext(Dispatchers.IO) { comparisonCrop(file, photo, whole, viewport, decoded) }
                snapshotFlow { bounds() }.conflate().collect { visible ->
                    tile = if (visible == whole) null else withContext(Dispatchers.IO) {
                        visible to comparisonCrop(file, photo, visible, viewport, decoded)
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            catch (_: OutOfMemoryError) { failed = true }
        }
        val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
        Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { viewport = it }
            .clickable(onClickLabel = stringResource(R.string.close), onClick = close)
            .semanticsLabel(label).semantics { stateDescription = "Zoom ${(zoom * 100).roundToInt()} %" }
            .pointerInput(file, viewport) {
                if (fit <= 0f) return@pointerInput
                detectTransformGestures { centroid, pan, factor, _ ->
                    val area = bounds()
                    val next = (zoom * factor).coerceIn(1f, maxOf(1f, 15f / fit))
                    val dx = centroid.x - viewport.width / 2f
                    val dy = centroid.y - viewport.height / 2f
                    val halfW = (viewport.width / (2f * photo.width * fit * next)).coerceAtMost(.5f)
                    val halfH = (viewport.height / (2f * photo.height * fit * next)).coerceAtMost(.5f)
                    cx = (area.centerX() + (dx / zoom - (dx + pan.x) / next) / (photo.width * fit)).coerceIn(halfW, 1f-halfW)
                    cy = (area.centerY() + (dy / zoom - (dy + pan.y) / next) / (photo.height * fit)).coerceIn(halfH, 1f-halfH)
                    zoom = next
                }
            }, contentAlignment = Alignment.Center) {
            val overview = base
            if (overview != null) Canvas(Modifier.fillMaxSize()) {
                val w = photo.width * fit * zoom
                val h = photo.height * fit * zoom
                val area = bounds()
                val left = size.width / 2f - area.centerX() * w
                val top = size.height / 2f - area.centerY() * h
                val canvas = drawContext.canvas.nativeCanvas
                canvas.drawBitmap(overview, null, RectF(left, top, left + w, top + h), paint)
                tile?.let { (box, image) ->
                    canvas.drawBitmap(image, null, RectF(left + box.left*w, top + box.top*h,
                        left + box.right*w, top + box.bottom*h), paint)
                }
            } else if (failed) Text(stringResource(R.string.comparison_error), color = Color.White)
            else CircularProgressIndicator(color = Color.White)
        }
    }
}

package dev.piczipto.android.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import dev.piczipto.android.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.piczipto.android.processing.ResultPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
@Composable fun DetailView(result: ResultPhoto, close: () -> Unit) {
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var center by remember(result) { mutableStateOf(Offset(result.size.width / 2f, result.size.height / 2f)) }
    var crop by remember(result) { mutableStateOf<Bitmap?>(null) }
    var unavailable by remember(result) { mutableStateOf(false) }
    val width = minOf(viewport.width, result.size.width)
    val height = minOf(viewport.height, result.size.height)
    val left = (center.x - width / 2f).roundToInt().coerceIn(0, result.size.width - width)
    val top = (center.y - height / 2f).roundToInt().coerceIn(0, result.size.height - height)
    LaunchedEffect(result, left, top, width, height) {
        if (width == 0 || height == 0) return@LaunchedEffect
        crop = withContext(Dispatchers.IO) {
            val decoder = try {
                if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(result.file.path)
                else BitmapRegionDecoder.newInstance(result.file.path, false)
            } catch (_: java.io.IOException) { null }
            decoder?.let {
                try { it.decodeRegion(Rect(left, top, left + width, top + height), BitmapFactory.Options()) }
                finally { it.recycle() }
            }
        }
        unavailable = crop == null
    }
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.detail_100), style = MaterialTheme.typography.titleMedium)
                Box(Modifier.fillMaxWidth().height(300.dp).background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { viewport = it }.pointerInput(width, height, result) {
                        detectDragGestures { change, delta ->
                            change.consume()
                            center = Offset((center.x - delta.x).coerceIn(width / 2f, result.size.width - width / 2f),
                                (center.y - delta.y).coerceIn(height / 2f, result.size.height - height / 2f))
                        }
                    }, contentAlignment = Alignment.Center) {
                    if (crop == null) Text(stringResource(if (unavailable) R.string.detail_unavailable else R.string.detail_loading))
                    crop?.let { Image(it.asImageBitmap(), stringResource(R.string.detail_image), Modifier.fillMaxSize(), contentScale = ContentScale.None) }
                }
                Text(stringResource(R.string.drag_detail))
                TextButton(onClick = close) { Text(stringResource(R.string.close)) }
            }
        }
    }
}

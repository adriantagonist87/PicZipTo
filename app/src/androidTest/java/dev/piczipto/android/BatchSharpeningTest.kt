package dev.piczipto.android

import android.content.ContentValues
import android.graphics.*
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.metadata.readMetadata
import dev.piczipto.android.processing.*
import dev.piczipto.android.profile.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

@RunWith(AndroidJUnit4::class)
class BatchSharpeningTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val app = inst.targetContext
    private fun source(file: File) = SourcePhoto(file, readMetadata(file, ""))

    @Test fun sharpenNativePixelsThenAreaResizeAcrossStrips() {
        val width = 2016
        val height = 1200
        val input = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val ramp = listOf(40, 40, 42, 51, 87, 152, 196, 202, 204, 204, 202, 196, 152, 87, 51, 42)
        val row = IntArray(width)
        for (y in 0 until height) {
            for (x in row.indices) {
                val l = if (x < 16) 80 else ramp[(x+y) % ramp.size]
                row[x] = Color.rgb(l+10, l, l-10)
            }
            input.setPixels(row, 0, width, 0, y, width, 1)
        }
        val file = File.createTempFile("sharp", ".png", app.cacheDir)
        file.outputStream().use { input.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val p = Profile(sharpening = 3, edge = 0, placement = Placement.OFF)
        val full = renderPhoto(app, source(file), p).bitmap
        val small = renderPhoto(app, source(file), p.copy(edge = 1344)).bitmap
        assertEquals(input.getPixel(2, 600), full.getPixel(2, 600))
        assertTrue((16..80).any { Color.green(full.getPixel(it, 400)) < ramp.min() })
        assertTrue((16..80).any { Color.green(full.getPixel(it, 400)) > ramp.max() })
        // At 3:2 the native and reduced renders use the same surround. Check the exact
        // fractional pixel coverage across the ~1 MP strip boundary (output row 346).
        for (y in 339..354) for (x in 50..65) {
            var sum = 0
            for (j in 0..1) for (i in 0..1) {
                val wx = if (x % 2 == i) 2 else 1
                val wy = if (y % 2 == j) 2 else 1
                sum += wx * wy * Color.green(full.getPixel(3*x/2+i, 3*y/2+j))
            }
            val actual = small.getPixel(x, y)
            assertEquals((sum+4)/9, Color.green(actual))
            assertEquals(10, Color.red(actual)-Color.green(actual))
            assertEquals(10, Color.green(actual)-Color.blue(actual))
        }
        listOf(input, full, small).forEach(Bitmap::recycle)
        file.delete()
    }

    @Test fun sharpeningSurvivesResizeAndJpegliAtQuality85() = runBlocking {
        org.junit.Assume.assumeTrue(dev.piczipto.android.processing.codec.Jpegli.available)
        val width = 4000
        val height = 480
        val input = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val row = IntArray(width)
        // A soft, slanted edge and a low-contrast texture of six pixels per output cycle.
        for (y in 0 until height) {
            for (x in row.indices) {
                val luma = when (x) {
                    in 256..1023 -> 128 + 16 * cos(2 * PI * x / 12)
                    in 1900..2199 -> 128 + 52 * tanh((x - 2000 - y / 8.0) / 3.75)
                    in 0..1899 -> 76.0
                    else -> 180.0
                }.roundToInt()
                row[x] = Color.rgb(luma, luma, luma)
            }
            input.setPixels(row, 0, width, 0, y, width, 1)
        }
        val file = File.createTempFile("soft-edge", ".jpg", app.cacheDir)
        try {
            file.outputStream().use { input.compress(Bitmap.CompressFormat.JPEG, 98, it) }
            input.recycle()
            val edgeSteps = mutableListOf<Double>()
            val textureRms = mutableListOf<Double>()
            for (level in 0..3) {
                val profile = Profile(edge = 2048, quality = 85, native = true,
                    sharpening = level, placement = Placement.OFF)
                val result = process(app, source(file), profile)
                try {
                    assertEquals("Jpegli", result.encoder)
                    assertEquals(85, result.quality)
                    val jpg = BitmapFactory.decodeFile(result.file.path)
                    try {
                        assertEquals(2048, jpg.width)
                        // Peak change between adjacent pixels, averaged over subpixel edge phases.
                        val rows = 16 until jpg.height - 16
                        edgeSteps += rows.map { y ->
                            val center = (2000.0 * jpg.width / width + y / 8.0).roundToInt()
                            (center-5..center+5).maxOf { x ->
                                Color.green(jpg.getPixel(x+1,y)) - Color.green(jpg.getPixel(x,y))
                            }
                        }.average()
                        val texture = (160 until 480).map { Color.green(jpg.getPixel(it, jpg.height/2)) }
                        val average = texture.average()
                        textureRms += sqrt(texture.map { (it-average).pow(2) }.average())
                        val flat = (640 until 900).map { Color.green(jpg.getPixel(it, jpg.height/2)) }
                        assertTrue(flat.max() - flat.min() <= 2)
                    } finally { jpg.recycle() }
                } finally { result.preview.recycle(); result.file.delete() }
            }
            android.util.Log.i("PicZipToQA", "Jpegli Q85 4000 to 2048: edge=$edgeSteps texture=$textureRms")
            for ((lower, higher) in edgeSteps.zipWithNext()) assertTrue("Edge slopes: $edgeSteps", higher > lower + 1.5)
            for ((lower, higher) in textureRms.zipWithNext()) assertTrue("Texture contrast: $textureRms", higher > lower + 1.0)
            assertTrue("Strong edge slope: $edgeSteps", edgeSteps.last() >= edgeSteps.first() * 1.35)
            assertTrue("Strong texture contrast: $textureRms", textureRms.last() >= textureRms.first() * 1.4)
        } finally { input.recycle(); file.delete() }
    }

    @Test fun largeOrientedJpegAndHeicWithSharpening() {
        val input = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        input.eraseColor(Color.RED)
        Canvas(input).drawRect(2000f, 0f, 4000f, 3000f, Paint().apply { color = Color.BLUE })
        val file = File.createTempFile("12mp", ".jpg", app.cacheDir)
        file.outputStream().use { input.compress(Bitmap.CompressFormat.JPEG, 91, it) }
        input.recycle()
        ExifInterface(file).apply { setAttribute(ExifInterface.TAG_ORIENTATION, "6"); saveAttributes() }
        val p = Profile(edge = 1280, sharpening = 2, placement = Placement.OVERLAY, text = "QA")
        val started = android.os.SystemClock.elapsedRealtime()
        val resized = renderPhoto(app, source(file), p)
        android.util.Log.i("PicZipToQA", "Synthetic 12 MP sharpen + resize: ${android.os.SystemClock.elapsedRealtime()-started} ms")
        assertEquals(Dimensions(3000, 4000), resized.original)
        assertEquals(960, resized.bitmap.width)
        assertTrue(Color.red(resized.bitmap.getPixel(400, 64)) > 240)
        assertTrue(Color.blue(resized.bitmap.getPixel(400, 1200)) > 240)
        resized.bitmap.recycle()
        inst.context.assets.open("label.heic").use { stream -> file.outputStream().use(stream::copyTo) }
        val heic = renderPhoto(app, source(file), p)
        assertEquals(1280, heic.bitmap.width)
        heic.bitmap.recycle()
        file.delete()
    }

    @Test fun batchUsesOneProfileAndCleansAbortedOutputs() = runBlocking {
        val application = app.applicationContext as android.app.Application
        val model = withContext(Dispatchers.Main) { EditorModel(application, SavedStateHandle()) }
        val previous = model.profile
        val logo = Bitmap.createBitmap(100, 40, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }
        val name = java.util.UUID.randomUUID().toString()+".png"
        val logoFile = File(File(app.filesDir, "logos").apply { mkdirs() }, name)
        logoFile.outputStream().use { logo.compress(Bitmap.CompressFormat.PNG, 100, it) }
        logo.recycle()
        val settings = previous.copy(edge = 1280, placement = Placement.FRAME, corner = Corner.BL,
            text = "Wasserzeichen", template = "{text}", logo = name, sharpening = 2, quality = 84, targetBytes = 0, light = false)
        val uris = mutableListOf<android.net.Uri>()
        val resolver = app.contentResolver
        suspend fun until(condition: () -> Boolean) = withTimeout(60_000) {
            while (!withContext(Dispatchers.Main) { condition() }) delay(20)
        }
        try {
            for (i in 1..3) {
                val values = ContentValues().apply { put("_display_name", "PZT-QA-${java.util.UUID.randomUUID()}.jpg"); put("mime_type", "image/jpeg") }
                val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
                uris += uri
                inst.context.assets.open("label.jpg").use { input -> resolver.openOutputStream(uri)!!.use(input::copyTo) }
            }
            suspend fun start(inputs: List<android.net.Uri>) {
                withContext(Dispatchers.Main) { model.openShared(inputs) }
                until { model.result != null && !model.busy }
            }
            withContext(Dispatchers.Main) { model.applyProfile(settings) }
            start(uris)
            withContext(Dispatchers.Main) { model.prepareShare() }
            until { model.pendingShare != null || model.message != null }
            val files = checkNotNull(model.pendingShare)
            assertEquals(3, files.size)
            assertEquals(3, files.toSet().size)
            for (f in files) {
                val bmp = BitmapFactory.decodeFile(f.path)
                assertEquals(1280, bmp.width)
                assertTrue(bmp.height > 960)
                var magenta = 0
                var white = 0
                for (y in 968 until bmp.height) for (x in 0 until bmp.width step 2) {
                    val c = bmp.getPixel(x,y)
                    if (Color.red(c)>220 && Color.blue(c)>220 && Color.green(c)<80) magenta++
                    if (Color.red(c)>235 && Color.blue(c)>235 && Color.green(c)>235) white++
                }
                assertTrue(magenta > 10 && white > 10)
                bmp.recycle()
            }
            withContext(Dispatchers.Main) { model.finishShare(false) }
            until { files.drop(1).none { it.exists() } }
            start(uris + android.net.Uri.parse("content://missing.invalid/photo"))
            val exports = File(app.cacheDir, "exports")
            val before = exports.listFiles()!!.toSet()
            withContext(Dispatchers.Main) { model.prepareShare() }
            until { model.message != null }
            assertTrue(model.message!!.contains("Bild 4 von 4"))
            assertNull(model.pendingShare)
            until { exports.listFiles()!!.toSet() == before }
            withContext(Dispatchers.Main) { model.prepareShare(); model.cancelShare() }
            assertNull(model.pendingShare)
            assertNull(model.batchPosition)
        } finally {
            withContext(Dispatchers.Main) { model.clearPhoto(); model.applyProfile(previous) }
            uris.forEach { resolver.delete(it, null, null) }
            logoFile.delete()
        }
    }
}

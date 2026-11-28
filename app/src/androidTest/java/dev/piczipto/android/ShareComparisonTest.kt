package dev.piczipto.android

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.unit.IntSize
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.metadata.readMetadata
import dev.piczipto.android.processing.process
import dev.piczipto.android.profile.Placement
import dev.piczipto.android.profile.Profile
import dev.piczipto.android.ui.comparisonCrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ShareComparisonTest {
    @Test fun orderedStreamsAndClipData() {
        val a = Uri.parse("content://test/one")
        val b = Uri.parse("content://test/two")
        val c = Uri.parse("content://test/three")
        val multiple = Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(a, b))
        multiple.clipData = ClipData.newRawUri("photos", b).also { it.addItem(ClipData.Item(c)) }
        assertEquals(listOf(a, b, c), sharedImages(multiple))
        multiple.removeExtra(Intent.EXTRA_STREAM)
        assertEquals(listOf(b, c), sharedImages(multiple))
        assertEquals(listOf(a), sharedImages(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, a)))
    }

    @Test fun transparentPngAndWebpProduceOpaqueJpegs() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawRect(32f, 0f, 64f, 32f, Paint().apply { color = Color.BLUE })
        @Suppress("DEPRECATION")
        val formats = listOf(Bitmap.CompressFormat.PNG, Bitmap.CompressFormat.WEBP)
        for (format in formats) {
            val input = File.createTempFile("transparent", null, app.cacheDir)
            input.outputStream().use { assertTrue(bitmap.compress(format, 100, it)) }
            val result = process(app, SourcePhoto(input, readMetadata(input, "")), Profile(placement = Placement.OFF))
            val decoded = BitmapFactory.decodeFile(result.file.path)
            assertEquals(Color.WHITE, decoded.getPixel(8, 16))
            assertTrue(Color.blue(decoded.getPixel(48, 16)) > 240)
            decoded.recycle()
            input.delete()
            result.file.delete()
        }
        bitmap.recycle()
    }

    @Test fun sameOrientedCropAtDifferentResolutionsAndWhiteOnBlackCaption() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File.createTempFile("crop-", ".jpg", app.cacheDir)
        val input = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        input.eraseColor(Color.RED)
        Canvas(input).drawRect(1000f, 0f, 2000f, 1000f, Paint().apply { color = Color.BLUE })
        source.outputStream().use { input.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        input.recycle()
        ExifInterface(source).apply { setAttribute(ExifInterface.TAG_ORIENTATION, "6"); saveAttributes() }
        val result = process(app, SourcePhoto(source, readMetadata(source, "")),
            Profile(edge = 1280, placement = Placement.FRAME, text = "TEST", font = 6))
        assertEquals(640, result.photoSize.width)
        assertEquals(1280, result.photoSize.height)
        val output = BitmapFactory.decodeFile(result.file.path)
        val pixels = IntArray(result.size.width * (result.size.height - result.photoSize.height))
        output.getPixels(pixels, 0, result.size.width, 0, result.photoSize.height, result.size.width, pixels.size / result.size.width)
        assertEquals(Color.BLACK, output.getPixel(output.width - 4, output.height - 4))
        assertTrue(pixels.any { Color.red(it) > 245 && Color.green(it) > 245 && Color.blue(it) > 245 })
        for (top in listOf(.08f, .76f)) {
            val bounds = RectF(.25f, top, .65f, top + .13f)
            val viewport = IntSize(240, 200)
            val before = comparisonCrop(source, result.original, bounds, viewport)
            val after = comparisonCrop(result.file, result.photoSize, bounds, viewport)
            for (tile in listOf(before, after)) {
                val color = tile.getPixel(tile.width / 2, tile.height / 2)
                assertTrue(if (top < .5f) Color.red(color) > 235 else Color.blue(color) > 235)
                tile.recycle()
            }
        }
        output.recycle()
        source.delete()
        result.file.delete()
        Unit
    }
}

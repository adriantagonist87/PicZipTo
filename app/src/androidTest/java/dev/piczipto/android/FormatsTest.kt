package dev.piczipto.android

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import android.provider.OpenableColumns
import androidx.compose.ui.unit.IntSize
import androidx.exifinterface.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.importphoto.sourceFromFile
import dev.piczipto.android.processing.*
import dev.piczipto.android.processing.codec.JpegXl
import dev.piczipto.android.profile.*
import dev.piczipto.android.ui.comparisonCrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.json.JSONObject
import org.junit.Test
import java.io.File

class FormatsTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val app = inst.targetContext

    @Test fun oldFormatMigratesAndPreservesProfileSettings() {
        val expected = Profile(name = "QA-Format", format = PhotoFormat.JXL, jxlEffort = 6,
            quality = 82, edge = 1600, outputSuffix = "_klein", keepExif = true, gps = true)
        val legacy = expected.json().put("format", "AVIF").put("avifSpeed", 4).put("avif444", true)
        val prefs = app.getSharedPreferences("profiles-v1", 0)
        val key = "p:" + expected.name
        val prior = prefs.getString(key, null)
        val migrated = prefs.getBoolean("migratedFormat141", false)
        try {
            prefs.edit().putString(key, legacy.toString()).remove("migratedFormat141").apply()
            assertEquals(expected, ProfileStore(app).load(expected.name))
            val stored = JSONObject(prefs.getString(key, null)!!)
            assertEquals("JXL", stored.getString("format"))
            assertFalse(stored.has("avifSpeed") || stored.has("avif444"))
            assertEquals(expected, profileFrom(legacy, Profile(name = expected.name)))
            assertEquals(PhotoFormat.JPEG, profileFrom(JSONObject(), Profile()).format)
        } finally {
            prefs.edit().putString(key, prior).putBoolean("migratedFormat141", migrated).apply()
        }
    }

    @Test fun shareTargetMatchesSupportedImagesAndMixedSelections() {
        for (action in listOf(Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
            fun matches(type: String) = app.packageManager.queryIntentActivities(
                Intent(action).setType(type).setPackage(app.packageName), PackageManager.MATCH_DEFAULT_ONLY
            ).isNotEmpty()
            for (type in listOf("image/jpeg", "image/jxl", "image/heic", "image/heif", "image/png", "image/webp", "image/*")) {
                assertTrue(type, matches(type))
            }
            assertFalse(matches("image/avif"))
        }
    }

    @Test fun jpegXl() = runBlocking {
        val format = PhotoFormat.JXL
        val input = File.createTempFile("qa-formats-", ".jpg", app.cacheDir)
        inst.context.assets.open("label-gps.jpg").use { data -> input.outputStream().use(data::copyTo) }
        ExifInterface(input).apply {
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2001:02:03 04:05:06")
            setAttribute(ExifInterface.TAG_MODEL, "QA")
            saveAttributes()
        }
        val source = sourceFromFile(input, "QA.jpg", null, false)
        val profile = Profile(format = format, jxlEffort = 3,
            quality = 100, placement = Placement.OFF, outputSuffix = "_klein")
        assertEquals(profile, profileFrom(profile.json(), Profile()))
        val result = process(app, source, profile)
        assertEquals("QA_klein." + format.extension, result.file.name)
        assertTrue(JpegXl.matches(result.file))
        val reopened = sourceFromFile(result.file, result.file.name, null, false)
        assertEquals(source.metadata.gps, reopened.metadata.gps)
        assertEquals(source.metadata.captured, reopened.metadata.captured)
        assertEquals("QA", reopened.metadata.model)
        val original = renderPhoto(app, source, profile).bitmap
        assertTrue("JXL Q100 pixels", original.sameAs(reopened.decoded!!))
        original.recycle()
        val tile = comparisonCrop(result.file, result.photoSize, RectF(.2f, .2f, .7f, .7f), IntSize(70, 60), result.decodedOutput)
        assertTrue(tile.width > 1 && tile.height > 1)
        val reencoded = process(app, reopened, profile.copy(format = PhotoFormat.JPEG, sharpening = 1))
        assertNotNull(ExifInterface(reencoded.file).latLong)

        val settings = profile.copy(quality = 55, jxlEffort = 6, keepExif = false)
        val second = encodeForShare(app, source, settings, exportName("QA-2.jpg", settings))
        assertTrue("Quality setting changes size", second.length() < result.file.length())
        assertNull(sourceFromFile(second, second.name, null, false).metadata.latitude)
        val share = shareImages(app, listOf(result.file, second))
        assertEquals(format.mime, share.type)
        assertEquals(2, share.clipData!!.itemCount)
        assertEquals(format.mime, share.clipData!!.description.getMimeType(0))
        for (i in 0..1) assertEquals(format.mime, app.contentResolver.getType(share.clipData!!.getItemAt(i).uri))
        val saved = saveImage(app, result.file)
        try {
            val fields = arrayOf(OpenableColumns.DISPLAY_NAME, "mime_type")
            app.contentResolver.query(saved, fields, null, null, null)!!.use { row ->
                assertTrue(row.moveToFirst())
                assertTrue("Saved extension: " + row.getString(0), row.getString(0).endsWith("." + format.extension))
                val indexed = row.getString(1)
                if (saved.pathSegments.contains("downloads")) {
                    assertTrue(indexed == format.mime || indexed == "application/octet-stream")
                } else assertEquals(format.mime, indexed)
            }
            app.contentResolver.openInputStream(saved)!!.use { assertArrayEquals(result.file.readBytes(), it.readBytes()) }
        } finally { app.contentResolver.delete(saved, null, null) }
        val target = result.file.length() - 1
        val fitted = process(app, source, profile.copy(targetBytes = target))
        assertTrue(fitted.targetMet && fitted.quality < 100 && fitted.file.length() <= target)
        val qa = File(app.filesDir, "qa-formats").apply { mkdirs() }
        result.file.copyTo(File(qa, "fixture." + format.extension), overwrite = true)
        listOf(result.file, second, reencoded.file, fitted.file).forEach(::deleteExportFile)
        input.delete()
        Unit
    }
}

package dev.piczipto.android

import android.graphics.*
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.importphoto.*
import dev.piczipto.android.metadata.*
import dev.piczipto.android.processing.*
import dev.piczipto.android.processing.codec.*
import dev.piczipto.android.profile.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PipelineTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val app = inst.targetContext
    private fun asset(name: String): SourcePhoto {
        val input = File.createTempFile("fixture", null, app.cacheDir)
        inst.context.assets.open(name).use { stream -> input.outputStream().use { stream.copyTo(it) } }
        return SourcePhoto(input, readMetadata(input, name))
    }

    @Test fun captureExifDescribesTheUprightExport() = runBlocking {
        for (rotation in listOf(1, 2, 3, 6, 8)) {
            val bitmap = Bitmap.createBitmap(100, 60, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.RED)
            Canvas(bitmap).drawRect(50f, 0f, 100f, 60f, Paint().apply { color = Color.BLUE })
            val file = File.createTempFile("synthetic", ".jpg", app.cacheDir)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it) }
            val exif = ExifInterface(file)
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, rotation.toString())
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2001:02:03 04:05:06")
            exif.setLatLong(0.0, -1.25)
            exif.saveAttributes()
            val meta = readMetadata(file, "")
            assertEquals("03.02.2001", meta.date)
            assertEquals("04:05", meta.time)
            assertTrue(meta.gps.endsWith("1.25000° W"))
            val out = process(app, SourcePhoto(file, meta), Profile(placement = Placement.OFF))
            val image = BitmapFactory.decodeFile(out.file.path)
            assertEquals(if (rotation == 6 || rotation == 8) 60 else 100, image.width)
            val pixel = image.getPixel(10, 10)
            if (rotation in listOf(1, 6)) assertTrue(Color.red(pixel) > 200) else assertTrue(Color.blue(pixel) > 200)
            val written = ExifInterface(out.file)
            assertArrayEquals(doubleArrayOf(0.0, -1.25), written.latLong, 0.000001)
            assertEquals("2001:02:03 04:05:06", written.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
            assertEquals(1, written.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
            assertEquals(image.width, written.getAttributeInt(ExifInterface.TAG_PIXEL_X_DIMENSION, 0))
            assertEquals(image.height, written.getAttributeInt(ExifInterface.TAG_PIXEL_Y_DIMENSION, 0))
            assertEquals(1, out.attempts)
            image.recycle(); bitmap.recycle(); out.file.delete(); file.delete()
        }
    }

    @Test fun captureDataSurvivesBothEncodersAndCountsTowardsSizeTarget() = runBlocking {
        val file = asset("label-gps.jpg").file
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2001:02:03 04:05:06")
            setAttribute(ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, "045")
            setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, "+05:30")
            setAttribute(ExifInterface.TAG_MAKE, "QA")
            setAttribute(ExifInterface.TAG_MODEL, "Testkamera")
            setAttribute(ExifInterface.TAG_EXPOSURE_TIME, "1/180")
            setAttribute(ExifInterface.TAG_F_NUMBER, "17/10")
            setAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, "23")
            setAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, "50")
            setAltitude(-12.25)
            saveAttributes()
        }
        val source = SourcePhoto(file, readMetadata(file, "Probe.jpg"))
        val oldProfile = Profile(quality = 100, placement = Placement.FRAME).json().apply { remove("keepExif") }
        val profile = profileFrom(oldProfile, Profile())
        assertTrue(profile.keepExif)
        assertFalse(profile.gps)
        for (native in listOf(false, true)) {
            val p = profile.copy(native = native)
            val result = process(app, source, p)
            val saved = saveImage(app, result.file)
            try {
                val actual = app.contentResolver.openInputStream(saved)!!.use { android.media.ExifInterface(it) }
                val coords = FloatArray(2)
                assertTrue(actual.getLatLong(coords))
                assertArrayEquals(floatArrayOf(1.2f, -2.5f), coords, 0.000001f)
                assertEquals(-12.25, actual.getAltitude(0.0), 0.00001)
                assertEquals("2001:02:03 04:05:06", actual.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
                assertEquals("045", actual.getAttribute(ExifInterface.TAG_SUBSEC_TIME_ORIGINAL))
                assertEquals("+05:30", actual.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL))
                assertEquals("QA", actual.getAttribute(ExifInterface.TAG_MAKE))
                assertEquals("Testkamera", actual.getAttribute(ExifInterface.TAG_MODEL))
                assertEquals(1.0 / 180, actual.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0), 1e-9)
                assertEquals(1.7, actual.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0), 1e-7)
                assertEquals(23, actual.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0))
                assertEquals(50, actual.getAttributeInt(android.media.ExifInterface.TAG_ISO_SPEED_RATINGS, 0))
                assertEquals(result.size.height, actual.getAttributeInt(ExifInterface.TAG_PIXEL_Y_DIMENSION, 0))
                assertTrue(result.size.height > result.photoSize.height)
                assertFalse(actual.hasThumbnail())
                val column = android.provider.MediaStore.Images.Media.DATE_TAKEN
                app.contentResolver.query(saved, arrayOf(column), null, null, null)!!.use { row ->
                    assertTrue(row.moveToFirst())
                    val originalInstant = java.time.OffsetDateTime.parse("2001-02-03T04:05:06.045+05:30").toInstant()
                    assertEquals(originalInstant.toEpochMilli(), row.getLong(0))
                }
            } finally { app.contentResolver.delete(saved, null, null) }
            val target = result.file.length() - 1
            val smaller = process(app, source, p.copy(targetBytes = target))
            assertTrue(smaller.targetMet && smaller.file.length() <= target && smaller.quality < 100)
            assertEquals("Testkamera", ExifInterface(smaller.file).getAttribute(ExifInterface.TAG_MODEL))
            for (out in listOf(result, smaller)) { out.preview.recycle(); deleteExportFile(out.file) }
        }
        val privateProfile = profileFrom(profile.copy(keepExif = false).json(), Profile())
        assertFalse(privateProfile.keepExif)
        val stripped = process(app, source, privateProfile)
        val absent = ExifInterface(stripped.file)
        assertNull(absent.latLong)
        assertNull(absent.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        assertNull(absent.getAttribute(ExifInterface.TAG_MODEL))
        val tagless = asset("label.jpg")
        assertTrue(tagless.metadata.captureExif.isEmpty())
        val noExif = process(app, tagless, profile)
        assertNull(ExifInterface(noExif.file).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        for (out in listOf(stripped, noExif)) { out.preview.recycle(); deleteExportFile(out.file) }
        tagless.file.delete()
        file.delete()
        Unit
    }

    @Test fun importedPngSurvivesUriRevocationAndProfilesValidate() = runBlocking {
        val media = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "PicZipTo-QA-${java.util.UUID.randomUUID()}.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PicZipTo-QA")
        }
        val uri = requireNotNull(app.contentResolver.insert(media, values))
        val logo = Bitmap.createBitmap(200, 50, Bitmap.Config.ARGB_8888)
        Canvas(logo).drawRect(100f, 0f, 200f, 50f, Paint().apply { color = Color.BLUE })
        val name = try {
            app.contentResolver.openOutputStream(uri)!!.use { assertTrue(logo.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            importLogo(app, uri)
        } finally { app.contentResolver.delete(uri, null, null) }
        val file = File(app.filesDir, "logos/" + name)
        val decoded = BitmapFactory.decodeFile(file.path)
        assertEquals(200, decoded.width)
        assertEquals(50, decoded.height)
        assertEquals(0, Color.alpha(decoded.getPixel(1, 1)))
        assertEquals(255, Color.blue(decoded.getPixel(150, 20)))
        file.delete()
        val invalid = Profile().json().put("quality", 200).put("edge", -2).put("logo", "../bad.png")
        val loaded = profileFrom(invalid, Profile())
        assertEquals(100, loaded.quality)
        assertEquals(2560, loaded.edge)
        assertEquals("", loaded.logo)
        assertEquals(Profile(), profileFrom(invalid.put("version", 999), Profile()))
    }

    @Test fun frameLogoAndPersistence() = runBlocking {
        val source = asset("label.heic")
        assertTrue(source.metadata.gps.isEmpty())
        val logo = Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888)
        Canvas(logo).drawRect(40f, 0f, 80f, 40f, Paint().apply { color = Color.RED })
        val logos = File(app.filesDir, "logos").apply { mkdirs() }
        val name = java.util.UUID.randomUUID().toString() + ".png"
        File(logos, name).outputStream().use { logo.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val p = Profile(name = "QA-Profil", edge = 1280, text = "Prüfung Ω\n" + "Typenschild ".repeat(14), placement = Placement.FRAME,
            logo = name, light = true)
        val prefs = ProfileStore(app)
        val previous = prefs.active()
        try {
            prefs.save(p)
            assertEquals(p, ProfileStore(app).active())
            val out = process(app, source, p)
            assertEquals(1280, out.size.width)
            assertTrue(out.size.height > 960)
            val noStamp = process(app, source, p.copy(placement = Placement.OFF))
            assertEquals(960, noStamp.size.height)
            assertTrue(out.file.length() > 1000)
            val saved = saveImage(app, out.file)
            try {
                val imported = importPhoto(app, saved)
                assertTrue(imported.file.readBytes().contentEquals(out.file.readBytes()))
                val intent = shareImage(app, out.file)
                val uri = intent.clipData!!.getItemAt(0).uri
                assertTrue(intent.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                app.contentResolver.openInputStream(uri)!!.use { assertEquals(0xff, it.read()) }
            } finally { app.contentResolver.delete(saved, null, null) }
        } finally {
            prefs.save(previous); File(logos, name).delete()
        }
    }

    @Test fun byteTargetsAndFailures() = runBlocking {
        val src = asset("label.jpg")
        val p = Profile(edge = 1600, native = true, placement = Placement.OFF, targetBytes = 150_000, minimum = 60)
        val fits = process(app, src, p)
        assertTrue(fits.targetMet)
        assertTrue(fits.file.length() <= p.targetBytes)
        assertTrue(fits.attempts in 2..8)
        val miss = process(app, src, p.copy(targetBytes = 1000))
        assertFalse(miss.targetMet)
        assertEquals(60, miss.quality)
        assertEquals(fits.size, miss.size)
        assertTrue(miss.file.length() > 1000)
        val malformed = File.createTempFile("bad", ".jpg", app.cacheDir)
        malformed.writeText("not an image")
        assertTrue(runCatching { process(app, SourcePhoto(malformed, PhotoMetadata()), p) }.isFailure)
        assertTrue(runCatching { importPhoto(app, android.net.Uri.fromFile(malformed)) }.isFailure)
        assertTrue(runCatching { importPhoto(app, android.net.Uri.parse("content://missing.invalid/photo/1")) }.isFailure)
        assertTrue(runCatching { memoryCheck(16000, 12000) }.isFailure)
        val older = File.createTempFile("past-", ".jpg", File(app.cacheDir, "exports"))
        older.setLastModified(System.currentTimeMillis() - 72L * 3600000)
        pruneCache(app)
        assertFalse(older.exists())
        assertTrue(fits.file.exists())
    }

    @Test fun wideGamutAndHdrBecomeSdr() = runBlocking {
        val wide = Bitmap.createBitmap(256, 160, Bitmap.Config.ARGB_8888, false, ColorSpace.get(ColorSpace.Named.DISPLAY_P3))
        wide.eraseColor(Color.rgb(220, 150, 35))
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            val gain = Bitmap.createBitmap(64, 40, Bitmap.Config.ARGB_8888)
            gain.eraseColor(Color.LTGRAY)
            wide.gainmap = Gainmap(gain)
        }
        val input = File.createTempFile("wide", ".jpg", app.cacheDir)
        input.outputStream().use { assertTrue(wide.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
        val output = process(app, SourcePhoto(input, PhotoMetadata()), Profile(placement = Placement.OFF))
        val image = BitmapFactory.decodeFile(output.file.path)
        assertTrue(image.colorSpace!!.isSrgb)
        if (android.os.Build.VERSION.SDK_INT >= 34) assertFalse(image.hasGainmap())
        val pixel = image.getPixel(80, 80)
        assertTrue(Color.red(pixel) > Color.green(pixel) && Color.green(pixel) > Color.blue(pixel))
    }

    @Test fun compareEncoders() {
        val source = asset("label.jpg")
        val bitmap = renderPhoto(app, source, Profile(edge = 1600, placement = Placement.OFF)).bitmap
        val bench = File(app.filesDir, "qa-bench").apply { mkdirs() }
        val csv = File(bench, "results.csv")
        csv.writeText("encoder,quality,run,bytes,millis,width,height\n")
        if (android.os.Build.SUPPORTED_ABIS.first() == "arm64-v8a") assertTrue(Jpegli.available)
        val codecs = if (Jpegli.available) listOf(AndroidJpeg, Jpegli) else listOf(AndroidJpeg)
        for (encoder in codecs) for (q in listOf(78, 85, 88)) {
            val file = File(bench, encoder.label + "-" + q + ".jpg")
            repeat(4) { run ->
                val start = System.nanoTime()
                encoder.encode(bitmap, q, file)
                val millis = (System.nanoTime() - start) / 1_000_000
                val decoded = requireNotNull(BitmapFactory.decodeFile(file.path))
                assertEquals(bitmap.width, decoded.width)
                decoded.recycle()
                if (run > 0) csv.appendText("${encoder.label},$q,$run,${file.length()},$millis,${bitmap.width},${bitmap.height}\n")
            }
        }
        bitmap.recycle()
    }
}

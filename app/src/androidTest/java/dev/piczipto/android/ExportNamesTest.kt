package dev.piczipto.android

import android.provider.OpenableColumns
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.metadata.PhotoMetadata
import dev.piczipto.android.processing.process
import dev.piczipto.android.profile.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ExportNamesTest {
    @Test fun oldPrefixSurvivesAndCanBeCleared() {
        val old = JSONObject().put("name", "QA").put("outputName", "Alt_")
        val profile = profileFrom(old, Profile(name = "QA"))
        assertEquals("Alt_", profile.outputPrefix)
        assertEquals("", profile.outputSuffix)
        val edited = profile.copy(outputPrefix = "", outputSuffix = "_verkleinert")
        assertEquals(edited, profileFrom(edited.json(), profile))
    }

    @Test fun independentExportsCanShareANameAndSaveWithoutOverwriting() = runBlocking {
        val inst = InstrumentationRegistry.getInstrumentation()
        val app = inst.targetContext
        val input = File.createTempFile("sample-", ".heic", app.cacheDir)
        val stem = "Hof.Nord-" + System.nanoTime()
        val expected = "QA_${stem}_klein.jpg"
        val outputs = mutableListOf<File>()
        val saved = mutableListOf<android.net.Uri>()
        fun displayName(uri: android.net.Uri): String =
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                it.getString(0)
            }
        try {
            inst.context.assets.open("label.heic").use { stream -> input.outputStream().use(stream::copyTo) }
            val source = SourcePhoto(input, PhotoMetadata(filename = "$stem.HEIC"))
            val profile = Profile(edge = 1280, outputPrefix = "QA_", outputSuffix = "_klein")
            for (quality in listOf(50, 90)) {
                val result = process(app, source, profile.copy(quality = quality))
                result.preview.recycle()
                outputs.add(result.file)
                val uri = shareImage(app, result.file).clipData!!.getItemAt(0).uri
                assertEquals(expected, displayName(uri))
                assertEquals(expected, uri.lastPathSegment)
                saved.add(saveImage(app, result.file))
            }
            assertEquals(2, outputs.distinct().size)
            assertEquals(expected, displayName(saved.first()))
            assertNotEquals(expected, displayName(saved.last()))
            for ((dest, file) in saved.zip(outputs)) {
                app.contentResolver.openInputStream(dest)!!.use { assertArrayEquals(file.readBytes(), it.readBytes()) }
            }
            val expired = outputs.first()
            expired.setLastModified(System.currentTimeMillis() - 72L * 60 * 60 * 1000)
            pruneCache(app)
            assertFalse(expired.parentFile!!.exists())
            assertTrue(outputs.last().isFile)
        } finally {
            outputs.forEach(::deleteExportFile)
            saved.forEach { app.contentResolver.delete(it, null, null) }
            input.delete()
        }
    }
}

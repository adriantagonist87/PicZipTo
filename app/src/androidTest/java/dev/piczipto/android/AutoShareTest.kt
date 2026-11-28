package dev.piczipto.android

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.profile.ProfileStore
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AutoShareTest {
    @Test fun automaticBatchRestoresCancelsAndRecoversInEditor() = runBlocking {
        val inst = InstrumentationRegistry.getInstrumentation()
        val app = inst.targetContext.applicationContext as Application
        val store = ProfileStore(app)
        val previous = store.automaticSharing
        val profile = store.active()
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        val input = File.createTempFile("share-test-", ".jpg", dir)
        val uri = FileProvider.getUriForFile(app, app.packageName + ".exports", input)
        val missing = Uri.parse("content://missing.invalid/photo")
        val state = SavedStateHandle()
        lateinit var model: EditorModel
        suspend fun main(action: () -> Unit) = withContext(Dispatchers.Main) { action() }
        suspend fun until(done: () -> Boolean) = withTimeout(15_000) {
            while (!withContext(Dispatchers.Main) { done() }) delay(20)
        }
        try {
            inst.context.assets.open("label.jpg").use { data -> input.outputStream().use(data::copyTo) }
            store.automaticSharing = true
            store.save(profile.copy(targetBytes = 0, logo = ""))
            main { model = EditorModel(app, state) }
            val before = dir.listFiles()!!.toSet()
            main {
                model.openShared(listOf(uri, missing))
                assertTrue(model.automaticSession)
                assertEquals(1, model.batchPosition)
                assertNull(model.photo)
            }
            until { model.message != null }
            assertTrue(model.message!!.contains("Bild 2 von 2"))
            assertNull(model.pendingShare)
            until { dir.listFiles()!!.toSet() == before }
            main { model.reviewSelection() }
            until { model.result != null }
            assertFalse(model.automaticSession)
            main {
                model.openShared(List(8) { uri })
                model.clearPhoto()
                assertFalse(model.automaticSession)
                assertNull(model.batchPosition)
                assertNull(model.pendingShare)
                // A process that died while preparing restarts from the saved selection.
                model = EditorModel(app, SavedStateHandle(mapOf("selection" to arrayListOf(uri), "automaticSession" to true)))
            }
            until { model.pendingShare != null }
            assertNull(model.photo)
            assertEquals(1, model.pendingShare!!.size)
            main {
                model.clearPhoto()
                model.applyProfile(profile.copy(targetBytes = 1000, minimum = 85, logo = ""))
                model.openShared(listOf(uri))
            }
            until { model.message != null }
            assertTrue(model.message!!.contains("Zielgröße"))
            assertNull(model.pendingShare)
            main { model.open(uri) }
            until { model.result != null }
            assertFalse(model.automaticSession)
            main { model.clearPhoto() }
        } finally {
            store.automaticSharing = previous
            store.save(profile)
            input.delete()
        }
    }
}

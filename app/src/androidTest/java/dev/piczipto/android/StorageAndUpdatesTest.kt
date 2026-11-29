package dev.piczipto.android

import android.app.Application
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.maintenance.*
import dev.piczipto.android.profile.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class StorageAndUpdatesTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val app = inst.targetContext.applicationContext as Application
    private fun fixture(name: String) = inst.context.assets.open(name).use { it.readBytes() }

    @Test fun inPlaceBatchChecksAllInputsAndWritesExactOutput() {
        val folder = File.createTempFile("qa-original-", ".jpg", app.cacheDir)
        val valid = fixture("label-gps.jpg")
        val output = fixture("label.jpg")
        val uris = mutableListOf<android.net.Uri>()
        try {
            folder.writeBytes(valid)
            uris += saveImage(app, folder)
            folder.writeText("invalid image bytes")
            uris += saveImage(app, folder)
            folder.writeBytes(output)
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(valid)
            val hashes = listOf(hash, hash)
            val targets = originalTargets(app, uris, PhotoFormat.JPEG)
            assertThrows(ExportProblem::class.java) { replaceOriginals(app, targets, listOf(folder, folder), PhotoFormat.JPEG, hashes) }
            fun bytes(i: Int) = app.contentResolver.openInputStream(uris[i])!!.use { it.readBytes() }
            assertArrayEquals(valid, bytes(0))
            app.contentResolver.openOutputStream(uris[1], "wt")!!.use { it.write(valid) }
            assertThrows(ExportProblem::class.java) { originalTargets(app, uris, PhotoFormat.JXL) }
            assertThrows(Exception::class.java) { replaceOriginals(app, targets, listOf(folder, File(app.cacheDir, "absent-for-rollback")), PhotoFormat.JPEG, hashes) }
            assertArrayEquals(valid, bytes(0))
            assertArrayEquals(valid, bytes(1))
            replaceOriginals(app, targets, listOf(folder, folder), PhotoFormat.JPEG, hashes)
            assertArrayEquals(output, bytes(0))
            assertArrayEquals(output, bytes(1))
            assertTrue(recoveryRoot(app).listFiles().orEmpty().isEmpty())
        } finally { uris.forEach { app.contentResolver.delete(it, null, null) }; folder.delete() }
    }

    @Test fun backupIncludesEveryProfileDraftAndLogo() {
        val store = ProfileStore(app)
        val previous = store.active()
        val logos = File(app.filesDir, "logos").apply { mkdirs() }
        val logo = File(logos, java.util.UUID.randomUUID().toString() + ".png")
        val bitmap = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
        logo.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val draft = previous.copy(name = "Backup-Test", outputSuffix = "_sicherung", logo = logo.name)
        val dst = File.createTempFile("settings-", ".json", File(app.cacheDir, "exports").apply { mkdirs() })
        try {
            writeSettingsBackup(app, FileProvider.getUriForFile(app, app.packageName + ".exports", dst),
                BackupSettings(draft, null, true, true, true))
            val json = JSONObject(dst.readText())
            val profiles = json.getJSONArray("profiles")
            assertEquals(store.names().size + 1, profiles.length())
            assertTrue(json.getBoolean("weeklyUpdates") && json.getBoolean("automaticSharing") && json.getBoolean("showExportMenu"))
            assertEquals(draft.name, json.getString("activeProfile"))
            assertEquals(draft, profileFrom(profiles.getJSONObject(profiles.length()-1), Profile(name = draft.name)))
            assertArrayEquals(logo.readBytes(), android.util.Base64.decode(json.getJSONObject("logosPngBase64").getString(logo.name), 0))
        } finally { logo.delete(); dst.delete() }
    }

    @Test fun stableReleaseSelectionUsesNumericVersionsAndOfficialProject() {
        val release = JSONObject().put("tag_name", "v1.10.0").put("draft", false).put("prerelease", false)
        assertEquals("https://github.com/adriantagonist87/PicZipTo/releases/tag/v1.10.0", releasePage(release, "1.9.9"))
        assertNull(releasePage(release, "1.10.0"))
        assertNull(releasePage(release, "2.0.0"))
        assertThrows(IllegalStateException::class.java) { releasePage(release.put("draft", true), "1.0.0") }
        assertThrows(IllegalStateException::class.java) { releasePage(release.put("draft", false).put("prerelease", true), "1.0.0") }
    }
}

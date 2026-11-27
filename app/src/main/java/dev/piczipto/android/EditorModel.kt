package dev.piczipto.android

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.piczipto.android.exportphoto.pruneCache
import dev.piczipto.android.exportphoto.saveJpeg
import dev.piczipto.android.importphoto.*
import dev.piczipto.android.metadata.readMetadata
import dev.piczipto.android.processing.*
import dev.piczipto.android.profile.*
import kotlinx.coroutines.*
import java.io.File

class EditorModel(private val app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val worker = Dispatchers.IO.limitedParallelism(1)
    private val preferences = app.getSharedPreferences("profile-v1", 0)
    var profile by mutableStateOf(Profile(edge = preferences.getInt("edge", 2560), quality = preferences.getInt("quality", 88),
        date = preferences.getBoolean("date", true), time = preferences.getBoolean("time", true), gps = preferences.getBoolean("gps", false)))
        private set
    var photo by mutableStateOf<SourcePhoto?>(null)
        private set
    var result by mutableStateOf<ResultPhoto?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    private var job: Job? = null

    init {
        viewModelScope.launch(worker) { pruneCache(app) }
        saved.get<String>("source")?.let { filename ->
            val file = File(File(app.cacheDir, "sources"), File(filename).name)
            runJob {
                val restored = withContext(worker) {
                    check(file.isFile) { "Die temporäre Datei ist abgelaufen. Bitte das Foto erneut auswählen." }
                    SourcePhoto(file, readMetadata(file, saved.get<String>("name").orEmpty()))
                }
                photo = restored
                render(restored)
            }
        }
    }

    fun open(uri: Uri?) {
        clearPhoto()
        if (uri == null) { message = "Die Quelle hat kein lesbares Foto freigegeben."; return }
        runJob {
            val source = withContext(worker) { importPhoto(app, uri) }
            photo = source
            saved["source"] = source.file.name
            saved["name"] = source.metadata.filename
            render(source)
        }
    }

    private suspend fun render(source: SourcePhoto) {
        val settings = profile
        result = withContext(worker) { process(app, source, settings) }
    }

    fun applyProfile(value: Profile) {
        profile = value
        preferences.edit().putInt("edge", value.edge).putInt("quality", value.quality)
            .putBoolean("date", value.date).putBoolean("time", value.time).putBoolean("gps", value.gps).apply()
        photo?.let { source -> runJob { render(source) } }
    }

    private fun runJob(block: suspend () -> Unit) {
        cancel()
        result = null
        busy = true
        message = null
        job = viewModelScope.launch {
            try { block() }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: OutOfMemoryError) { message = "Der Arbeitsspeicher reicht nicht aus. Bitte eine kleinere Bildkante wählen." }
            catch (error: Exception) {
                message = when (error) {
                    is SecurityException -> "Die Lesefreigabe fehlt. Bitte die Datei erneut auswählen."
                    is IllegalArgumentException, is IllegalStateException -> error.message?.takeIf { !it.contains('/') }
                    else -> null
                } ?: "Die Datei konnte nicht verarbeitet werden. Bitte ein gültiges JPG oder unterstütztes HEIC wählen."
            } finally { if (isActive) busy = false }
        }
    }

    fun cancel() { job?.cancel(); busy = false }
    fun clearPhoto() {
        cancel()
        photo = null
        result = null
        message = null
        saved.remove<String>("source")
        saved.remove<String>("name")
    }
    fun save() {
        val file = result?.file ?: return
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { saveJpeg(app, file) }
                message = "JPG in Pictures/PicZipTo gespeichert."
            } catch (_: Exception) { message = "Speichern fehlgeschlagen. Bitte freien Speicher prüfen." }
            finally { saving = false }
        }
    }
}

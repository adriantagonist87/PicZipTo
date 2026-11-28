package dev.piczipto.android

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.piczipto.android.exportphoto.deleteExportFile
import dev.piczipto.android.exportphoto.nextExportName
import dev.piczipto.android.exportphoto.pruneCache
import dev.piczipto.android.exportphoto.saveImage
import dev.piczipto.android.importphoto.*
import dev.piczipto.android.processing.*
import dev.piczipto.android.profile.*
import kotlinx.coroutines.*
import java.io.File

class EditorModel(private val app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val worker = Dispatchers.IO.limitedParallelism(1)
    val profiles = ProfileStore(app)
    var profile by mutableStateOf(profiles.active())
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
    var openSequence by mutableIntStateOf(0)
        private set
    private var selection = saved.get<ArrayList<Uri>>("selection") ?: arrayListOf()
    var selectionIndex by mutableIntStateOf(saved.get<Int>("selectionIndex") ?: 0)
        private set
    val selectionSize get() = selection.size
    private var job: Job? = null
    private var sharedFile: File? = null
    private var savingFile: File? = null
    private var batchJob: Job? = null
    var batchPosition by mutableStateOf<Int?>(null)
        private set
    var pendingShare by mutableStateOf<List<File>?>(null)
        private set

    var automaticSession by mutableStateOf(saved.get<Boolean>("automaticSession") == true)
        private set

    init {
        viewModelScope.launch(worker) {
            pruneCache(app)
            val referenced = profiles.names().map { profiles.load(it).logo }.toSet()
            val yesterday = System.currentTimeMillis() - 48L * 60 * 60 * 1000
            File(app.filesDir, "logos").listFiles()?.filter { it.name !in referenced && it.lastModified() < yesterday }
                ?.forEach { it.delete() }
        }
        if (automaticSession) startBatch() else saved.get<String>("source")?.let { filename ->
            val file = File(File(app.cacheDir, "sources"), File(filename).name)
            runJob {
                val restored = withContext(worker) {
                    check(file.isFile) { "Die temporäre Datei ist abgelaufen. Bitte das Foto erneut auswählen." }
                    sourceFromFile(file, saved.get<String>("name").orEmpty(),
                        saved.get<String>("inputUri")?.let(Uri::parse), saved.get<Boolean>("originalChecked") ?: false)
                }
                photo = restored
                render(restored)
            }
        } ?: selection.getOrNull(selectionIndex)?.let(::loadPhoto)
    }

    fun open(uri: Uri) = openSelection(listOf(uri), automatic = false)

    fun openShared(uris: List<Uri>) = openSelection(uris, profiles.automaticSharing && uris.isNotEmpty())

    private fun rememberAutomaticSession(value: Boolean) {
        automaticSession = value
        saved["automaticSession"] = value
    }

    fun reviewSelection() {
        rememberAutomaticSession(false)
        selectPhoto(0)
    }

    private fun openSelection(uris: List<Uri>, automatic: Boolean) {
        selection = ArrayList(uris)
        saved["selection"] = selection
        rememberAutomaticSession(automatic)
        if (automatic) {
            clearCurrent()
            openSequence++
            selectionIndex = 0
            saved["selectionIndex"] = 0
            startBatch()
        } else selectPhoto(0)
    }

    fun selectPhoto(index: Int) {
        if (index !in selection.indices && selection.isNotEmpty()) return
        selectionIndex = index
        saved["selectionIndex"] = index
        loadPhoto(selection.getOrNull(index))
    }

    private fun loadPhoto(uri: Uri?) {
        openSequence++
        clearCurrent()
        if (uri == null) { message = "Die Quelle hat kein lesbares Foto freigegeben."; return }
        runJob {
            val source = withContext(worker) { importPhoto(app, uri) }
            rememberSource(source)
            render(source)
        }
    }

    private fun rememberSource(source: SourcePhoto) {
        photo = source
        saved["source"] = source.file.name
        saved["name"] = source.metadata.filename
        saved["inputUri"] = source.inputUri?.toString()
        saved["originalChecked"] = source.originalChecked
    }

    fun retryGps(sourceKey: String?, granted: Boolean) {
        val current = photo ?: return
        if (sourceKey != current.file.name || !current.canRequestGps) return
        val uri = current.inputUri ?: return
        if (!granted) { message = app.getString(R.string.gps_denied); return }
        runJob {
            val fresh = try {
                withContext(worker) { importPhoto(app, uri) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
            if (fresh != null && fresh.metadata.gps.isNotEmpty()) {
                rememberSource(fresh)
                viewModelScope.launch(worker) { current.file.delete() }
                render(fresh)
            } else {
                fresh?.let { viewModelScope.launch(worker) { it.file.delete() } }
                rememberSource(current.copy(originalChecked = true))
                render(current)
            }
        }
    }

    private suspend fun render(source: SourcePhoto) {
        val settings = profile
        // Cancellation may arrive after encoding, while the result is returning to the UI.
        var pending: ResultPhoto? = null
        try {
            withContext(worker) { pending = process(app, source, settings) }
            releaseResult()
            result = pending
            pending = null
        } finally {
            pending?.file?.let { file -> withContext(NonCancellable + worker) { deleteExportFile(file) } }
        }
    }

    suspend fun logo(uri: Uri) = withContext(worker) { importLogo(app, uri) }
    suspend fun preview(source: SourcePhoto, draft: Profile) = withContext(worker) { renderPhoto(app, source, draft, 900, currentCoroutineContext()::ensureActive).bitmap }
    fun applyProfile(value: Profile, renamedFrom: String? = null) {
        if (value == profile && renamedFrom == null && result != null && !busy) return
        profile = value
        profiles.save(value, renamedFrom)
        photo?.let { source -> runJob(keepPreview = true) { delay(180); render(source) } }
    }

    private fun runJob(keepPreview: Boolean = false, block: suspend () -> Unit) {
        cancelShare()
        job?.cancel()
        if (!keepPreview) releaseResult()
        busy = true
        message = null
        job = viewModelScope.launch {
            try { block() }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: OutOfMemoryError) {
                ensureActive()
                releaseResult()
                message = "Der Arbeitsspeicher reicht nicht aus. Bitte eine kleinere Bildkante wählen."
            }
            catch (error: Exception) {
                ensureActive()
                releaseResult()
                message = when (error) {
                    is SecurityException -> "Die Lesefreigabe fehlt. Bitte die Datei erneut auswählen."
                    is IllegalArgumentException, is IllegalStateException -> error.message?.takeIf { !it.contains('/') }
                    else -> null
                } ?: "Die Datei konnte nicht verarbeitet werden. Bitte ein unterstütztes Foto wählen."
            } finally { if (isActive) busy = false }
        }
    }

    fun prepareShare() {
        val current = result?.file ?: return
        if (busy || batchPosition != null || pendingShare != null) return
        if (selection.size <= 1) {
            pendingShare = listOf(current)
            return
        }
        startBatch(current)
    }

    private fun startBatch(current: File? = null) {
        val inputs = selection.toList()
        val previewIndex = selectionIndex
        val settings = profile
        batchPosition = 1
        message = null
        batchJob = viewModelScope.launch {
            val generated = mutableListOf<File>()
            var position = 1
            try {
                val files = withContext(worker) {
                    val names = sortedSetOf(String.CASE_INSENSITIVE_ORDER)
                    current?.let { names.add(it.name) }
                    inputs.mapIndexed { index, uri ->
                        ensureActive()
                        position = index + 1
                        withContext(Dispatchers.Main.immediate) { batchPosition = position }
                        if (current != null && index == previewIndex) current else {
                            val source = importPhoto(app, uri)
                            try { encodeForShare(app, source, settings, nextExportName(source.metadata.filename, settings, names)).also { file ->
                                generated.add(file)
                                if (current == null && settings.targetBytes > 0 && file.length() > settings.targetBytes)
                                    throw TargetSizeMissed()
                            } }
                            finally { source.decoded?.recycle(); source.file.delete() }
                        }
                    }
                }
                pendingShare = files
                generated.clear()
            } catch (e: CancellationException) { throw e }
            catch (_: TargetSizeMissed) {
                ensureActive()
                message = app.getString(R.string.batch_target_missed, position, inputs.size)
            }
            catch (_: Exception) { ensureActive(); message = app.getString(R.string.batch_failed, position, inputs.size) }
            catch (_: OutOfMemoryError) { ensureActive(); message = "Zu wenig Speicher für Bild $position. Bitte eine kleinere Bildkante wählen." }
            finally {
                if (isActive) batchPosition = null
                withContext(NonCancellable + worker) { generated.forEach(::deleteExportFile) }
            }
        }
    }

    private class TargetSizeMissed : Exception()

    fun finishShare(delivered: Boolean) {
        val files = pendingShare ?: return
        pendingShare = null
        val preview = result?.file
        if (delivered) sharedFile = preview
        else viewModelScope.launch(worker) { files.filter { it != preview }.forEach(::deleteExportFile) }
    }

    fun cancelShare() {
        batchJob?.cancel()
        batchPosition = null
        finishShare(false)
    }
    private fun releaseResult() {
        val old = result?.file
        result = null
        if (old != null && old != sharedFile && old != savingFile) viewModelScope.launch(worker) { deleteExportFile(old) }
        sharedFile = null
    }

    fun cancel() {
        job?.cancel()
        if (busy) releaseResult()
        busy = false
    }
    fun clearPhoto() {
        rememberAutomaticSession(false)
        selection = arrayListOf()
        selectionIndex = 0
        saved.remove<ArrayList<Uri>>("selection")
        saved.remove<Int>("selectionIndex")
        clearCurrent()
    }

    private fun clearCurrent() {
        cancelShare()
        cancel()
        photo?.file?.let { old -> viewModelScope.launch(worker) { old.delete() } }
        photo = null
        releaseResult()
        message = null
        saved.remove<String>("source")
        saved.remove<String>("name")
        saved.remove<String>("inputUri")
        saved.remove<Boolean>("originalChecked")
    }
    fun save() {
        val file = result?.file ?: return
        if (saving || busy) return
        saving = true
        savingFile = file
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) { saveImage(app, file) }
                val directory = if (uri.pathSegments.contains("downloads")) "Download" else "Pictures"
                message = "${PhotoFormat.fromName(file.name)?.title} in $directory/PicZipTo gespeichert."
            } catch (_: Exception) { message = "Speichern fehlgeschlagen. Bitte freien Speicher prüfen." }
            finally { saving = false; savingFile = null }
        }
    }
}

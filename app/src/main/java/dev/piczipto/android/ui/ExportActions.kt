package dev.piczipto.android.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import dev.piczipto.android.maintenance.BackupSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.os.Environment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.piczipto.android.EditorModel
import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.profile.PhotoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable private fun DestinationPicker(current: ExportDestination, onSelect: (ExportDestination) -> Unit,
                                          onBrowse: () -> Unit, trigger: @Composable (() -> Unit) -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var devicePicker by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
    val requestAccess = rememberStorageRequest(onReturn = {
        if (hasDeviceStorageAccess(context)) devicePicker = true
        else notice = "Für die freie Geräteordnerwahl muss der Speicherzugriff in Android aktiviert sein."
    }, onUnavailable = { notice = "Die Android-Einstellungen für den Speicherzugriff sind nicht verfügbar." })
    Box {
        trigger { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Download") }, onClick = { expanded = false; onSelect(ExportDestination.Downloads) })
            DropdownMenuItem(text = { Text("Geräteordner …") }, onClick = {
                expanded = false
                if (hasDeviceStorageAccess(context)) devicePicker = true else requestAccess()
            })
            DropdownMenuItem(text = { Text("Anderer Ordner …") }, onClick = { expanded = false; onBrowse() })
        }
    }
    if (devicePicker) DeviceFolderPicker((current as? ExportDestination.DeviceFolder)?.path, {
        devicePicker = false
        onSelect(it)
    }, { devicePicker = false })
    if (notice.isNotEmpty()) AlertDialog(onDismissRequest = { notice = "" }, text = { Text(notice) },
        confirmButton = { TextButton(onClick = { notice = "" }) { Text("Schließen") } })
}

@Composable internal fun ExportDirectory(model: EditorModel, format: PhotoFormat) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var destination by remember { mutableStateOf(model.profiles.exportDestination) }
    val tree = (destination as? ExportDestination.Tree)?.uri
    var refresh by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("") }
    val allFiles = remember(refresh) { hasDeviceStorageAccess(context) }
    val requestAccess = rememberStorageRequest({ refresh++ }, { feedback = "Die Systemeinstellungen für den Speicherzugriff fehlen." })
    val canWrite by produceState<Boolean?>(null, destination, refresh) {
        val selected = destination
        value = withContext(Dispatchers.IO) {
            when (selected) {
                is ExportDestination.DeviceFolder -> deviceDirectory(context, selected.path)?.canWrite() == true
                is ExportDestination.Tree -> writableDirectory(context, selected.uri)
                else -> Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED
            }
        }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    fun select(newTarget: ExportDestination) {
        val previous = tree
        model.profiles.exportDestination = newTarget
        destination = newTarget
        feedback = ""
        refresh++
        if (previous != null && previous != (newTarget as? ExportDestination.Tree)?.uri) runCatching { context.contentResolver.releasePersistableUriPermission(previous, rw) }
    }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) try {
            context.contentResolver.takePersistableUriPermission(uri, rw)
            select(ExportDestination.Tree(uri))
        } catch (_: SecurityException) { feedback = "Der Anbieter hat keine dauerhafte Schreibfreigabe erteilt." }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (allFiles) "● Zugriff auf alle Dateien aktiv" else "● Zugriff auf alle Dateien aus",
            Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = if (allFiles) Color(0xff17643c) else MaterialTheme.colorScheme.error)
        TextButton(onClick = requestAccess) { Text(if (allFiles) "Zugriff verwalten" else "Vollen Zugriff anfragen") }
    }
    SettingRow("Zielordner angeben") {
        DestinationPicker(destination, ::select, { choose.launch(tree) }) { open ->
            TextButton(onClick = open) { Text("Ordner wählen") }
        }
    }
    Text(directoryLabel(destination, format), style = MaterialTheme.typography.bodySmall)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(when (canWrite) { true -> "● Schreibrecht aktiv"; false -> "● Schreibrecht fehlt"; null -> "Schreibrecht wird geprüft" },
            Modifier.weight(1f), color = if (canWrite == false) MaterialTheme.colorScheme.error else Color(0xff17643c),
            style = MaterialTheme.typography.bodyMedium)
        if (tree != null) TextButton(onClick = { choose.launch(tree) }) { Text("Schreibrechte anfragen") }
        else if (destination is ExportDestination.DeviceFolder && !allFiles)
            TextButton(onClick = requestAccess) { Text("Schreibrechte anfragen") }
    }
    if (destination != ExportDestination.AppDefault) TextButton(onClick = { select(ExportDestination.AppDefault) }) { Text("App-Standard wiederherstellen") }
    if (feedback.isNotEmpty()) Text(feedback, color = MaterialTheme.colorScheme.error)
}

@Composable private fun ExportOption(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable internal fun exportAction(model: EditorModel): () -> Unit {
    var dialog by rememberSaveable(model.openSequence) { mutableStateOf("") }
    var pickerSequence by rememberSaveable { mutableStateOf<Int?>(null) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && pickerSequence == model.openSequence) model.saveBatch(ExportDestination.Tree(uri))
        pickerSequence = null
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        model.finishConsent(it.resultCode == Activity.RESULT_OK)
    }
    val request = model.writeConsent
    LaunchedEffect(request) {
        if (request != null) try {
            consent.launch(IntentSenderRequest.Builder(request.intentSender).build())
            model.consentLaunched()
        } catch (_: Exception) { model.finishConsent(false) }
    }
    val automaticMenu = model.automaticExportReady && model.message == null && pickerSequence == null
    if (dialog == "actions" || (automaticMenu && dialog.isEmpty())) {
        val destination = model.profiles.exportDestination
        Dialog(onDismissRequest = {
            dialog = ""
            if (model.automaticSession) model.clearPhoto()
        }) {
            Surface(shape = AlertDialogDefaults.shape, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
                    Text("Aktion für die Auswahl", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportOption("Originalfotos überschreiben") { dialog = "overwrite" }
                        DestinationPicker(destination, { selected ->
                            dialog = ""
                            model.saveBatch(selected)
                        }, {
                            dialog = ""
                            pickerSequence = model.openSequence
                            choose.launch((destination as? ExportDestination.Tree)?.uri)
                        }) { open -> ExportOption("Ziel auswählen", open) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ExportOption("Standardpfad verwenden") { dialog = ""; model.saveBatch(destination) }
                            Text(directoryLabel(destination, model.profile.format), Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                        }
                        ExportOption("Teilen") { dialog = ""; model.prepareShare() }
                    }
                }
            }
        }
    }
    if (dialog == "overwrite" && (!model.automaticSession || model.automaticExportReady)) {
        val transition = rememberInfiniteTransition(label = "Warnung")
        val opacity by transition.animateFloat(1f, .35f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "Warnsymbol")
        AlertDialog(onDismissRequest = { dialog = "" },
            icon = { Text("⚠️", Modifier.alpha(opacity), style = MaterialTheme.typography.headlineMedium) },
            title = { Text("Originalfotos überschreiben?") },
            text = { Text(if (model.selectionSize == 1) "Das bearbeitete Bild ersetzt das Original dauerhaft. Name und Dateiformat bleiben erhalten."
                else "Die bearbeiteten Bilder ersetzen ${model.selectionSize} Originaldateien dauerhaft. Namen und Dateiformate bleiben erhalten.") },
            confirmButton = { TextButton(onClick = { dialog = ""; model.saveBatch(overwrite = true) }) { Text("Ja, überschreiben") } },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Abbrechen") } })
    }
    return { if (model.profiles.showExportMenu) dialog = "actions" else model.prepareShare() }
}

@Composable internal fun MaintenanceSettings(model: EditorModel, settings: BackupSettings, change: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) model.backup(uri, settings)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Toggle("Beim Start wöchentlich prüfen", settings.weekly, change)
        TextButton(onClick = { model.checkUpdate(true) }, enabled = !model.checkingUpdate) { Text("Jetzt nach Updates suchen") }
        Text(if (model.checkingUpdate) "GitHub wird geprüft …" else model.updateStatus.ifEmpty {
            "Bei einer neueren stabilen Version öffnet sich das GitHub-Release."
        }, style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        TextButton(onClick = {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            choose.launch("PicZipTo-Einstellungen-$date.json")
        }, enabled = !model.backingUp) { Text("Einstellungen als JSON sichern") }
        Text(model.backupStatus.ifEmpty { "Enthält alle Profile, Logos und App-Einstellungen." },
            style = MaterialTheme.typography.bodySmall)
        val root = remember { recoveryRoot(context) }
        var backups by remember { mutableStateOf(root.walkTopDown().filter { it.isFile && it.extension in setOf("jpg", "jxl") }.toList()) }
        var recoveryMessage by remember { mutableStateOf("") }
        val recover = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
            if (tree != null) scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { backups.forEach { saveInDirectory(context, it, ExportDestination.Tree(tree)) } }.isSuccess
                }
                recoveryMessage = if (ok) "Originalkopien gesichert." else "Sicherung der Originalkopien fehlgeschlagen."
                if (ok) { backups.forEach { it.delete() }; backups = emptyList() }
            }
        }
        if (backups.isNotEmpty()) TextButton(onClick = { recover.launch(null) }) { Text("Originalkopien nach Unterbrechung retten") }
        if (recoveryMessage.isNotEmpty()) Text(recoveryMessage)
    }
}

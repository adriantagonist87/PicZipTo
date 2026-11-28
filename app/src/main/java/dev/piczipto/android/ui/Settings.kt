package dev.piczipto.android.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import dev.piczipto.android.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.piczipto.android.processing.codec.Jpegli
import dev.piczipto.android.EditorModel
import dev.piczipto.android.profile.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

private val draftSaver = Saver<Profile, String>(save = { it.json().toString() }, restore = {
    val json = JSONObject(it)
    profileFrom(json, Profile(name = json.getString("name")))
})

@Composable fun Settings(model: EditorModel, close: () -> Unit) {
    var draft by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(model.profile) }
    var renamedFrom by rememberSaveable { mutableStateOf<String?>(null) }
    var nameEdit by rememberSaveable { mutableStateOf("") }
    var newName by rememberSaveable { mutableStateOf("") }
    var loadingLogo by remember { mutableStateOf(false) }
    var targetValid by remember { mutableStateOf(true) }
    val photo = model.photo
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(photo, draft) {
        if (photo != null) {
            delay(160)
            try { preview = model.preview(photo, draft); previewError = null }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { preview = null; previewError = "Stempel passt nicht. Bitte Leiste oder kleinere Schrift wählen." }
            catch (_: OutOfMemoryError) { preview = null; previewError = "Zu wenig Speicher für die Vorschau." }
        }
    }
    val known = model.profiles.names()
    if (nameEdit.isNotEmpty()) {
        val name = newName.trim()
        AlertDialog(onDismissRequest = { nameEdit = "" }, title = { Text(nameEdit) }, text = {
            OutlinedTextField(newName, { newName = it.take(48) }, singleLine = true, label = { Text(stringResource(R.string.profile_name)) },
                isError = name.isNotEmpty() && name in known)
        }, confirmButton = {
            TextButton(onClick = {
                if (nameEdit == "Umbenennen") renamedFrom = renamedFrom ?: draft.name else renamedFrom = null
                draft = draft.copy(name = name)
                nameEdit = ""
            }, enabled = name.isNotEmpty() && name !in known) { Text(stringResource(R.string.confirm)) }
        }, dismissButton = { TextButton(onClick = { nameEdit = "" }) { Text(stringResource(R.string.cancel)) } })
    }
    Column(Modifier.fillMaxSize()) {
        if (photo != null) {
            preview?.let { Image(it.asImageBitmap(), stringResource(R.string.stamp_preview), Modifier.fillMaxWidth().height(110.dp)) }
            previewError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.edit_profile), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Panel {
                Choice(stringResource(R.string.profile), (known + draft.name).distinct(), draft.name, { it }) {
                    draft = model.profiles.load(it); renamedFrom = null
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { nameEdit = "Duplizieren"; newName = draft.name + " Kopie" }) { Text(stringResource(R.string.duplicate)) }
                    if (Profile.presets.none { it.name == draft.name }) TextButton(onClick = {
                        nameEdit = "Umbenennen"; newName = draft.name
                    }) { Text(stringResource(R.string.rename)) }
                    TextButton(onClick = { draft = Profile.presets.find { it.name == draft.name } ?: Profile(name = draft.name) }) { Text(stringResource(R.string.reset)) }
                }
            }
            CompressionControls(draft, { draft = it }) { targetValid = it }
            StampControls(model, draft, { draft = it }) { loadingLogo = it }
            ExportControls(draft) { draft = it }
        }
        Surface(shadowElevation = 3.dp) {
            Button(onClick = { model.applyProfile(draft, renamedFrom); close() }, enabled = !loadingLogo && previewError == null && targetValid,
                modifier = Modifier.fillMaxWidth().padding(12.dp)) { Text(stringResource(R.string.apply)) }
        }
    }
}

@Composable fun CompressionControls(draft: Profile, change: (Profile) -> Unit,
                                    profilePicker: (@Composable () -> Unit)? = null, onValid: (Boolean) -> Unit) {
    var unit by rememberSaveable { mutableStateOf("KB") }
    val unitBytes = if (unit == "KB") 1000L else 1_000_000L
    var targetInput by rememberSaveable(draft.name, draft.targetBytes > 0, unit) {
        mutableStateOf(java.math.BigDecimal.valueOf(draft.targetBytes).divide(java.math.BigDecimal.valueOf(unitBytes)).stripTrailingZeros().toPlainString())
    }
    val parsedTarget = targetInput.replace(',', '.').toBigDecimalOrNull()?.let {
        runCatching { it.multiply(java.math.BigDecimal.valueOf(unitBytes)).longValueExact() }.getOrNull()
    }?.takeIf { it in 1000..100_000_000 }
    SideEffect { onValid(draft.targetBytes == 0L || parsedTarget != null) }
    Panel {
        if (profilePicker == null) Text(stringResource(R.string.compression), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (profilePicker != null) Box(Modifier.weight(1f)) { profilePicker() }
            Box(Modifier.weight(1f)) {
                Choice(stringResource(R.string.max_edge), Profile.edges, draft.edge, {
                    if (it == 0) stringResource(R.string.original_size) else "$it px"
                }) { change(draft.copy(edge = it)) }
            }
        }
        if (draft.targetBytes == 0L) {
            IntSlider(stringResource(if (draft.native && Jpegli.available) R.string.jpegli_quality else R.string.jpeg_quality), draft.quality, 40..100) { change(draft.copy(quality = it)) }
        } else {
            Choice(stringResource(R.string.unit), listOf("KB", "MB"), unit, { it }) { unit = it }
            OutlinedTextField(targetInput, { input ->
                targetInput = input.filter { it.isDigit() || it == ',' || it == '.' }.take(12)
                val bytes = targetInput.replace(',', '.').toBigDecimalOrNull()?.multiply(java.math.BigDecimal.valueOf(unitBytes))
                val exact = bytes?.let { runCatching { it.longValueExact() }.getOrNull() }
                if (exact != null && exact in 1000..100_000_000) change(draft.copy(targetBytes = exact))
            }, Modifier.fillMaxWidth(), label = { Text("Zielgröße ($unit)") }, singleLine = true, isError = parsedTarget == null,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                supportingText = { Text(stringResource(R.string.target_help)) })
            IntSlider(stringResource(R.string.min_quality), draft.minimum, 40..95) { change(draft.copy(minimum = it)) }
        }
        Choice(stringResource(R.string.sharpening), listOf(0, 1, 2, 3), draft.sharpening,
            { stringResource(listOf(R.string.sharp_off, R.string.sharp_low, R.string.sharp_medium, R.string.sharp_high)[it]) }) {
            change(draft.copy(sharpening = it))
        }
        if (Jpegli.available) Choice(stringResource(R.string.encoder), listOf(false, true), draft.native, { if (it) "Jpegli" else "Android-JPEG" }) {
            change(draft.copy(native = it))
        } else Text(stringResource(R.string.encoder_fallback))
        Choice(stringResource(R.string.method), listOf(false, true), draft.targetBytes > 0, { stringResource(if (it) R.string.target_size else R.string.manual_quality) }) {
            change(draft.copy(targetBytes = if (it) 500_000L else 0L))
        }
    }
}

@Composable fun StampControls(model: EditorModel, draft: Profile, change: (Profile) -> Unit, onLoading: (Boolean) -> Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    var loadingLogo by remember { mutableStateOf(false) }
    val currentDraft by rememberUpdatedState(draft)
    val scope = rememberCoroutineScope()
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            loadingLogo = true
            try { val logo = model.logo(uri); change(currentDraft.copy(logo = logo)); error = null }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Bitte ein lesbares PNG bis 16 MiB auswählen." }
            finally { loadingLogo = false }
        }
    }
    SideEffect { onLoading(loadingLogo) }
    Panel {
        Text(stringResource(R.string.stamp_frame), style = MaterialTheme.typography.titleMedium)
        Choice(stringResource(R.string.placement), Placement.entries, draft.placement, { it.title }) {
            val corner = if (it == Placement.FRAME && draft.corner == Corner.TR) Corner.BR
                else if (it == Placement.FRAME && draft.corner == Corner.TL) Corner.BL else draft.corner
            change(draft.copy(placement = it, corner = corner))
        }
        if (draft.placement != Placement.OFF) {
            Choice(stringResource(R.string.alignment), if (draft.placement == Placement.FRAME) listOf(Corner.BL, Corner.BR) else Corner.entries,
                draft.corner, { it.title }) { change(draft.copy(corner = it)) }
            Toggle(stringResource(R.string.capture_date), draft.date) { change(draft.copy(date = it)) }
            Toggle(stringResource(R.string.capture_time), draft.time) { change(draft.copy(time = it)) }
            Toggle(stringResource(R.string.visible_gps), draft.gps) { change(draft.copy(gps = it)) }
            Text(stringResource(R.string.gps_notice))
            OutlinedTextField(draft.text, { change(draft.copy(text = it.take(1000))) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.custom_text)) })
            OutlinedTextField(draft.template, { change(draft.copy(template = it.take(500))) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.stamp_template)) },
                supportingText = { Text(stringResource(R.string.template_tokens)) })
            OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/png")) }, enabled = !loadingLogo) {
                Text(stringResource(if (draft.logo.isEmpty()) R.string.pick_logo else R.string.replace_logo))
            }
            if (draft.logo.isNotEmpty()) {
                TextButton(onClick = { change(draft.copy(logo = "")) }) { Text(stringResource(R.string.remove_logo)) }
                IntSlider(stringResource(R.string.logo_width), draft.logoSize, 5..30) { change(draft.copy(logoSize = it)) }
            }
            Choice(stringResource(R.string.colors), listOf(false, true), draft.light,
                { stringResource(if (it) R.string.light_stamp else R.string.dark_stamp) }) { change(draft.copy(light = it)) }
            IntSlider(stringResource(R.string.font_size), draft.font, 1..6) { change(draft.copy(font = it)) }
            IntSlider(stringResource(R.string.padding), draft.padding, 1..5) { change(draft.copy(padding = it)) }
            if (draft.placement == Placement.OVERLAY) IntSlider(stringResource(R.string.opacity), draft.opacity, 30..100) { change(draft.copy(opacity = it)) }
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable fun ExportControls(draft: Profile, change: (Profile) -> Unit) {
    Panel {
        Text(stringResource(R.string.export_label), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(draft.outputName, { change(draft.copy(outputName = it.take(48))) }, Modifier.fillMaxWidth(),
            singleLine = true, label = { Text(stringResource(R.string.output_name)) })
        Text(stringResource(R.string.output_destination))
        Text(stringResource(R.string.sdr_notice))
    }
}

@Composable fun IntSlider(label: String, value: Int, range: IntRange, change: (Int) -> Unit) {
    Text("$label · $value")
    Slider(value.toFloat(), { change(it.roundToInt()) }, valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = range.last - range.first - 1, modifier = Modifier.semanticsLabel(label))
}

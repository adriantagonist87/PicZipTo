package dev.piczipto.android.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import dev.piczipto.android.R
import dev.piczipto.android.exportphoto.exportName
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.piczipto.android.processing.codec.ModernCodecs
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
    var targetValid by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var automatic by rememberSaveable { mutableStateOf(model.profiles.automaticSharing) }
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
    var profileRevision by rememberSaveable { mutableIntStateOf(0) }
    val state = key(profileRevision) { rememberSaveableStateHolder() }
    var actions by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Choice(stringResource(R.string.profile), (known + draft.name).distinct(), draft.name, { it }) {
                    draft = model.profiles.load(it)
                    profileRevision++
                    renamedFrom = null
                    targetValid = true
                }
            }
            Box {
                TextButton(onClick = { actions = true }, modifier = Modifier.semanticsLabel(stringResource(R.string.profile_actions)),
                    contentPadding = PaddingValues(horizontal = 8.dp)) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                DropdownMenu(expanded = actions, onDismissRequest = { actions = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.duplicate)) }, onClick = {
                        actions = false; nameEdit = "Duplizieren"; newName = draft.name + " Kopie"
                    })
                    if (Profile.presets.none { it.name == draft.name }) DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = {
                        actions = false; nameEdit = "Umbenennen"; newName = draft.name
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.reset)) }, onClick = {
                        actions = false
                        profileRevision++
                        targetValid = true
                        draft = Profile.presets.find { it.name == draft.name } ?: Profile(name = draft.name)
                    })
                }
            }
        }
        val tabs = listOf(R.string.image_tab, R.string.stamp_tab, R.string.layout_tab, R.string.export_tab)
        SecondaryTabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, enabled = !loadingLogo) {
                    Box(Modifier.heightIn(min = 42.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            state.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> CompressionControls(draft, { draft = it }) { targetValid = it }
                    1, 2 -> StampControls(model, draft, { draft = it }, appearance = tab == 2) { loadingLogo = it }
                    3 -> {
                        Toggle(stringResource(R.string.auto_share), automatic) { automatic = it }
                        ExportControls(draft, photo?.metadata?.filename) { draft = it }
                    }
                }
            }
            if (photo != null && tab in 1..2) preview?.let {
                Image(it.asImageBitmap(), stringResource(R.string.stamp_preview), Modifier.fillMaxWidth().height(84.dp))
            }
            previewError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(onClick = {
            model.profiles.automaticSharing = automatic
            model.applyProfile(draft, renamedFrom)
            close()
        }, enabled = !loadingLogo && previewError == null && targetValid, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.apply))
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
    Column(Modifier.fillMaxWidth()) {
        profilePicker?.invoke()
        if (ModernCodecs.available) Choice("Dateiformat", PhotoFormat.entries, draft.format, { it.title }) {
            change(draft.copy(format = it))
        }
        Choice(stringResource(R.string.max_edge), Profile.edges, draft.edge, {
            if (it == 0) stringResource(R.string.original_size) else "$it px"
        }) { change(draft.copy(edge = it)) }
        if (draft.targetBytes == 0L) {
            val label = when (draft.format) {
                PhotoFormat.JPEG -> stringResource(if (draft.native && Jpegli.available) R.string.jpegli_quality else R.string.jpeg_quality)
                PhotoFormat.JXL -> "Qualität (100 = verlustfrei)"
                PhotoFormat.AVIF -> "AVIF-Qualität"
            }
            IntSlider(label, draft.quality, 40..100) { change(draft.copy(quality = it)) }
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
        when (draft.format) {
            PhotoFormat.JXL -> IntSlider("Kodieraufwand", draft.jxlEffort, 1..9) { change(draft.copy(jxlEffort = it)) }
            PhotoFormat.AVIF -> {
                IntSlider("Kodiertempo", draft.avifSpeed, 1..9) { change(draft.copy(avifSpeed = it)) }
                Choice("Farbabtastung", listOf(false, true), draft.avif444, { if (it) "4:4:4 · volle Farbe" else "4:2:0 · kompakt" }) {
                    change(draft.copy(avif444 = it))
                }
            }
            PhotoFormat.JPEG -> if (Jpegli.available) Choice(stringResource(R.string.encoder), listOf(false, true), draft.native, { if (it) "Jpegli" else "Android-JPEG" }) {
                change(draft.copy(native = it))
            } else Text(stringResource(R.string.encoder_fallback))
        }
        Choice(stringResource(R.string.method), listOf(false, true), draft.targetBytes > 0, { stringResource(if (it) R.string.target_size else R.string.manual_quality) }) {
            change(draft.copy(targetBytes = if (it) 500_000L else 0L))
        }
    }
}

@Composable fun StampControls(model: EditorModel, draft: Profile, change: (Profile) -> Unit, appearance: Boolean? = null, onLoading: (Boolean) -> Unit) {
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
    Column(Modifier.fillMaxWidth()) {
        if (appearance != true || draft.placement == Placement.OFF) Choice(stringResource(R.string.placement), Placement.entries, draft.placement, { it.title }) {
            val corner = if (it == Placement.FRAME && draft.corner == Corner.TR) Corner.BR
                else if (it == Placement.FRAME && draft.corner == Corner.TL) Corner.BL else draft.corner
            change(draft.copy(placement = it, corner = corner))
        }
        if (draft.placement != Placement.OFF && appearance != true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Flag(stringResource(R.string.date_short), draft.date) { change(draft.copy(date = it)) }
                Flag(stringResource(R.string.capture_time), draft.time) { change(draft.copy(time = it)) }
                Flag(stringResource(R.string.visible_gps), draft.gps) { change(draft.copy(gps = it)) }
            }
            if (draft.gps) Text(stringResource(R.string.gps_notice), style = MaterialTheme.typography.bodySmall)
            TextSetting(stringResource(R.string.custom_text), draft.text, 1000) { change(draft.copy(text = it)) }
            TextSetting(stringResource(R.string.stamp_template), draft.template, 500, hint = stringResource(R.string.template_tokens)) {
                change(draft.copy(template = it))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { logoPicker.launch(arrayOf("image/png")) }, enabled = !loadingLogo) {
                    Text(stringResource(if (draft.logo.isEmpty()) R.string.pick_logo else R.string.replace_logo))
                }
                if (draft.logo.isNotEmpty()) TextButton(onClick = { change(draft.copy(logo = "")) }) { Text(stringResource(R.string.remove_logo)) }
            }
        }
        if (draft.placement != Placement.OFF && appearance != false) {
            Choice(stringResource(R.string.alignment), if (draft.placement == Placement.FRAME) listOf(Corner.BL, Corner.BR) else Corner.entries,
                draft.corner, { it.title }) { change(draft.copy(corner = it)) }
            if (draft.logo.isNotEmpty()) IntSlider(stringResource(R.string.logo_width), draft.logoSize, 5..30) { change(draft.copy(logoSize = it)) }
            Choice(stringResource(R.string.colors), listOf(false, true), draft.light,
                { stringResource(if (it) R.string.light_stamp else R.string.dark_stamp) }) { change(draft.copy(light = it)) }
            IntSlider(stringResource(R.string.font_size), draft.font, 1..6) { change(draft.copy(font = it)) }
            IntSlider(stringResource(R.string.padding), draft.padding, 1..5) { change(draft.copy(padding = it)) }
            if (draft.placement == Placement.OVERLAY) IntSlider(stringResource(R.string.opacity), draft.opacity, 30..100) { change(draft.copy(opacity = it)) }
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable fun ExportControls(draft: Profile, sourceName: String?, change: (Profile) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Toggle(stringResource(R.string.keep_exif), draft.keepExif) { change(draft.copy(keepExif = it)) }
        TextSetting(stringResource(R.string.output_name), draft.outputPrefix, 48, singleLine = true) { change(draft.copy(outputPrefix = it)) }
        TextSetting(stringResource(R.string.output_suffix), draft.outputSuffix, 48, singleLine = true) { change(draft.copy(outputSuffix = it)) }
        Text(stringResource(R.string.output_example, exportName(sourceName ?: "IMG_1234.jpg", draft)), style = MaterialTheme.typography.bodySmall)
        Text(if (draft.format == PhotoFormat.JPEG) stringResource(R.string.output_destination) else "Speicherort: Pictures/PicZipTo, bei fehlender Systemunterstützung Download/PicZipTo", style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.sdr_notice), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun Flag(label: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.toggleable(value = value, role = androidx.compose.ui.semantics.Role.Checkbox) { change(it) }
        .heightIn(min = 44.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value, onCheckedChange = null)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable private fun TextSetting(label: String, value: String, limit: Int, singleLine: Boolean = false,
                                    hint: String? = null, change: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) {
        var input by rememberSaveable { mutableStateOf(value) }
        AlertDialog(onDismissRequest = { editing = false }, title = { Text(label) }, text = {
            OutlinedTextField(input, { input = it.take(limit) }, singleLine = singleLine, maxLines = if (singleLine) 1 else 5,
                supportingText = hint?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth())
        }, confirmButton = { TextButton(onClick = { change(input); editing = false }) { Text(stringResource(R.string.apply)) } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) } })
    }
    SettingRow(label) {
        TextButton(onClick = { editing = true }, modifier = Modifier.semanticsLabel(label)) {
            Text(value.ifBlank { stringResource(R.string.empty_text) }.replace('\n', ' '), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable fun IntSlider(label: String, value: Int, range: IntRange, change: (Int) -> Unit) {
    SettingRow(label, valueWeight = .6f) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(value.toFloat(), { change(it.roundToInt()) }, valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = range.last - range.first - 1, modifier = Modifier.weight(1f).semanticsLabel(label))
            Text(value.toString(), modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge)
        }
    }
}

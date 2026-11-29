package dev.piczipto.android.ui

import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.piczipto.android.EditorModel
import dev.piczipto.android.R
import dev.piczipto.android.importphoto.SourcePhoto
import dev.piczipto.android.processing.ResultPhoto
import dev.piczipto.android.profile.Profile
import java.text.NumberFormat
import java.util.Locale

private val palette = lightColorScheme(primary = Color(0xff006747), onPrimary = Color.White,
    primaryContainer = Color(0xffd5f7e3), onPrimaryContainer = Color(0xff073e2b),
    background = Color(0xfff5f8f4), surface = Color.White, onSurface = Color(0xff16281e),
    secondary = Color(0xff376451), secondaryContainer = Color(0xffd5f7e3),
    onSecondaryContainer = Color(0xff073e2b), outline = Color(0xff698176))
fun number(value: Long): String = NumberFormat.getIntegerInstance(Locale.GERMANY).format(value)
fun shortBytes(value: Long): String = if (value >= 1_000_000) String.format(Locale.GERMANY, "%.2f MB", value / 1e6)
    else String.format(Locale.GERMANY, "%.1f KB", value / 1000.0)

@Composable fun Workspace(model: EditorModel) {
    var editing by rememberSaveable(model.openSequence) { mutableStateOf(false) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) model.open(it) }
    val pick = {
        val types = mutableListOf("image/jpeg", "image/heic", "image/heif", "image/png", "image/webp", "image/jxl")
        // Some document providers classify JPEG XL as a generic file on older Android versions.
        if (!android.webkit.MimeTypeMap.getSingleton().hasMimeType("image/jxl")) types.add("application/octet-stream")
        choose.launch(types.toTypedArray())
    }
    val context = LocalContext.current
    var permissionPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val locationAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.retryGps(permissionPhoto, granted)
        permissionPhoto = null
    }
    BackHandler(editing || model.photo != null || model.selectionSize > 0 || model.busy) {
        if (editing) editing = false else if (!model.writingBatch) model.clearPhoto()
    }
    MaterialTheme(colorScheme = palette) {
        val shareAction = exportAction(model)
        if (model.automaticSession) {
            Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.Center) {
                val index = model.batchPosition
                val error = model.message
                Text(if (model.writingBatch) "Bilder werden gespeichert" else stringResource(R.string.auto_title),
                    style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                if (error == null) {
                    Text(if (model.writingBatch) "Bild ${index ?: 1} von ${model.selectionSize}"
                        else stringResource(R.string.batch_progress, index ?: model.selectionSize, model.selectionSize))
                    Spacer(Modifier.height(12.dp))
                    if (model.selectionSize == 1 && index != null) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else LinearProgressIndicator(progress = {
                        if (index == null) 1f else (index - 1f) / model.selectionSize.coerceAtLeast(1)
                    }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    if (model.automaticExportReady) TextButton(onClick = { model.message = null }) { Text("Exportaktionen öffnen") }
                    TextButton(onClick = model::reviewSelection) { Text(stringResource(R.string.open_editor)) }
                }
                if (!model.writingBatch) TextButton(onClick = model::clearPhoto) { Text(stringResource(R.string.cancel)) }
            }
            return@MaterialTheme
        }
        model.batchPosition?.let { index ->
            AlertDialog(onDismissRequest = { if (!model.writingBatch) model.cancelShare() },
                title = { Text(if (model.writingBatch) "Bilder werden gespeichert" else "Auswahl vorbereiten") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Bild $index von ${model.selectionSize}")
                    LinearProgressIndicator(progress = { (index - 1f) / model.selectionSize.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                } },
                confirmButton = { if (!model.writingBatch) TextButton(onClick = model::cancelShare) { Text(stringResource(R.string.cancel)) } })
        }
        Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding()) {
            Surface(color = Color.White) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = if (editing) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.brand_header), stringResource(R.string.app_name), Modifier.width(150.dp).height(43.dp))
                    TextButton(onClick = { editing = !editing }, enabled = !model.busy) { Text(stringResource(if (editing) R.string.close else R.string.settings)) }
                }
            }
            val photo = model.photo
            if (editing) {
                Settings(model) { editing = false }
            } else {
                if (model.selectionSize > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { model.selectPhoto(model.selectionIndex - 1) }, enabled = model.selectionIndex > 0) {
                            Text(stringResource(R.string.previous))
                        }
                        Text(stringResource(R.string.queue_position, model.selectionIndex + 1, model.selectionSize))
                        TextButton(onClick = { model.selectPhoto(model.selectionIndex + 1) }, enabled = model.selectionIndex + 1 < model.selectionSize) {
                            Text(stringResource(R.string.next_image))
                        }
                    }
                }
                if (photo != null) {
                    var targetValid by remember(photo.file) { mutableStateOf(true) }
                    var loadingLogo by remember(photo.file) { mutableStateOf(false) }
                    val result = model.result
                    EditorLayout(viewer = { modifier ->
                        PhotoPreview(photo, result, model.profile.format.title, model.busy, modifier)
                    }, controls = { modifier ->
                        ConversionControls(model, photo, result, modifier, pick, { targetValid = it }, { loadingLogo = it }) {
                            val permission = Manifest.permission.ACCESS_MEDIA_LOCATION
                            if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                                model.retryGps(photo.file.name, true)
                            } else {
                                permissionPhoto = photo.file.name
                                locationAccess.launch(permission)
                            }
                        }
                    })
                    model.message?.let { Text(it, Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.onSurface) }
                    Surface(shadowElevation = 3.dp) {
                        val ready = result != null && !model.busy && targetValid && !loadingLogo
                        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (model.busy) TextButton(model::cancel) { Text(stringResource(R.string.cancel)) }
                            OutlinedButton(onClick = model::save, enabled = ready && !model.saving, modifier = Modifier.weight(1f)) {
                                Text(stringResource(if (model.selectionSize > 1) R.string.save_current else R.string.save))
                            }
                            Button(onClick = shareAction, enabled = ready && !model.saving, modifier = Modifier.weight(1f)) {
                                Text(if (model.selectionSize > 1) stringResource(R.string.share_count, model.selectionSize) else stringResource(R.string.share))
                            }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (model.busy) Panel {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(stringResource(R.string.processing))
                            TextButton(onClick = model::cancel) { Text(stringResource(R.string.cancel)) }
                        } else {
                            Panel {
                                Text(stringResource(R.string.prepare_photo), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.home_help))
                                Button(onClick = pick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pick_photo)) }
                            }
                            Panel {
                                Text(stringResource(R.string.active_profile), style = MaterialTheme.typography.titleMedium)
                                Text(profileSummary(model.profile))
                                TextButton(onClick = { editing = true }) { Text(stringResource(R.string.edit_profile)) }
                            }
                        }
                        model.message?.let { Text(it) }
                    }
                }
            }
        }
    }
}

@Composable private fun ColumnScope.EditorLayout(viewer: @Composable (Modifier) -> Unit, controls: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (maxWidth > maxHeight && maxWidth >= 560.dp) {
            Row {
                viewer(Modifier.weight(1f).fillMaxHeight())
                controls(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            val previewHeight = maxHeight * .43f
            Column {
                viewer(Modifier.fillMaxWidth().height(previewHeight))
                controls(Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}

@Composable private fun PhotoPreview(photo: SourcePhoto, result: ResultPhoto?, selectedFormat: String, busy: Boolean, modifier: Modifier) {
    var compare by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable(photo.file.name) { mutableStateOf<String?>(null) }
    val format = result?.format?.title ?: selectedFormat
    if (expanded != null && result != null) {
        val original = expanded == "original"
        DetailView(if (original) photo.file else result.file, if (original) result.original else result.size,
            if (original) stringResource(R.string.full_original) else stringResource(R.string.full_output, format),
            if (original) photo.decoded else result.decodedOutput) { expanded = null }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            FilterChip(selected = !compare, onClick = { compare = false }, label = { Text(stringResource(R.string.preview, format)) })
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = compare, onClick = { compare = true }, label = { Text(stringResource(R.string.compare)) })
        }
        if (result != null && compare) Comparison(photo.file, result, Modifier.weight(1f), photo.decoded) { left -> expanded = if (left) "original" else "jpg" }
        else if (result != null) Image(result.preview.asImageBitmap(), stringResource(R.string.output_image, format),
            Modifier.fillMaxWidth().weight(1f).clickable(onClickLabel = stringResource(R.string.open_detail)) { expanded = "jpg" })
        else Spacer(Modifier.weight(1f))
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp).semanticsLabel(stringResource(R.string.processing)))
        else Spacer(Modifier.height(4.dp))
    }
}

@Composable private fun ConversionControls(model: EditorModel, photo: SourcePhoto, result: ResultPhoto?, modifier: Modifier,
                                          pick: () -> Unit, onTargetValid: (Boolean) -> Unit,
                                          onLogoLoading: (Boolean) -> Unit, readGps: () -> Unit) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (result != null) ResultStats(result)
        CompressionControls(model.profile, { model.applyProfile(it) }, profilePicker = {
            Choice(stringResource(R.string.profile), model.profiles.names(), model.profile.name, { it }) {
                model.applyProfile(model.profiles.load(it))
            }
        }, onValid = onTargetValid)
        var loadingLogo by remember { mutableStateOf(false) }
        var stamp by rememberSaveable { mutableStateOf(false) }
        var export by rememberSaveable { mutableStateOf(false) }
        OutlinedButton(onClick = { stamp = !stamp }, Modifier.fillMaxWidth(), enabled = !loadingLogo) { Text(stringResource(R.string.stamp_frame)) }
        if (stamp) StampControls(model, model.profile, { model.applyProfile(it) }) { loadingLogo = it; onLogoLoading(it) }
        OutlinedButton(onClick = { export = !export }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_label, model.profile.format.title)) }
        if (export) ExportControls(model.profile, photo.metadata.filename) { model.applyProfile(it) }
        val meta = photo.metadata
        Text(listOf(if (meta.captured == null) "Aufnahmezeit fehlt" else meta.date + " " + meta.time,
            stringResource(if (meta.gps.isBlank()) R.string.gps_unavailable else R.string.gps_present)).joinToString(" · "))
        if (photo.canRequestGps) {
            TextButton(onClick = readGps) { Text(stringResource(R.string.read_photo_gps)) }
        } else if (meta.gps.isBlank()) {
            Text(stringResource(R.string.gps_original_hint), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = pick) { Text(stringResource(if (meta.gps.isBlank()) R.string.pick_original else R.string.pick_another)) }
    }
}

@Composable private fun ResultStats(result: ResultPhoto) {
    val bytes = remember(result) { result.file.length() }
    val change = 100.0 * (1 - bytes.toDouble() / result.originalBytes)
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        Text(shortBytes(result.originalBytes) + " → " + shortBytes(bytes), style = MaterialTheme.typography.titleLarge)
        Text(String.format(Locale.GERMANY, "%.1f %% %s", kotlin.math.abs(change), if (change < 0) "größer" else "kleiner") +
            " · ${result.original.width} × ${result.original.height} → ${result.size.width} × ${result.size.height} px")
        Text("${result.encoder} · Q ${result.quality} · ${number(result.millis)} ms · ${result.attempts}×", style = MaterialTheme.typography.bodySmall)
        if (!result.targetMet) Text(stringResource(R.string.target_missed), color = MaterialTheme.colorScheme.error)
        Text("${number(result.originalBytes)} → ${number(bytes)} Byte", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

fun profileSummary(p: Profile) = p.name + (if (p.format == dev.piczipto.android.profile.PhotoFormat.JPEG) "" else " · " + p.format.title) + " · " + (if (p.edge == 0) "Originalgröße" else "${p.edge} px") + (if (p.targetBytes > 0) " · Ziel " + shortBytes(p.targetBytes) else " · Q " + p.quality)

@Composable fun Toggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = null)
    }
}
fun Modifier.semanticsLabel(label: String): Modifier = this.then(Modifier.semantics { contentDescription = label })

@Composable fun <T> Choice(label: String, options: List<T>, current: T, display: @Composable (T) -> String, select: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingRow(label) {
        Box {
            TextButton(onClick = { open = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(display(current) + "  ▾", maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option -> DropdownMenuItem(text = { Text(display(option)) }, onClick = { open = false; select(option) }) }
            }
        }
    }
}

@Composable fun SettingRow(label: String, valueWeight: Float = .58f, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f - valueWeight), style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.weight(valueWeight), contentAlignment = Alignment.CenterEnd) { control() }
    }
}

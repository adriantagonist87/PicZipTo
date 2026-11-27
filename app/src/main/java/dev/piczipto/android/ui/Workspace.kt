package dev.piczipto.android.ui

import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import dev.piczipto.android.profile.Profile
import java.text.NumberFormat
import java.util.Locale

private val palette = lightColorScheme(primary = Color(0xff006747), onPrimary = Color.White,
    primaryContainer = Color(0xffd5f7e3), onPrimaryContainer = Color(0xff073e2b),
    background = Color(0xfff5f8f4), surface = Color.White, onSurface = Color(0xff16281e),
    secondary = Color(0xff376451), outline = Color(0xff698176))
fun number(value: Long): String = NumberFormat.getIntegerInstance(Locale.GERMANY).format(value)
fun shortBytes(value: Long): String = if (value >= 1_000_000) String.format(Locale.GERMANY, "%.2f MB", value / 1e6)
    else String.format(Locale.GERMANY, "%.1f KB", value / 1000.0)

@Composable fun Workspace(model: EditorModel, share: () -> Unit) {
    var editing by rememberSaveable(model.openSequence) { mutableStateOf(false) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) model.open(it) }
    val pick = { choose.launch(arrayOf("image/jpeg", "image/heic", "image/heif")); Unit }
    val context = LocalContext.current
    var permissionPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val locationAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.retryGps(permissionPhoto, granted)
        permissionPhoto = null
    }
    BackHandler(editing || model.photo != null || model.busy) {
        if (editing) editing = false else model.clearPhoto()
    }
    MaterialTheme(colorScheme = palette) {
        Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding()) {
            Surface(color = Color.White) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.brand_header), stringResource(R.string.app_name), Modifier.width(150.dp).height(43.dp))
                    TextButton(onClick = { editing = !editing }, enabled = !model.busy) { Text(stringResource(if (editing) R.string.close else R.string.settings)) }
                }
            }
            if (editing) {
                Settings(model) { editing = false }
            } else {
                val result = model.result
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (result == null && !model.busy) {
                        Panel {
                            Text(stringResource(R.string.prepare_photo), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.home_help))
                            Button(onClick = pick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pick_photo)) }
                        }
                    }
                    if (model.busy) Panel {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.processing))
                        TextButton(onClick = model::cancel) { Text(stringResource(R.string.cancel)) }
                    }
                    if (result != null) {
                        Text(stringResource(R.string.preview), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        var detail by remember(result) { mutableStateOf(false) }
                        if (detail) DetailView(result) { detail = false }
                        Image(result.preview.asImageBitmap(), stringResource(R.string.output_image), Modifier.fillMaxWidth().heightIn(max = 440.dp)
                            .aspectRatio(result.preview.width.toFloat() / result.preview.height).clickable(onClickLabel = stringResource(R.string.open_detail)) { detail = true })
                        Panel {
                            Text(shortBytes(result.originalBytes) + " → " + shortBytes(result.file.length()), style = MaterialTheme.typography.titleLarge)
                            val change = 100.0 * (1 - result.file.length().toDouble() / result.originalBytes)
                            Text(String.format(Locale.GERMANY, "%.1f %% %s", kotlin.math.abs(change), if (change < 0) "größer" else "kleiner"))
                            Text("${result.original.width} × ${result.original.height} → ${result.size.width} × ${result.size.height} px")
                            Text("${result.encoder} · Q ${result.quality} · ${number(result.millis)} ms · ${result.attempts}×")
                            if (!result.targetMet) Text(stringResource(R.string.target_missed), color = MaterialTheme.colorScheme.error)
                            Text("${number(result.originalBytes)} → ${number(result.file.length())} Byte", style = MaterialTheme.typography.bodySmall)
                        }
                        val meta = model.photo?.metadata
                        Text(listOf(if (meta?.captured == null) "Aufnahmezeit fehlt" else meta.date + " " + meta.time,
                            stringResource(if (meta?.gps.isNullOrBlank()) R.string.gps_unavailable else R.string.gps_present)).joinToString(" · "))
                        val photo = model.photo
                        if (photo?.canRequestGps == true) {
                            TextButton(onClick = {
                                val permission = Manifest.permission.ACCESS_MEDIA_LOCATION
                                if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                                    model.retryGps(photo.file.name, true)
                                } else {
                                    permissionPhoto = photo.file.name
                                    locationAccess.launch(permission)
                                }
                            }) { Text(stringResource(R.string.read_photo_gps)) }
                        } else if (meta?.gps.isNullOrBlank()) {
                            Text(stringResource(R.string.gps_original_hint), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = pick) { Text(stringResource(if (meta?.gps.isNullOrBlank()) R.string.pick_original else R.string.pick_another)) }
                    }
                    if (result == null && !model.busy) Panel {
                        Text(stringResource(R.string.active_profile), style = MaterialTheme.typography.titleMedium)
                        Text(profileSummary(model.profile))
                        TextButton(onClick = { editing = true }) { Text(stringResource(R.string.edit_profile)) }
                    }

                }
                model.message?.let { Text(it, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
                if (result != null) Surface(shadowElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = model::save, enabled = !model.saving, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.save)) }
                        Button(onClick = share, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.share)) }
                    }
                }
            }
        }
    }
}

@Composable fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

fun profileSummary(p: Profile) = p.name + " · " + (if (p.edge == 0) "Originalgröße" else "${p.edge} px") + (if (p.targetBytes > 0) " · Ziel " + shortBytes(p.targetBytes) else " · Q " + p.quality)

@Composable fun Toggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = change, modifier = Modifier.semanticsLabel(label))
    }
}
fun Modifier.semanticsLabel(label: String): Modifier = this.then(Modifier.semantics { contentDescription = label })

@Composable fun <T> Choice(label: String, options: List<T>, current: T, display: @Composable (T) -> String, select: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(display(current) + "  ▾") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option -> DropdownMenuItem(text = { Text(display(option)) }, onClick = { open = false; select(option) }) }
            }
        }
    }
}

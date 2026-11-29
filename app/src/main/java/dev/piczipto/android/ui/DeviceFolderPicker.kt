package dev.piczipto.android.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.piczipto.android.exportphoto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun rememberStorageRequest(onReturn: () -> Unit, onUnavailable: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val returned by rememberUpdatedState(onReturn)
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { returned() }
    val legacy = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { returned() }
    return {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                settings.launch(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName)))
            } catch (_: ActivityNotFoundException) {
                try { settings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                catch (_: ActivityNotFoundException) { onUnavailable() }
            }
        } else if (hasDeviceStorageAccess(context)) {
            settings.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)))
        } else legacy.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
    }
}

private data class FolderListing(val name: String, val children: List<Pair<String, String>>,
                                 val parent: String?, val writable: Boolean, val error: String? = null)

@Composable internal fun DeviceFolderPicker(initial: String?, onSelect: (ExportDestination.DeviceFolder) -> Unit,
                                             dismiss: () -> Unit) {
    val context = LocalContext.current
    var path by rememberSaveable { mutableStateOf(initial) }
    val listing by key(path) {
        produceState<FolderListing?>(null) {
            val selected = path
            value = withContext(Dispatchers.IO) {
                val volumes = mountedVolumes(context)
                val roots = volumes.map { it.name to it.root.path }
                if (selected == null) return@withContext FolderListing("Speicher auswählen", roots, null, false)
                val dir = deviceDirectory(context, selected)
                if (dir == null) return@withContext FolderListing(selected, emptyList(), null, false, "Ordner oder Zugriff nicht verfügbar.")
                val isRoot = volumes.any { it.root == dir }
                val dirs = dir.listFiles { file -> file.isDirectory && file.canRead() }
                val children = dirs.orEmpty().sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                    .map { it.name to it.path }
                FolderListing(dir.path, children, if (isRoot) null else dir.parent, dir.canWrite(),
                    if (dirs == null) "Ordnerinhalt nicht lesbar." else null)
            }
        }
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text("Geräteordner auswählen") },
        text = { Column {
            Text(listing?.name ?: "Ordner wird geladen …", style = MaterialTheme.typography.bodySmall)
            if (path != null) TextButton(onClick = { path = listing?.parent }) { Text("Eine Ebene zurück") }
            listing?.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 350.dp)) {
                items(listing?.children.orEmpty(), key = { it.second }) { (name, child) ->
                    Text(name, Modifier.fillMaxWidth().clickable { path = child }.padding(vertical = 12.dp, horizontal = 8.dp))
                }
            }
        } },
        confirmButton = { TextButton(enabled = listing?.writable == true && path != null,
            onClick = { path?.let { onSelect(ExportDestination.DeviceFolder(it)) } }) { Text("Diesen Ordner verwenden") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Abbrechen") } })
}

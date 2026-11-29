package dev.piczipto.android.exportphoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.system.Os
import dev.piczipto.android.profile.PhotoFormat
import dev.piczipto.android.profile.Profile
import java.io.File
import java.io.IOException

internal fun hasDeviceStorageAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
    else Environment.isExternalStorageLegacy() &&
        context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

internal data class DeviceVolume(val name: String, val root: File)

internal fun mountedVolumes(context: Context): List<DeviceVolume> {
    val storage = context.getSystemService(StorageManager::class.java)
    return storage.storageVolumes.mapNotNull { volume ->
        if (volume.state !in setOf(Environment.MEDIA_MOUNTED, Environment.MEDIA_MOUNTED_READ_ONLY)) return@mapNotNull null
        val folder = if (Build.VERSION.SDK_INT >= 30) volume.directory
            else if (volume.isPrimary) Environment.getExternalStorageDirectory() else null
        folder?.let { DeviceVolume(volume.getDescription(context), it.absoluteFile) }
    }
}

internal fun deviceDirectory(context: Context, path: String): File? {
    if (!hasDeviceStorageAccess(context)) return null
    val dir = try { File(path).canonicalFile } catch (_: IOException) { return null }
    if (mountedVolumes(context).none { dir.toPath().startsWith(it.root.toPath()) }) return null
    return dir.takeIf { it.isDirectory }
}

internal fun saveToDeviceFolder(context: Context, source: File, target: ExportDestination.DeviceFolder): Uri {
    val dir = deviceDirectory(context, target.path)
    check(dir != null && dir.canWrite()) { "Der Geräteordner ist schreibgeschützt oder der Speicherzugriff fehlt." }
    val format = requireNotNull(PhotoFormat.fromName(source.name))
    val output = publishDeviceFile(source, dir, format)
    runCatching { MediaScannerConnection.scanFile(context, arrayOf(output.path), arrayOf(format.mime), null) }
    return Uri.fromFile(output)
}

internal fun publishDeviceFile(source: File, dir: File, format: PhotoFormat): File {
    // Finish the bytes in the same directory before publishing under a unique final name.
    val pending = File.createTempFile(".piczipto-", ".tmp", dir)
    try {
        pending.outputStream().use { out ->
            source.inputStream().use { it.copyTo(out) }
            out.fd.sync()
        }
        var output = File(dir, source.name)
        var number = 1
        while (!output.createNewFile()) {
            output = File(dir, exportName(source.name, Profile(format = format), ++number))
        }
        try { Os.rename(pending.path, output.path) }
        catch (failure: Throwable) { output.delete(); throw failure }
        return output
    } finally { pending.delete() }
}

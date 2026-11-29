package dev.piczipto.android.exportphoto

import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.system.Os
import android.system.OsConstants
import dev.piczipto.android.processing.codec.JpegXl
import dev.piczipto.android.profile.PhotoFormat
import java.io.File
import java.io.FileDescriptor
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

internal class WriteConsent(val intent: PendingIntent, val items: List<Uri>) : Exception()
internal class ExportProblem(message: String) : IOException(message)

private fun mediaItem(uri: Uri): Boolean = uri.authority == MediaStore.AUTHORITY &&
    uri.pathSegments.let { it.size >= 3 && it[0] !in listOf("picker", "picker_get_content", "internal") &&
        it.last().toLongOrNull() != null && ("images" in it || it[1] == "file" || it[1] == "downloads") }

private fun writeTarget(context: Context, uri: Uri): Uri {
    if (uri.authority == context.packageName + ".exports") throw ExportProblem("Eine temporäre PicZipTo-Kopie kann kein Original ersetzen.")
    val cr = context.contentResolver
    // A writable SAF or gallery URI can be used directly. Opening rw probes without truncation.
    try {
        cr.openFileDescriptor(uri, "rw")?.use { return uri }
    } catch (e: RecoverableSecurityException) {
        if (Build.VERSION.SDK_INT == 29) throw WriteConsent(e.userAction.actionIntent, listOf(uri))
    } catch (_: Exception) { /* Android may grant access to the corresponding MediaStore item. */ }
    val media = if (mediaItem(uri)) uri else runCatching { MediaStore.getMediaUri(context, uri) }.getOrNull()
    if (media != null && mediaItem(media)) return media
    throw ExportProblem("Diese Freigabe ist schreibgeschützt. Bitte die Originaldatei über „Foto auswählen“ öffnen oder einen Zielordner wählen.")
}

internal fun originalTargets(context: Context, inputs: List<Uri>, format: PhotoFormat): List<Uri> {
    val cr = context.contentResolver
    val needed = mutableListOf<Uri>()
    val targets = inputs.map { uri ->
        val name = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }.orEmpty()
        val extension = name.substringAfterLast('.', "").lowercase()
        val correct = if (format == PhotoFormat.JPEG) extension in listOf("jpg", "jpeg") else extension == "jxl"
        if (!correct) throw ExportProblem("Das Ausgabeformat passt nicht zur Originaldatei. Bitte einen Zielordner wählen oder das Ausgabeformat ändern.")
        val target = writeTarget(context, uri)
        try {
            checkNotNull(cr.openFileDescriptor(target, "rw")).close()
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= 30 && mediaItem(target)) needed.add(target)
            else if (e is RecoverableSecurityException) throw WriteConsent(e.userAction.actionIntent, listOf(uri))
            else throw ExportProblem("Für das Original fehlt die Schreibfreigabe.")
        }
        target
    }
    if (targets.distinct().size != targets.size) throw ExportProblem("Ein Original kommt mehrfach in der Auswahl vor.")
    if (needed.isNotEmpty() && Build.VERSION.SDK_INT >= 30) throw WriteConsent(MediaStore.createWriteRequest(cr, needed), needed)
    return targets
}

internal fun recoveryRoot(context: Context) = File(context.noBackupFilesDir, "original-recovery")

private data class Original(val descriptor: ParcelFileDescriptor, val copy: File)

// Positional I/O requires a seekable original. Back up the exact writable descriptor, including metadata.
private fun readOriginal(fd: FileDescriptor, destination: File?, limit: Long): ByteArray {
    val length = Os.fstat(fd).st_size
    check(length in 1..limit)
    val digest = MessageDigest.getInstance("SHA-256")
    val out = destination?.outputStream()
    try {
        var offset = 0L
        val buffer = ByteArray(65536)
        while (offset < length) {
            val n = Os.pread(fd, buffer, 0, minOf(buffer.size.toLong(), length - offset).toInt(), offset)
            check(n > 0)
            digest.update(buffer, 0, n); out?.write(buffer, 0, n)
            offset += n
        }
        out?.fd?.sync()
    } finally { out?.close() }
    return digest.digest()
}

private fun replaceContents(fd: FileDescriptor, file: File) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(65536)
    var offset = 0L
    file.inputStream().use { input ->
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
            var done = 0
            while (done < n) {
                val written = Os.pwrite(fd, buffer, done, n - done, offset + done)
                check(written > 0)
                done += written
            }
            offset += n
        }
    }
    check(offset > 0)
    Os.ftruncate(fd, offset)
    Os.fsync(fd)
    check(readOriginal(fd, null, offset).contentEquals(digest.digest()))
}

internal fun sourceDigest(file: File): ByteArray {
    val hash = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(65536)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            hash.update(buffer, 0, n)
        }
    }
    return hash.digest()
}

internal fun replaceOriginals(context: Context, targets: List<Uri>, files: List<File>, format: PhotoFormat,
                              sourceHashes: List<ByteArray>) {
    require(files.isNotEmpty() && targets.size == files.size && sourceHashes.size == targets.size)
    val folder = File(recoveryRoot(context), UUID.randomUUID().toString())
    check(folder.mkdirs())
    val originals = mutableListOf<Original>()
    var touched = 0
    var retain = false
    try {
        val identities = mutableSetOf<Pair<Long, Long>>()
        targets.forEachIndexed { index, uri ->
            val fd = checkNotNull(context.contentResolver.openFileDescriptor(uri, "rw"))
            val copy = File(folder, "Original-${index + 1}.${format.extension}")
            originals.add(Original(fd, copy))
            val stat = Os.fstat(fd.fileDescriptor)
            check(OsConstants.S_ISREG(stat.st_mode) && identities.add(stat.st_dev to stat.st_ino))
            val staging = File(folder, "copy.part")
            val originalHash = readOriginal(fd.fileDescriptor, staging, 256L * 1024 * 1024)
            if (!originalHash.contentEquals(sourceHashes[index])) throw ExportProblem(
                "Das Original unterscheidet sich von der geöffneten Freigabe. Bitte die Originaldatei erneut auswählen.")
            check(staging.renameTo(copy))
            val matches = if (format == PhotoFormat.JXL) JpegXl.matches(copy) else
                copy.inputStream().use { it.read() == 255 && it.read() == 216 && it.read() == 255 }
            if (!matches) throw ExportProblem("Der Inhalt eines Originals passt nicht zum Ausgabeformat.")
        }
        originals.forEachIndexed { i, original ->
            val current = readOriginal(original.descriptor.fileDescriptor, null, original.copy.length())
            if (!current.contentEquals(sourceHashes[i])) throw ExportProblem("Das Original wurde während der Verarbeitung geändert.")
            touched = i + 1
            replaceContents(original.descriptor.fileDescriptor, files[i])
        }
    } catch (failure: Throwable) {
        originals.take(touched).forEach {
            if (runCatching { replaceContents(it.descriptor.fileDescriptor, it.copy) }.isFailure) retain = true
        }
        if (retain) throw ExportProblem("Wiederherstellung unvollständig. Die Originalkopien können unter „Update & Backup“ gesichert werden.")
        throw failure
    } finally {
        originals.forEach { runCatching { it.descriptor.close() } }
        if (!retain) folder.deleteRecursively()
    }
}

package dev.piczipto.android.exportphoto

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import dev.piczipto.android.profile.PhotoFormat
import java.io.File

fun directoryLabel(tree: Uri?, format: PhotoFormat): String {
    if (tree == null) return if (format == PhotoFormat.JXL)
        "Pictures/PicZipTo (alternativ Download/PicZipTo)" else "Pictures/PicZipTo"
    val id = DocumentsContract.getTreeDocumentId(tree)
    return if (tree.authority == "com.android.externalstorage.documents")
        id.substringBefore(':').let { if (it == "primary") "Interner Speicher" else it } + "/" + id.substringAfter(':', "")
    else "${tree.authority} · $id"
}

private fun root(tree: Uri) = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

fun writableDirectory(context: Context, tree: Uri): Boolean = runCatching {
    context.contentResolver.query(root(tree), arrayOf(Document.COLUMN_FLAGS), null, null, null)?.use {
        it.moveToFirst() && it.getInt(0) and Document.FLAG_DIR_SUPPORTS_CREATE != 0
    } == true && context.checkUriPermission(tree, android.os.Process.myPid(), android.os.Process.myUid(),
        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == android.content.pm.PackageManager.PERMISSION_GRANTED
}.getOrDefault(false)

fun saveInDirectory(context: Context, file: File, tree: Uri?): Uri {
    if (tree == null) return saveImage(context, file)
    check(writableDirectory(context, tree)) { "Schreibrecht für den Zielordner fehlt. Bitte den Ordner erneut freigeben." }
    val cr = context.contentResolver
    val type = requireNotNull(PhotoFormat.fromName(file.name))
    val uri = checkNotNull(DocumentsContract.createDocument(cr, root(tree), type.mime, file.name)) { "Datei konnte nicht angelegt werden." }
    try {
        checkNotNull(cr.openOutputStream(uri, "w")).use { out -> file.inputStream().use { it.copyTo(out) } }
        return uri
    } catch (failure: Throwable) {
        runCatching { DocumentsContract.deleteDocument(cr, uri) }
        throw failure
    }
}

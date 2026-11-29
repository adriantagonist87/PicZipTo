package dev.piczipto.android.maintenance

import android.content.Context
import dev.piczipto.android.exportphoto.ExportDestination
import android.net.Uri
import android.util.Base64
import android.util.JsonWriter
import dev.piczipto.android.profile.Profile
import dev.piczipto.android.profile.ProfileStore
import dev.piczipto.android.profile.json
import org.json.JSONObject
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private const val PROJECT = "adriantagonist87/PicZipTo"
internal const val WEEK = 7L * 24 * 60 * 60 * 1000
internal fun releasePage(json: JSONObject, installed: String): String? {
    check(!json.getBoolean("draft") && !json.getBoolean("prerelease"))
    val tag = json.getString("tag_name")
    fun parts(value: String): List<Int> {
        require(Regex("""\d{1,8}\.\d{1,8}\.\d{1,8}""").matches(value))
        return value.split('.').map(String::toInt)
    }
    require(tag.startsWith("v"))
    val difference = parts(tag.drop(1)).zip(parts(installed)).firstOrNull { it.first != it.second }
    return if (difference != null && difference.first > difference.second) "https://github.com/$PROJECT/releases/tag/$tag" else null
}

internal fun latestUpdate(context: Context): String? {
    val current = requireNotNull(context.packageManager.getPackageInfo(context.packageName, 0).versionName)
    val connection = URL("https://api.github.com/repos/$PROJECT/releases/latest").openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "PicZipTo/$current")
        check(connection.responseCode == 200)
        val data = connection.inputStream.bufferedReader().use { input ->
            buildString {
                val chunk = CharArray(8192)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    check(length + n <= 1024 * 1024)
                    append(chunk, 0, n)
                }
            }
        }
        return releasePage(JSONObject(data), current)
    } finally { connection.disconnect() }
}

data class BackupSettings(val profile: Profile, val renamedFrom: String?, val automatic: Boolean,
                          val filepicker: Boolean, val weekly: Boolean)
internal fun writeSettingsBackup(context: Context, destination: Uri, draft: BackupSettings? = null): Int {
    val store = ProfileStore(context)
    val active = draft?.profile ?: store.active()
    val profiles = store.names().filter { it != active.name && it != draft?.renamedFrom }.map(store::load) + active
    val temp = File.createTempFile("settings-", ".json", context.cacheDir)
    try {
        val missing = writeJson(temp, context, profiles, store, active, draft)
        checkNotNull(context.contentResolver.openOutputStream(destination, "wt")).use { output ->
            temp.inputStream().use { it.copyTo(output) }
        }
        return missing
    } finally { temp.delete() }
}

private fun writeJson(file: File, context: Context, profiles: List<Profile>, store: ProfileStore,
                      active: Profile, draft: BackupSettings?): Int {
    val logos = profiles.map { it.logo }.filter(String::isNotEmpty).distinct()
    val missing = mutableListOf<String>()
    JsonWriter(file.bufferedWriter()).use { json ->
        json.setIndent("  ")
        json.beginObject().name("schemaVersion").value(1L).name("activeProfile").value(active.name)
        json.name("automaticSharing").value(draft?.automatic ?: store.automaticSharing)
        json.name("showExportMenu").value(draft?.filepicker ?: store.showExportMenu)
        val target = store.exportDestination
        json.name("exportTree").value((target as? ExportDestination.Tree)?.uri?.toString())
        json.name("exportDeviceFolder").value((target as? ExportDestination.DeviceFolder)?.path)
        json.name("exportDownloads").value(target == ExportDestination.Downloads)
        json.name("weeklyUpdates").value(draft?.weekly ?: store.weeklyUpdates)
        json.name("profiles").beginArray()
        for (profile in profiles) {
            val data = profile.json()
            json.beginObject()
            for (key in data.keys()) {
                json.name(key)
                when (val value = data.get(key)) {
                    is Boolean -> json.value(value)
                    is Number -> json.value(value)
                    else -> json.value(value.toString())
                }
            }
            json.endObject()
        }
        json.endArray().name("logosPngBase64").beginObject()
        for (name in logos) {
            val logo = File(File(context.filesDir, "logos"), name)
            if (!logo.isFile) { missing.add(name); continue }
            val bytes = logo.readBytes()
            json.name(name).value(Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
        json.endObject().name("missingLogos").beginArray()
        missing.forEach { json.value(it) }
        json.endArray().endObject()
    }
    return missing.size
}

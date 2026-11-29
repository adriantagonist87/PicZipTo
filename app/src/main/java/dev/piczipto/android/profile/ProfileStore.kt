package dev.piczipto.android.profile

import android.content.Context
import android.net.Uri
import dev.piczipto.android.exportphoto.ExportDestination
import org.json.JSONObject

fun Profile.json() = JSONObject().apply {
    put("outputPrefix", outputPrefix); put("outputSuffix", outputSuffix)
    put("format", format.name); put("jxlEffort", jxlEffort)
    put("keepExif", keepExif); put("sharpening", sharpening)
    put("version", 1); put("name", name); put("edge", edge); put("quality", quality)
    put("date", date); put("time", time); put("gps", gps); put("placement", placement.name); put("corner", corner.name)
    put("text", text); put("template", template); put("logo", logo); put("light", light); put("opacity", opacity)
    put("padding", padding); put("font", font); put("logoSize", logoSize)
    put("native", native); put("targetBytes", targetBytes); put("minimum", minimum)
}

// Also used when Android restores an editor draft from the previous version.
private fun migrateFormat(json: JSONObject): Boolean {
    if (json.optInt("version", 1) != 1) return false
    val replaced = json.optString("format") == "AVIF"
    if (replaced) json.put("format", PhotoFormat.JXL.name)
    val speed = json.remove("avifSpeed")
    val chroma = json.remove("avif444")
    return replaced || speed != null || chroma != null
}

fun profileFrom(json: JSONObject, base: Profile): Profile {
    if (json.optInt("version", 1) != 1) return base
    migrateFormat(json)
    return base.copy(
        format = PhotoFormat.entries.find { it.name == json.optString("format") } ?: base.format,
        jxlEffort = json.optInt("jxlEffort", base.jxlEffort).coerceIn(1, 9),
        keepExif = json.optBoolean("keepExif", base.keepExif),
        outputPrefix = json.optString("outputPrefix", json.optString("outputName", base.outputPrefix)).take(48),
        outputSuffix = json.optString("outputSuffix", base.outputSuffix).take(48),
        edge = json.optInt("edge", base.edge).takeIf { it in Profile.edges } ?: base.edge,
        sharpening = json.optInt("sharpening", base.sharpening).coerceIn(0, 3),
        quality = json.optInt("quality", base.quality).coerceIn(40, 100),
        date = json.optBoolean("date", base.date), time = json.optBoolean("time", base.time), gps = json.optBoolean("gps", base.gps),
        placement = Placement.entries.find { it.name == json.optString("placement") } ?: base.placement,
        corner = Corner.entries.find { it.name == json.optString("corner") } ?: base.corner,
        text = json.optString("text", base.text).take(1000), template = json.optString("template", base.template).take(500),
        logo = json.optString("logo").takeIf { it.matches(Regex("[a-f0-9-]{36}\\.png")) }.orEmpty(),
        light = json.optBoolean("light"), opacity = json.optInt("opacity", 80).coerceIn(30, 100),
        padding = json.optInt("padding", 2).coerceIn(1, 5), font = json.optInt("font", 3).coerceIn(1, 6),
        logoSize = json.optInt("logoSize", 15).coerceIn(5, 30), native = json.optBoolean("native", base.native),
        targetBytes = json.optLong("targetBytes", 0).takeIf { it in 1000..100_000_000 } ?: 0,
        minimum = json.optInt("minimum", 60).coerceIn(40, 95))
}

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profiles-v1", 0)
    init {
        if (!prefs.getBoolean("migratedFormat141", false)) {
            val edit = prefs.edit()
            for ((key, entry) in prefs.all) {
                if (!key.startsWith("p:") || entry !is String) continue
                val json = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                if (migrateFormat(json)) edit.putString(key, json.toString())
            }
            edit.putBoolean("migratedFormat141", true).apply()
        }
    }

    var automaticSharing: Boolean
        get() = prefs.getBoolean("automaticSharing", false)
        set(value) { prefs.edit().putBoolean("automaticSharing", value).apply() }
    var showExportMenu: Boolean
        get() = prefs.getBoolean("showExportMenu", false)
        set(value) { prefs.edit().putBoolean("showExportMenu", value).apply() }
    var exportDestination: ExportDestination
        get() {
            prefs.getString("exportDeviceFolder", null)?.let { return ExportDestination.DeviceFolder(it) }
            if (prefs.getBoolean("exportDownloads", false)) return ExportDestination.Downloads
            val tree = prefs.getString("exportTree", null) ?: return ExportDestination.AppDefault
            return ExportDestination.Tree(Uri.parse(tree))
        }
        set(value) {
            prefs.edit()
                .putString("exportDeviceFolder", (value as? ExportDestination.DeviceFolder)?.path)
                .putBoolean("exportDownloads", value == ExportDestination.Downloads)
                .putString("exportTree", (value as? ExportDestination.Tree)?.uri?.toString())
                .apply()
        }
    var weeklyUpdates: Boolean
        get() = prefs.getBoolean("weeklyUpdates", false)
        set(value) { prefs.edit().putBoolean("weeklyUpdates", value).apply() }
    var lastUpdateCheck: Long
        get() = prefs.getLong("lastUpdateCheck", 0)
        set(value) { prefs.edit().putLong("lastUpdateCheck", value).apply() }
    fun names() = (Profile.presets.map { it.name } + prefs.all.keys.filter { it.startsWith("p:") }.map { it.removePrefix("p:") }.sorted()).distinct()
    fun load(name: String): Profile {
        val base = Profile.presets.find { it.name == name } ?: Profile(name = name)
        return prefs.getString("p:$name", null)?.let { runCatching { profileFrom(JSONObject(it), base) }.getOrNull() } ?: base
    }
    fun active() = load(prefs.getString("active", "Schnell") ?: "Schnell")
    fun save(value: Profile, renamedFrom: String? = null) {
        val edit = prefs.edit().putString("active", value.name).putString("p:" + value.name, value.json().toString())
        if (renamedFrom != null && renamedFrom != value.name && Profile.presets.none { it.name == renamedFrom }) edit.remove("p:$renamedFrom")
        edit.apply()
    }
}

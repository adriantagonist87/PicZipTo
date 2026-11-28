package dev.piczipto.android.exportphoto

import dev.piczipto.android.profile.Profile

private val unsafe = Regex("""[\p{Cc}\p{Cs}\p{Cf}<>:"/\\|?*]""")

/** Truncate on a code point boundary so the full filename fits a filesystem component. */
private fun String.fitBytes(limit: Int): String {
    if (toByteArray(Charsets.UTF_8).size <= limit) return this
    var end = 0
    var bytes = 0
    while (end < length) {
        val cp = codePointAt(end)
        bytes += when { cp < 0x80 -> 1; cp < 0x800 -> 2; cp < 0x10000 -> 3; else -> 4 }
        if (bytes > limit) break
        end += Character.charCount(cp)
    }
    return substring(0, end)
}

internal fun exportName(original: String, profile: Profile, copyNumber: Int = 1): String {
    val leaf = original.substringAfterLast('/').substringAfterLast('\\').trim(' ', '.')
    val stem = leaf.substringBeforeLast('.', leaf).replace(unsafe, "_").trim(' ', '.').ifBlank { "Foto" }
    val rawPrefix = profile.outputPrefix.replace(unsafe, "_").trimStart(' ', '.')
    val rawSuffix = profile.outputSuffix.replace(unsafe, "_").trimEnd(' ', '.')
    val counter = if (copyNumber > 1) " ($copyNumber)" else ""
    // Keep both affixes when possible, reserving room for the first source character.
    val extension = "." + profile.format.extension
    val available = 255 - extension.length - counter.length - minOf(4, stem.toByteArray().size)
    val prefix = rawPrefix.fitBytes(maxOf(available / 2, available - rawSuffix.toByteArray().size))
    val suffix = rawSuffix.fitBytes(available - prefix.toByteArray().size)
    val ending = "$counter$suffix$extension"
    val budget = 255 - (prefix + ending).toByteArray(Charsets.UTF_8).size
    return prefix + stem.fitBytes(budget) + ending
}

internal fun nextExportName(original: String, profile: Profile, used: MutableSet<String>): String {
    var number = 1
    var candidate = exportName(original, profile)
    while (!used.add(candidate)) candidate = exportName(original, profile, ++number)
    return candidate
}

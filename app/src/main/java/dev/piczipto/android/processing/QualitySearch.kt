package dev.piczipto.android.processing

data class QualityResult(val quality: Int, val bytes: Long, val attempts: Int, val targetMet: Boolean)

/** Retains the highest fitting quality sampled, or the smallest measured file when none fits. */
suspend fun chooseQuality(manual: Int, minimum: Int, target: Long,
                          measure: suspend (Int) -> Long, retain: () -> Unit): QualityResult {
    require(manual in 40..100 && minimum in 40..95 && target >= 0)
    var best: QualityResult? = null
    var attempts = 0
    suspend fun sample(q: Int): Boolean {
        val bytes = measure(q)
        require(bytes > 0) { "Der Encoder lieferte eine leere Datei." }
        attempts++
        val fits = target == 0L || bytes <= target
        val old = best
        if (old == null || fits && (!old.targetMet || q > old.quality) || !fits && !old.targetMet && bytes < old.bytes) {
            retain()
            best = QualityResult(q, bytes, attempts, fits)
        }
        return fits
    }
    if (target == 0L) sample(manual)
    else if (!sample(100)) {
        sample(minimum)
        var low = minimum + 1
        var high = 99
        while (low <= high && attempts < 8) {
            val mid = (low + high) / 2
            if (sample(mid)) low = mid + 1 else high = mid - 1
        }
    }
    return checkNotNull(best).copy(attempts = attempts)
}

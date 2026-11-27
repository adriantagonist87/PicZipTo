package dev.piczipto.android.processing

import kotlin.math.roundToInt

data class Dimensions(val width: Int, val height: Int) {
    fun fit(edge: Int): Dimensions {
        if (edge <= 0 || maxOf(width, height) <= edge) return this
        val scale = edge.toDouble() / maxOf(width, height)
        return Dimensions((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
    }
}

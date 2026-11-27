package dev.piczipto.android

import dev.piczipto.android.profile.*
import dev.piczipto.android.processing.*
import dev.piczipto.android.metadata.*
import dev.piczipto.android.processing.codec.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class QualityStampTest {
    private fun search(target: Long, q: Int = 88) = runBlocking {
        chooseQuality(q, 60, target, { it * 100L }, {})
    }
    @Test fun searchLimitsAndSinglePass() {
        assertEquals(QualityResult(88, 8800, 1, true), search(0))
        assertEquals(87, search(8710).quality)
        assertTrue(search(8710).attempts <= 8)
        assertEquals(100, search(11000).quality)
        assertEquals(60, search(20).quality)
        assertFalse(search(20).targetMet)
    }
    @Test fun previewTokensRespectPrivacySwitches() {
        val meta = PhotoMetadata("A.JPG", LocalDateTime.of(2026, 2, 3, 4, 5), -2.0, -1.0, "Firma", "Modell")
        val p = Profile(text = "Prüfung Ω", template = "{datetime}\n{gps}\n{filename} {cameraModel}: {text}")
        assertEquals("03.02.2026 04:05\nA.JPG Modell: Prüfung Ω", stampText(p, meta))
        assertTrue(stampText(p.copy(gps = true), meta).contains("2.00000° S, 1.00000° W"))
        assertEquals("A.JPG Modell: Prüfung Ω", stampText(p.copy(date = false, time = false), meta))
        assertEquals("", stampText(Profile(), PhotoMetadata()))
    }
    @Test fun cancellationStopsSearch() = runBlocking {
        var calls = 0
        val failure = runCatching { chooseQuality(88, 60, 2000, {
            if (++calls == 2) throw kotlinx.coroutines.CancellationException()
            5000L
        }, {}) }.exceptionOrNull()
        assertTrue(failure is kotlinx.coroutines.CancellationException)
        assertEquals(2, calls)
    }
    @Test fun encoderResolution() {
        assertSame(AndroidJpeg, selectEncoder(true, false))
        assertSame(AndroidJpeg, selectEncoder(false, true))
        assertSame(Jpegli, selectEncoder(true, true))
    }
}

package dev.piczipto.android

import dev.piczipto.android.processing.Dimensions
import dev.piczipto.android.metadata.PhotoMetadata
import org.junit.Assert.*
import org.junit.Test

class GeometryTest {
    @Test fun preservesRatioAndNeverUpscales() {
        assertEquals(Dimensions(2560, 1920), Dimensions(4000, 3000).fit(2560))
        assertEquals(Dimensions(1, 2560), Dimensions(1, 15000).fit(2560))
        assertEquals(Dimensions(10, 20), Dimensions(10, 20).fit(2560))
        assertEquals(Dimensions(3000, 4000), Dimensions(3000, 4000).fit(0))
    }
    @Test fun missingAndNegativeCoordinates() {
        assertEquals("", PhotoMetadata().gps)
        assertEquals("", PhotoMetadata(latitude = 1.0).gps)
        assertEquals("0.00000° N, 1.25000° W", PhotoMetadata(latitude = 0.0, longitude = -1.25).gps)
    }
}

package dev.piczipto.android

import dev.piczipto.android.exportphoto.*
import dev.piczipto.android.profile.Profile
import org.junit.Assert.*
import org.junit.Test

class ExportNameTest {
    private val defaults = Profile()

    @Test fun originalAndOptionalAffixes() {
        val source = "Hof.Nord 01.HEIC"
        assertEquals("Hof.Nord 01.jpg", exportName(source, defaults))
        assertEquals("QA_Hof.Nord 01.jpg", exportName(source, defaults.copy(outputPrefix = "QA_")))
        assertEquals("Hof.Nord 01_klein.jpg", exportName(source, defaults.copy(outputSuffix = "_klein")))
        assertEquals("QA_Hof.Nord 01_klein.jpg", exportName(source, defaults.copy(outputPrefix = "QA_", outputSuffix = "_klein")))
        assertEquals("Foto.jpg", exportName("", defaults))
        assertEquals("Tür.jpg", exportName("Tür", defaults))
    }

    @Test fun safeNamesAndNumberingFitOneComponent() {
        val profile = defaults.copy(outputSuffix = "_klein")
        val used = sortedSetOf(String.CASE_INSENSITIVE_ORDER)
        assertEquals("Ä_klein.jpg", nextExportName("../Ä.PNG", profile, used))
        assertEquals("ä (2)_klein.jpg", nextExportName("ä.heic", profile, used))
        assertEquals("A_B_C_.jpg", exportName("A:B.jpeg", defaults.copy(outputSuffix = "/C\\")))
        val long = exportName("🌲".repeat(80) + ".jpg", defaults.copy(outputPrefix = "長".repeat(48), outputSuffix = "字".repeat(48)), 34)
        assertTrue(long.toByteArray().size <= 255)
        assertTrue(long.contains("🌲 (34)"))
        assertTrue(long.endsWith("字.jpg"))
        assertEquals(long, long.toByteArray().toString(Charsets.UTF_8))
    }
}

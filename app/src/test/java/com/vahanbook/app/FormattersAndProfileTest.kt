package com.vahanbook.app

import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.resolvePartnerDisplayName
import com.vahanbook.app.ui.components.parseMonthYearOrDefault
import com.vahanbook.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersAndProfileTest {

    @Test
    fun sanitizeVehicleNumber_stripsNonAlphanumericAndUppercases() {
        assertEquals("", Formatters.sanitizeVehicleNumber(""))
        assertEquals("MH09GC1111", Formatters.sanitizeVehicleNumber("MH09GC1111"))
        assertEquals("MH09GC1111", Formatters.sanitizeVehicleNumber("mh-09 gc 1111"))
        assertEquals("MH09GC1111", Formatters.sanitizeVehicleNumber("MH-09-GC-1111"))
        assertEquals("MH09A1234", Formatters.sanitizeVehicleNumber("mh09a1234"))
        assertEquals("22BH1234AA", Formatters.sanitizeVehicleNumber("22-BH-1234-AA"))
        assertEquals("TEMP1234", Formatters.sanitizeVehicleNumber("temp 1234!"))
    }

    @Test
    fun resolvePartnerDisplayName_resolvesEmailAndUidToProfileName() {
        val profiles = listOf(
            PartnerProfile(uid = "u1", name = "Raviraj", email = "raviraj@vahanbook.app"),
            PartnerProfile(uid = "u2", name = "Suresh", email = "suresh@vahanbook.app")
        )

        assertEquals("Raviraj", resolvePartnerDisplayName("raviraj@vahanbook.app", profiles))
        assertEquals("Suresh", resolvePartnerDisplayName("SURESH@VAHANBOOK.APP", profiles))
        assertEquals("Raviraj", resolvePartnerDisplayName("u1", profiles))
        assertEquals("unknown@vahanbook.app", resolvePartnerDisplayName("unknown@vahanbook.app", profiles))
        assertEquals("Partner", resolvePartnerDisplayName("", profiles))
    }

    @Test
    fun parseMonthYearOrDefault_handlesStrictAndLegacyFormats() {
        assertEquals(4 to 2021, parseMonthYearOrDefault("04-2021", 1, 2026))
        assertEquals(8 to 2023, parseMonthYearOrDefault("08/2023", 1, 2026))
        assertEquals(4 to 2021, parseMonthYearOrDefault("Apr 2021", 1, 2026))
        assertEquals(12 to 2022, parseMonthYearOrDefault("December 2022", 1, 2026))
        assertEquals(6 to 2026, parseMonthYearOrDefault("", 6, 2026))
    }
}

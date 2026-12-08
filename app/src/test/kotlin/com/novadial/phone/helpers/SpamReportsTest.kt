package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpamReportsTest {
    @Test
    fun `US numbers are matched by their ten digits`() {
        assertEquals("2025550199", SpamReports.normalize("+1 (202) 555-0199"))
        assertEquals("2025550199", SpamReports.normalize("202-555-0199"))
        assertNull(SpamReports.normalize("+44 20 7946 0958"))
        assertNull(SpamReports.normalize(""))
    }

    @Test
    fun `reported numbers are read from an FTC page`() {
        val body = """{"data":[{"attributes":{"company-phone-number":"2025550199"}},
            {"attributes":{"company-phone-number":""}},{"attributes":{}}],"meta":{}}"""
        assertEquals(listOf("2025550199"), FtcReports.parseNumbers(body))
    }
}

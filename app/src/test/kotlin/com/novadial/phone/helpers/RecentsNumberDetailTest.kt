package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsNumberDetailTest {
    private fun several(mode: Int) = RecentsNumberDetail.text(mode, "Work", "202-555-0101", "Work", "202-555-0101")
    private fun single(mode: Int) = RecentsNumberDetail.text(mode, "", "", "Mobile", "202-555-0102")

    @Test
    fun `a contact with several numbers shows what was chosen`() {
        assertEquals("", several(NUMBER_DETAIL_NONE))
        assertEquals("Work", several(NUMBER_DETAIL_LABEL))
        assertEquals("202-555-0101", several(NUMBER_DETAIL_NUMBER))
        assertEquals("Work · 202-555-0101", several(NUMBER_DETAIL_BOTH))
    }

    @Test
    fun `a contact with one number shows it too, but not its label alone`() {
        assertEquals("", single(NUMBER_DETAIL_NONE))
        assertEquals("", single(NUMBER_DETAIL_LABEL))
        assertEquals("202-555-0102", single(NUMBER_DETAIL_NUMBER))
        assertEquals("Mobile · 202-555-0102", single(NUMBER_DETAIL_BOTH))
    }

    @Test
    fun `a caller who is not a contact shows nothing`() {
        assertEquals("", RecentsNumberDetail.text(NUMBER_DETAIL_BOTH, "", "", "", ""))
    }
}

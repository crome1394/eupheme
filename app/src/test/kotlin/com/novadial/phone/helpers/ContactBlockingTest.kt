package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContactBlockingTest {
    @Test
    fun `every number once, without punctuation`() {
        assertEquals(
            listOf("2025550199", "+12025550123", "18005550100"),
            ContactBlocking.dialable(listOf("202-555-0199", "(202) 555 0199", "+1 202-555-0123", "1-800-555-0100", " ", ""))
        )
    }
}

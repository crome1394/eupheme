package com.novadial.phone.helpers

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BlockedDatesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the date is found however the number is written`() {
        BlockedDates.remember(context, "202-555-0199", 1000L)
        assertEquals(1000L, BlockedDates.get(context, "+12025550199"))
        assertNull(BlockedDates.get(context, "2025550123"))
        BlockedDates.forget(context, "(202) 555-0199")
        assertNull(BlockedDates.get(context, "202-555-0199"))
    }

    @Test
    fun `a pattern has its own date`() {
        BlockedDates.remember(context, "*2025550199*", 2000L)
        assertNull(BlockedDates.get(context, "2025550199"))
        assertEquals(2000L, BlockedDates.get(context, "*2025550199*"))
    }

    @Test
    fun `dates of numbers unblocked elsewhere are dropped`() {
        BlockedDates.remember(context, "2025550101", 1L)
        BlockedDates.remember(context, "2025550102", 2L)
        BlockedDates.keepOnly(context, listOf("+12025550102"))
        assertNull(BlockedDates.get(context, "2025550101"))
        assertEquals(2L, BlockedDates.get(context, "2025550102"))
    }
}

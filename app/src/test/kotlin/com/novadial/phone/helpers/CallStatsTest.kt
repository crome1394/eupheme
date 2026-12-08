package com.novadial.phone.helpers

import android.provider.CallLog.Calls
import org.junit.Assert.assertEquals
import org.junit.Test

class CallStatsTest {
    @Test
    fun `counts each type and adds up talk time`() {
        val counts = CallStats.count(
            listOf(
                Calls.INCOMING_TYPE to 60, Calls.ANSWERED_EXTERNALLY_TYPE to 30, Calls.OUTGOING_TYPE to 90,
                Calls.MISSED_TYPE to 0, Calls.REJECTED_TYPE to 0, Calls.BLOCKED_TYPE to 0, Calls.OUTGOING_TYPE to -1
            )
        )
        assertEquals(CallStats.Counts(total = 7, incoming = 2, outgoing = 2, missed = 3, talkedSeconds = 180), counts)
    }
}

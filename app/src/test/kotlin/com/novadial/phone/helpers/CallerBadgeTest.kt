package com.novadial.phone.helpers

import android.telecom.Connection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallerBadgeTest {
    @Test
    fun `carrier verification becomes a badge`() {
        assertEquals(CallerBadge.Kind.VERIFIED, CallerBadge.forVerification(Connection.VERIFICATION_STATUS_PASSED)?.kind)
        assertEquals(CallerBadge.Kind.WARNING, CallerBadge.forVerification(Connection.VERIFICATION_STATUS_FAILED)?.kind)
        assertNull(CallerBadge.forVerification(Connection.VERIFICATION_STATUS_NOT_VERIFIED))
    }
}

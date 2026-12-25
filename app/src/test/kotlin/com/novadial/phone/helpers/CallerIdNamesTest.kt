package com.novadial.phone.helpers

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CallerIdNamesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `clearing forgets every saved name`() {
        context.getSharedPreferences("caller_id_names", Context.MODE_PRIVATE).edit()
            .putString("025550199", "1\nEXAMPLE CO").commit()
        assertEquals("EXAMPLE CO", CallerIdNames.load(context)("+1 202-555-0199"))
        CallerIdNames.clear(context)
        assertNull(CallerIdNames.load(context)("+1 202-555-0199"))
    }
}

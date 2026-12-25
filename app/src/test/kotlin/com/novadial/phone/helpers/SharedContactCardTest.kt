package com.novadial.phone.helpers

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SharedContactCardTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `any contact name makes a usable file name`() {
        assertEquals("Example Person.vcf", SharedContactCard.fileName("Example Person"))
        assertEquals("Garage _ Example Co.vcf", SharedContactCard.fileName("Garage / Example Co"))
        assertEquals("_.._x.vcf", SharedContactCard.fileName("../../x"))
        assertEquals("contact.vcf", SharedContactCard.fileName(" "))
        assertEquals("card", SharedContactCard.write(context, "Example / Person", "card").readText())
    }
}

package com.novadial.phone.helpers

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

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

    @Test
    fun `cards are deleted after an hour`() {
        val now = System.currentTimeMillis()
        val hour = 60 * 60 * 1000L
        val recent = SharedContactCard.write(context, "Recent", "card")
        val old = SharedContactCard.write(context, "Old", "card").apply { setLastModified(now - 2 * hour) }
        val fromOlderVersion = File(context.cacheDir, "Older.vcf").apply { writeText("card"); setLastModified(now - 2 * hour) }
        val other = File(context.cacheDir, "other.txt").apply { writeText("x"); setLastModified(now - 2 * hour) }
        SharedContactCard.deleteOld(context, now)
        assertEquals(listOf(true, false, false, true), listOf(recent, old, fromOlderVersion, other).map { it.exists() })
    }
}

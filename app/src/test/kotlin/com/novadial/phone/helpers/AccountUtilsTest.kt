package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountUtilsTest {

    private val writable = setOf("com.google", "bitfire.at.davdroid")

    @Test
    fun `an app's copy is skipped for the one that takes edits`() {
        assertEquals(1, AccountUtils.editableIndex(listOf("org.telegram.messenger", "bitfire.at.davdroid"), writable))
        assertEquals(2, AccountUtils.editableIndex(listOf("org.telegram.messenger", "com.whatsapp", "com.google"), writable))
    }

    @Test
    fun `the usual first copy is kept when it takes edits`() {
        assertEquals(0, AccountUtils.editableIndex(listOf("bitfire.at.davdroid", "org.telegram.messenger"), writable))
        assertEquals(0, AccountUtils.editableIndex(listOf(null, "org.telegram.messenger"), writable))
    }

    @Test
    fun `a contact only an app holds still opens`() {
        assertEquals(0, AccountUtils.editableIndex(listOf("org.telegram.messenger"), writable))
        assertEquals(0, AccountUtils.editableIndex(emptyList(), writable))
    }

    @Test
    fun `Telegram never takes edits, even though its adapter says it uploads`() {
        val withTelegram = writable + "org.telegram.messenger"
        assertFalse(AccountUtils.isWritable("org.telegram.messenger", withTelegram))
        assertEquals(1, AccountUtils.editableIndex(listOf("org.telegram.messenger", "bitfire.at.davdroid"), withTelegram))
    }

    @Test
    fun `the default account's copy is preferred`() {
        val types = listOf("com.google", "bitfire.at.davdroid")
        assertEquals(1, AccountUtils.editableIndex(types, writable, "bitfire.at.davdroid"))
        assertEquals(0, AccountUtils.editableIndex(types, writable, "com.example.missing"))
        assertEquals(1, AccountUtils.editableIndex(listOf("org.telegram.messenger", "com.google"), writable, "org.telegram.messenger"))
    }

    @Test
    fun `device storage and SIM take edits, apps do not`() {
        assertTrue(AccountUtils.isWritable(null, writable))
        assertTrue(AccountUtils.isWritable("vnd.sec.contact.phone", writable))
        assertTrue(AccountUtils.isWritable("com.android.sim", writable))
        assertFalse(AccountUtils.isWritable("org.telegram.messenger", writable))
    }
}

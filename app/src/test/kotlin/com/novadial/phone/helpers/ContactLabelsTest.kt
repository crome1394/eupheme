package com.novadial.phone.helpers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactLabelsTest {
    private val hidden = setOf("work", "old")

    @Test
    fun `a contact shows while any of its labels is shown`() {
        assertTrue(ContactLabels.isShown(setOf("family"), hidden, showUnlabelled = true))
        assertTrue(ContactLabels.isShown(setOf("work", "family"), hidden, showUnlabelled = true))
        assertFalse(ContactLabels.isShown(setOf("work"), hidden, showUnlabelled = true))
        assertFalse(ContactLabels.isShown(setOf("work", "old"), hidden, showUnlabelled = true))
    }

    @Test
    fun `contacts without a label follow the No label choice`() {
        assertTrue(ContactLabels.isShown(emptySet(), hidden, showUnlabelled = true))
        assertFalse(ContactLabels.isShown(emptySet(), hidden, showUnlabelled = false))
    }

    @Test
    fun `labels match whatever their case`() {
        assertTrue(ContactLabels.key(" Work ") in hidden)
    }
}

package com.novadial.phone.helpers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFieldsTest {
    @Test
    fun `a hidden field still shows when it has a value`() {
        val hidden = setOf(EditorFields.NICKNAME)
        assertFalse(EditorFields.isShown(EditorFields.NICKNAME, hidden, hasValue = false))
        assertTrue(EditorFields.isShown(EditorFields.NICKNAME, hidden, hasValue = true))
        assertTrue(EditorFields.isShown(EditorFields.NOTES, hidden, hasValue = false))
    }
}

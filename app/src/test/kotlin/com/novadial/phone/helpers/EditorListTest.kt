package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorListTest {
    private fun row(ids: List<Long>, vararg values: String, type: Int = 1, label: String = "") =
        EditorList.Row(ids, values.toList(), type, label)

    @Test
    fun `untouched rows need no change`() {
        val rows = listOf(row(listOf(1L), "a.example"), row(listOf(2L, 3L), "b.example"))
        assertEquals(emptyList<EditorList.Op>(), EditorList.plan(rows, rows))
    }

    @Test
    fun `edits, removals and additions`() {
        val existing = listOf(row(listOf(1L), "a.example"), row(listOf(2L, 3L), "b.example"), row(listOf(4L), "c.example"))
        val edited = listOf(
            row(listOf(1L), " a2.example "),
            row(listOf(4L), "c.example", type = 7),
            row(emptyList(), "new.example"),
            row(emptyList(), " ")
        )
        assertEquals(
            listOf(
                EditorList.Op.Delete(listOf(2L, 3L)),
                EditorList.Op.Update(listOf(1L), row(listOf(1L), "a2.example")),
                EditorList.Op.Update(listOf(4L), row(listOf(4L), "c.example", type = 7)),
                EditorList.Op.Insert(row(emptyList(), "new.example"))
            ),
            EditorList.plan(existing, edited)
        )
    }

    @Test
    fun `emptying a row deletes it`() {
        val existing = listOf(row(listOf(5L), "9 Elm Ave", "Canton", "OH", "44702", ""))
        val edited = listOf(row(listOf(5L), "", "", "", "", ""))
        assertEquals(listOf(EditorList.Op.Delete(listOf(5L))), EditorList.plan(existing, edited))
    }

    @Test
    fun `the same value in two accounts is one row`() {
        val grouped = EditorList.group(listOf(1L to row(emptyList(), "A.example"), 2L to row(emptyList(), "a.example ")))
        assertEquals(listOf(1L, 2L), grouped.single().dataIds)
    }

    @Test
    fun `dates with and without a year`() {
        assertEquals("Mar 5, 1990", EditorList.displayDate("1990-03-05"))
        assertEquals("Mar 5", EditorList.displayDate("--03-05"))
        assertEquals("sometime", EditorList.displayDate("sometime"))
    }
}

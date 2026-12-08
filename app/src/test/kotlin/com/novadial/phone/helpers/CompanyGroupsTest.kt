package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CompanyGroupsTest {
    private data class P(val name: String, val company: String)

    @Test
    fun `companies A to Z, name order kept inside, no company last`() {
        val people = listOf(P("Ann", ""), P("Bob", "zeta"), P("Cat", "Acme"), P("Dan", " acme "), P("Eve", "Beta"))
        assertEquals(listOf("Cat", "Dan", "Eve", "Bob", "Ann"), CompanyGroups.sort(people) { it.company }.map { it.name })
    }

    @Test
    fun `a heading starts each company`() {
        val sorted = listOf(P("Cat", "Acme"), P("Dan", "acme"), P("Eve", "Beta"), P("Ann", ""))
        val headings = sorted.indices.map { CompanyGroups.headingAt(sorted, it) { p -> p.company } }
        assertEquals(listOf("Acme", null, "Beta", ""), headings)
        assertNull(CompanyGroups.headingAt(sorted, 9) { it.company })
    }
}

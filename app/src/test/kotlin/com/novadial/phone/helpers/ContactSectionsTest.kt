package com.novadial.phone.helpers

import com.novadial.phone.helpers.ContactSections.EventDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ContactSectionsTest {

    @Test
    fun `dates are read in the formats contacts use`() {
        assertEquals(EventDate(1985, 3, 14), ContactSections.parseEventDate("1985-03-14"))
        assertEquals(EventDate(1985, 3, 14), ContactSections.parseEventDate("19850314"))
        assertEquals(EventDate(1985, 3, 14), ContactSections.parseEventDate("1985-03-14T00:00:00Z"))
        assertEquals(EventDate(null, 3, 14), ContactSections.parseEventDate("--03-14"))
        assertEquals(EventDate(null, 3, 14), ContactSections.parseEventDate("--0314"))
        assertEquals(EventDate(null, 3, 14), ContactSections.parseEventDate("1604-03-14"))
    }

    @Test
    fun `nonsense dates are ignored`() {
        assertNull(ContactSections.parseEventDate("next Tuesday"))
        assertNull(ContactSections.parseEventDate("1985-13-01"))
        assertNull(ContactSections.parseEventDate(""))
        assertNull(ContactSections.parseEventDate(null))
    }

    @Test
    fun `age is the one reached on the next birthday`() {
        val birthday = EventDate(1985, 3, 14)
        assertEquals(41, ContactSections.ageOnNextBirthday(birthday, LocalDate.of(2026, 3, 13)))
        assertEquals(41, ContactSections.ageOnNextBirthday(birthday, LocalDate.of(2026, 3, 14)))
        assertEquals(42, ContactSections.ageOnNextBirthday(birthday, LocalDate.of(2026, 3, 15)))
        assertNull(ContactSections.ageOnNextBirthday(EventDate(null, 3, 14), LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `a 29 February birthday counts on 28 February in other years`() {
        val leap = EventDate(2000, 2, 29)
        assertEquals(26, ContactSections.ageOnNextBirthday(leap, LocalDate.of(2026, 2, 28)))
        assertEquals(27, ContactSections.ageOnNextBirthday(leap, LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun `company line joins title and company`() {
        assertEquals("Engineer · Acme", ContactSections.companyLine("Acme", "Engineer"))
        assertEquals("Acme", ContactSections.companyLine("Acme", " "))
        assertEquals("Engineer", ContactSections.companyLine(null, "Engineer"))
        assertEquals("", ContactSections.companyLine(null, null))
    }

    @Test
    fun `websites without a scheme open over https`() {
        assertEquals("https://example.com", ContactSections.websiteUrl("example.com"))
        assertEquals("http://example.com/a", ContactSections.websiteUrl(" http://example.com/a "))
    }

    @Test
    fun `defaults show the common sections only`() {
        assertEquals(setOf("emails", "address", "notes", "dates", "call_statistics", "recent_calls"), ContactSections.defaultKeys())
    }
}

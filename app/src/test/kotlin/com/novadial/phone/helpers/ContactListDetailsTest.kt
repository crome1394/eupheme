package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactListDetailsTest {
    @Test
    fun `company line joins job title and company`() {
        assertEquals("Engineer, Acme", ContactListDetails.companyLine(" Acme ", "Engineer"))
        assertEquals("Acme", ContactListDetails.companyLine("Acme", ""))
        assertEquals("Engineer", ContactListDetails.companyLine("", "Engineer"))
        assertEquals("", ContactListDetails.companyLine("", " "))
    }
}

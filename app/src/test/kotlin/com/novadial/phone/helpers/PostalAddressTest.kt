package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class PostalAddressTest {
    private val canton = PostalParts("220 4th St SW", "Canton", "OH", "44702")

    @Test
    fun `a US address puts the city before the state and ZIP`() {
        assertEquals("220 4th St SW\nCanton, OH 44702", PostalAddress.format(canton, deviceCountry = "US"))
    }

    @Test
    fun `an address without a country uses the phone's region`() {
        assertEquals("220 4th St SW\n44702 Canton\nOH", PostalAddress.format(canton, deviceCountry = "DE"))
    }

    @Test
    fun `the country is written only when it is not the phone's`() {
        assertEquals("220 4th St SW\nCanton, OH 44702", PostalAddress.format(canton.copy(country = "USA"), deviceCountry = "US"))
        assertEquals(
            "220 4th St SW\nCanton, OH 44702\nUSA",
            PostalAddress.format(canton.copy(country = "USA"), deviceCountry = "DE")
        )
    }

    @Test
    fun `European and British styles`() {
        assertEquals(
            "Unter den Linden 1\n10117 Berlin\nGermany",
            PostalAddress.format(PostalParts("Unter den Linden 1", "Berlin", "", "10117", "Germany"), deviceCountry = "US")
        )
        assertEquals(
            "10 Downing St\nLondon\nSW1A 2AA",
            PostalAddress.format(PostalParts("10 Downing St", "London", "", "SW1A 2AA", "UK"), deviceCountry = "GB")
        )
    }

    @Test
    fun `missing parts and the fallback`() {
        assertEquals("Canton, OH", PostalAddress.format(PostalParts(city = "Canton", region = "OH"), deviceCountry = "US"))
        assertEquals("1 Main St, Springfield", PostalAddress.format(PostalParts(), " 1 Main St, Springfield ", "US"))
    }

    @Test
    fun `country names and codes`() {
        assertEquals("US", PostalAddress.countryCode(" United States "))
        assertEquals("GB", PostalAddress.countryCode("uk"))
        assertEquals("FR", PostalAddress.countryCode("fr"))
        assertEquals(null, PostalAddress.countryCode("Atlantis"))
    }
}

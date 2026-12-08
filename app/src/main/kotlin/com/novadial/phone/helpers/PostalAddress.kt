package com.novadial.phone.helpers

import java.util.Locale

/** A postal address as its parts, the way CardDAV (vCard ADR) and Android store it. */
data class PostalParts(
    val street: String = "",
    val city: String = "",
    val region: String = "",
    val postcode: String = "",
    val country: String = ""
) {
    fun trimmed() = PostalParts(street.trim(), city.trim(), region.trim(), postcode.trim(), country.trim())
    fun isBlank() = listOf(street, city, region, postcode, country).all { it.isBlank() }
}

/**
 * Writes an address from its parts in its country's style. The single-line address a sync app
 * stores is built its own way: DAVx5 puts the postcode before the city when a card has no country
 * ("44702 CANTON OH"), which is wrong for the US. An address without a country is written in the
 * phone's region's style.
 */
object PostalAddress {
    private val US_STYLE = setOf("US", "CA", "AU", "PR")
    private val CITY_THEN_POSTCODE_LINE = setOf("GB", "IE")

    private val COUNTRY_NAMES = mapOf(
        "usa" to "US", "u.s.a." to "US", "united states" to "US", "united states of america" to "US", "us" to "US",
        "canada" to "CA", "australia" to "AU", "puerto rico" to "PR",
        "uk" to "GB", "united kingdom" to "GB", "great britain" to "GB", "england" to "GB", "scotland" to "GB",
        "wales" to "GB", "ireland" to "IE"
    )

    /** The country's two-letter code when it's one this knows, by name or code. */
    fun countryCode(country: String): String? {
        val key = country.trim().lowercase(Locale.ROOT)
        if (key.isEmpty()) return null
        COUNTRY_NAMES[key]?.let { return it }
        return key.uppercase(Locale.ROOT).takeIf { it.length == 2 && it in Locale.getISOCountries() }
    }

    /** The address on several lines, or [fallback] when it has no parts. */
    fun format(parts: PostalParts, fallback: String = "", deviceCountry: String = Locale.getDefault().country): String {
        val p = parts.trimmed()
        if (p.isBlank()) return fallback.trim()
        val code = countryCode(p.country) ?: if (p.country.isEmpty()) deviceCountry.uppercase(Locale.ROOT) else ""
        val lines = mutableListOf(p.street)
        when (code) {
            in US_STYLE -> {
                val regionAndPostcode = listOf(p.region, p.postcode).filter { it.isNotEmpty() }.joinToString(" ")
                lines += listOf(p.city, regionAndPostcode).filter { it.isNotEmpty() }.joinToString(", ")
            }
            in CITY_THEN_POSTCODE_LINE -> lines += listOf(p.city, p.region, p.postcode)
            else -> {
                lines += listOf(p.postcode, p.city).filter { it.isNotEmpty() }.joinToString(" ")
                lines += p.region
            }
        }
        // The country is left off for addresses in the phone's own country, like on an envelope.
        if (p.country.isNotEmpty() && code != deviceCountry.uppercase(Locale.ROOT)) lines += p.country
        return lines.filter { it.isNotBlank() }.joinToString("\n")
    }
}

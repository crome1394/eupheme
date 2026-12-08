package com.novadial.phone.helpers

import java.time.LocalDate

/**
 * The optional sections of the contact screen, and the formatting they share. Everything here
 * reads standard ContactsContract fields, so it works the same for Google, CardDAV (DAVx5) and
 * device contacts.
 */
object ContactSections {

    enum class Section(val key: String, val defaultOn: Boolean) {
        EMAILS("emails", true),
        ADDRESS("address", true),
        NOTES("notes", true),
        DATES("dates", true),
        NICKNAME("nickname", false),
        COMPANY("company", false),
        WEBSITES("websites", false),
        CALL_STATISTICS("call_statistics", true),
        RECENT_CALLS("recent_calls", true)
    }

    /** The sections that existed before new ones were tracked, for choices saved back then. */
    val LEGACY_KEYS = setOf("emails", "address", "notes", "dates", "nickname", "company", "websites", "recent_calls")

    fun defaultKeys(): Set<String> = Section.entries.filter { it.defaultOn }.map { it.key }.toSet()

    /** A birthday or other date; [year] is null for dates saved without one ("--03-14"). */
    data class EventDate(val year: Int?, val month: Int, val day: Int)

    private val fullDate = Regex("""^(\d{4})-?(\d{2})-?(\d{2})""")
    private val noYear = Regex("""^-{1,2}(\d{2})-?(\d{2})$""")

    /** Reads the date formats contacts are stored in: 1985-03-14, 19850314, --03-14 and --0314. */
    fun parseEventDate(raw: String?): EventDate? {
        val text = raw?.trim().orEmpty()
        val full = fullDate.find(text)
        val date = when {
            full != null -> EventDate(full.groupValues[1].toInt(), full.groupValues[2].toInt(), full.groupValues[3].toInt())
            else -> noYear.find(text)?.let { EventDate(null, it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
        } ?: return null
        val valid = date.month in 1..12 && date.day in 1..31
        // Some apps save an unknown year as 1604 or 0000; treat it as no year.
        return if (!valid) null else if (date.year != null && date.year < MIN_REAL_YEAR) date.copy(year = null) else date
    }

    /** The age reached on the next birthday (today counts), or null without a year. */
    fun ageOnNextBirthday(date: EventDate, today: LocalDate): Int? {
        val year = date.year ?: return null
        val thisYear = birthdayIn(today.year, date)
        val next = if (thisYear.isBefore(today)) birthdayIn(today.year + 1, date) else thisYear
        return (next.year - year).takeIf { it > 0 }
    }

    // A 29 February birthday falls on 28 February in other years.
    private fun birthdayIn(year: Int, date: EventDate): LocalDate {
        val day = if (date.month == 2 && date.day == 29 && !java.time.Year.isLeap(year.toLong())) 28 else date.day
        return LocalDate.of(year, date.month, day)
    }

    /** "Job title · Company", or whichever of the two is set. */
    fun companyLine(company: String?, title: String?): String =
        listOf(title, company).mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(" · ")

    /** A website as a link to open: "example.com" becomes "https://example.com". */
    fun websiteUrl(raw: String): String {
        val text = raw.trim()
        return if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(text)) text else "https://$text"
    }

    private const val MIN_REAL_YEAR = 1700
}

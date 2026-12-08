package com.novadial.phone.helpers

import java.text.Collator

/** Orders a list by company for "Group by company": companies A to Z, then the items with none. */
object CompanyGroups {

    /** Sorts by company, keeping the existing order (the chosen name sort) within each company. */
    fun <T> sort(items: List<T>, company: (T) -> String): List<T> {
        val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
        return items.sortedWith { a, b ->
            val ca = company(a).trim()
            val cb = company(b).trim()
            when {
                ca.isEmpty() && cb.isEmpty() -> 0
                ca.isEmpty() -> 1
                cb.isEmpty() -> -1
                else -> collator.compare(ca, cb)
            }
        }
    }

    /** The heading above [position], or null when it's in the same company as the item before it. */
    fun <T> headingAt(items: List<T>, position: Int, company: (T) -> String): String? {
        val current = items.getOrNull(position)?.let(company)?.trim() ?: return null
        val previous = items.getOrNull(position - 1)?.let(company)?.trim()
        return if (position == 0 || !current.equals(previous, ignoreCase = true)) current else null
    }
}

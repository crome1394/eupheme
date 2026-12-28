package com.novadial.phone.helpers

/** The line under a contact's name in Recents: the label and/or number the call was on. */
object RecentsNumberDetail {
    /**
     * [callLabel] and [callNumber] are filled only for contacts with several numbers. The number choices
     * also cover contacts with one number, through [contactLabel] and [contactNumber]; the label choice
     * doesn't, because there it would only repeat "Mobile" on nearly every row.
     */
    fun text(mode: Int, callLabel: String, callNumber: String, contactLabel: String, contactNumber: String): String {
        val number = callNumber.trim().ifEmpty { contactNumber.trim() }
        val label = callLabel.trim()
        return when (mode) {
            NUMBER_DETAIL_LABEL -> label
            NUMBER_DETAIL_NUMBER -> number
            NUMBER_DETAIL_BOTH -> listOf(label.ifEmpty { contactLabel.trim() }, number).filter { it.isNotEmpty() }.joinToString(" · ")
            else -> ""
        }
    }
}

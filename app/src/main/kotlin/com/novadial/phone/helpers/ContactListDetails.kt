package com.novadial.phone.helpers

import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.models.contacts.Contact

const val CONTACT_LIST_DETAIL_NONE = 0
const val CONTACT_LIST_DETAIL_COMPANY = 1
const val CONTACT_LIST_DETAIL_PHONE = 2
const val CONTACT_LIST_DETAIL_EMAIL = 3

/** The second line under a name in the Contacts list. */
object ContactListDetails {
    fun of(contact: Contact, detail: Int, formatNumbers: Boolean): String = when (detail) {
        CONTACT_LIST_DETAIL_COMPANY -> companyLine(contact.organization.company, contact.organization.jobPosition)
        CONTACT_LIST_DETAIL_PHONE -> contact.phoneNumbers.firstOrNull()?.value?.let { if (formatNumbers) it.formatPhoneNumber() else it }.orEmpty()
        CONTACT_LIST_DETAIL_EMAIL -> contact.emails.firstOrNull()?.value.orEmpty()
        else -> ""
    }.trim()

    /** "Company", or "Job title, Company" when both are known. */
    fun companyLine(company: String, jobTitle: String): String =
        listOf(jobTitle.trim(), company.trim()).filter { it.isNotEmpty() }.joinToString(", ")
}

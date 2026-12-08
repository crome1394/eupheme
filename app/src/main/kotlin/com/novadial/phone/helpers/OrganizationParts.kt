package com.novadial.phone.helpers

/** A contact's company, job title and department, which Android keeps together in one row. */
data class OrganizationParts(val company: String = "", val title: String = "", val department: String = "") {
    fun trimmed() = OrganizationParts(company.trim(), title.trim(), department.trim())
    fun isBlank() = company.isBlank() && title.isBlank() && department.isBlank()
}

package com.novadial.phone.helpers

import android.content.Context
import java.io.File

/** The contact card file (.vcf) handed to another app when a contact is shared. */
object SharedContactCard {
    private const val MAX_NAME_LENGTH = 60
    private val NOT_IN_FILE_NAMES = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    fun write(context: Context, contactName: String, card: String): File =
        File(context.cacheDir, fileName(contactName)).apply { writeText(card) }

    /** The contact's name as a file name: "AC/DC" would otherwise point to a folder that doesn't exist. */
    internal fun fileName(contactName: String): String {
        val safe = contactName.replace(NOT_IN_FILE_NAMES, "_").trim().trimStart('.').take(MAX_NAME_LENGTH).trim()
        return "${safe.ifEmpty { "contact" }}.vcf"
    }
}

package com.novadial.phone.helpers

import android.content.Context
import java.io.File

/** The contact card file (.vcf) handed to another app when a contact is shared. */
object SharedContactCard {
    private const val FOLDER = "shared_contacts"
    private const val MAX_NAME_LENGTH = 60

    // Long enough for the other app to read the file, for example an email sent later.
    private const val KEEP_MS = 60 * 60 * 1000L
    private val NOT_IN_FILE_NAMES = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    fun write(context: Context, contactName: String, card: String): File {
        deleteOld(context)
        val folder = File(context.cacheDir, FOLDER).apply { mkdirs() }
        return File(folder, fileName(contactName)).apply { writeText(card) }
    }

    /** Deletes cards shared over an hour ago, and those older versions left in the cache folder itself. */
    fun deleteOld(context: Context, now: Long = System.currentTimeMillis()) {
        listOf(context.cacheDir, File(context.cacheDir, FOLDER)).forEach { folder ->
            folder.listFiles { file -> file.isFile && file.extension == "vcf" && now - file.lastModified() > KEEP_MS }
                ?.forEach { it.delete() }
        }
    }

    /** The contact's name as a file name: "AC/DC" would otherwise point to a folder that doesn't exist. */
    internal fun fileName(contactName: String): String {
        val safe = contactName.replace(NOT_IN_FILE_NAMES, "_").trim().trimStart('.').take(MAX_NAME_LENGTH).trim()
        return "${safe.ifEmpty { "contact" }}.vcf"
    }
}

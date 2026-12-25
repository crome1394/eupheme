package com.novadial.phone.helpers

import android.content.Context
import androidx.core.content.edit

/** When each number was blocked in Eupheme: Android's list of blocked numbers doesn't say. */
object BlockedDates {
    private const val PREFS = "blocked_dates"

    // The same tail length Recents uses to match numbers to contacts.
    private const val KEY_LENGTH = 9

    // A pattern such as *12345* is its own key.
    private fun key(number: String): String =
        if ('*' in number) number.trim() else number.filter { it.isDigit() }.takeLast(KEY_LENGTH).ifEmpty { number.trim() }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun remember(context: Context, number: String, time: Long = System.currentTimeMillis()) =
        prefs(context).edit { putLong(key(number), time) }

    fun forget(context: Context, number: String) = prefs(context).edit { remove(key(number)) }

    /** Null when the number was blocked in another app, or before Eupheme kept dates. */
    fun get(context: Context, number: String): Long? = prefs(context).getLong(key(number), 0L).takeIf { it > 0 }

    /** Drops the dates of numbers no longer blocked, such as those unblocked in another app. */
    fun keepOnly(context: Context, blockedNumbers: List<String>) {
        val keys = blockedNumbers.map { key(it) }.toSet()
        val gone = prefs(context).all.keys - keys
        if (gone.isNotEmpty()) prefs(context).edit { gone.forEach { remove(it) } }
    }
}

package com.novadial.phone.helpers

import android.content.Context
import android.telecom.Call

/**
 * The caller ID name the network sends with a call (CNAP) only exists while the call is up: Android
 * doesn't keep it in the call log. This keeps the latest one for each number, so Recents can still
 * name callers who aren't in the contacts.
 */
object CallerIdNames {
    private const val PREFS = "caller_id_names"
    private const val MAX_NAMES = 300

    // The same tail length Recents uses to match numbers to contacts.
    private const val KEY_LENGTH = 9

    private fun key(number: String?): String? {
        val digits = number.orEmpty().filter { it.isDigit() }
        return digits.takeLast(KEY_LENGTH).ifEmpty { null }
    }

    /** Saves the caller ID name of [call], if the network sent one. */
    fun remember(context: Context, call: Call) {
        val name = getCnapName(call).ifEmpty { return }
        val key = key(call.details?.handle?.schemeSpecificPart) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit().putString(key, "${System.currentTimeMillis()}\n$name")

        // Keep the newest MAX_NAMES; the oldest go first.
        val stored = prefs.all.filterKeys { it != key }
        if (stored.size >= MAX_NAMES) {
            stored.entries
                .sortedBy { (it.value as? String)?.substringBefore('\n')?.toLongOrNull() ?: 0L }
                .take(stored.size - MAX_NAMES + 1)
                .forEach { editor.remove(it.key) }
        }
        editor.apply()
    }

    /** Loads the saved names once; the returned lookup gives the name for a number, or null. */
    fun load(context: Context): (String?) -> String? {
        val names = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all
            .mapValues { (it.value as? String)?.substringAfter('\n').orEmpty() }
            .filterValues { it.isNotBlank() }
        return { number -> key(number)?.let { names[it] } }
    }
}

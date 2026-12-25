package com.novadial.phone.helpers

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import android.provider.BlockedNumberContract.BlockedNumbers
import android.telephony.PhoneNumberUtils
import android.util.Log
import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.novadial.phone.R
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread

/** Blocks or unblocks every number of a contact at once, in Android's own list of blocked numbers. */
object ContactBlocking {
    private const val TAG = "ContactBlocking"
    private const val UNDO_TIME_MS = 8000

    /** The dialable numbers in [numbers], each once: "202-555-0199" and "(202) 555 0199" are the same. */
    fun dialable(numbers: List<String>): List<String> = numbers
        .map { PhoneNumberUtils.stripSeparators(PhoneNumberUtils.convertKeypadLettersToDigits(it)).orEmpty() }
        .filter { it.isNotEmpty() }
        .distinct()

    /** True when any of the numbers is blocked, so there is something to unblock. Not for the main thread. */
    fun isAnyBlocked(context: Context, numbers: List<String>): Boolean = try {
        dialable(numbers).any { BlockedNumberContract.isBlocked(context, it) }
    } catch (e: Exception) {
        // Only the default phone app may read the list.
        Log.w(TAG, "The blocked numbers can't be read: ${e.javaClass.simpleName}")
        false
    }

    /** Blocks every number, or unblocks them all; true if that worked for each. Not for the main thread. */
    fun setBlocked(context: Context, numbers: List<String>, block: Boolean): Boolean = try {
        val all = dialable(numbers)
        all.forEach { number ->
            when {
                !block -> {
                    BlockedNumberContract.unblock(context, number)
                    BlockedDates.forget(context, number)
                }
                // Android adds the form with the country code itself, so calls from "+1 202..." match too.
                !BlockedNumberContract.isBlocked(context, number) -> {
                    context.contentResolver.insert(
                        BlockedNumbers.CONTENT_URI, ContentValues().apply { put(BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number) }
                    )
                    BlockedDates.remember(context, number)
                }
            }
        }
        all.isNotEmpty() && all.all { BlockedNumberContract.isBlocked(context, it) == block }
    } catch (e: Exception) {
        Log.w(TAG, "The blocked numbers can't be changed: ${e.javaClass.simpleName}")
        false
    }

    /** Asks, naming each number, then blocks them all. [onDone] runs on the main thread. */
    fun askToBlock(activity: Activity, name: String, numbers: List<String>, onDone: () -> Unit = {}) {
        val list = dialable(numbers).joinToString("\n") { it.formatPhoneNumber() }
        ConfirmationDialog(activity, activity.getString(R.string.block_all_numbers_confirmation, name, list)) {
            block(activity, numbers, onDone)
        }
    }

    /**
     * Blocks the numbers, then offers Undo: Recents hides blocked callers, so there is nothing left to tap there.
     * [onDone] runs on the main thread after blocking, and again after Undo.
     */
    fun block(activity: Activity, numbers: List<String>, onDone: () -> Unit = {}) {
        ensureBackgroundThread {
            // Undo leaves alone what was blocked before.
            val newlyBlocked = dialable(numbers).filterNot { isAnyBlocked(activity, listOf(it)) }
            val worked = setBlocked(activity, numbers, true)
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (worked) {
                    Snackbar.make(activity.findViewById(android.R.id.content), R.string.blocked_with_undo, UNDO_TIME_MS)
                        .setTextMaxLines(4)
                        .setAnchorView(activity.findViewById<View>(R.id.main_tabs_holder))
                        .setAction(R.string.undo_blocking) { unblock(activity, newlyBlocked, onDone) }
                        .show()
                } else {
                    activity.toast(org.fossify.commons.R.string.block_contact_fail)
                }
                onDone()
            }
        }
    }

    fun unblock(activity: Activity, numbers: List<String>, onDone: () -> Unit = {}) {
        ensureBackgroundThread {
            val worked = setBlocked(activity, numbers, false)
            activity.runOnUiThread {
                activity.toast(if (worked) R.string.numbers_unblocked else org.fossify.commons.R.string.unblock_contact_fail)
                onDone()
            }
        }
    }
}

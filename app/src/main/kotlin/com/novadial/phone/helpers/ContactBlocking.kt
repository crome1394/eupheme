package com.novadial.phone.helpers

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import android.provider.BlockedNumberContract.BlockedNumbers
import android.telephony.PhoneNumberUtils
import android.util.Log
import com.novadial.phone.R
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread

/** Blocks or unblocks every number of a contact at once, in Android's own list of blocked numbers. */
object ContactBlocking {
    private const val TAG = "ContactBlocking"

    /** The dialable numbers in [numbers], each once: "202-555-0199" and "(202) 555 0199" are the same. */
    fun dialable(numbers: List<String>): List<String> = numbers
        .map { PhoneNumberUtils.stripSeparators(PhoneNumberUtils.convertKeypadLettersToDigits(it)).orEmpty() }
        .filter { it.isNotEmpty() }
        .distinct()

    /** True when every number is blocked. Not for the main thread. */
    fun isBlocked(context: Context, numbers: List<String>): Boolean = try {
        dialable(numbers).let { all -> all.isNotEmpty() && all.all { BlockedNumberContract.isBlocked(context, it) } }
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
                !block -> BlockedNumberContract.unblock(context, number)
                // Android adds the form with the country code itself, so calls from "+1 202..." match too.
                !BlockedNumberContract.isBlocked(context, number) -> context.contentResolver.insert(
                    BlockedNumbers.CONTENT_URI, ContentValues().apply { put(BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number) }
                )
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
            change(activity, numbers, true, onDone)
        }
    }

    fun unblock(activity: Activity, numbers: List<String>, onDone: () -> Unit = {}) = change(activity, numbers, false, onDone)

    private fun change(activity: Activity, numbers: List<String>, block: Boolean, onDone: () -> Unit) {
        ensureBackgroundThread {
            val worked = setBlocked(activity, numbers, block)
            activity.runOnUiThread {
                activity.toast(
                    when {
                        block && worked -> org.fossify.commons.R.string.block_contact_success
                        block -> org.fossify.commons.R.string.block_contact_fail
                        worked -> org.fossify.commons.R.string.unblock_contact_success
                        else -> org.fossify.commons.R.string.unblock_contact_fail
                    }
                )
                onDone()
            }
        }
    }
}

package com.novadial.phone.helpers

import android.accounts.AccountManager
import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.ContactsContract

/**
 * Asks every contacts account to sync now (DAVx5, Google, Exchange and others), the same request
 * the system makes when "Sync now" is tapped in Settings. Accounts with contact sync turned off
 * are skipped.
 */
object ContactSync {

    /** Returns how many accounts were asked to sync. */
    fun requestAll(context: Context): Int {
        val contactTypes = try {
            ContentResolver.getSyncAdapterTypes().filter { it.authority == ContactsContract.AUTHORITY }.map { it.accountType }.toSet()
        } catch (ignored: SecurityException) {
            return 0
        }
        val extras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
        }
        val accounts = AccountManager.get(context).accounts.filter {
            it.type in contactTypes && ContentResolver.getIsSyncable(it, ContactsContract.AUTHORITY) > 0
        }
        accounts.forEach { ContentResolver.requestSync(it, ContactsContract.AUTHORITY, extras) }
        return accounts.size
    }
}

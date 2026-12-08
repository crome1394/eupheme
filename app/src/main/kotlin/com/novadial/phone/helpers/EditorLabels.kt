package com.novadial.phone.helpers

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups

/**
 * The labels a contact can have in the editor: the groups of the account it is saved to (CardDAV
 * categories, through DAVx5). The "starred" group is the favourite star, set with the star button,
 * so it is not offered here.
 */
object EditorLabels {
    data class Label(val id: Long, val title: String)

    // The group two-way favourites use (CATEGORIES:starred on a CardDAV card).
    private const val STARRED = "starred"

    fun forAccount(context: Context, accountName: String?, accountType: String?): List<Label> {
        if (accountName.isNullOrEmpty() || accountType.isNullOrEmpty()) return emptyList()
        val labels = ArrayList<Label>()
        context.contentResolver.query(
            Groups.CONTENT_URI, arrayOf(Groups._ID, Groups.TITLE),
            "${Groups.ACCOUNT_NAME} = ? AND ${Groups.ACCOUNT_TYPE} = ? AND ${Groups.DELETED} = 0 AND " +
                "${Groups.SYSTEM_ID} IS NULL AND ${Groups.AUTO_ADD} = 0",
            arrayOf(accountName, accountType), "${Groups.TITLE} COLLATE NOCASE"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(1)?.trim().orEmpty()
                if (title.isNotEmpty() && !title.equals(STARRED, ignoreCase = true)) {
                    labels += Label(cursor.getLong(0), title)
                }
            }
        }
        return labels
    }

    /** The groups the contact is in, from any of its accounts. */
    fun of(context: Context, contactId: Long): Set<Long> {
        val ids = HashSet<Long>()
        context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(GroupMembership.GROUP_ROW_ID),
            "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), GroupMembership.CONTENT_ITEM_TYPE), null
        )?.use { cursor -> while (cursor.moveToNext()) ids += cursor.getLong(0) }
        return ids
    }

    /** Joins [added] groups and leaves [removed] ones; [newRow] starts an insert with its raw contact. */
    fun operations(
        contactId: Long,
        added: Set<Long>,
        removed: Set<Long>,
        newRow: () -> ContentProviderOperation.Builder
    ): List<ContentProviderOperation> =
        added.map {
            newRow().withValue(Data.MIMETYPE, GroupMembership.CONTENT_ITEM_TYPE)
                .withValue(GroupMembership.GROUP_ROW_ID, it).build()
        } +
            removed.map {
                ContentProviderOperation.newDelete(Data.CONTENT_URI).withSelection(
                    "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ? AND ${GroupMembership.GROUP_ROW_ID} = ?",
                    arrayOf(contactId.toString(), GroupMembership.CONTENT_ITEM_TYPE, it.toString())
                ).build()
            }
}

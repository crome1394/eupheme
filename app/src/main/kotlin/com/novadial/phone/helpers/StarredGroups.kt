package com.novadial.phone.helpers

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.SQLException
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.RawContacts

/**
 * Favourites that also sync with CardDAV servers.
 *
 * Android marks a favourite with the STARRED flag, which Google syncs but CardDAV sync adapters
 * do not. CardDAV servers and Google's vCard export mark one with the category "starred", which
 * DAVx5 (in its default "categories" group mode) turns into membership of a contact group called
 * "starred". So a contact counts as a favourite if it is starred or in such a group, and starring
 * one sets both, so the star reaches the server and comes back on other devices.
 */
object StarredGroups {

    const val GROUP_TITLE = "starred"

    enum class GroupAction { USE_EXISTING, CREATE, NONE }

    /**
     * What to do with an account's "starred" group when starring. Only CardDAV accounts get a new
     * group: Google syncs STARRED itself, and other accounts may not sync groups at all.
     */
    fun groupAction(accountType: String?, hasStarredGroup: Boolean): GroupAction = when {
        hasStarredGroup -> GroupAction.USE_EXISTING
        isCardDav(accountType) -> GroupAction.CREATE
        else -> GroupAction.NONE
    }

    fun isCardDav(accountType: String?): Boolean {
        val type = accountType?.lowercase() ?: return false
        return "davdroid" in type || "davx5" in type
    }

    /** Ids of the contacts that are in any account's "starred" group. */
    fun groupStarredContactIds(context: Context): Set<Long> = try {
        val groupIds = starredGroups(context).map { it.id }
        if (groupIds.isEmpty()) {
            emptySet()
        } else {
            val ids = HashSet<Long>()
            context.contentResolver.query(
                Data.CONTENT_URI,
                arrayOf(Data.CONTACT_ID),
                "${Data.MIMETYPE} = ? AND ${GroupMembership.GROUP_ROW_ID} IN (${groupIds.joinToString()})",
                arrayOf(GroupMembership.CONTENT_ITEM_TYPE),
                null
            )?.use { cursor -> while (cursor.moveToNext()) ids.add(cursor.getLong(0)) }
            ids
        }
    } catch (ignored: SecurityException) {
        emptySet()
    } catch (ignored: SQLException) {
        emptySet()
    }

    /**
     * Gives the STARRED flag to every contact in a "starred" group that lacks it. Apps that read only
     * the flag, like Android Auto's phone screen and other dialers, then show the same favourites as
     * this app. Only adds stars: a contact keeps its star when the server drops the category, as it
     * still counts as a favourite here. Written as a sync adapter, since the flag is not part of the
     * vCard and marking the cards dirty would only make DAVx5 upload them again unchanged.
     * Returns how many contacts were starred.
     */
    fun starGroupMembers(context: Context, groupStarred: Set<Long>): Int {
        if (groupStarred.isEmpty()) return 0
        val unstarred = ArrayList<Long>()
        try {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts._ID),
                "${ContactsContract.Contacts.STARRED} = 0 AND ${ContactsContract.Contacts._ID} IN (${groupStarred.joinToString()})",
                null,
                null
            )?.use { cursor -> while (cursor.moveToNext()) unstarred.add(cursor.getLong(0)) }
            if (unstarred.isEmpty()) return 0
            // On the raw contacts: the provider marks them dirty when the aggregate is updated, even
            // for a sync adapter. The aggregate is starred when any of its raw contacts is.
            val uri = RawContacts.CONTENT_URI.buildUpon()
                .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
                .build()
            val values = ContentValues().apply { put(RawContacts.STARRED, 1) }
            context.contentResolver.update(
                uri,
                values,
                "${RawContacts.CONTACT_ID} IN (${unstarred.joinToString()}) AND ${RawContacts.DELETED} = 0",
                null
            )
            return unstarred.size
        } catch (ignored: SecurityException) {
            return 0
        } catch (ignored: SQLException) {
            return 0
        } catch (ignored: IllegalArgumentException) {
            return 0
        }
    }

    fun isInStarredGroup(context: Context, contactId: Long): Boolean = contactId in groupStarredContactIds(context)

    /** Stars or unstars a contact: the STARRED flag, plus the "starred" group of each account it is in. */
    fun setStarred(context: Context, contactId: Long, starred: Boolean) {
        val resolver = context.contentResolver
        val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
        resolver.update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), values, null, null)

        val groups = starredGroups(context)
        val ops = ArrayList<ContentProviderOperation>()
        for (raw in rawContacts(context, contactId)) {
            val accountGroups = groups.filter { it.accountName == raw.accountName && it.accountType == raw.accountType }
            if (!starred) {
                accountGroups.forEach { group ->
                    ops.add(
                        ContentProviderOperation.newDelete(Data.CONTENT_URI)
                            .withSelection(
                                "${Data.RAW_CONTACT_ID} = ? AND ${Data.MIMETYPE} = ? AND ${GroupMembership.GROUP_ROW_ID} = ?",
                                arrayOf(raw.id.toString(), GroupMembership.CONTENT_ITEM_TYPE, group.id.toString())
                            )
                            .build()
                    )
                }
                continue
            }
            val groupId = when (groupAction(raw.accountType, accountGroups.isNotEmpty())) {
                GroupAction.USE_EXISTING -> accountGroups.first().id
                GroupAction.CREATE -> createGroup(context, raw.accountName, raw.accountType) ?: continue
                GroupAction.NONE -> continue
            }
            if (!isMember(context, raw.id, groupId)) {
                ops.add(
                    ContentProviderOperation.newInsert(Data.CONTENT_URI)
                        .withValue(Data.RAW_CONTACT_ID, raw.id)
                        .withValue(Data.MIMETYPE, GroupMembership.CONTENT_ITEM_TYPE)
                        .withValue(GroupMembership.GROUP_ROW_ID, groupId)
                        .build()
                )
            }
        }
        if (ops.isNotEmpty()) resolver.applyBatch(ContactsContract.AUTHORITY, ops)
    }

    private data class Group(val id: Long, val accountName: String?, val accountType: String?)
    private data class Raw(val id: Long, val accountName: String?, val accountType: String?)

    private fun starredGroups(context: Context): List<Group> {
        val groups = ArrayList<Group>()
        context.contentResolver.query(
            Groups.CONTENT_URI,
            arrayOf(Groups._ID, Groups.ACCOUNT_NAME, Groups.ACCOUNT_TYPE),
            "${Groups.TITLE} = ? COLLATE NOCASE AND ${Groups.DELETED} = 0",
            arrayOf(GROUP_TITLE),
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) groups.add(Group(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
        }
        return groups
    }

    private fun rawContacts(context: Context, contactId: Long): List<Raw> {
        val raws = ArrayList<Raw>()
        context.contentResolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts._ID, RawContacts.ACCOUNT_NAME, RawContacts.ACCOUNT_TYPE),
            "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0",
            arrayOf(contactId.toString()),
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) raws.add(Raw(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
        }
        return raws
    }

    private fun isMember(context: Context, rawId: Long, groupId: Long): Boolean =
        context.contentResolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID),
            "${Data.RAW_CONTACT_ID} = ? AND ${Data.MIMETYPE} = ? AND ${GroupMembership.GROUP_ROW_ID} = ?",
            arrayOf(rawId.toString(), GroupMembership.CONTENT_ITEM_TYPE, groupId.toString()),
            null
        )?.use { it.count > 0 } ?: false

    private fun createGroup(context: Context, accountName: String?, accountType: String?): Long? {
        val values = ContentValues().apply {
            put(Groups.TITLE, GROUP_TITLE)
            put(Groups.ACCOUNT_NAME, accountName)
            put(Groups.ACCOUNT_TYPE, accountType)
            put(Groups.GROUP_VISIBLE, 1)
        }
        return context.contentResolver.insert(Groups.CONTENT_URI, values)?.let { ContentUris.parseId(it) }
    }
}

package com.novadial.phone.helpers

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import java.util.Locale

/**
 * Contact labels: the groups a CardDAV or Google account keeps (CardDAV "categories", which DAVx5
 * turns into groups). Labels with the same name in several accounts count as one. System groups
 * such as Google's "My Contacts" are left out, since nearly everyone is in them.
 */
object ContactLabels {

    class Labels(val names: List<String>, private val byContact: Map<Int, Set<String>>) {
        /** The contact's labels, lowercased. */
        fun of(contactId: Int): Set<String> = byContact[contactId].orEmpty()
    }

    fun load(context: Context): Labels {
        val titles = HashMap<Long, String>()
        context.contentResolver.query(
            Groups.CONTENT_URI, arrayOf(Groups._ID, Groups.TITLE),
            "${Groups.DELETED} = 0 AND ${Groups.SYSTEM_ID} IS NULL AND ${Groups.AUTO_ADD} = 0", null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(1)?.trim().orEmpty()
                if (title.isNotEmpty()) titles[cursor.getLong(0)] = title
            }
        }
        val byContact = HashMap<Int, MutableSet<String>>()
        context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(Data.CONTACT_ID, GroupMembership.GROUP_ROW_ID),
            "${Data.MIMETYPE} = ?", arrayOf(GroupMembership.CONTENT_ITEM_TYPE), null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val title = titles[cursor.getLong(1)] ?: continue
                byContact.getOrPut(cursor.getInt(0)) { HashSet() } += key(title)
            }
        }
        val names = titles.values.distinctBy(::key).sortedBy { it.lowercase(Locale.getDefault()) }
        return Labels(names, byContact)
    }

    fun key(label: String) = label.trim().lowercase(Locale.ROOT)

    /**
     * Whether a contact with [labels] is listed: it has a label that isn't hidden, or it has none
     * and contacts without a label are shown.
     */
    fun isShown(labels: Set<String>, hidden: Set<String>, showUnlabelled: Boolean): Boolean =
        if (labels.isEmpty()) showUnlabelled else labels.any { it !in hidden }
}

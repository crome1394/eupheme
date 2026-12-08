package com.novadial.phone.helpers

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import android.provider.ContactsContract.Data
import androidx.annotation.StringRes
import com.novadial.phone.R

/**
 * The contact editor's lists of details that take several values: websites, addresses, dates and
 * relationships. Each row keeps the data rows it came from, so a save changes only what was edited
 * and keeps every type and label the user did not touch.
 */
object EditorList {

    /** One kind of list. [columns] are the data columns edited, [hints] their field names. */
    class Kind(
        val mimeType: String,
        @StringRes val title: Int,
        @StringRes val add: Int,
        val columns: List<String>,
        val hints: List<Int>,
        val types: List<Pair<Int, Int>>,
        val defaultType: Int,
        /** A column edited with a date picker, or -1. */
        val dateColumn: Int = -1,
        /** Columns emptied on every write, such as the address line Android rebuilds from the parts. */
        val cleared: List<String> = emptyList()
    ) {
        val typeColumn = Data.DATA2
        val labelColumn = Data.DATA3
    }

    /** A row as stored; [values] follow the kind's columns. */
    data class Row(val dataIds: List<Long>, val values: List<String>, val type: Int, val label: String) {
        fun isBlank() = values.all { it.isBlank() }
    }

    sealed class Op {
        data class Update(val dataIds: List<Long>, val row: Row) : Op()
        data class Delete(val dataIds: List<Long>) : Op()
        data class Insert(val row: Row) : Op()
    }

    val WEBSITES = Kind(
        Website.CONTENT_ITEM_TYPE, R.string.websites, R.string.add_website,
        listOf(Website.URL), listOf(R.string.website),
        listOf(
            Website.TYPE_HOMEPAGE to R.string.website_homepage, Website.TYPE_WORK to R.string.work,
            Website.TYPE_HOME to R.string.home, Website.TYPE_BLOG to R.string.website_blog,
            Website.TYPE_PROFILE to R.string.website_profile, Website.TYPE_OTHER to R.string.other
        ),
        Website.TYPE_HOMEPAGE
    )

    val ADDRESSES = Kind(
        StructuredPostal.CONTENT_ITEM_TYPE, R.string.addresses, R.string.add_address,
        listOf(
            StructuredPostal.STREET, StructuredPostal.CITY, StructuredPostal.REGION,
            StructuredPostal.POSTCODE, StructuredPostal.COUNTRY
        ),
        listOf(
            R.string.address_street, R.string.address_city, R.string.address_region,
            R.string.address_postcode, R.string.address_country
        ),
        listOf(
            StructuredPostal.TYPE_HOME to R.string.home, StructuredPostal.TYPE_WORK to R.string.work,
            StructuredPostal.TYPE_OTHER to R.string.other
        ),
        StructuredPostal.TYPE_HOME,
        cleared = listOf(StructuredPostal.FORMATTED_ADDRESS)
    )

    val DATES = Kind(
        Event.CONTENT_ITEM_TYPE, R.string.dates, R.string.add_date,
        listOf(Event.START_DATE), listOf(R.string.date),
        listOf(
            Event.TYPE_BIRTHDAY to R.string.birthday, Event.TYPE_ANNIVERSARY to R.string.anniversary,
            Event.TYPE_OTHER to R.string.other
        ),
        Event.TYPE_BIRTHDAY,
        dateColumn = 0
    )

    val RELATIONS = Kind(
        Relation.CONTENT_ITEM_TYPE, R.string.relationships, R.string.add_relationship,
        listOf(Relation.NAME), listOf(R.string.relationship_name),
        listOf(
            Relation.TYPE_SPOUSE to R.string.relation_spouse, Relation.TYPE_PARTNER to R.string.relation_partner,
            Relation.TYPE_CHILD to R.string.relation_child, Relation.TYPE_PARENT to R.string.relation_parent,
            Relation.TYPE_MOTHER to R.string.relation_mother, Relation.TYPE_FATHER to R.string.relation_father,
            Relation.TYPE_BROTHER to R.string.relation_brother, Relation.TYPE_SISTER to R.string.relation_sister,
            Relation.TYPE_FRIEND to R.string.relation_friend, Relation.TYPE_RELATIVE to R.string.relation_relative,
            Relation.TYPE_DOMESTIC_PARTNER to R.string.relation_domestic_partner,
            Relation.TYPE_MANAGER to R.string.relation_manager, Relation.TYPE_ASSISTANT to R.string.relation_assistant,
            Relation.TYPE_REFERRED_BY to R.string.relation_referred_by
        ),
        Relation.TYPE_FRIEND
    )

    /** A contact's rows of [kind]; the same value in several accounts is one row. */
    fun load(context: Context, contactId: Long, kind: Kind): List<Row> {
        val projection = arrayOf(Data._ID, kind.typeColumn, kind.labelColumn) + kind.columns
        val rows = ArrayList<Pair<Long, Row>>()
        context.contentResolver.query(
            Data.CONTENT_URI, projection, "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), kind.mimeType), "${Data.IS_PRIMARY} DESC, ${Data._ID}"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val values = kind.columns.indices.map { cursor.getString(it + 3)?.trim().orEmpty() }
                val type = if (cursor.isNull(1)) 0 else cursor.getInt(1)
                rows += cursor.getLong(0) to Row(emptyList(), values, type, cursor.getString(2).orEmpty())
            }
        }
        // An address saved as one line (no parts) opens with that line as its street.
        if (kind === ADDRESSES) {
            rows.replaceAll { (id, row) ->
                id to (if (row.isBlank()) row.copy(values = formattedAsStreet(context, id)) else row)
            }
        }
        return group(rows)
    }

    private fun formattedAsStreet(context: Context, dataId: Long): List<String> {
        val line = context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(StructuredPostal.FORMATTED_ADDRESS), "${Data._ID} = ?",
            arrayOf(dataId.toString()), null
        )?.use { if (it.moveToFirst()) it.getString(0).orEmpty() else "" }.orEmpty()
        return listOf(line, "", "", "", "")
    }

    /** Rows with the same values (case and surrounding space ignored) become one row. */
    fun group(rows: List<Pair<Long, Row>>): List<Row> {
        val grouped = LinkedHashMap<String, Row>()
        for ((id, row) in rows) {
            if (row.isBlank()) continue
            val key = row.values.joinToString("\u0000") { it.trim().lowercase() }
            val known = grouped[key]
            grouped[key] = known?.copy(dataIds = known.dataIds + id) ?: row.copy(dataIds = listOf(id))
        }
        return grouped.values.toList()
    }

    /** The changes from [existing] to [edited]; an edited row keeps the dataIds it came from. */
    fun plan(existing: List<Row>, edited: List<Row>): List<Op> {
        val ops = ArrayList<Op>()
        val keptIds = edited.flatMap { it.dataIds }.toSet()
        existing.filter { row -> row.dataIds.none { it in keptIds } }.forEach { ops += Op.Delete(it.dataIds) }
        for (row in edited) {
            val clean = row.copy(values = row.values.map { it.trim() })
            val before = existing.firstOrNull { e -> e.dataIds.any { it in row.dataIds } }
            when {
                before == null -> if (!clean.isBlank()) ops += Op.Insert(clean)
                clean.isBlank() -> ops += Op.Delete(before.dataIds)
                clean.values != before.values || clean.type != before.type || clean.label != before.label ->
                    ops += Op.Update(before.dataIds, clean)
            }
        }
        return ops
    }

    /**
     * The provider operations for [plan]. [newRow] starts an insert's builder with its raw contact
     * (a raw contact id, or a back reference when the contact is being created in the same batch).
     */
    fun operations(
        kind: Kind,
        plan: List<Op>,
        newRow: () -> ContentProviderOperation.Builder
    ): List<ContentProviderOperation> {
        fun ContentProviderOperation.Builder.withRow(row: Row) = apply {
            kind.columns.forEachIndexed { index, column -> withValue(column, row.values[index].ifEmpty { null }) }
            kind.cleared.forEach { withValue(it, null) }
            withValue(kind.typeColumn, row.type)
            withValue(kind.labelColumn, if (row.type == 0) row.label else null)
        }
        fun byId(builder: ContentProviderOperation.Builder, id: Long) =
            builder.withSelection("${Data._ID} = ?", arrayOf(id.toString()))
        return plan.flatMap { op ->
            when (op) {
                is Op.Delete -> op.dataIds.map {
                    byId(ContentProviderOperation.newDelete(Data.CONTENT_URI), it).build()
                }
                is Op.Update -> op.dataIds.map {
                    byId(ContentProviderOperation.newUpdate(Data.CONTENT_URI), it).withRow(op.row).build()
                }
                is Op.Insert -> listOf(newRow().withValue(Data.MIMETYPE, kind.mimeType).withRow(op.row).build())
            }
        }
    }

    /** A date as shown: "Mar 5, 1990", or "Mar 5" for one saved without a year ("--03-05"). */
    fun displayDate(value: String): String {
        val noYear = Regex("""--(\d{2})-(\d{2})""").matchEntire(value)
        return try {
            if (noYear != null) {
                java.time.MonthDay.of(noYear.groupValues[1].toInt(), noYear.groupValues[2].toInt())
                    .format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))
            } else {
                java.time.LocalDate.parse(value.take(DATE_LENGTH))
                    .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy"))
            }
        } catch (e: java.time.DateTimeException) {
            value
        }
    }

    private const val DATE_LENGTH = 10
}

package com.novadial.phone.helpers

import android.content.ContentProviderOperation
import android.provider.ContactsContract.CommonDataKinds.StructuredName

/** Name prefix and suffix and the phonetic names, edited with the name. */
data class NameDetails(
    val prefix: String = "",
    val suffix: String = "",
    val phoneticGiven: String = "",
    val phoneticMiddle: String = "",
    val phoneticFamily: String = ""
) {
    /** From the five values in that order. */
    constructor(values: List<String>) : this(values[0], values[1], values[2], values[3], values[4])
}

fun ContentProviderOperation.Builder.withNameDetails(details: NameDetails): ContentProviderOperation.Builder = apply {
    withValue(StructuredName.PREFIX, details.prefix.ifEmpty { null })
    withValue(StructuredName.SUFFIX, details.suffix.ifEmpty { null })
    withValue(StructuredName.PHONETIC_GIVEN_NAME, details.phoneticGiven.ifEmpty { null })
    withValue(StructuredName.PHONETIC_MIDDLE_NAME, details.phoneticMiddle.ifEmpty { null })
    withValue(StructuredName.PHONETIC_FAMILY_NAME, details.phoneticFamily.ifEmpty { null })
}

/**
 * What the editor saves beyond its plain fields: the edited lists, the name extras, and the chosen
 * labels with the labels that were offered (null when the labels were not touched).
 */
class EditorExtras(
    val lists: Map<EditorList.Kind, List<EditorList.Row>> = emptyMap(),
    val name: NameDetails = NameDetails(),
    val labels: Pair<Set<Long>, Set<Long>>? = null
)

/** The editor's colours, for the views built in code. */
class EditorColors(val accent: Int, val text: Int, val hint: Int, val header: Int = accent)

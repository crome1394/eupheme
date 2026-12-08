package com.novadial.phone.helpers

import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.novadial.phone.R

/**
 * The contact editor's optional fields, which Settings can hide. Name, surname, phone numbers and
 * the account always show; so does any field that has something in it for the contact being edited.
 */
object EditorFields {
    const val MIDDLE_NAME = "middle_name"
    const val NAME_DETAILS = "name_details"
    const val DATES = "dates"
    const val RELATIONS = "relations"
    const val LABELS = "labels"
    const val NICKNAME = "nickname"
    const val COMPANY = "company"
    const val JOB_TITLE = "job_title"
    const val DEPARTMENT = "department"
    const val WEBSITE = "website"
    const val EMAIL = "email"
    const val ADDRESS = "address"
    const val NOTES = "notes"
    const val CALL_WALLPAPER = "call_wallpaper"

    /** Keys and their names, in the editor's order. */
    val ALL = listOf(
        MIDDLE_NAME to R.string.middle_name,
        NAME_DETAILS to R.string.name_details,
        NICKNAME to R.string.field_nickname,
        COMPANY to R.string.company,
        JOB_TITLE to R.string.job_title,
        DEPARTMENT to R.string.department,
        EMAIL to R.string.email,
        WEBSITE to R.string.website,
        ADDRESS to R.string.field_postal_address,
        DATES to R.string.dates,
        RELATIONS to R.string.relationships,
        LABELS to R.string.labels,
        NOTES to R.string.notes,
        CALL_WALLPAPER to R.string.call_wallpaper
    )

    /** Fields hidden until turned on (rarely used), unless the user has chosen otherwise. */
    val DEFAULT_HIDDEN = setOf(NAME_DETAILS, RELATIONS)

    fun isShown(key: String, hidden: Set<String>, hasValue: Boolean) = hasValue || key !in hidden

    private const val LABEL_SP = 12f

    /**
     * Puts a small label above [field], shown while the field has text: the hint names an empty
     * field, but once filled ("Person") nothing said it was the surname.
     */
    fun addLabel(field: EditText, color: Int) {
        val parent = field.parent as? ViewGroup ?: return
        val label = TextView(field.context).apply {
            text = field.hint
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, LABEL_SP)
        }
        val fieldParams = field.layoutParams as? ViewGroup.MarginLayoutParams
        val gap = fieldParams?.topMargin ?: 0
        parent.addView(label, parent.indexOfChild(field), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = gap })
        fun update() {
            val filled = !field.text.isNullOrEmpty()
            label.visibility = if (filled && field.visibility == View.VISIBLE) View.VISIBLE else View.GONE
            // The label takes the field's gap above, so the two sit together.
            fieldParams?.topMargin = if (label.visibility == View.VISIBLE) 0 else gap
            field.layoutParams = fieldParams ?: field.layoutParams
        }
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = update()
        })
        field.tag = Runnable { update() }
        update()
    }

    /** Shows or hides a field and its label. */
    fun setFieldVisible(field: EditText, visible: Boolean) {
        field.visibility = if (visible) View.VISIBLE else View.GONE
        (field.tag as? Runnable)?.run()
    }
}

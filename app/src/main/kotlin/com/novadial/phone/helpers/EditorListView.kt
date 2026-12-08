package com.novadial.phone.helpers

import android.app.Activity
import android.app.DatePickerDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import com.novadial.phone.R
import org.fossify.commons.views.MyTextView
import java.time.LocalDate

/**
 * One editable list in the contact editor (websites, addresses, dates, relationships): a header with
 * an add button, and a row per value with its fields, a type and a delete button.
 */
class EditorListView(
    private val activity: Activity,
    val kind: EditorList.Kind,
    rows: List<EditorList.Row>,
    private val colors: EditorColors
) {
    private val textColor = colors.text
    private val hintColor = colors.hint

    private class Item(val dataIds: List<Long>, val values: MutableList<String>, var type: Int, var label: String)

    private val items = rows.map { Item(it.dataIds, it.values.toMutableList(), it.type, it.label) }.toMutableList()
    private val density = activity.resources.displayMetrics.density
    private val rowsContainer = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    /** The header and the rows, to put in the editor. */
    val view: View = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        addView(header())
        addView(rowsContainer)
    }

    init {
        rebuild()
    }

    fun hasValue() = items.any { item -> item.values.any { it.isNotBlank() } }

    fun rows(): List<EditorList.Row> =
        items.map { EditorList.Row(it.dataIds, it.values.map(String::trim), it.type, it.label) }

    private fun dp(value: Int) = (value * density).toInt()

    private fun header() = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(HEADER_TOP_DP), 0, 0)
        addView(MyTextView(activity).apply {
            text = activity.getString(kind.title)
            setTextColor(colors.header)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_SP)
            setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(MyTextView(activity).apply {
            text = activity.getString(kind.add)
            setTextColor(colors.header)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_SP)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(PADDING_DP), dp(PADDING_DP), 0, dp(PADDING_DP))
            setOnClickListener {
                items += Item(emptyList(), MutableList(kind.columns.size) { "" }, kind.defaultType, "")
                rebuild()
                // A new date opens its picker straight away.
                if (kind.dateColumn >= 0) pickDate(items.last(), null)
            }
        })
    }

    private fun rebuild() {
        rowsContainer.removeAllViews()
        items.forEach { rowsContainer.addView(rowView(it)) }
    }

    private fun rowView(item: Item): View {
        val fields = kind.columns.indices.map { column -> field(item, column) }
        val controls = listOf(typeSpinner(item), deleteButton(item))
        return if (fields.size == 1) {
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(fields[0], LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                controls.forEach { addView(it) }
            }
        } else {
            // A row of several fields (an address) starts with its type and delete button.
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(PADDING_DP), 0, dp(PADDING_DP))
                addView(LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL or Gravity.END
                    controls.forEach { addView(it) }
                })
                fields.forEach {
                    val params = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    addView(it, params)
                }
                fields.forEach { EditorFields.addLabel(it, colors.accent) }
            }
        }
    }

    private fun field(item: Item, column: Int): EditText = EditText(activity).apply {
        hint = activity.getString(kind.hints[column])
        setTextColor(textColor)
        setHintTextColor(hintColor)
        backgroundTintList = ColorStateList.valueOf(hintColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, FIELD_SP)
        if (column == kind.dateColumn) {
            // Dates are picked, not typed, so they stay in a format every app reads.
            isFocusable = false
            isLongClickable = false
            setText(item.values[column].takeIf { it.isNotEmpty() }?.let(EditorList::displayDate).orEmpty())
            setOnClickListener { pickDate(item, this) }
        } else {
            inputType = if (kind === EditorList.WEBSITES) InputType.TYPE_TEXT_VARIATION_URI or InputType.TYPE_CLASS_TEXT
            else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setText(item.values[column])
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: android.text.Editable?) {
                    item.values[column] = s?.toString().orEmpty()
                }
            })
        }
    }

    private fun pickDate(item: Item, field: EditText?) {
        val column = kind.dateColumn
        val current = item.values[column]
        val noYear = Regex("""--(\d{2})-(\d{2})""").matchEntire(current)
        val start = when {
            noYear != null ->
                LocalDate.of(LocalDate.now().year, noYear.groupValues[1].toInt(), noYear.groupValues[2].toInt())
            else -> runCatching { LocalDate.parse(current.take(DATE_LENGTH)) }.getOrDefault(LocalDate.now())
        }
        fun set(value: String) {
            item.values[column] = value
            if (field != null) field.setText(EditorList.displayDate(value)) else rebuild()
        }
        val dialog = DatePickerDialog(activity, { _, year, month, day ->
            set(LocalDate.of(year, month + 1, day).toString())
        }, start.year, start.monthValue - 1, start.dayOfMonth)
        // Birthdays are often known without the year.
        dialog.setButton(DatePickerDialog.BUTTON_NEUTRAL, activity.getString(R.string.date_without_year)) { _, _ ->
            val picker = dialog.datePicker
            set("--%02d-%02d".format(picker.month + 1, picker.dayOfMonth))
        }
        dialog.show()
    }

    private fun typeSpinner(item: Item): Spinner {
        // The kind's types, plus the row's own custom label (or a type not listed) so it is kept as is.
        val options = kind.types.map { it.first to activity.getString(it.second) }.toMutableList()
        if (options.none { it.first == item.type }) {
            options += item.type to item.label.ifBlank { activity.getString(R.string.other) }
        }
        return Spinner(activity).apply {
            adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, options.map { it.second })
            setSelection(options.indexOfFirst { it.first == item.type }.coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val (type, name) = options[position]
                    item.type = type
                    item.label = if (type == 0) name else ""
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun deleteButton(item: Item) = ImageView(activity).apply {
        setImageResource(R.drawable.ic_delete_vector)
        setColorFilter(DELETE_COLOR)
        contentDescription = activity.getString(R.string.delete)
        val size = dp(DELETE_DP)
        layoutParams = LinearLayout.LayoutParams(size, size)
        setPadding(dp(PADDING_DP), dp(PADDING_DP), dp(PADDING_DP), dp(PADDING_DP))
        setOnClickListener {
            items.remove(item)
            rebuild()
        }
    }

    private companion object {
        const val HEADER_TOP_DP = 16
        const val HEADER_SP = 14f
        const val FIELD_SP = 15f
        const val PADDING_DP = 8
        const val DELETE_DP = 40
        const val DATE_LENGTH = 10
        const val DELETE_COLOR = 0xFFE5533D.toInt()
    }
}

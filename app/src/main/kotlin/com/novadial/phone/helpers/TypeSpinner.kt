package com.novadial.phone.helpers

import android.app.Activity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Spinner
import com.novadial.phone.R
import org.fossify.commons.extensions.getAlertDialogBuilder

/**
 * The type picker of a phone, email or other detail in the contact editor: the standard types, the
 * row's own type when it is not one of them (a custom label, Fax, …) so it is kept as is, and a last
 * "Custom label…" entry that asks for a label of the user's own (saved as type 0 with that label).
 */
object TypeSpinner {
    const val CUSTOM = 0

    fun bind(
        activity: Activity,
        spinner: Spinner,
        standard: List<Int>,
        type: Int,
        label: String,
        name: (type: Int, label: String) -> String,
        onChange: (type: Int, label: String) -> Unit
    ) {
        val options = standard.map { it to "" }.toMutableList()
        fun add(option: Pair<Int, String>) {
            if (options.none { it.first == option.first && (it.first != CUSTOM || it.second == option.second) }) {
                options += option
            }
        }
        if (type != CUSTOM || label.isNotBlank()) add(type to if (type == CUSTOM) label else "")
        var current = type to (if (type == CUSTOM) label else "")

        fun indexOf(option: Pair<Int, String>) =
            options.indexOfFirst { it.first == option.first && (it.first != CUSTOM || it.second == option.second) }

        fun refresh() {
            val titles = options.map { name(it.first, it.second) } + activity.getString(R.string.custom_label_option)
            spinner.adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, titles)
            spinner.setSelection(indexOf(current).coerceAtLeast(0))
        }

        fun askLabel() {
            val input = EditText(activity).apply {
                setSingleLine()
                setText(current.takeIf { it.first == CUSTOM }?.second.orEmpty())
                setSelection(text.length)
                hint = activity.getString(R.string.custom_label)
            }
            val padding = (activity.resources.displayMetrics.density * 20).toInt()
            val frame = FrameLayout(activity).apply {
                setPadding(padding, padding / 2, padding, 0)
                addView(input)
            }
            activity.getAlertDialogBuilder()
                .setTitle(R.string.custom_label)
                .setView(frame)
                .setPositiveButton(R.string.ok) { _, _ ->
                    val text = input.text.toString().trim()
                    if (text.isNotEmpty()) {
                        current = CUSTOM to text
                        add(current)
                        onChange(CUSTOM, text)
                    }
                    refresh()
                }
                .setNegativeButton(R.string.cancel) { _, _ -> refresh() }
                .setOnCancelListener { refresh() }
                .show()
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == options.size) {
                    askLabel()
                } else {
                    current = options[position]
                    onChange(current.first, current.second)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        refresh()
    }
}

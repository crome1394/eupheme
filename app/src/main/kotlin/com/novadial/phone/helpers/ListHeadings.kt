package com.novadial.phone.helpers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import androidx.recyclerview.widget.RecyclerView

/** Draws a heading (such as a company name) above the items [heading] returns one for. */
class ListHeadings(context: Context, private val heading: (position: Int) -> String?) : RecyclerView.ItemDecoration() {
    private val metrics = context.resources.displayMetrics
    private val height = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, HEADING_HEIGHT_DP, metrics).toInt()
    private val startPadding = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, START_PADDING_DP, metrics)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP, metrics)
        typeface = Typeface.DEFAULT_BOLD
    }

    var textColor: Int
        get() = paint.color
        set(value) {
            paint.color = value
        }

    override fun getItemOffsets(outRect: Rect, view: android.view.View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position != RecyclerView.NO_POSITION && heading(position) != null) outRect.top = height
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) continue
            val text = heading(position) ?: continue
            val top = child.top + child.translationY - height
            val baseline = top + height / 2f - (paint.descent() + paint.ascent()) / 2
            canvas.drawText(text, startPadding, baseline, paint)
        }
    }

    private companion object {
        const val HEADING_HEIGHT_DP = 40f
        const val START_PADDING_DP = 20f
        const val TEXT_SIZE_SP = 14f
    }
}

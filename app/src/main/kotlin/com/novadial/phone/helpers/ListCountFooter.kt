package com.novadial.phone.helpers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.TypedValue
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * Draws a line such as "135 contacts" under the last item of a list. It reads the adapter's item
 * count each time it draws, so it follows searches and filters without being told.
 */
class ListCountFooter(context: Context, private val label: (Int) -> String) : RecyclerView.ItemDecoration() {
    private val metrics = context.resources.displayMetrics
    private val height = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, FOOTER_HEIGHT_DP, metrics).toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP, metrics)
    }

    var textColor: Int
        get() = paint.color
        set(value) {
            paint.color = value
        }

    private fun isLast(view: View, parent: RecyclerView): Boolean {
        val count = parent.adapter?.itemCount ?: 0
        return count > 0 && parent.getChildAdapterPosition(view) == count - 1
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        if (isLast(view, parent)) outRect.bottom = height
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val count = parent.adapter?.itemCount ?: return
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (!isLast(child, parent)) continue
            val centreY = child.bottom + child.translationY + height / 2f - (paint.descent() + paint.ascent()) / 2
            canvas.drawText(label(count), parent.width / 2f, centreY, paint)
        }
    }

    private companion object {
        const val FOOTER_HEIGHT_DP = 56f
        const val TEXT_SIZE_SP = 14f
    }
}

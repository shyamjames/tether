/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import org.kde.kdeconnect_tp.R

/** Draws a see-through card behind each group of preferences. Groups are separated by categories. */
@SuppressLint("RestrictedApi") // PreferenceGroupAdapter is the only way to know which rows are categories
class GlassListDecoration(context: Context) : RecyclerView.ItemDecoration() {
    private val density = context.resources.displayMetrics.density
    private val margin = 20 * density
    private val radius = 26 * density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.tether_glass) }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.tether_glass_edge)
        style = Paint.Style.STROKE
        strokeWidth = density
    }

    private fun isRow(parent: RecyclerView, position: Int): Boolean {
        val adapter = parent.adapter as? PreferenceGroupAdapter ?: return false
        return position in 0 until adapter.itemCount && adapter.getItem(position) !is PreferenceCategory
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        val isRow = isRow(parent, position)
        outRect.left = margin.toInt()
        outRect.right = margin.toInt()
        if (isRow && !isRow(parent, position - 1)) outRect.top = (8 * density).toInt()
        if (isRow && !isRow(parent, position + 1)) outRect.bottom = (8 * density).toInt()
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val rows = (0 until parent.childCount).map(parent::getChildAt).filter { isRow(parent, parent.getChildAdapterPosition(it)) }
        var top = 0f
        for (row in rows) {
            val position = parent.getChildAdapterPosition(row)
            val isFirst = !isRow(parent, position - 1)
            val isLast = !isRow(parent, position + 1)
            // The rounded ends of a group that continues outside of the screen are drawn outside too
            if (isFirst) top = row.top + row.translationY else if (row === rows.first()) top = -2 * radius
            if (isLast || row === rows.last()) {
                val bottom = if (isLast) row.bottom + row.translationY else parent.height + 2 * radius
                canvas.drawRoundRect(margin, top, parent.width - margin, bottom, radius, radius, fill)
                canvas.drawRoundRect(margin, top, parent.width - margin, bottom, radius, radius, edge)
            }
        }
    }
}

package com.mindtrace.app.ui.heatmap

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class HeatmapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private val hours = 24
    private val days = 7
    private val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    // data[dayColumn][hour] -> heat level (0-4). 0 = no data / empty.
    private var data: Array<IntArray> = Array(days) { IntArray(hours) }

    // Heat levels: 0=none, 1=low, 2=moderate, 3=high, 4=extreme
    private val cellColors = intArrayOf(
        Color.parseColor("#241653"), // 0: empty / no data — subtle background tone
        Color.parseColor("#3D2D7A"), // 1: low
        Color.parseColor("#7C3AED"), // 2: moderate
        Color.parseColor("#F59E0B"), // 3: high
        Color.parseColor("#EF4444"), // 4: extreme
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hourLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B5FA0")
        textSize = 24f
    }
    private val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0A8D0")
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }

    private val cellRect = RectF()
    private val cornerRadius = 4f
    private val cellPadding = 3f
    private val hourLabelWidth = 60f
    private val dayLabelHeight = 40f

    /** Replace the heatmap data and redraw. grid must be [7][24]. */
    fun setData(grid: Array<IntArray>) {
        data = grid
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val cellW = (w - hourLabelWidth) / days
        val h = (cellW * hours + dayLabelHeight + 16).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cellW = (width - hourLabelWidth) / days
        val cellH = cellW

        // Day labels (Mon..Sun)
        dayLabels.forEachIndexed { dayIdx, label ->
            val x = hourLabelWidth + dayIdx * cellW + cellW / 2f
            canvas.drawText(label, x, dayLabelHeight - 8f, dayLabelPaint)
        }

        // Grid cells
        for (hour in 0 until hours) {
            val y = dayLabelHeight + hour * cellH

            // Hour label (00, 01, ... 23)
            val label = if (hour < 10) "0$hour" else "$hour"
            canvas.drawText(label, 4f, y + cellH / 2f + 9f, hourLabelPaint)

            for (day in 0 until days) {
                val x = hourLabelWidth + day * cellW
                val level = if (hour < data[day].size) data[day][hour] else 0

                cellRect.set(
                    x + cellPadding, y + cellPadding,
                    x + cellW - cellPadding, y + cellH - cellPadding
                )

                paint.color = cellColors[level.coerceIn(0, 4)]
                canvas.drawRoundRect(cellRect, cornerRadius, cornerRadius, paint)
            }
        }
    }
}

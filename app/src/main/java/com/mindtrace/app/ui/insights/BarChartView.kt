package com.mindtrace.app.ui.insights

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class BarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private val data = listOf(110f, 165f, 145f, 190f, 155f, 200f, 175f)
    private val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val maxVal = data.max()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 300f,
            Color.parseColor("#00D4FF"), Color.parseColor("#4F46E5"),
            Shader.TileMode.CLAMP)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B5FA0")
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A1A5E")
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }

    private val barRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val labelH = 30f
        val chartH = h - labelH
        val barW = w / data.size

        data.forEachIndexed { i, value ->
            val barH = (value / maxVal) * (chartH - 8f)
            val x = i * barW
            barRect.set(x + 6f, chartH - barH, x + barW - 6f, chartH)
            barPaint.shader = LinearGradient(0f, chartH - barH, 0f, chartH,
                Color.parseColor("#00D4FF"), Color.parseColor("#4F46E5"), Shader.TileMode.CLAMP)
            canvas.drawRoundRect(barRect, 6f, 6f, barPaint)
            canvas.drawText(labels[i], x + barW / 2f, h, textPaint)
        }
    }
}

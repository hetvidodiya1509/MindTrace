package com.mindtrace.app.ui.insights

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class UnlockBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private var data: List<DailyUnlockPoint> = emptyList()
    private val maxCount get() = data.maxOfOrNull { it.unlockCount }?.toFloat()?.coerceAtLeast(1f) ?: 1f

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0A8D0")
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFFFF")
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }
    private val barRect = RectF()

    fun setData(points: List<DailyUnlockPoint>) {
        data = points
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, 340)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val labelHeight = 36f
        val chartH = height - labelHeight - 8f
        val barW = width.toFloat() / data.size
        val barPadding = barW * 0.18f
        val cornerR = 10f

        data.forEachIndexed { i, point ->
            val barH = if (point.unlockCount > 0)
                (point.unlockCount / maxCount) * (chartH - 30f)
            else 4f

            val x = i * barW
            barRect.set(
                x + barPadding,
                chartH - barH,
                x + barW - barPadding,
                chartH
            )

            // Gradient: cyan-to-blue for normal, brighter for today
            val gradStart = if (point.isToday)
                Color.parseColor("#00FFFF")
            else
                Color.parseColor("#00D4FF")
            val gradEnd = if (point.isToday)
                Color.parseColor("#4F46E5")
            else
                Color.parseColor("#3B82F6")

            barPaint.shader = LinearGradient(
                barRect.left, barRect.top, barRect.right, barRect.bottom,
                gradStart, gradEnd, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(barRect, cornerR, cornerR, barPaint)

            // Day label below
            canvas.drawText(
                point.dayLabel,
                x + barW / 2f,
                height.toFloat() - 4f,
                labelPaint
            )

            // Value label above bar (only if bar is tall enough)
            if (point.unlockCount > 0 && barH > 32f) {
                canvas.drawText(
                    "${point.unlockCount}",
                    x + barW / 2f,
                    chartH - barH - 6f,
                    valuePaint
                )
            }
        }
    }
}

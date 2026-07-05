package com.mindtrace.app.ui.insights

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class MoodUsageLineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private var data: List<HourlyChartPoint> = emptyList()

    private val moodLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7C3AED")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val usageLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00D4FF")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val moodFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val usageFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B5FA0")
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }
    private val noDataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B5FA0")
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun setData(points: List<HourlyChartPoint>) {
        data = points
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, 320)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val labelH = 36f
        val chartH = height - labelH
        val chartW = width.toFloat()
        val stepX = chartW / (data.size - 1).coerceAtLeast(1)

        val maxUsage = data.maxOfOrNull { it.usageMinutes }?.coerceAtLeast(1f) ?: 1f
        val maxMood = 5f

        fun getX(i: Int) = i * stepX
        fun getMoodY(v: Float): Float {
            if (v <= 0f) return chartH / 2f
            return chartH - (v / maxMood) * (chartH - 16f)
        }
        fun getUsageY(v: Float): Float {
            return chartH - (v / maxUsage) * (chartH - 16f)
        }

        val hasMoodData = data.any { it.moodScore > 0f }
        val hasUsageData = data.any { it.usageMinutes > 0f }

        // --- Usage fill ---
        if (hasUsageData) {
            val usageFillPath = Path()
            var started = false
            data.forEachIndexed { i, p ->
                val x = getX(i)
                val y = getUsageY(p.usageMinutes)
                if (!started) { usageFillPath.moveTo(x, y); started = true }
                else usageFillPath.lineTo(x, y)
            }
            usageFillPath.lineTo(getX(data.size - 1), chartH)
            usageFillPath.lineTo(getX(0), chartH)
            usageFillPath.close()
            usageFillPaint.shader = LinearGradient(
                0f, 0f, 0f, chartH,
                Color.parseColor("#4400D4FF"), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            canvas.drawPath(usageFillPath, usageFillPaint)

            // Usage line
            val usagePath = Path()
            data.forEachIndexed { i, p ->
                val x = getX(i); val y = getUsageY(p.usageMinutes)
                if (i == 0) usagePath.moveTo(x, y) else usagePath.lineTo(x, y)
            }
            canvas.drawPath(usagePath, usageLinePaint)
        }

        // --- Mood fill + line ---
        if (hasMoodData) {
            val moodFillPath = Path()
            var started = false
            data.forEachIndexed { i, p ->
                val x = getX(i); val y = getMoodY(p.moodScore)
                if (!started) { moodFillPath.moveTo(x, y); started = true }
                else moodFillPath.lineTo(x, y)
            }
            moodFillPath.lineTo(getX(data.size - 1), chartH)
            moodFillPath.lineTo(getX(0), chartH)
            moodFillPath.close()
            moodFillPaint.shader = LinearGradient(
                0f, 0f, 0f, chartH,
                Color.parseColor("#447C3AED"), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            canvas.drawPath(moodFillPath, moodFillPaint)

            val moodPath = Path()
            data.forEachIndexed { i, p ->
                val x = getX(i); val y = getMoodY(p.moodScore)
                if (i == 0) moodPath.moveTo(x, y) else moodPath.lineTo(x, y)
            }
            canvas.drawPath(moodPath, moodLinePaint)

            // Dots on mood data points
            dotPaint.color = Color.parseColor("#7C3AED")
            data.forEachIndexed { i, p ->
                if (p.moodScore > 0f) {
                    canvas.drawCircle(getX(i), getMoodY(p.moodScore), 7f, dotPaint)
                }
            }
        }

        // No mood data hint
        if (!hasMoodData) {
            canvas.drawText(
                "Log your mood below to see correlation",
                chartW / 2f, chartH / 2f, noDataPaint
            )
        }

        // Hour labels
        data.forEachIndexed { i, p ->
            canvas.drawText(p.hourLabel, getX(i), height.toFloat() - 4f, labelPaint)
        }
    }
}

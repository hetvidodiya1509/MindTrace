package com.mindtrace.app.ui.insights

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class LineChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private val moodData = listOf(7f, 6f, 8f, 7f, 5f, 4f, 3f)
    private val usageData = listOf(4f, 5f, 3f, 6f, 7f, 8f, 9f)
    private val labels = listOf("8am", "10am", "12pm", "2pm", "4pm", "6pm", "12am")

    private val moodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7C3AED")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val usagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00D4FF")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillMoodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B5FA0")
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val labelH = 28f
        val chartH = h - labelH
        val maxVal = 10f
        val stepX = w / (moodData.size - 1)

        fun getX(i: Int) = i * stepX
        fun getY(v: Float) = chartH - (v / maxVal) * (chartH - 10f)

        // Draw mood area fill
        val moodPath = Path()
        moodPath.moveTo(getX(0), getY(moodData[0]))
        for (i in 1 until moodData.size) moodPath.lineTo(getX(i), getY(moodData[i]))
        moodPath.lineTo(getX(moodData.size - 1), chartH)
        moodPath.lineTo(getX(0), chartH)
        moodPath.close()
        fillMoodPaint.shader = LinearGradient(0f, 0f, 0f, chartH,
            Color.parseColor("#447C3AED"), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawPath(moodPath, fillMoodPaint)

        // Draw mood line
        val moodLinePath = Path()
        moodLinePath.moveTo(getX(0), getY(moodData[0]))
        for (i in 1 until moodData.size) moodLinePath.lineTo(getX(i), getY(moodData[i]))
        canvas.drawPath(moodLinePath, moodPaint)

        // Draw usage line
        val usageLinePath = Path()
        usageLinePath.moveTo(getX(0), getY(usageData[0]))
        for (i in 1 until usageData.size) usageLinePath.lineTo(getX(i), getY(usageData[i]))
        canvas.drawPath(usageLinePath, usagePaint)

        // Labels
        labels.forEachIndexed { i, label ->
            canvas.drawText(label, getX(i), h, textPaint)
        }
    }
}

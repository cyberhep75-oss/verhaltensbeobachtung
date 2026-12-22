package org.example.verhaltensbeobachtung

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class BarChartView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var labels = listOf<String>()
    private var values = listOf<Int>()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5E35B1.toInt() }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF757575.toInt() }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF212121.toInt()
        textAlign = Paint.Align.CENTER
    }

    fun setData(labels: List<String>, values: List<Int>) {
        this.labels = labels
        this.values = values
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return
        val density = resources.displayMetrics.density
        val pad = 4 * density
        val bottomPad = 16 * density
        val topPad = 14 * density
        labelPaint.textSize = 9 * density
        labelPaint.textAlign = Paint.Align.CENTER
        valuePaint.textSize = 10 * density

        val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        val chartHeight = height - bottomPad - topPad
        val slot = (width - 2 * pad) / values.size
        val barWidth = slot * 0.6f

        values.forEachIndexed { i, v ->
            val barHeight = if (v == 0) 0f else chartHeight * v / maxValue
            val left = pad + i * slot + (slot - barWidth) / 2
            val top = topPad + chartHeight - barHeight
            canvas.drawRect(left, top, left + barWidth, topPad + chartHeight, barPaint)
            if (v > 0) {
                canvas.drawText(v.toString(), left + barWidth / 2, top - 2 * density, valuePaint)
            }
            canvas.drawText(
                labels.getOrElse(i) { "" },
                left + barWidth / 2,
                height - 3 * density,
                labelPaint
            )
        }
    }
}

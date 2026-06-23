package com.edgeai.cheatingdetection

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var results: List<TrackedDetection> = emptyList()

    private val boxPaint = Paint()
    private val textBackgroundPaint = Paint()
    private val textPaint = Paint()
    private val bounds = Rect()

    init {
        initPaints()
        setWillNotDraw(false)
    }

    private fun initPaints() {
        boxPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            isAntiAlias = true
        }

        textBackgroundPaint.apply {
            color = Color.parseColor("#CC000000")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        textPaint.apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            textSize = 36f
            isAntiAlias = true
        }
    }

    fun setResults(boundingBoxes: List<TrackedDetection>) {
        results = boundingBoxes
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val scaleX = width.toFloat() / 640f
        val scaleY = height.toFloat() / 640f

        for (tracked in results) {
            val box = tracked.box

            val left = box.x1 * scaleX
            val top = box.y1 * scaleY
            val right = box.x2 * scaleX
            val bottom = box.y2 * scaleY

            val isCheating = box.className.equals("cheating", ignoreCase = true)
            val isSaved = tracked.evidenceSaved

            boxPaint.color = when {
                isSaved -> Color.YELLOW
                isCheating -> Color.RED
                else -> Color.GREEN
            }

            canvas.drawRect(left, top, right, bottom, boxPaint)

            val showLabel = isCheating || box.cnf >= 0.70f || isSaved
            if (!showLabel) {
                continue
            }

            val text = if (isSaved) {
                "SAVED - ID ${tracked.trackId} - ${box.className.uppercase()} ${(box.cnf * 100).toInt()}%"
            } else {
                "ID ${tracked.trackId} - ${box.className.uppercase()} ${(box.cnf * 100).toInt()}%"
            }

            textPaint.getTextBounds(text, 0, text.length, bounds)

            val textWidth = bounds.width()
            val textHeight = bounds.height()

            var textTopY = top

            if (textTopY < textHeight + 20f) {
                textTopY = textHeight + 20f
            }

            val bgRect = RectF(
                left,
                textTopY - textHeight - 20f,
                left + textWidth + 30f,
                textTopY
            )

            canvas.drawRect(bgRect, textBackgroundPaint)
            canvas.drawText(text, left + 15f, textTopY - 10f, textPaint)
        }
    }
}
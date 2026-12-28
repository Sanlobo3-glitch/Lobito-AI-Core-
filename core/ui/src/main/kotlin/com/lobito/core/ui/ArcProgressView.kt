package com.lobito.core.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class ArcProgressView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {
    var progress: Float = 0f
        set(value) { field = value; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.CYAN
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.DKGRAY
    }
    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val r = (minOf(width, height) / 2f) - 8f
        canvas.drawArc(cx-r, cy-r, cx+r, cy+r, 135f, 270f, false, bgPaint)
        canvas.drawArc(cx-r, cy-r, cx+r, cy+r, 135f, 270f * (progress/100f), false, paint)
    }
}

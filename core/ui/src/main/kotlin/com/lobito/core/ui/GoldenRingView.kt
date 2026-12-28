package com.lobito.core.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class GoldenRingView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.parseColor("#FFD700")
        alpha = 180
    }
    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val r = (minOf(width, height) / 2f) - 6f
        canvas.drawCircle(cx, cy, r, paint)
    }
}

package com.lobito.core.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class ParticleBackgroundView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {
    private val paint = Paint().apply { color = Color.WHITE; alpha = 40 }
    private val particles = List(60) { floatArrayOf(Random.nextFloat(), Random.nextFloat()) }
    override fun onDraw(canvas: Canvas) {
        particles.forEach { p ->
            canvas.drawCircle(p[0] * width, p[1] * height, 2f, paint)
        }
    }
}

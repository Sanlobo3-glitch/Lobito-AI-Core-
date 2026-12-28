package com.lobito.core.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class MatrixRainView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private val CHAR_SIZE = 26f
    private val FRAME_MS  = 50L // 20fps — suave en ARM64

    private val chars = "アイウエオカキクケコサシスセソタチツテトナニヌネノ0123456789ABCDEF><|/\\"

    private val paintHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = CHAR_SIZE
        color = Color.rgb(180, 255, 180)
    }
    private val paintFade = Paint().apply {
        color = Color.argb(30, 0, 0, 0)
    }
    private val paintBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = CHAR_SIZE
        color = Color.rgb(0, 180, 0)
    }

    private var backBitmap: Bitmap? = null
    private var backCanvas: Canvas? = null
    private var drops      = IntArray(0)
    private var columnCount = 0
    private var running    = false

    private val ticker = object : Runnable {
        override fun run() {
            if (running) {
                invalidate()
                postDelayed(this, FRAME_MS)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        backBitmap?.recycle()
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        backBitmap = bmp
        backCanvas = Canvas(bmp).also { it.drawColor(Color.BLACK) }

        columnCount = (w / CHAR_SIZE).toInt().coerceAtLeast(1)
        val rows    = (h / CHAR_SIZE).toInt().coerceAtLeast(1)
        drops       = IntArray(columnCount) { Random.nextInt(-rows, 0) }
    }

    override fun onDraw(canvas: Canvas) {
        val bc  = backCanvas ?: return
        val bmp = backBitmap  ?: return

        // Capa negra semi-transparente → crea el rastro que se desvanece
        bc.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paintFade)

        for (i in 0 until columnCount) {
            val x = i * CHAR_SIZE
            val y = drops[i] * CHAR_SIZE

            // Carácter cabeza (brillante)
            bc.drawText(chars[Random.nextInt(chars.length)].toString(), x, y, paintHead)

            // Carácter un paso atrás (más oscuro)
            if (drops[i] > 1) {
                bc.drawText(chars[Random.nextInt(chars.length)].toString(), x, y - CHAR_SIZE, paintBody)
            }

            // Reiniciar columna aleatoriamente al llegar al fondo
            if (y > height && Random.nextFloat() > 0.975f) drops[i] = 0
            drops[i]++
        }

        canvas.drawBitmap(bmp, 0f, 0f, null)
    }

    // ── API pública ──────────────────────────────────────────────────────────
    fun start() {
        if (!running) {
            running = true
            post(ticker)
        }
    }

    fun stop() {
        running = false
        removeCallbacks(ticker)
    }

    // ── Ciclo de vida automático ─────────────────────────────────────────────
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        backBitmap?.recycle()
        backBitmap = null
        super.onDetachedFromWindow()
    }
}

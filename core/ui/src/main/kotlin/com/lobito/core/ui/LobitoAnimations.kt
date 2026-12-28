package com.lobito.core.ui

import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.TextView

/**
 * LOBITO AI - MOTOR DE ANIMACIONES UI
 * Centraliza los efectos visuales para mantener la identidad del lobo.
 */
object LobitoAnimations {

    private val handler = Handler(Looper.getMainLooper())

    /**
     * Efecto de máquina de escribir (Typewriter) original de Richard.
     * @param tv El TextView donde se escribirá.
     * @param text El mensaje completo.
     * @param delayMs Velocidad de escritura (default 38ms).
     * @param onDone Acción al terminar.
     */
    fun typewriterEffect(
        tv: TextView, 
        text: String, 
        delayMs: Long = 38L, 
        onDone: () -> Unit = {}
    ) {
        tv.text = ""
        var index = 0
        
        val runnable = object : Runnable {
            override fun run() {
                if (index <= text.length) {
                    tv.text = text.substring(0, index)
                    index++
                    handler.postDelayed(this, delayMs)
                } else {
                    onDone()
                }
            }
        }
        handler.post(runnable)
    }

    /**
     * Animación de desvanecimiento (Fade Out) usada en la burbuja.
     */
    fun fadeOut(tv: TextView, durationMs: Long = 400L, onFinished: () -> Unit) {
        val fadeOut = AlphaAnimation(1f, 0f).apply {
            duration = durationMs
            setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(a: Animation?) {}
                override fun onAnimationRepeat(a: Animation?) {}
                override fun onAnimationEnd(a: Animation?) {
                    onFinished()
                }
            })
        }
        tv.startAnimation(fadeOut)
    }

    /**
     * Efecto de destello (Flash) al tocar la burbuja.
     */
    fun flashEffect(view: android.view.View) {
        val flash = AlphaAnimation(1f, 0.25f).apply {
            duration = 80
            repeatCount = 1
            repeatMode = Animation.REVERSE
        }
        view.startAnimation(flash)
    }
}

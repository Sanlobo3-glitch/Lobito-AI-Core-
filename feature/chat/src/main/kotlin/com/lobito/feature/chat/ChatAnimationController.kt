package com.lobito.feature.chat
import com.lobito.core.ui.R as CoreR

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationUtils
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView

class ChatAnimationController(
    private val lobitoLogo: ImageView,
    private val magicAura: ImageView,
    private val welcomeContainer: View,
    private val inputEditText: EditText
) {
    private val auraHandler = Handler(Looper.getMainLooper())
    private val hintHandler = Handler(Looper.getMainLooper())
    private val typeHandler = Handler(Looper.getMainLooper())
    private var hintIndex   = 0

    private val dynamicHints = listOf(
        "¿Qué deseas explorar hoy?",
        "Puedo analizar imágenes, código o texto.",
        "Pregúntame lo que sea, estoy listo.",
        "¿Empezamos con una historia?",
        "Dime qué tienes en mente...",
        "Estoy aquí para lo que necesites.",
        "¿Buscamos algo en la web juntos?",
        "Puedo calcular, crear o explicar."
    )

    fun startLogoLife() {
        lobitoLogo.startAnimation(
            AnimationUtils.loadAnimation(lobitoLogo.context, CoreR.anim.shimmer_pulse)
        )
    }

    fun startMagicCycle() {
        triggerMagicEffect()
        auraHandler.postDelayed(object : Runnable {
            override fun run() {
                if (welcomeContainer.visibility == View.VISIBLE) triggerMagicEffect()
                auraHandler.postDelayed(this, 60_000L)
            }
        }, 60_000L)
    }

    fun triggerMagicEffect() {
        magicAura.visibility = View.VISIBLE
        magicAura.startAnimation(
            AnimationUtils.loadAnimation(magicAura.context, CoreR.anim.magic_sparkle)
        )
        Handler(Looper.getMainLooper()).postDelayed(
            { magicAura.visibility = View.INVISIBLE }, 5_000L
        )
    }

    fun startDynamicHints(tvHint: TextView) {
        tvHint.visibility = View.VISIBLE
        var cycleRunnable: Runnable? = null
        cycleRunnable = Runnable {
            if (welcomeContainer.visibility != View.VISIBLE) return@Runnable
            val fadeOut = AlphaAnimation(1f, 0f).apply { duration = 350 }
            fadeOut.setAnimationListener(object : android.view.animation.Animation.AnimationListener {
                override fun onAnimationStart(a: android.view.animation.Animation?) {}
                override fun onAnimationRepeat(a: android.view.animation.Animation?) {}
                override fun onAnimationEnd(a: android.view.animation.Animation?) {
                    val hint = dynamicHints[hintIndex % dynamicHints.size]
                    hintIndex++
                    typewriterEffect(tvHint, hint) {
                        cycleRunnable?.let { hintHandler.postDelayed(it, 6_000L) }
                    }
                }
            })
            tvHint.startAnimation(fadeOut)
        }
        hintHandler.post(cycleRunnable)
    }

    fun setupInputFocusListener(tvHint: TextView) {
        inputEditText.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && tvHint.visibility == View.VISIBLE) {
                tvHint.animate().alpha(0f).setDuration(400).withEndAction {
                    tvHint.visibility = View.GONE
                    hintHandler.removeCallbacksAndMessages(null)
                }.start()
            }
        }
    }

    fun typewriterEffect(tv: TextView, text: String, onDone: () -> Unit) {
        tv.text = ""; var index = 0
        val typeRunnable = object : Runnable {
            override fun run() {
                if (index <= text.length) {
                    tv.text = text.substring(0, index)
                    index++
                    typeHandler.postDelayed(this, 42L)
                } else onDone()
            }
        }
        typeHandler.post(typeRunnable)
    }

    fun destroy() {
        auraHandler.removeCallbacksAndMessages(null)
        hintHandler.removeCallbacksAndMessages(null)
        typeHandler.removeCallbacksAndMessages(null)
    }
}

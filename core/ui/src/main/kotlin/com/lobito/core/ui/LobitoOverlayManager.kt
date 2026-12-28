package com.lobito.core.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import android.widget.FrameLayout
import android.widget.TextView
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow

/**
 * LobitoOverlayManager — Overlay unificado para toda la app.
 * Ubicación canónica: core:ui
 * feature:chat y feature:web usan typealias hacia aquí.
 */
object LobitoOverlayManager {

    private var currentOverlay: FrameLayout? = null
    private var messageTextView: TextView? = null
    private var streamingJob: Job? = null
    private var overlayScope: CoroutineScope? = null
    private val handler = Handler(Looper.getMainLooper())

    fun showMessage(activity: Activity, text: String) {
        activity.runOnUiThread { prepareOverlay(activity); messageTextView?.text = text }
    }

    fun showTimedMessage(activity: Activity, text: String, durationMs: Long = 3000) {
        activity.runOnUiThread {
            prepareOverlay(activity)
            messageTextView?.text = text
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({ hide(activity) }, durationMs)
        }
    }

    fun showTimedMessage(context: Context, text: String, durationMs: Long = 3000) {
        (context as? Activity)?.let { showTimedMessage(it, text, durationMs) }
    }

    fun startStreaming(activity: Activity, initialText: String = "Lobito procesando...") {
        activity.runOnUiThread { prepareOverlay(activity); messageTextView?.text = initialText }
    }

    fun startStreaming(context: Context, initialText: String = "Lobito procesando...") {
        (context as? Activity)?.let { startStreaming(it, initialText) }
    }

    fun updateStreamingText(text: String) {
        currentOverlay?.post { messageTextView?.text = text }
    }

    fun observeFlow(activity: Activity, flow: Flow<String>) {
        overlayScope?.cancel()
        overlayScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        overlayScope?.launch {
            startStreaming(activity)
            try { flow.collect { updateStreamingText(it) }; delay(1500) }
            finally { hide(activity) }
        }
    }

    fun hide(activity: Activity) {
        streamingJob?.cancel(); streamingJob = null
        handler.removeCallbacksAndMessages(null)
        val overlay = currentOverlay ?: return
        activity.runOnUiThread {
            val fadeOut = AlphaAnimation(1f, 0f).apply { duration = 350 }
            overlay.startAnimation(fadeOut)
            overlay.postDelayed({
                (overlay.parent as? ViewGroup)?.removeView(overlay)
                if (currentOverlay == overlay) { currentOverlay = null; messageTextView = null }
            }, 360)
        }
    }

    fun hide(context: Context) { (context as? Activity)?.let { hide(it) } }

    fun show(context: Context, message: String) { showMessage(context as? Activity ?: return, message) }

    private fun prepareOverlay(activity: Activity) {
        if (currentOverlay != null) { handler.removeCallbacksAndMessages(null); return }
        val padding = 35
        messageTextView = TextView(activity).apply {
            setTextColor(Color.WHITE); textSize = 15f; setPadding(padding, 20, padding, 20)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE; cornerRadius = 45f
                setColor(Color.parseColor("#E61A1A1A"))
            }
        }
        currentOverlay = FrameLayout(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            addView(messageTextView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = getStatusBarHeight(activity) + 30
            })
        }
        activity.addContentView(currentOverlay, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        AnimationSet(true).apply {
            addAnimation(TranslateAnimation(0f, 0f, -60f, 0f).apply { duration = 300 })
            addAnimation(AlphaAnimation(0f, 1f).apply { duration = 300 })
            currentOverlay?.startAnimation(this)
        }
    }

    private fun getStatusBarHeight(activity: Activity): Int {
        val resId = activity.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) activity.resources.getDimensionPixelSize(resId) else 40
    }
}

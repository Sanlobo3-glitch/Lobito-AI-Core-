package com.lobito.feature.web

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

class WebIntelligenceController(
    private val activity: AppCompatActivity,
    private val onUrlSelected: (String) -> Unit
) {
    private var overlayView: View? = null

    fun isOpen(): Boolean = overlayView != null

    fun open() {
        if (overlayView != null) return
        val overlay = IntelligenceOverlay(
            activity,
            onUrlSelected = { query -> close(); onUrlSelected(query) },
            onDismiss     = { close() }
        )
        overlayView = overlay.getView()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        overlayView?.translationY = root.height.toFloat()
        root.addView(overlayView)
        overlayView?.animate()?.translationY(0f)?.setDuration(300)
            ?.setInterpolator(DecelerateInterpolator())?.start()
        overlayView?.postDelayed({
            val et = overlayView?.findViewById<EditText>(R.id.et_intelligence_search)
            et?.requestFocus()
            (activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(et, InputMethodManager.SHOW_IMPLICIT)
        }, 350)
    }

    fun close() {
        overlayView?.let { view ->
            val root = activity.findViewById<ViewGroup>(android.R.id.content)
            view.animate().translationY(root.height.toFloat()).setDuration(250)
                .setInterpolator(AccelerateInterpolator()).withEndAction {
                    root.removeView(view)
                    overlayView = null
                }.start()
        }
    }
}

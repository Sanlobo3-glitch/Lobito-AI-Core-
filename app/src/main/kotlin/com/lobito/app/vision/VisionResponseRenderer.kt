package com.lobito.app.vision

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.lobito.feature.web.LobitoOverlayManager

class VisionResponseRenderer(
    private val activity:     AppCompatActivity,
    private val rootLayout:   View,
    private val responseText: TextView,
    private val inputUser:    EditText,
    private val actionIsland: View
) {
    fun applyTheme() {
        val isDark = activity.getSharedPreferences("LobitoPrefs", Context.MODE_PRIVATE)
            .getBoolean("dark_mode", true)
        if (isDark) {
            rootLayout.setBackgroundColor(Color.parseColor("#121212"))
            responseText.setTextColor(Color.WHITE)
            inputUser.setTextColor(Color.WHITE)
            inputUser.setHintTextColor(Color.GRAY)
        } else {
            rootLayout.setBackgroundColor(Color.parseColor("#F5F5F5"))
            responseText.setTextColor(Color.BLACK)
            inputUser.setTextColor(Color.BLACK)
            inputUser.setHintTextColor(Color.DKGRAY)
        }
    }

    fun showResult(text: String) {
        LobitoOverlayManager.hide(activity)
        responseText.text = text
        actionIsland.visibility = View.VISIBLE
    }

    fun showError(message: String, prefix: String, retryMsg: String) {
        LobitoOverlayManager.hide(activity)
        LobitoOverlayManager.showTimedMessage(activity, retryMsg)
        responseText.text = "$prefix $message"
    }

    fun showLoading(message: String) {
        actionIsland.visibility = View.GONE
        LobitoOverlayManager.startStreaming(activity, message)
    }
}

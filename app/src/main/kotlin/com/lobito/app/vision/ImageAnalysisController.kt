package com.lobito.app.vision

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.lobito.app.R

class ImageAnalysisController(
    private val activity:      AppCompatActivity,
    private val inputUser:     EditText,
    private val ttsController: VisionTTSController,
    private val getResponse:   () -> String,
    private val onSend:        (String) -> Unit
) {
    fun setupButtons() {
        val btnCopy  = activity.findViewById<ImageView>(R.id.btn_copy_text)
        val btnSpeak = activity.findViewById<ImageView>(R.id.btn_speak_text)
        btnCopy.setImageResource(R.drawable.ic_copy)
        btnSpeak.setImageResource(R.drawable.ic_volume_up)

        activity.findViewById<ImageView>(R.id.btn_send_query).setOnClickListener {
            onSend(inputUser.text.toString())
        }
        inputUser.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { onSend(inputUser.text.toString()); true }
            else false
        }
        activity.findViewById<ImageView>(R.id.btn_close_analysis).setOnClickListener {
            activity.finish()
        }
        btnCopy.setOnClickListener {
            val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("Lobito AI", getResponse()))
            Toast.makeText(activity, activity.getString(R.string.vision_copied), Toast.LENGTH_SHORT).show()
        }
        activity.findViewById<ImageView>(R.id.btn_share_text).setOnClickListener {
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getResponse())
            }
            activity.startActivity(Intent.createChooser(i, activity.getString(R.string.vision_share_title)))
        }
        btnSpeak.setOnClickListener { ttsController.speak(getResponse()) }
    }
}

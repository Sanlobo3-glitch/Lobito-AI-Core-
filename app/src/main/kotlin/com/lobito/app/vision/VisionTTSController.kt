package com.lobito.app.vision

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.lobito.core.utils.TTSSanitizer
import java.util.Locale

class VisionTTSController(private val context: Context) : TextToSpeech.OnInitListener {
    companion object { private const val TAG = "VisionTTSController" }
    private var tts: TextToSpeech? = null

    fun init() { tts = TextToSpeech(context, this) }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
        else Log.e(TAG, "TTS falló al inicializar")
    }

    fun speak(text: String) {
        tts?.speak(TTSSanitizer.sanitize(text), TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun destroy() { tts?.shutdown(); tts = null }
}

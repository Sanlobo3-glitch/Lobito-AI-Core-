package com.lobito.feature.chat

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.TextView
import com.lobito.core.utils.LocaleHelper
import java.util.*

class VoiceCallTtsController(
    private val context: Context,
    private val txtTranscript: TextView,
    private val statusController: VoiceCallStatusController,
    private val onTtsDone: () -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    fun init() {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale(LocaleHelper.getLanguage(context))

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    statusController.setStatus("Lobito hablando...", 1.2f)
                }
                override fun onDone(id: String?) {
                    onTtsDone()
                }
                override fun onError(id: String?) {}
            })

            speak("Sistema de voz activo. ¿En qué te ayudo?")
        }
    }

    fun speak(text: String) {
        val cleanText = text
            .replace(Regex("<think>[\\s\\S]*?</think>"), "")
            .replace(Regex("[*#_]"), "")
        txtTranscript.text = cleanText
        speakBySentences(cleanText)
    }

    private fun speakBySentences(text: String) {
        val sentences = text
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (sentences.isEmpty()) return

        sentences.forEachIndexed { index, sentence ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "LOBITO_VOICE_$index"
            tts?.speak(sentence, queueMode, null, utteranceId)
        }
    }

    fun shutdown() {
        tts?.shutdown()
    }
}

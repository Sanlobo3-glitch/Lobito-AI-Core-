package com.lobito.feature.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.TextView
import com.lobito.core.utils.LocaleHelper

class VoiceCallSpeechController(
    private val context: Context,
    private val txtTranscript: TextView,
    private val statusController: VoiceCallStatusController,
    private val onResult: (String) -> Unit
) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private val mainHandler = Handler(Looper.getMainLooper())

    fun startListening(isWebSearchPending: Boolean) {
        if (isListening || isWebSearchPending) return
        mainHandler.post {
            statusController.muteSystemSounds(true)
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(p: Bundle?) {
                        isListening = true
                        statusController.setStatus("Te escucho...", 0.8f)
                        mainHandler.postDelayed({ statusController.muteSystemSounds(false) }, 400)
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull() ?: ""
                        if (text.isNotBlank()) {
                            txtTranscript.text = text
                            onResult(text)
                        } else {
                            startListening(false)
                        }
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        statusController.muteSystemSounds(false)
                        statusController.setStatus("Reintentando...", 1.0f)
                        mainHandler.postDelayed({ startListening(false) }, 1000)
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(r: Float) {}
                    override fun onBufferReceived(b: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(p: Bundle?) {}
                    override fun onEvent(it: Int, p: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, LocaleHelper.getLanguage(context))
            }
            speechRecognizer?.startListening(intent)
        }
    }

    fun destroy() {
        speechRecognizer?.destroy()
    }
}

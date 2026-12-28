package com.lobito.feature.chat

import com.lobito.core.utils.LobitoConfig
import com.lobito.core.ai.LobitoAIOperations
import com.lobito.core.ai.CoreEvent
import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.feature.chat.LobitoReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

@HiltViewModel
class AIEngineerViewModel @Inject constructor(
    application: Application,
    private val aiOperations: LobitoAIOperations
) : AndroidViewModel(application), TextToSpeech.OnInitListener {
    private val _isIndexing = MutableStateFlow(false)
    val isIndexing = _isIndexing.asStateFlow()
    private val _isMuted = MutableStateFlow(false)
    val isMuted = _isMuted.asStateFlow()
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    init {
        tts = TextToSpeech(application, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("es", "US"))
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true
                tts?.setPitch(0.85f)
                tts?.setSpeechRate(1.0f)
            }
        }
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value) tts?.stop()
    }

    fun executeEngineeringCommand(text: String, onUpdate: (String) -> Unit, onComplete: (String) -> Unit) {
        if (text.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            _isIndexing.value = true
            val fullAudit = try {
                LobitoReportExporter.generateFullAudit(getApplication())
            } catch (e: Exception) {
                "Error en auditoría: ${e.message}"
            }
            val labPrompt = """
                ${LobitoConfig.LAB_SYSTEM_INSTRUCTION}
                [DNA_REPORT_START]
                $fullAudit
                [DNA_REPORT_END]
                [USER_REQUEST]: $text
                INSTRUCCIÓN: Analiza el reporte anterior y responde con precisión.
            """.trimIndent()
            try {
                var fullResponse = ""
                aiOperations.process(
                    userText   = text,
                    fullPrompt = labPrompt,
                    fileParts  = emptyList(),
                    model      = com.lobito.core.utils.LobitoConfig.MODEL_ADVANCED,
                    isOnline   = true
                ).collect { event ->
                    if (event is CoreEvent.Partial) {
                        fullResponse += event.chunk
                        onUpdate(fullResponse)
                    }
                }
                onComplete(fullResponse)
                if (isTtsReady && !_isMuted.value) {
                    val cleanText = fullResponse.replace(Regex("[*#_`]"), "")
                    tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "LOBITO_VOICE")
                }
            } catch (e: Exception) {
                onUpdate("⚠️ ERROR DE ENLACE: ${e.message}")
            } finally {
                _isIndexing.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

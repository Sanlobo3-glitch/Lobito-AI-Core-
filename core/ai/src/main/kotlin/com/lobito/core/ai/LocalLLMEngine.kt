package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalLLMEngine private constructor(private val context: Context) {

    private var llmInference: LlmInference? = null
    private var isInitialized = false
    private var streamingCallback: ((String, Boolean) -> Unit)? = null

    companion object {
        private const val TAG = "LocalLLMEngine"
        private const val MAX_TOKENS = 1024
        private const val TEMPERATURE = 0.7f
        private const val TOP_K = 40
        private const val MODEL_FILENAME = "gemma2b-it-int4.bin"

        @Volatile
        private var instance: LocalLLMEngine? = null

        fun getInstance(context: Context): LocalLLMEngine {
            return instance ?: synchronized(this) {
                instance ?: LocalLLMEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private fun getModelPath(): String {
        val modelDir = File(context.filesDir, "models")
        if (!modelDir.exists()) modelDir.mkdirs()
        return File(modelDir, MODEL_FILENAME).absolutePath
    }

    suspend fun initialize(): InitResult = withContext(Dispatchers.IO) {
        try {
            val modelFile = File(getModelPath())
            if (!modelFile.exists()) {
                Log.w(TAG, "Modelo no encontrado: ${modelFile.absolutePath}")
                return@withContext InitResult.MODEL_NOT_FOUND
            }
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(getModelPath())
                .setMaxTokens(MAX_TOKENS)
                .setTemperature(TEMPERATURE)
                .setTopK(TOP_K)
                .setResultListener { partialResult, done ->
                    streamingCallback?.invoke(partialResult ?: "", done)
                }
                .build()
            llmInference = LlmInference.createFromOptions(context, options)
            isInitialized = true
            Log.i(TAG, "LocalLLMEngine inicializado")
            InitResult.SUCCESS
        } catch (e: Exception) {
            Log.e(TAG, "Error al inicializar: ${e.message}")
            isInitialized = false
            InitResult.ERROR
        }
    }

    suspend fun generate(prompt: String, userName: String = "Usuario"): String =
        withContext(Dispatchers.IO) {
            if (!isInitialized || llmInference == null) return@withContext ""
            try {
                llmInference!!.generateResponse(buildPrompt(prompt, userName)).trim()
            } catch (e: Exception) {
                Log.e(TAG, "Error en generate(): ${e.message}")
                ""
            }
        }

    /** Genera respuesta con historial multi-turn en formato Gemma IT nativo */
    suspend fun generateWithHistory(
        userText: String,
        userName: String,
        history: List<Pair<Boolean, String>>,
        systemExtra: String = ""
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized || llmInference == null) return@withContext ""
        try {
            val prompt = buildMultiTurnPrompt(userText, userName, history, systemExtra)
            llmInference!!.generateResponse(prompt).trim()
        } catch (e: Exception) {
            Log.e(TAG, "Error en generateWithHistory(): ${e.message}")
            ""
        }
    }

    private fun buildMultiTurnPrompt(
        userText: String,
        userName: String,
        history: List<Pair<Boolean, String>>,
        systemExtra: String = ""
    ): String {
        val sb = StringBuilder()
        sb.append("<start_of_turn>system\n")
        sb.append("Eres Lobito, el asistente IA personal de $userName. ")
        sb.append("IMPORTANTE: Tu nombre es Lobito, NO eres una asistente genérica. ")
        sb.append("Respondes siempre en español. ")
        if (systemExtra.isNotBlank()) {
            sb.append("\n\nLo que recuerdas sobre $userName:\n")
            sb.append(systemExtra.take(400))
        }
        sb.append("<end_of_turn>\n")
        history.takeLast(3).forEach { (isUser, text) ->
            val role = if (isUser) "user" else "model"
            sb.append("<start_of_turn>$role\n")
            sb.append(text.take(120))
            sb.append("<end_of_turn>\n")
        }
        sb.append("<start_of_turn>user\n")
        sb.append(userText)
        sb.append("<end_of_turn>\n")
        sb.append("<start_of_turn>model\n")
        return sb.toString()
    }

    suspend fun generateStreaming(
        prompt: String,
        userName: String = "Usuario",
        onToken: (String) -> Unit,
        onComplete: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!isInitialized || llmInference == null) { onComplete(""); return@withContext }
        try {
            streamingCallback = { token, done ->
                if (token.isNotEmpty()) onToken(token)
                if (done) { streamingCallback = null; onComplete(token) }
            }
            llmInference!!.generateResponseAsync(buildPrompt(prompt, userName))
        } catch (e: Exception) {
            Log.e(TAG, "Error en generateStreaming(): ${e.message}")
            streamingCallback = null
            onComplete("")
        }
    }

    fun isReady(): Boolean = isInitialized && llmInference != null

    fun getModelPath_Public(): String = getModelPath()

    fun release() {
        try { llmInference?.close() } catch (e: Exception) {
            Log.e(TAG, "Error al cerrar: ${e.message}")
        } finally {
            llmInference = null
            isInitialized = false
            streamingCallback = null
            instance = null
        }
    }

    private fun buildPrompt(userInput: String, userName: String): String {
        return "<start_of_turn>system\nEres Lobito, un asistente de IA inteligente y útil. " +
               "Respondes siempre en español de forma clara y concisa. " +
               "El usuario se llama $userName.<end_of_turn>\n" +
               "<start_of_turn>user\n$userInput<end_of_turn>\n" +
               "<start_of_turn>model\n"
    }

    enum class InitResult { SUCCESS, MODEL_NOT_FOUND, ERROR }
}

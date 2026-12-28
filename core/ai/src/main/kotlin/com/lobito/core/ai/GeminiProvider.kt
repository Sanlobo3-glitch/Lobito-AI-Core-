package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.LobitoErrorHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList

/**
 * GeminiProvider — Implementación cloud de LLMProvider.
 * Delega a LobitoCognitiveEngine (OkHttp + SSE).
 */
class GeminiProvider(
    private val context: Context,
    private val model:   String = LobitoConfig.MODEL_CHAT
) : LLMProvider {

    override val name           = "Gemini[$model]"
    override val requiresNetwork = true

    private val engine by lazy { LobitoCognitiveEngine(context) }

    companion object { private const val TAG = "GeminiProvider" }

    override suspend fun isAvailable(): Boolean =
        LobitoAIRouter.isNetworkAvailable(context)

    override suspend fun generate(
        prompt:    String,
        fileParts: List<Pair<String, String>>
    ): String {
        return try {
            engine.processInput(prompt, model, fileParts).toList().joinToString("")
                .ifBlank { "Sin respuesta de Gemini." }
        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, TAG)
            Log.e(TAG, "Error generate: ${e.message}", e)
            error.userMessage
        }
    }

    override fun generateStream(
        prompt:    String,
        fileParts: List<Pair<String, String>>
    ): Flow<String> = flow {
        try {
            engine.processInput(prompt, model, fileParts).collect { emit(it) }
        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, TAG)
            Log.e(TAG, "Error generateStream: ${e.message}", e)
            emit(error.userMessage)
        }
    }
}

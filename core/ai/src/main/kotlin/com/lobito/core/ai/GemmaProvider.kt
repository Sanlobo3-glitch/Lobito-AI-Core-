package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.core.utils.LobitoErrorHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * GemmaProvider — Implementación local offline de LLMProvider.
 * Delega a LocalLLMEngine (Gemma 2B INT4).
 */
class GemmaProvider(
    private val context:  Context,
    private val userName: String = "Usuario"
) : LLMProvider {

    override val name            = "Gemma2B-Local"
    override val requiresNetwork = false

    private val engine by lazy { LocalLLMEngine.getInstance(context) }

    companion object { private const val TAG = "GemmaProvider" }

    override suspend fun isAvailable(): Boolean {
        return try {
            engine.initialize() == LocalLLMEngine.InitResult.SUCCESS
        } catch (e: Exception) { false }
    }

    override suspend fun generate(
        prompt:    String,
        fileParts: List<Pair<String, String>>
    ): String {
        return try {
            when (engine.initialize()) {
                LocalLLMEngine.InitResult.SUCCESS ->
                    engine.generate(prompt, userName).ifBlank { "Sin respuesta offline." }
                LocalLLMEngine.InitResult.MODEL_NOT_FOUND ->
                    "⚠️ Modelo offline no instalado. Abre el Hub → 🤖 IA Local."
                LocalLLMEngine.InitResult.ERROR ->
                    "❌ Error al cargar el modelo local."
            }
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
            when (engine.initialize()) {
                LocalLLMEngine.InitResult.SUCCESS -> {
                    val result = engine.generate(prompt, userName)
                    emit(result.ifBlank { "Sin respuesta offline." })
                }
                LocalLLMEngine.InitResult.MODEL_NOT_FOUND ->
                    emit("⚠️ Modelo offline no instalado.")
                LocalLLMEngine.InitResult.ERROR ->
                    emit("❌ Error al cargar el modelo local.")
            }
        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, TAG)
            Log.e(TAG, "Error generateStream: ${e.message}", e)
            emit(error.userMessage)
        }
    }
}

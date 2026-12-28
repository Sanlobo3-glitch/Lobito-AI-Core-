package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.core.ai.LobitoObservabilityManager
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.LobitoErrorHandler
import kotlinx.coroutines.flow.Flow

/**
 * AIModelService — Punto único de llamadas a modelos IA.
 * Usa LLMProvider internamente — fácil de extender con nuevos modelos.
 * Selección automática: online → Gemini, offline → Gemma.
 */
class AIModelService(
    private val context: Context
) {
    companion object { private const val TAG = "AIModelService" }

    private fun geminiProvider(model: String) = GeminiProvider(context, model)
    private fun gemmaProvider()               = GemmaProvider(context)

    private fun selectProvider(model: String): LLMProvider =
        if (LobitoAIRouter.isNetworkAvailable(context)) geminiProvider(model)
        else gemmaProvider()

    /** Genera respuesta completa */
    suspend fun generate(
        prompt:    String,
        fileParts: List<Pair<String, String>> = emptyList(),
        model:     String = LobitoConfig.MODEL_CHAT
    ): String = selectProvider(model).generate(prompt, fileParts)

    /** Wrapper con observabilidad */
    suspend fun generateTracked(
        ctx:   Context,
        prompt: String,
        model:  String = LobitoConfig.MODEL_CHAT
    ) = LobitoObservabilityManager.track(ctx, model) { generate(prompt, model = model) }

    /** Stream token a token */
    fun generateStream(
        prompt:    String,
        fileParts: List<Pair<String, String>> = emptyList(),
        model:     String = LobitoConfig.MODEL_CHAT
    ): Flow<String> = selectProvider(model).generateStream(prompt, fileParts)

    /** Genera respuesta con imagen adjunta — usa GeminiProvider vía LLMProvider */
    suspend fun generateWithImage(
        prompt: String,
        base64: String,
        model:  String = LobitoConfig.MODEL_CHAT
    ): String = try {
        selectProvider(model).generate(prompt, listOf(Pair("image/jpeg", base64)))
    } catch (e: Exception) {
        LobitoErrorHandler.handle(e, TAG).userMessage
    }

    /** Crea un ModelBridge compatible con LobitoCoreAI */
    fun asModelBridge(model: String = LobitoConfig.MODEL_CHAT): ModelBridge =
        object : ModelBridge {
            override suspend fun generate(
                prompt: String,
                parts:  List<Pair<String, String>>
            ): String = this@AIModelService.generate(prompt, parts, model)
        }
}

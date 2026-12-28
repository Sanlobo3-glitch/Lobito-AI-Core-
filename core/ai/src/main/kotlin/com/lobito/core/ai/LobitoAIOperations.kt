package com.lobito.core.ai

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.util.Log
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.LobitoErrorHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * LobitoAIOperations — Fachada única de IA para toda la app.
 *
 * Responsabilidades:
 *   - RAG: extrae + construye contexto de memoria
 *   - Direct recall: responde desde memoria si hay match
 *   - Delega a CognitivePipeline (ThoughtEngine + AgentPlanner + AIModelService)
 *   - Aprendizaje posterior al mensaje
 *   - Sugerencias proactivas (batería, etc.)
 */
class LobitoAIOperations(
    private val context:        Context,
    private val pipeline:       CognitivePipeline,
    private val ragEngine:      LobitoRAGEngine,
    private val learningEngine: LearningEngine,
    private val resourceGuard:  ResourceGuard = ResourceGuard(context)
) {
    companion object { private const val TAG = "LobitoAIOperations" }

    fun process(
        userText:   String,
        fullPrompt: String,
        fileParts:  List<Pair<String, String>> = emptyList(),
        model:      String  = LobitoConfig.MODEL_CHAT,
        isOnline:   Boolean = true
    ): Flow<CoreEvent> = flow {

        try {
            // 0. Verificar recursos disponibles
            if (!resourceGuard.canRunNormalAI()) {
                emit(CoreEvent.Error("⚠️ Recursos insuficientes. ${resourceGuard.getSummary()}"))
                return@flow
            }
            if (resourceGuard.isUnderPressure()) {
                emit(CoreEvent.Suggestion(resourceGuard.getSummary()))
            }

            // 1. RAG — extraer y buscar en memoria
            ragEngine.extractAndSave(userText)
            val directRecall = ragEngine.tryDirectRecall(userText)

            if (directRecall != null) {
                Log.d(TAG, "Direct recall desde memoria RAG")
                emit(CoreEvent.Complete(directRecall, "rag_memory"))
                learningEngine.learnFromMessage(userText)
                return@flow
            }

            // 2. Decidir online vs. offline
            if (isOnline) {
                Log.d(TAG, "Modo online → CognitivePipeline [$model]")
                pipeline.execute(
                    userText   = userText,
                    fullPrompt = fullPrompt,
                    fileParts  = fileParts,
                    model      = model
                ).collect { emit(it) }
            } else {
                Log.d(TAG, "Sin red → LocalLLMEngine")
                emit(CoreEvent.Thinking("Modo offline activo", "OBSERVE"))
                val response = LobitoAIRouter.askLocal(context, fullPrompt)
                emit(CoreEvent.Partial(response))
                emit(CoreEvent.Complete(response, "local"))
            }

            // 3. Aprendizaje posterior
            learningEngine.learnFromMessage(userText)

            // 4. Sugerencias proactivas
            getProactiveSuggestion()?.let { emit(CoreEvent.Suggestion(it)) }

        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, TAG)
            Log.e(TAG, "Error en process: ${e.message}", e)
            emit(CoreEvent.Error(error.userMessage))
        }
    }

    /** Movido desde LobitoCoreAI */
    private fun getProactiveSuggestion(): String? {
        val bm = runCatching {
            context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        }.getOrNull() ?: return null
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return when {
            level < 10 && !bm.isCharging -> "⚡ Batería crítica al $level%"
            level < 20 && !bm.isCharging -> "🔋 Batería baja al $level%"
            else -> null
        }
    }
}

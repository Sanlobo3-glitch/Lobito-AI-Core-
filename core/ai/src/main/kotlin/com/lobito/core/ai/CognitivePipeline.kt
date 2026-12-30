package com.lobito.core.ai

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * CognitivePipeline — Corazón del procesamiento AI.
 *
 * Pipeline:
 *   ThoughtEngine → complejidad + chain-of-thought
 *   IntentClassifier → intent tipado
 *   complejidad > 0.78 → AgentPlanner (multi-paso)
 *   complejidad ≤ 0.78 → AIModelService.generateStream (directo)
 */
class CognitivePipeline(
    private val modelService:  AIModelService,
    private val thoughtEngine: ThoughtEngine  = ThoughtEngine(),
    private val agentPlanner:  AgentPlanner   = AgentPlanner(
        toolExecutor = { _ -> "__TOOL__" },
        modelCaller  = { p -> modelService.generate(p) }
    )
) {
    companion object { private const val TAG = "CognitivePipeline" }

    fun execute(
        userText:   String,
        fullPrompt: String,
        fileParts:  List<Pair<String, String>> = emptyList(),
        model:      String = com.lobito.core.utils.LobitoConfig.MODEL_CHAT
    ): Flow<CoreEvent> = flow {

        // 1. Clasificar intent
        val intent = IntentClassifier.classify(userText)
        Log.d(TAG, "Intent: $intent")

        // 2. Chain-of-thought
        val thinking = thoughtEngine.think(userText, "", fileParts.isNotEmpty())
        thinking.thoughts.filter { it.isVisible }.forEach { t ->
            emit(CoreEvent.Thinking(t.content, t.step.name))
        }

        val complexity = thinking.complexity
        emit(CoreEvent.Thinking(
            "Intent: $intent | Complejidad: ${"%.2f".format(complexity)}",
            "ANALYZE"
        ))

        // 3. Ruta agente vs. directa
        val useAgent = fileParts.isEmpty() && (complexity > 0.78f || intent in listOf(
            IntentType.CODE, IntentType.ANALYZE, IntentType.CLIMATE
        ))

        if (useAgent) {
            Log.d(TAG, "Ruta agente — complejidad=$complexity intent=$intent")
            emit(CoreEvent.Thinking("Activando modo agente...", "PLAN"))

            val result = agentPlanner.execute(fullPrompt, fileParts.isNotEmpty())
            result.steps.forEach { step ->
                emit(CoreEvent.AgentStepEvent(step.description, result.steps.indexOf(step) + 1, result.steps.size))
            }
            emit(CoreEvent.Complete(result.answer, "agent", result.toolsUsed))

        } else {
            Log.d(TAG, "Ruta directa — model=$model")
            val sb = StringBuilder()
            modelService.generateStream(fullPrompt, fileParts, model).collect { chunk ->
                sb.append(chunk)
                emit(CoreEvent.Partial(chunk))
            }
            emit(CoreEvent.Complete(sb.toString(), model))
        }
    }
}

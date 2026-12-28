package com.lobito.core.ai

import android.app.ActivityManager
import android.content.Intent
import android.util.Log
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.util.UUID
import com.lobito.core.utils.LobitoErrorHandler

// ─────────────────────────────────────────────────────────────────
//  🐺 LobitoCoreAI — Cerebro central modular
//
//  Diseño: callbacks para desacoplarse de clases externas.
//  El ViewModel inyecta las funciones de modelo/decisión.
//
//  Pipeline:
//  Input → ThoughtEngine → AgentPlanner|ModelCaller
//        → LearningEngine → Output
// ─────────────────────────────────────────────────────────────────

// ── Eventos del stream ────────────────────────────────────────────
sealed class CoreEvent {
    data class Thinking(val thought: String, val step: String) : CoreEvent()
    data class AgentStepEvent(val description: String, val stepNum: Int, val total: Int) : CoreEvent()
    data class Partial(val chunk: String)                       : CoreEvent()
    data class Complete(val text: String, val model: String, val toolsUsed: List<String> = emptyList()) : CoreEvent()
    data class Error(val message: String)                       : CoreEvent()
    data class Suggestion(val message: String)                  : CoreEvent()
    data class ClaudeLifeEvent(val action: String, val intensity: Float) : CoreEvent()
}

// ── Interfaz de bridge hacia el ModelRouter externo ───────────────
interface ModelBridge {
    suspend fun generate(prompt: String, parts: List<Pair<String, String>> = emptyList()): String
}

class LobitoCoreAI private constructor(private val context: Context) {

    // ── Módulos internos ──────────────────────────────────────────
    private val thoughtEngine  = ThoughtEngine()
    private val learningEngine = LearningEngine(context)
    private val agentPlanner   = AgentPlanner(
        toolExecutor = { name    -> ToolRouter.executeTool(context, name) },
        modelCaller  = { prompt  -> modelBridge?.generate(prompt) ?: "ModelBridge no conectado." }
    )

    // ── Bridge inyectado por el ViewModel ─────────────────────────
    var modelBridge: ModelBridge? = null

    // ── Configuración ─────────────────────────────────────────────
    var deepThinkingEnabled    = true
    var agentModeEnabled       = false  // Activar solo para tareas explícitamente complejas
    var learningEnabled        = true
    var proactiveSuggestionsOn = true

    var currentSessionId = UUID.randomUUID().toString()
        private set







    // ── API pública ───────────────────────────────────────────────

    // ── Bridge para SendMessageUseCase ───────────────────────────
    // LobitoRequest y LobitoResponse están en feature:chat
    // Usamos strings genéricos para mantener core:ai desacoplado


    
    // ── Bridge de Vida para Claude AI ─────────────────────────────
    fun notifyClaudeVitality(action: String, intensity: Float = 1.0f) {
        Log.d("LobitoLife", "Pulso de vida recibido: $action (Intensidad: $intensity)")
        val intent = Intent("com.lobito.ACTION_CLAUDE_LIFE").apply {
            putExtra("action", action)
            putExtra("intensity", intensity)
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
    }

    // ── Singleton ─────────────────────────────────────────────────
    companion object {
        @Volatile private var instance: LobitoCoreAI? = null
        fun getInstance(context: Context): LobitoCoreAI =
            instance ?: synchronized(this) {
                instance ?: LobitoCoreAI(context.applicationContext).also { instance = it }
            }
    }
}

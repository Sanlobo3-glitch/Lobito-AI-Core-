import os

path = "app/src/main/kotlin/com/lobito/agents/AgentManager.kt"
code = """package com.lobito.agents

import android.content.Context
import android.util.Log
import com.lobito.core.system.AgentType
import com.lobito.core.system.Decision
import com.lobito.core.system.DecisionType

class AgentManager(private val context: Context) {

    private val TAG = "AgentManager"

    // Instancias persistentes de agentes
    val security    = SecurityAgent(context)
    val navigation  = NavigationAgent(context)
    val assistant   = AssistantAgent(context)
    val automation  = AutomationAgent(context)
    val learning    = LearningAgent(context)
    val sovereignty = SovereigntyAgent(context)

    fun execute(decision: Decision) {
        if (decision.type == DecisionType.IGNORE) return
        Log.d(TAG, "⚡ ${decision.type} → ${decision.agentTarget} | ${decision.reason}")
        when (decision.agentTarget) {
            AgentType.SECURITY    -> security.handle(decision)
            AgentType.NAVIGATION  -> navigation.handle(decision)
            AgentType.ASSISTANT   -> assistant.handle(decision)
            AgentType.AUTOMATION  -> automation.handle(decision)
            AgentType.LEARNING    -> learning.handle(decision)
            AgentType.SOVEREIGNTY -> sovereignty.handle(decision)
            AgentType.NONE        -> Unit
        }
    }
}

// --- Definiciones de Agentes (Restauradas del núcleo original) ---

class NavigationAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("NavigationAgent", "Analizando ruta: ${d.payload["url"]}") }
}

class AssistantAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("AssistantAgent", "Procesando asistencia: ${d.reason}") }
}

class AutomationAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("AutomationAgent", "Ejecutando tarea: ${d.payload["action"]}") }
}

class LearningAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("LearningAgent", "Actualizando modelo de usuario") }
}

class SecurityAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.w("SecurityAgent", "Validando integridad: ${d.reason}") }
}
"""
with open(path, "w") as f: f.write(code)
print("[OK] AgentManager y agentes base restaurados íntegramente.")

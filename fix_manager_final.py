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

    // Instancias de agentes (referenciando sus archivos externos)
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

// Agentes que aún no tienen archivo propio (Inline)
class NavigationAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("NavigationAgent", "Analizando: ${d.payload["url"]}") }
}

class AssistantAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("AssistantAgent", "Procesando: ${d.reason}") }
}

class AutomationAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("AutomationAgent", "Acción: ${d.payload["action"]}") }
}

class LearningAgent(private val ctx: Context) {
    fun handle(d: Decision) { Log.d("LearningAgent", "Aprendiendo patrones...") }
}
"""
with open(path, "w") as f: f.write(code)

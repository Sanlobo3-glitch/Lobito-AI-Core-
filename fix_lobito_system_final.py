import os

path = "app/src/main/kotlin/com/lobito/core/system/LobitoSystem.kt"
code = """package com.lobito.core.system

import android.content.Context
import android.util.Log
import com.lobito.core.cognitive.DecisionEngine
import com.lobito.agents.AgentManager
import com.lobito.core.memory.MemoryCore

class LobitoSystem(private val context: Context) {
    
    // Constructores limpios sin argumentos sobrantes
    private val decisionEngine = DecisionEngine()
    private val agentManager   = AgentManager(context)
    private val memory         = MemoryCore(context)

    fun processInput(text: String) {
        Log.d("LobitoSystem", "📥 Procesando entrada: $text")

        // 1. El DecisionEngine genera una instrucción basada en el texto
        val decision = decisionEngine.makeDecision(text)
        
        // 2. Registramos la actividad en la memoria
        memory.processEvent("Entrada: $text | Acción: ${decision.reason}")
        
        // 3. El AgentManager ejecuta la acción (SICP, Seguridad, etc.)
        agentManager.execute(decision)
    }

    // Método de utilidad para el estado del sistema
    fun getStatus(): String {
        return memory.getStats()
    }
}
"""
with open(path, "w") as f: f.write(code)
print("[OK] LobitoSystem.kt reconstruido y libre de referencias rotas.")

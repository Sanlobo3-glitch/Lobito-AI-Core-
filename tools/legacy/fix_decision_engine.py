import os

path = "app/src/main/kotlin/com/lobito/core/cognitive/DecisionEngine.kt"
code = """package com.lobito.core.cognitive

import com.lobito.core.system.Decision
import com.lobito.core.system.DecisionType
import com.lobito.core.system.AgentType

class DecisionEngine {

    fun makeDecision(input: String): Decision {
        // Lógica simplificada basada en el análisis de texto
        return when {
            input.contains("riesgo") || input.contains("clima") -> 
                Decision(
                    type = DecisionType.EXECUTE,
                    agentTarget = AgentType.SOVEREIGNTY,
                    reason = "Solicitud de datos SICP",
                    payload = mapOf("municipio" to "Libertador")
                )
            
            input.contains("seguridad") -> 
                Decision(
                    type = DecisionType.EXECUTE,
                    agentTarget = AgentType.SECURITY,
                    reason = "Alerta de integridad",
                    payload = mapOf("level" to "high")
                )

            else -> 
                Decision(
                    type = DecisionType.LOG_ONLY,
                    agentTarget = AgentType.ASSISTANT,
                    reason = "Consulta general",
                    payload = mapOf("text" to input)
                )
        }
    }
}
"""
with open(path, "w") as f: f.write(code)
print("[OK] DecisionEngine.kt saneado con la nueva arquitectura.")

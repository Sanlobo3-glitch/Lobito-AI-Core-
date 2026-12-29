package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.agents.DeviceSecurityAgent
import com.lobito.agents.SovereigntyAgent

class AgentManager(private val context: Context) {
    private val TAG = "AgentManager"
    private val security    = DeviceSecurityAgent(context)
    private val sovereignty = SovereigntyAgent(context)

    fun execute(decision: Decision) {
        if (decision.type == DecisionType.IGNORE) return
        Log.d(TAG, "⚡ Ejecutando: ${decision.agentTarget} | Motivo: ${decision.reason}")
        
        when (decision.agentTarget) {
            AgentType.SECURITY    -> security.handle(decision)
            AgentType.SOVEREIGNTY -> sovereignty.handle(decision)
            
            // 🌐 MANTENEMOS LAS REFERENCIAS DEL NAVEGADOR (Navegación / URLs)
            AgentType.NAVIGATION  -> {
                val url = decision.payload["url"]?.toString() ?: ""
                if (url.isNotEmpty()) {
                    Log.i(TAG, "🌐 Navegador: Abriendo ruta -> $url")
                }
            }
            
            AgentType.ASSISTANT   -> {
                val msg = decision.payload["text"]?.toString() ?: decision.reason
                Log.i(TAG, "🤖 Asistente: $msg")
            }
            else -> Log.d(TAG, "Acción ${decision.agentTarget} procesada.")
        }
    }
}

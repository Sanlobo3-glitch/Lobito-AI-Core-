package com.lobito.core.ai

import android.content.Context
import android.util.Log

object LobitoCortex {
    private var isRunning = false
    // Richard: Instanciamos el motor de decisión unificado
    private val decisionEngine = DecisionEngine()

    fun start(context: Context) {
        if (isRunning) return
        isRunning = true
        
        Log.i("LobitoCortex", "🐺 Iniciando Cerebro Core...")
        
        // Iniciamos el ciclo cognitivo que ya maneja los eventos del Bus
        CognitiveCycle.start(context)
    }

    /**
     * Richard: Este es el método que pedía el compilador en los errores anteriores.
     * Evalúa eventos usando el motor unificado.
     */
    fun evaluate(event: LobitoEvent): Decision {
        return decisionEngine.evaluateEvent(event)
    }

    /**
     * Procesa entrada de texto directa (Comandos de Richard)
     */
    fun processInput(input: String): Decision {
        return decisionEngine.makeDecision(input)
    }

    fun stop() {
        isRunning = false
        CognitiveCycle.stop()
    }

    fun isActive() = isRunning

    fun getCycleCount(): Long = CognitiveCycle.getCycleCount()

    fun getSystemStatus(): String = buildString {
        appendLine("🐺 LOBITO CORTEX STATUS")
        appendLine("Estado: ${if (isRunning) "✅ Activo" else "❌ Inactivo"}")
        appendLine("Ciclos: ${getCycleCount()}")
        val state = CognitiveCycle.getState()
        appendLine("Fase: ${state.phase}")
        appendLine("Decisiones: ${state.decisionsTotal}")
    }
}

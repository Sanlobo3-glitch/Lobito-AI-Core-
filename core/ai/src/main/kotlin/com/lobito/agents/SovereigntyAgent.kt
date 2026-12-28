package com.lobito.agents

import android.content.Context
import android.util.Log
import com.lobito.core.ai.Decision

class SovereigntyAgent(private val context: Context) {
    private val TAG = "SovereigntyAgent"

    fun handle(decision: Decision) {
        val ubicacion = decision.payload["municipio"]?.toString() ?: "Desconocido"
        val prefix = if (ubicacion.contains("Colombia")) "🇨🇴 Modo Internacional" else "🇻🇪 Modo Soberanía"
        Log.i(TAG, "$prefix: Monitoreando en $ubicacion")
    }
}

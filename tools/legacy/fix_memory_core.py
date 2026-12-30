import os

path = "app/src/main/kotlin/com/lobito/core/memory/MemoryCore.kt"
code = """package com.lobito.core.memory

import android.content.Context
import android.util.Log

class MemoryCore(private val context: Context) {
    // Sincronizado con el nuevo constructor sin argumentos de LearningEngine
    private val learningEngine = LearningEngine()

    fun processEvent(event: String) {
        Log.d("MemoryCore", "Procesando evento para memoria: $event")
        learningEngine.processExperience(event)
    }

    fun getStats(): String {
        return "Memoria Lobito: Operativa"
    }
}
"""
with open(path, "w") as f: f.write(code)
print("[OK] MemoryCore.kt sincronizado.")

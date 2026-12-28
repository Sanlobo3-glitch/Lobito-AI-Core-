package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.core.database.LobitoTelemetryManager

/**
 * LobitoObservabilityManager — Mide latencia y tokens de cada llamada IA.
 * Uso: wrap alrededor de generate() / generateStream()
 */
object LobitoObservabilityManager {
    private const val TAG = "LobitoObs"

    /** Ejecuta un bloque midiendo latencia y tokens aproximados. */
    suspend fun <T> track(
        context: Context,
        model: String,
        block: suspend () -> T
    ): T {
        val start = System.currentTimeMillis()
        return try {
            val result = block()
            val latency = System.currentTimeMillis() - start
            val tokens = estimateTokens(result.toString())
            LobitoTelemetryManager(context).logAiLatency(model, latency, tokens)
            Log.d(TAG, "[$model] latency=${latency}ms tokens~$tokens")
            result
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            LobitoTelemetryManager(context).logCrash("ai_error_$model",
                e.message ?: "Unknown", e.stackTraceToString())
            Log.e(TAG, "[$model] error after ${latency}ms: ${e.message}")
            throw e
        }
    }

    /** Aproxima tokens: ~4 caracteres por token (estándar GPT). */
    fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)

    /** Loguea evento de error manual sin relanzar. */
    fun logError(context: Context, tag: String, message: String) {
        LobitoTelemetryManager(context).logCrash(tag, message)
        Log.e(TAG, "[$tag] $message")
    }
}

package com.lobito.core.database

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LobitoTelemetryManager(private val context: Context) {

    private val dao: LobitoMetricDao by lazy {
        LobitoDatabase.getDatabase(context).metricDao()
    }
    private val scope = CoroutineScope(Dispatchers.IO)

    /** Loguea un evento genérico con categoría y valor. */
    fun logEvent(name: String, params: Map<String, Any> = emptyMap()) {
        val value = params.entries.joinToString("|") { "${it.key}=${it.value}" }
        log("event", name, value)
    }

    /** Loguea una navegación web. */
    fun logPageView(url: String) = log("web", "page_view", url.take(200))

    /** Loguea buffered con categoría/tag/valor. */
    fun logBuffered(category: String, tag: String, value: Any, metadata: Any? = null) {
        val full = if (metadata != null) "$value | $metadata" else value.toString()
        log(category, tag, full.take(500))
    }

    /** Loguea latencia de modelo IA. */
    fun logAiLatency(model: String, latencyMs: Long, tokensApprox: Int = 0) {
        scope.launch {
            try {
                dao.insert(LobitoMetricEntity(
                    module = "ai_latency", action = model,
                    durationMs = latencyMs, metadata = "tokens~$tokensApprox"
                ))
            } catch (e: Exception) { android.util.Log.w("Telemetry", e.message ?: "") }
        }
    }

    /** Loguea error crítico. */
    fun logCrash(tag: String, message: String, stackTrace: String = "") {
        scope.launch {
            try {
                dao.insert(LobitoMetricEntity(
                    module = "crash", action = tag, durationMs = 0L,
                    status = "ERROR", metadata = message.take(300),
                    errorType = stackTrace.take(200).ifBlank { null }
                ))
            } catch (e: Exception) { android.util.Log.w("Telemetry", e.message ?: "") }
        }
    }

    private fun log(category: String, tag: String, value: String) {
        scope.launch {
            try {
                dao.insert(
                    LobitoMetricEntity(
                        module    = category,
                        action    = tag,
                        durationMs = 0L,
                        metadata  = value.take(500)
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("Telemetry", "Error logging: ${e.message}")
            }
        }
    }

    companion object {
        fun getDetailedReport(monitor: Any): String {
            return try {
                // Importar los objetos de memoria en runtime para evitar dependencia circular
                val sessionClass  = Class.forName("com.lobito.core.ai.SessionMemory")
                val userClass     = Class.forName("com.lobito.core.ai.UserMemory")
                val behaviorClass = Class.forName("com.lobito.core.ai.BehaviorAnalyzer")

                val sessionSummary  = sessionClass.getDeclaredMethod("getSummary")
                    .invoke(sessionClass.kotlin.objectInstance ?: sessionClass) as? String ?: ""
                val userSummary     = userClass.getDeclaredMethod("getSummary")
                    .invoke(userClass.kotlin.objectInstance ?: userClass) as? String ?: ""
                val behaviorSummary = behaviorClass.getDeclaredMethod("getSummary")
                    .invoke(behaviorClass.kotlin.objectInstance ?: behaviorClass) as? String ?: ""

                buildString {
                    if (sessionSummary.isNotBlank())  { appendLine(sessionSummary);  appendLine() }
                    if (userSummary.isNotBlank())      { appendLine(userSummary);     appendLine() }
                    if (behaviorSummary.isNotBlank())  { appendLine(behaviorSummary) }
                }.ifBlank { "Sin datos de sesión aún — usa la app para generar telemetría." }
            } catch (e: Exception) {
                "Telemetría: ${e.message}"
            }
        }
    }
}

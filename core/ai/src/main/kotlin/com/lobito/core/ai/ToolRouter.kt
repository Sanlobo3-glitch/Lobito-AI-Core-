package com.lobito.core.ai

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ToolRouter — Convierte un IntentType en una Decision ejecutable por AgentManager.
 * Puente entre IntentClassifier y AgentManager.
 * También ejecuta herramientas del sistema (movido desde LobitoCoreAI).
 */
object ToolRouter {

    private const val TAG = "ToolRouter"

    fun route(intent: IntentType, rawText: String, payload: Map<String, Any?> = emptyMap()): Decision {
        Log.d(TAG, "Routing intent=$intent")
        return when (intent) {

            IntentType.WEB_SEARCH -> Decision(
                type        = DecisionType.EXECUTE,
                agentTarget = AgentType.ASSISTANT,
                reason      = "Búsqueda web: $rawText",
                payload     = payload + mapOf("tool" to "web_search", "query" to rawText)
            )

            IntentType.CLIMATE -> Decision(
                type        = DecisionType.EXECUTE,
                agentTarget = AgentType.SOVEREIGNTY,
                reason      = "Consulta climática SICP: $rawText",
                payload     = payload + mapOf("tool" to "clima", "context" to "SICP_ACTIVE")
            )

            IntentType.SECURITY -> Decision(
                type        = DecisionType.EXECUTE,
                agentTarget = AgentType.SECURITY,
                reason      = "Amenaza detectada en: $rawText",
                payload     = payload + mapOf("tool" to "security_scan")
            )

            IntentType.NAVIGATION -> Decision(
                type        = DecisionType.EXECUTE,
                agentTarget = AgentType.NAVIGATION,
                reason      = "Navegación solicitada",
                payload     = payload + mapOf("url" to extractUrl(rawText))
            )

            IntentType.SYSTEM_STATUS -> Decision(
                type        = DecisionType.EXECUTE,
                agentTarget = AgentType.ASSISTANT,
                reason      = "Estado del sistema",
                payload     = payload + mapOf("tool" to "system_status")
            )

            IntentType.CODE,
            IntentType.EXPLAIN,
            IntentType.ANALYZE,
            IntentType.WRITE,
            IntentType.GENERAL -> Decision(
                type        = DecisionType.LOG_ONLY,
                agentTarget = AgentType.ASSISTANT,
                reason      = "Consulta estándar [$intent]",
                payload     = payload + mapOf("text" to rawText)
            )
        }
    }

    /** Ejecuta herramientas del sistema — movido desde LobitoCoreAI */
    suspend fun executeTool(context: Context, toolName: String): String =
        withContext(Dispatchers.IO) {
            runCatching {
                when (toolName) {
                    "battery_status" -> {
                        val bm       = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                        val level    = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                        val charging = bm.isCharging
                        val status   = if (charging) "Cargando ⚡" else "No cargando 🔋"
                        "Batería: $level% — $status"
                    }
                    "network_status" -> {
                        val cm   = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                        when {
                            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)     == true -> "Red: WiFi 📶"
                            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Red: Datos móviles 📡"
                            else -> "Red: Sin conexión ❌"
                        }
                    }
                    "device_info" -> {
                        val am    = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                        val info  = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                        val total = info.totalMem / (1024 * 1024)
                        val free  = info.availMem  / (1024 * 1024)
                        "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · RAM ${total - free}/${total}MB"
                    }
                    "web_search" -> "__WEB_SEARCH__"
                    else         -> "Herramienta '$toolName' no disponible."
                }
            }.getOrElse { e -> "Error en $toolName: ${e.message}" }
        }

    /** Extrae la primera URL encontrada en el texto */
    private fun extractUrl(text: String): String {
        val urlRegex = Regex("https?://[^\\s]+")
        return urlRegex.find(text)?.value ?: text.trim()
    }
}

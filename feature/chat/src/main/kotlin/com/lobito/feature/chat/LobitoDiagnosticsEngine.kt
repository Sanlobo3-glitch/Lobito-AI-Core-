package com.lobito.feature.chat

import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LobitoDiagnosticsEngine(private val database: LobitoDatabase) {
    private val metricDao = database.metricDao()

    suspend fun getNetworkMode(): NetworkMode = withContext(Dispatchers.IO) {
        val avgAI = metricDao.getAverageDuration("AI") ?: 0.0
        return@withContext when {
            avgAI == 0.0 -> NetworkMode.NORMAL
            avgAI > 12000 -> NetworkMode.CRITICAL
            avgAI > 6000 -> NetworkMode.DEGRADED
            else -> NetworkMode.NORMAL
        }
    }

    suspend fun generateDiagnostics(): LobitoDiagnosticsReport = withContext(Dispatchers.IO) {
        val avgWeb = metricDao.getAverageDuration("WEBVIEW") ?: 0.0
        val avgAI = metricDao.getAverageDuration("AI") ?: 0.0
        val totalMetrics = metricDao.countMetrics()
        val anomalies = mutableListOf<String>()
        if (avgWeb > 3000) anomalies.add("WebView carga lenta detectada")
        if (avgAI > 6000) anomalies.add("Modelo IA con latencia degradada")
        if (avgAI > 12000) anomalies.add("Estado de red CRÍTICO")

        LobitoDiagnosticsReport(
            avgWebLoad = avgWeb,
            avgAIResponse = avgAI,
            totalMetrics = totalMetrics,
            anomalies = anomalies,
            healthScore = calculateHealth(avgAI, totalMetrics)
        )
    }

    private fun calculateHealth(avgAI: Double, total: Int): Int {
        var score = 100
        if (avgAI > 6000) score -= 20
        if (avgAI > 12000) score -= 40
        if (total > 15000) score -= 10
        return score.coerceAtLeast(0)
    }
}

data class LobitoDiagnosticsReport(
    val avgWebLoad: Double,
    val avgAIResponse: Double,
    val totalMetrics: Int,
    val anomalies: List<String>,
    val healthScore: Int
)

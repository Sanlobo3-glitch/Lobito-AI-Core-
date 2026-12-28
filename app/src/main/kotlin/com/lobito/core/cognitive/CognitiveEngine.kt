package com.lobito.core.cognitive

import android.content.Context
import com.lobito.core.ai.AgentType
import com.lobito.core.ai.LobitoEvent

class CognitiveEngine(private val context: Context) {
    private val suspiciousDomains  = listOf("track","ads","spy","phish","malware")
    private val dangerousExtensions = listOf(".apk",".exe",".sh",".zip")

    fun analyze(event: LobitoEvent): CognitiveContext = when (event) {
        is LobitoEvent.PageLoaded      -> analyzePage(event)
        is LobitoEvent.DownloadStarted -> analyzeDownload(event)
        // Richard: Los eventos de Clipboard y Sistema se procesarán genéricamente 
        // hasta que los declares en el Core AI para evitar errores de compilación.
        else -> CognitiveContext(event, UserIntent.IDLE, RiskLevel.NONE, confidence = 0.5f)
    }

    private fun analyzePage(event: LobitoEvent.PageLoaded): CognitiveContext {
        val url = event.url
        val suspicious = suspiciousDomains.any { url.contains(it, ignoreCase = true) }
        return CognitiveContext(
            event = event,
            intent = if (suspicious) UserIntent.SUSPICIOUS else UserIntent.BROWSING,
            riskLevel = if (suspicious) RiskLevel.HIGH else RiskLevel.NONE,
            patterns = if (suspicious) listOf("dominio_sospechoso") else emptyList(),
            suggestedAgents = if (suspicious) listOf(AgentType.SECURITY) else listOf(AgentType.NAVIGATION, AgentType.ASSISTANT),
            confidence = 0.85f
        )
    }

    private fun analyzeDownload(event: LobitoEvent.DownloadStarted): CognitiveContext {
        val url = event.url
        val dangerous = dangerousExtensions.any { url.endsWith(it, ignoreCase = true) }
        return CognitiveContext(
            event = event,
            intent = UserIntent.DOWNLOADING,
            riskLevel = if (dangerous) RiskLevel.MEDIUM else RiskLevel.LOW,
            patterns = if (dangerous) listOf("descarga_ejecutable") else emptyList(),
            suggestedAgents = listOf(AgentType.SECURITY),
            confidence = 0.9f
        )
    }
}

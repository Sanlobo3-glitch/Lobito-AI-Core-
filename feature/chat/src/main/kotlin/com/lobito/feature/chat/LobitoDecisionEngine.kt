package com.lobito.feature.chat

import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.core.database.LobitoUsageMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

class LobitoDecisionEngine(
    private val telemetryManager: LobitoTelemetryManager,
    private val diagnosticsEngine: LobitoDiagnosticsEngine,
    private val cacheManager: LobitoCacheManager,
    private val usageMonitor: LobitoUsageMonitor,
    private val basicEngine: BasicResponseEngine
,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private var aiTemporarilyDisabled = false
    private var retryTimestamp: Long = 0
    private val consecutiveTimeouts = AtomicInteger(0)

    suspend fun processPrompt(prompt: String, userName: String): DecisionResult = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        val behaviorSummary = LobitoTelemetryManager.getDetailedReport(usageMonitor)

        if (aiTemporarilyDisabled && now < retryTimestamp) {
            return@withContext DecisionResult.Offline(basicEngine.generateResponse(prompt, userName))
        } else if (aiTemporarilyDisabled) {
            aiTemporarilyDisabled = false
        }

        val cached = cacheManager.getCachedResponse(prompt)
        if (cached != null) {
            telemetryManager.logBuffered("AI", "CacheHit", 0, "SUCCESS")
            return@withContext DecisionResult.Cache(cached)
        }

        val networkMode = diagnosticsEngine.getNetworkMode()
        val isResourceConstrained = usageMonitor.isCpuHigh() || usageMonitor.isRamCritical()

        if (networkMode == NetworkMode.CRITICAL || isResourceConstrained) {
            telemetryManager.logBuffered("CORTEX", "ResourceConstraint", 0, "OFFLINE_FORCE")
            return@withContext DecisionResult.Offline(basicEngine.generateResponse(prompt, userName))
        }

        val compactMode = networkMode == NetworkMode.DEGRADED || usageMonitor.isCpuHigh()
        return@withContext DecisionResult.Online(prompt, compactMode, behaviorSummary)
    }

    fun registerTimeout() {
        val count = consecutiveTimeouts.incrementAndGet()
        if (count >= 3) {
            aiTemporarilyDisabled = true
            retryTimestamp = System.currentTimeMillis() + (2 * 60 * 1000)
            consecutiveTimeouts.set(0)
        }
    }

    fun resetTimeouts() {
        consecutiveTimeouts.set(0)
    }
}

sealed class DecisionResult {
    data class Online(val prompt: String, val compactMode: Boolean, val context: String = "") : DecisionResult()
    data class Cache(val response: String) : DecisionResult()
    data class Offline(val response: String) : DecisionResult()
}

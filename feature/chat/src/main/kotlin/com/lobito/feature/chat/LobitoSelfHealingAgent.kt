package com.lobito.feature.chat

import android.content.Context
import com.lobito.core.database.LobitoTelemetryManager
import kotlinx.coroutines.*

object LobitoSelfHealingAgent {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var context: Context

    fun initialize(ctx: Context) {
        this.context = ctx
        startMonitoring()
    }

    private fun startMonitoring() {
        scope.launch {
            while(isActive) {
                val runtime = Runtime.getRuntime()
                val memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
                if (memoryUsed > 200) {
                    System.gc()
                    LobitoTelemetryManager(context).logBuffered("CORTEX", "MEMORY_CLEANUP", memoryUsed.toLong(), "OK")
                }
                delay(60000)
            }
        }
    }
}

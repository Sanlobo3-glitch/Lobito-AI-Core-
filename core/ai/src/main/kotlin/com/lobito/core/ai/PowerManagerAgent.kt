package com.lobito.core.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PowerManagerAgent — Monitorea recursos y reduce funciones automáticamente.
 *
 * Ciclo cada 30s:
 *   - Evalúa RAM, batería
 *   - Emite PowerState al EventBus
 *   - Notifica callbacks registrados
 */
class PowerManagerAgent(private val context: Context) {

    companion object {
        private const val TAG         = "PowerManagerAgent"
        private const val INTERVAL_MS = 30_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val guard = ResourceGuard(context)

    sealed class PowerState {
        object Normal   : PowerState()
        object Low      : PowerState()
        object Critical : PowerState()
    }

    private val listeners = mutableListOf<(PowerState) -> Unit>()

    fun addListener(listener: (PowerState) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (PowerState) -> Unit) {
        listeners.remove(listener)
    }

    fun start() {
        Log.d(TAG, "PowerManagerAgent iniciado")
        scope.launch {
            while (true) {
                delay(INTERVAL_MS)
                evaluate()
            }
        }
    }

    fun stop() {
        Log.d(TAG, "PowerManagerAgent detenido")
        scope.launch { /* no-op — scope sigue activo para reinicio */ }
    }

    fun evaluate(): PowerState {
        val mem = guard.getMemoryStatus()
        val bat = guard.getBatteryStatus()

        val state = when {
            mem.isCritical || bat.isCritical -> PowerState.Critical
            mem.isLow      || bat.isLow      -> PowerState.Low
            else                             -> PowerState.Normal
        }

        if (state != PowerState.Normal) {
            Log.w(TAG, "Estado: $state — ${guard.getSummary()}")
            EventBus.emit(LobitoEvent.MemoryPressure(
                usedMb  = mem.totalMb - mem.availableMb,
                totalMb = mem.totalMb
            ))
        }

        listeners.forEach { it(state) }
        return state
    }

    /** Decide qué features pausar según el estado */
    fun getActiveFeatures(): Map<String, Boolean> {
        val state = evaluate()
        return mapOf(
            "gemma_local"    to (state == PowerState.Normal),
            "agent_planner"  to (state == PowerState.Normal),
            "ghost_scraping" to (state != PowerState.Critical),
            "sensors"        to (state != PowerState.Critical),
            "tts"            to (state != PowerState.Critical),
            "gemini_cloud"   to guard.canRunNormalAI()
        )
    }
}

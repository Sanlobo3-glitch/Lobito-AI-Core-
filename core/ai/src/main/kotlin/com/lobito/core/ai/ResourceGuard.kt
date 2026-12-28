package com.lobito.core.ai

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.util.Log

/**
 * ResourceGuard — Monitor de recursos del dispositivo.
 * Decide automáticamente qué funciones pausar según RAM, CPU y batería.
 *
 * Uso:
 *   val guard = ResourceGuard(context)
 *   if (guard.canRunHeavyAI()) { ... }
 */
class ResourceGuard(private val context: Context) {

    companion object {
        private const val TAG = "ResourceGuard"

        // Umbrales
        private const val RAM_CRITICAL_MB    = 150L   // RAM libre mínima para IA pesada
        private const val RAM_LOW_MB         = 300L   // RAM libre mínima para IA normal
        private const val BATTERY_CRITICAL   = 10     // % batería crítica
        private const val BATTERY_LOW        = 20     // % batería baja
    }

    // ── RAM ──────────────────────────────────────────────────────────
    data class MemoryStatus(
        val availableMb: Long,
        val totalMb:     Long,
        val usedPercent: Int,
        val isCritical:  Boolean,
        val isLow:       Boolean
    )

    fun getMemoryStatus(): MemoryStatus {
        val am   = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val availMb  = info.availMem / (1024 * 1024)
        val totalMb  = info.totalMem / (1024 * 1024)
        val usedPct  = ((totalMb - availMb) * 100 / totalMb).toInt()
        return MemoryStatus(
            availableMb = availMb,
            totalMb     = totalMb,
            usedPercent = usedPct,
            isCritical  = availMb < RAM_CRITICAL_MB,
            isLow       = availMb < RAM_LOW_MB
        )
    }

    // ── Batería ───────────────────────────────────────────────────────
    data class BatteryStatus(
        val level:      Int,
        val isCharging: Boolean,
        val isCritical: Boolean,
        val isLow:      Boolean
    )

    fun getBatteryStatus(): BatteryStatus {
        val bm       = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level    = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = bm.isCharging
        return BatteryStatus(
            level      = level,
            isCharging = charging,
            isCritical = level < BATTERY_CRITICAL && !charging,
            isLow      = level < BATTERY_LOW && !charging
        )
    }

    // ── Decisiones de recursos ────────────────────────────────────────

    /** IA pesada: Gemma local, AgentPlanner multi-paso */
    fun canRunHeavyAI(): Boolean {
        val mem = getMemoryStatus()
        val bat = getBatteryStatus()
        if (mem.isCritical) {
            Log.w(TAG, "RAM crítica (${mem.availableMb}MB) — bloqueando IA pesada")
            return false
        }
        if (bat.isCritical) {
            Log.w(TAG, "Batería crítica (${bat.level}%) — bloqueando IA pesada")
            return false
        }
        return true
    }

    /** IA normal: Gemini cloud, respuestas directas */
    fun canRunNormalAI(): Boolean {
        val mem = getMemoryStatus()
        if (mem.isCritical) {
            Log.w(TAG, "RAM crítica — bloqueando IA normal")
            return false
        }
        return true
    }

    /** Sensores en segundo plano */
    fun canRunSensors(): Boolean {
        val bat = getBatteryStatus()
        if (bat.isCritical) {
            Log.w(TAG, "Batería crítica — pausando sensores")
            return false
        }
        return true
    }

    /** WebView Ghost scraping */
    fun canRunScraping(): Boolean = canRunHeavyAI()

    /** Resumen legible para UI/overlay */
    fun getSummary(): String {
        val mem = getMemoryStatus()
        val bat = getBatteryStatus()
        return buildString {
            appendLine("RAM: ${mem.availableMb}MB libre / ${mem.totalMb}MB (${mem.usedPercent}% usado)")
            appendLine("Batería: ${bat.level}% ${if (bat.isCharging) "⚡ Cargando" else "🔋"}")
            if (mem.isCritical) appendLine("⚠️ RAM crítica — funciones reducidas")
            if (mem.isLow)      appendLine("⚠️ RAM baja — modo optimizado")
            if (bat.isCritical) appendLine("⚠️ Batería crítica — funciones pausadas")
            if (bat.isLow)      appendLine("⚠️ Batería baja — ahorro activo")
        }.trim()
    }

    /** true si el dispositivo está bajo presión y debe notificarse al usuario */
    fun isUnderPressure(): Boolean {
        val mem = getMemoryStatus()
        val bat = getBatteryStatus()
        return mem.isLow || bat.isLow
    }
}

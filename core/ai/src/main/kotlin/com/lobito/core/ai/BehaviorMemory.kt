package com.lobito.core.ai

import android.content.Context
import com.lobito.core.database.BehaviorMetricEntity
import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Guarda habitos y patrones de comportamiento del usuario en Room.
 * Escrituras async en Dispatchers.IO — sin riesgo de ANR.
 */
class BehaviorMemory(private val context: Context) {

    private val dao by lazy { LobitoDatabase.getDatabase(context).behaviorMetricDao() }
    private val scope = CoroutineScope(Dispatchers.IO)

    private fun increment(category: String, key: String, extra: String = "") {
        scope.launch {
            val existing = dao.get(category, key)
            if (existing != null) {
                dao.upsert(existing.copy(count = existing.count + 1, updatedAt = System.currentTimeMillis()))
            } else {
                dao.upsert(BehaviorMetricEntity(category = category, key = key, extra = extra))
            }
        }
    }

    // Apps
    fun recordApp(packageName: String) = increment("app", packageName)

    fun getTopApps(limit: Int = 5): List<Pair<String, Int>> = runBlocking {
        dao.getTop("app", limit).map { it.key to it.count }
    }

    // Dominios
    fun recordDomain(domain: String) = increment("domain", domain)

    fun getTopDomains(limit: Int = 5): List<Pair<String, Int>> = runBlocking {
        dao.getTop("domain", limit).map { it.key to it.count }
    }

    // Horas activas
    fun recordActiveHour() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        increment("hour", "hour_$hour")
    }

    fun getMostActiveHour(): Int = runBlocking {
        dao.getAllHours().maxByOrNull { it.count }?.key?.removePrefix("hour_")?.toIntOrNull() ?: 12
    }

    // Amenazas
    fun recordThreat(domain: String, threatType: String) = increment("threat", "${threatType}_$domain")

    fun getTotalThreats(): Int = runBlocking { dao.getTotalThreats() }

    // Resumen
    fun getSummary(): Map<String, Any> = mapOf(
        "top_apps"      to getTopApps(3),
        "top_domains"   to getTopDomains(3),
        "active_hour"   to getMostActiveHour(),
        "total_threats" to getTotalThreats()
    )

    fun clear() { scope.launch { dao.clear() } }
}

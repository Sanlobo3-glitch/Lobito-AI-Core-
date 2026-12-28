package com.lobito.core.ai

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.UserMemoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object UserMemory {

    private lateinit var appContext: Context
    private val dao get() = LobitoDatabase.getDatabase(appContext).userMemoryDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // ── Sitios ────────────────────────────────────────────────────
    fun recordSiteVisit(domain: String) = upsert("site", domain)

    fun getTopSites(limit: Int = 10): List<String> = runBlocking {
        dao.getTop("site", limit).map { it.key }
    }

    // ── Búsquedas ─────────────────────────────────────────────────
    fun recordSearch(query: String) = upsert("search", query.take(100))

    fun getTopSearches(limit: Int = 10): List<String> = runBlocking {
        dao.getTop("search", limit).map { it.key }
    }

    // ── Temas ─────────────────────────────────────────────────────
    fun recordTopic(topic: String) = upsert("topic", topic)

    fun getTopics(): List<String> = runBlocking {
        dao.getRecent("topic", 50).map { it.key }.distinct()
    }

    // ── Hora pico ─────────────────────────────────────────────────
    fun recordActivity() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        upsert("hour", "hour_$hour")
    }

    fun getPeakHour(): Int = runBlocking {
        dao.getTop("hour", 1).firstOrNull()?.key
            ?.removePrefix("hour_")?.toIntOrNull() ?: -1
    }

    // ── Dominios bloqueados ───────────────────────────────────────
    fun recordBlockedDomain(domain: String) = upsert("blocked", domain)

    fun getBlockedDomains(): List<String> = runBlocking {
        dao.getRecent("blocked", 200).map { it.key }.distinct()
    }

    // ── Resumen ───────────────────────────────────────────────────
    fun getSummary(): String = buildString {
        appendLine("🧠 MEMORIA DE USUARIO")
        appendLine("🌐 Sitios favoritos: ${getTopSites(3).joinToString(", ")}")
        appendLine("🔍 Búsquedas frecuentes: ${getTopSearches(3).joinToString(", ")}")
        appendLine("📚 Temas de interés: ${getTopics().take(5).joinToString(", ")}")
        appendLine("⏰ Hora pico: ${getPeakHour()}h")
        appendLine("🚫 Dominios bloqueados: ${getBlockedDomains().size}")
    }

    fun clear() { scope.launch { dao.clear() } }

    // ── Helper ────────────────────────────────────────────────────
    private fun upsert(category: String, key: String) {
        scope.launch {
            val existing = dao.getCount(category, key)
            if (existing != null) {
                dao.increment(category, key)
            } else {
                dao.insert(UserMemoryEntity(category = category, key = key))
            }
        }
    }
}

package com.lobito.core.ai

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.UserMemoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object UserMemory {

    private lateinit var appContext: Context
    private val dao get() = LobitoDatabase.getDatabase(appContext).userMemoryDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile private var cacheSites: List<String> = emptyList()
    @Volatile private var cacheSearches: List<String> = emptyList()
    @Volatile private var cacheTopics: List<String> = emptyList()
    @Volatile private var cachePeakHour: Int = -1
    @Volatile private var cacheBlocked: List<String> = emptyList()

    fun init(context: Context) {
        appContext = context.applicationContext
        refresh()
    }

    private fun refresh() {
        if (!::appContext.isInitialized) return
        scope.launch {
            runCatching {
                cacheSites = dao.getTop("site", 10).map { it.key }
                cacheSearches = dao.getTop("search", 10).map { it.key }
                cacheTopics = dao.getRecent("topic", 50).map { it.key }.distinct()
                cachePeakHour = dao.getTop("hour", 1).firstOrNull()?.key?.removePrefix("hour_")?.toIntOrNull() ?: -1
                cacheBlocked = dao.getRecent("blocked", 200).map { it.key }.distinct()
            }
        }
    }

    // ── Sitios ────────────────────────────────────────────────────
    fun recordSiteVisit(domain: String) = upsert("site", domain)

    fun getTopSites(limit: Int = 10): List<String> = cacheSites.take(limit)

    // ── Búsquedas ─────────────────────────────────────────────────
    fun recordSearch(query: String) = upsert("search", query.take(100))

    fun getTopSearches(limit: Int = 10): List<String> = cacheSearches.take(limit)

    // ── Temas ─────────────────────────────────────────────────────
    fun recordTopic(topic: String) = upsert("topic", topic)

    fun getTopics(): List<String> = cacheTopics

    // ── Hora pico ─────────────────────────────────────────────────
    fun recordActivity() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        upsert("hour", "hour_$hour")
    }

    fun getPeakHour(): Int = cachePeakHour

    // ── Dominios bloqueados ───────────────────────────────────────
    fun recordBlockedDomain(domain: String) = upsert("blocked", domain)

    fun getBlockedDomains(): List<String> = cacheBlocked

    // ── Resumen ───────────────────────────────────────────────────
    fun getSummary(): String = buildString {
        appendLine("🧠 MEMORIA DE USUARIO")
        appendLine("🌐 Sitios favoritos: ${getTopSites(3).joinToString(", ")}")
        appendLine("🔍 Búsquedas frecuentes: ${getTopSearches(3).joinToString(", ")}")
        appendLine("📚 Temas de interés: ${getTopics().take(5).joinToString(", ")}")
        appendLine("⏰ Hora pico: ${getPeakHour()}h")
        appendLine("🚫 Dominios bloqueados: ${getBlockedDomains().size}")
    }

    fun clear() { scope.launch { dao.clear(); refresh() } }

    // ── Helper ────────────────────────────────────────────────────
    private fun upsert(category: String, key: String) {
        scope.launch {
            val existing = dao.getCount(category, key)
            if (existing != null) {
                dao.increment(category, key)
            } else {
                dao.insert(UserMemoryEntity(category = category, key = key))
            }
            refresh()
        }
    }
}

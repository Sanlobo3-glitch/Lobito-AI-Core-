package com.lobito.core.ai

import android.content.Context
import com.lobito.core.database.KnowledgeEntity
import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object KnowledgeStore {

    private lateinit var appContext: Context
    private val dao get() = LobitoDatabase.getDatabase(appContext).knowledgeDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var cacheRisky: List<String> = emptyList()

    fun init(context: Context) {
        appContext = context.applicationContext
        scope.launch { runCatching {
            dao.getAll("risk").forEach { cache["risk|${it.key}"] = it.value }
            dao.getAll("pref").forEach { cache["pref|${it.key}"] = it.value }
            cacheRisky = dao.getAll("risk").map { it.key }
        } }
    }

    // ── Conocimiento aprendido ─────────────────────────────────────
    fun learn(category: String, key: String, value: String) {
        cache["$category|$key"] = value
        if (category == "risk" && key !in cacheRisky) cacheRisky = cacheRisky + key
        scope.launch {
            dao.upsert(KnowledgeEntity(category = category, key = key, value = value))
        }
    }

    fun recall(category: String, key: String): String? {
        cache["$category|$key"]?.let { return it }
        if (::appContext.isInitialized) scope.launch { runCatching {
            dao.getValue(category, key)?.let { cache["$category|$key"] = it }
        } }
        return null
    }

    // ── Dominios de riesgo ─────────────────────────────────────────
    fun markRiskyDomain(domain: String, reason: String) {
        learn("risk", domain, reason)
    }

    fun isRiskyDomain(domain: String): Boolean =
        recall("risk", domain) != null

    fun getRiskyDomains(): List<String> = cacheRisky

    // ── Preferencias aprendidas ────────────────────────────────────
    fun learnPreference(key: String, value: String) = learn("pref", key, value)

    fun getPreference(key: String): String? = recall("pref", key)

    fun clear() { cache.clear(); cacheRisky = emptyList(); scope.launch { dao.clear() } }
}

package com.lobito.core.ai

import android.content.Context
import com.lobito.core.database.KnowledgeEntity
import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object KnowledgeStore {

    private lateinit var appContext: Context
    private val dao get() = LobitoDatabase.getDatabase(appContext).knowledgeDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // ── Conocimiento aprendido ─────────────────────────────────────
    fun learn(category: String, key: String, value: String) {
        scope.launch {
            dao.upsert(KnowledgeEntity(category = category, key = key, value = value))
        }
    }

    fun recall(category: String, key: String): String? = runBlocking {
        dao.getValue(category, key)
    }

    // ── Dominios de riesgo ─────────────────────────────────────────
    fun markRiskyDomain(domain: String, reason: String) {
        learn("risk", domain, reason)
    }

    fun isRiskyDomain(domain: String): Boolean =
        recall("risk", domain) != null

    fun getRiskyDomains(): List<String> = runBlocking {
        dao.getAll("risk").map { it.key }
    }

    // ── Preferencias aprendidas ────────────────────────────────────
    fun learnPreference(key: String, value: String) = learn("pref", key, value)

    fun getPreference(key: String): String? = recall("pref", key)

    fun clear() { scope.launch { dao.clear() } }
}

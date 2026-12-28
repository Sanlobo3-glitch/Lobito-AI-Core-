package com.lobito.feature.chat

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.MemoryEntry
import com.lobito.core.utils.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LobitoMemoryManager(val context: Context) {
    private val db by lazy { LobitoDatabase.getDatabase(context).memoryDao() }

    suspend fun searchMemory(query: String): List<MemoryEntry> = withContext(Dispatchers.IO) {
        val pattern = "%${query}%"
        // Búsqueda directa en DB — sin cargar toda la tabla a memoria
        val byKey = db.searchByPattern(pattern, limit = 10)
        if (byKey.isNotEmpty()) return@withContext byKey
        // Fallback: buscar en valores descifrados solo si no hay resultados por key
        db.getAll().filter {
            try {
                val d = CryptoManager.decrypt(it.value)
                d.contains(query, ignoreCase = true)
            } catch (e: Exception) { false }
        }.take(10)
    }

    suspend fun persist(role: String, text: String, sessionId: String) = withContext(Dispatchers.IO) {
        val enc = try { CryptoManager.encrypt(text) } catch (e: Exception) { text }
        db.insert(MemoryEntry(key = "chat_${sessionId}_${role}_${System.currentTimeMillis()}", value = enc))
        // Pruning automático — mantener máximo 1000 entradas
        if (db.count() > 1000) db.pruneOldEntries(keepLast = 1000)
    }

    suspend fun saveInAgenda(info: String) = withContext(Dispatchers.IO) {
        val enc = try { CryptoManager.encrypt(info) } catch (e: Exception) { info }
        db.insert(MemoryEntry(key = "agenda_${System.currentTimeMillis()}", value = enc))
    }

    suspend fun getAgenda(): List<String> = withContext(Dispatchers.IO) {
        db.searchByPattern("agenda_%", limit = 50).map {
            try { CryptoManager.decrypt(it.value) } catch (e: Exception) { "Dato corrupto" }
        }
    }
}

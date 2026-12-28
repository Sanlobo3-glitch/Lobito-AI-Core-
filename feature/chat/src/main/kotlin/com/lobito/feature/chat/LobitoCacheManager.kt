package com.lobito.feature.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.LobitoCacheEntity

class LobitoCacheManager(private val database: LobitoDatabase) {
    private val dao by lazy { database.lobitoCacheDao() }

    suspend fun getCachedResponse(prompt: String): String? = withContext(Dispatchers.IO) {
        val hash = prompt.trim().lowercase().hashCode().toString()
        val entity = dao.findByHash(hash) ?: return@withContext null
        // Asumiendo que hitCount existe en la entidad centralizada
        dao.update(entity.copy(hitCount = entity.hitCount + 1))
        entity.data 
    }

    suspend fun saveResponse(prompt: String, response: String) = withContext(Dispatchers.IO) {
        val hash = prompt.trim().lowercase().hashCode().toString()
        dao.insert(LobitoCacheEntity(key = hash, data = response))
    }

    suspend fun evictOld(maxAgeMs: Long = 7 * 24 * 60 * 60 * 1000L) = withContext(Dispatchers.IO) {
        dao.deleteOlderThan(System.currentTimeMillis() - maxAgeMs)
    }
}

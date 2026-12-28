package com.lobito.feature.web

import android.content.Context
import com.lobito.core.database.HistoryItemEntity
import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class WebHistoryManager(context: Context) {

    private val dao   = LobitoDatabase.getDatabase(context).historyItemDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun getHistory(): List<HistoryItem> = runBlocking(Dispatchers.IO) {
        dao.getRecent(100).map { it.toHistoryItem() }
    }

    fun addHistoryEntry(url: String, title: String?, thumbnailPath: String? = null) {
        scope.launch {
            dao.insert(HistoryItemEntity(
                url           = url,
                title         = title ?: "",
                timestamp     = System.currentTimeMillis(),
                thumbnailPath = thumbnailPath
            ))
        }
    }

    fun removeHistoryEntry(url: String) {
        scope.launch { dao.deleteByUrl(url) }
    }

    fun clearAll() {
        scope.launch { dao.clearAll() }
    }

    private fun HistoryItemEntity.toHistoryItem() =
        HistoryItem(url, title, timestamp, thumbnailPath)
}

data class HistoryItem(
    val url: String,
    val title: String,
    val timestamp: Long,
    val thumbnailPath: String? = null
)

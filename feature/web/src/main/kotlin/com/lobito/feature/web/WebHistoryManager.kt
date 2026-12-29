package com.lobito.feature.web

import android.content.Context
import com.lobito.core.database.HistoryItemEntity
import com.lobito.core.database.LobitoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WebHistoryManager(context: Context) {

    private val dao   = LobitoDatabase.getDatabase(context).historyItemDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var cache: List<HistoryItem> = emptyList()
    init { refresh() }

    private fun refresh() {
        scope.launch { runCatching { cache = dao.getRecent(100).map { it.toHistoryItem() } } }
    }

    fun getHistory(): List<HistoryItem> {
        refresh()
        return cache
    }

    fun addHistoryEntry(url: String, title: String?, thumbnailPath: String? = null) {
        cache = (listOf(HistoryItem(url, title ?: "", System.currentTimeMillis(), thumbnailPath)) + cache).take(100)
        scope.launch {
            dao.insert(HistoryItemEntity(
                url           = url,
                title         = title ?: "",
                timestamp     = System.currentTimeMillis(),
                thumbnailPath = thumbnailPath
            ))
            refresh()
        }
    }

    fun removeHistoryEntry(url: String) {
        cache = cache.filterNot { it.url == url }
        scope.launch { dao.deleteByUrl(url); refresh() }
    }

    fun clearAll() {
        cache = emptyList()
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

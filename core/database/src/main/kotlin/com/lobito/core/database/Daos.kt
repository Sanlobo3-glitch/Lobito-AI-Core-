package com.lobito.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    @Insert
    suspend fun insertMessage(msg: ChatMessage): Long

    @Query("""
        SELECT *
        FROM chat_messages
        WHERE sessionId = :sid
        ORDER BY timestamp ASC
    """)
    suspend fun getMessagesBySession(
        sid: String
    ): List<ChatMessage>

    @Query("""
        DELETE FROM chat_messages
        WHERE id = :id
    """)
    suspend fun deleteMessageById(
        id: Long
    )

    @Query("""
        DELETE FROM chat_messages
        WHERE sessionId = :sid
    """)
    suspend fun deleteMessagesBySession(
        sid: String
    )

    @Query("""
        UPDATE chat_messages
        SET text = :text
        WHERE id = :id
    """)
    suspend fun updateMessageText(
        id: Long,
        text: String
    )
}

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(
        session: ChatSession
    )

    @Query("""
        SELECT *
        FROM chat_sessions
        ORDER BY lastTimestamp DESC
    """)
    fun getAllSessions(): Flow<List<ChatSession>>

    @Query("""
        DELETE FROM chat_sessions
        WHERE id = :id
    """)
    suspend fun deleteSession(
        id: String
    )
}

@Dao
interface LobitoCacheDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(
        entity: LobitoCacheEntity
    )

    @Query("""
        SELECT *
        FROM lobito_cache
        WHERE `key` = :key
        LIMIT 1
    """)
    suspend fun findByHash(
        key: String
    ): LobitoCacheEntity?

    @Update
    suspend fun update(
        entity: LobitoCacheEntity
    )

    @Query("""
        DELETE FROM lobito_cache
        WHERE timestamp < :before
    """)
    suspend fun deleteOlderThan(
        before: Long
    )
}

@Dao
interface LobitoMetricDao {

    @Insert
    suspend fun insert(
        metric: LobitoMetricEntity
    )

    @Query("""
        SELECT AVG(durationMs)
        FROM lobito_metrics
        WHERE module = :module
    """)
    suspend fun getAverageDuration(
        module: String
    ): Double?

    @Query("""
        SELECT *
        FROM lobito_metrics
        ORDER BY timestamp DESC
        LIMIT :limit
    """)
    suspend fun getRecent(
        limit: Int
    ): List<LobitoMetricEntity>

    @Query("""
        DELETE FROM lobito_metrics
        WHERE timestamp < :before
    """)
    suspend fun deleteOlderThan(
        before: Long
    )

    @Query("""
        SELECT COUNT(*)
        FROM lobito_metrics
    """)
    suspend fun countMetrics(): Int
}

@Dao
interface MemoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(
        entry: MemoryEntry
    )

    @Query("""
        SELECT *
        FROM memory_entries
    """)
    suspend fun getAll(): List<MemoryEntry>

    @Query("""
        SELECT *
        FROM memory_entries
        WHERE key LIKE :pattern OR value LIKE :pattern
        LIMIT :limit
    """)
    suspend fun searchByPattern(pattern: String, limit: Int = 10): List<MemoryEntry>

    @Query("""
        SELECT COUNT(*)
        FROM memory_entries
    """)
    suspend fun count(): Int

    @Query("""
        DELETE FROM memory_entries
        WHERE key NOT IN (
            SELECT key FROM memory_entries
            ORDER BY rowid DESC
            LIMIT :keepLast
        )
    """)
    suspend fun pruneOldEntries(keepLast: Int = 1000)

}

@androidx.room.Dao
interface BehaviorMetricDao {
    @androidx.room.Query("SELECT * FROM behavior_metrics WHERE category = :category AND key = :key LIMIT 1")
    suspend fun get(category: String, key: String): BehaviorMetricEntity?

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsert(metric: BehaviorMetricEntity)

    @androidx.room.Query("SELECT * FROM behavior_metrics WHERE category = :category ORDER BY count DESC LIMIT :limit")
    suspend fun getTop(category: String, limit: Int): List<BehaviorMetricEntity>

    @androidx.room.Query("SELECT * FROM behavior_metrics WHERE category = 'hour' ORDER BY key ASC")
    suspend fun getAllHours(): List<BehaviorMetricEntity>

    @androidx.room.Query("SELECT SUM(count) FROM behavior_metrics WHERE category = 'threat'")
    suspend fun getTotalThreats(): Int

    @androidx.room.Query("DELETE FROM behavior_metrics")
    suspend fun clear()
}

@Dao
interface HistoryItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HistoryItemEntity)

    @Query("SELECT * FROM history_items ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 100): List<HistoryItemEntity>

    @Query("DELETE FROM history_items WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM history_items")
    suspend fun clearAll()
}

@Dao
interface NewsFavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NewsFavoriteEntity)

    @Query("SELECT * FROM news_favorites ORDER BY rowid DESC")
    suspend fun getAll(): List<NewsFavoriteEntity>

    @Query("DELETE FROM news_favorites WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("SELECT COUNT(*) FROM news_favorites WHERE url = :url")
    suspend fun isFavorite(url: String): Int
}

@Dao
interface ProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: ProjectEntity)

    @Update
    suspend fun update(project: ProjectEntity)

    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    suspend fun getAll(): List<ProjectEntity>

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int
}

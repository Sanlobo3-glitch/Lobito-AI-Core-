package com.lobito.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface XpDao {

    @Insert
    suspend fun insertXpEvent(event: XpEventEntity)

    @Query("SELECT COALESCE(SUM(xpAmount), 0) FROM xp_events WHERE sessionId = :sessionId")
    fun getTotalXpFlow(sessionId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM xp_events WHERE sessionId = :sessionId AND reason = 'case_resolved'")
    suspend fun getCasesResolved(sessionId: String): Int

    @Query("SELECT * FROM xp_events WHERE sessionId = :sessionId ORDER BY timestamp DESC LIMIT 30")
    fun getRecentEvents(sessionId: String): Flow<List<XpEventEntity>>
}

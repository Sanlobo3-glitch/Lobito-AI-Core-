package com.lobito.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {

    @Insert
    suspend fun insertCase(caseEntity: CaseEntity)

    @Query("""
        SELECT *
        FROM resolvr_cases
        WHERE sessionId = :sid
        ORDER BY timestamp DESC
    """)
    fun getCasesBySession(
        sid: String
    ): Flow<List<CaseEntity>>

    @Query("""
        DELETE FROM resolvr_cases
        WHERE id = :id
    """)
    suspend fun deleteCaseById(
        id: Long
    )
}

package com.lobito.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedDomainDao {
    @Query("SELECT * FROM blocked_domains")
    suspend fun getAll(): List<BlockedDomainEntity>

    @Query("SELECT * FROM blocked_domains ORDER BY lastBlocked DESC")
    fun getAllFlow(): Flow<List<BlockedDomainEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(domain: BlockedDomainEntity)

    @Delete
    suspend fun delete(domain: BlockedDomainEntity)

    @Query("DELETE FROM blocked_domains")
    suspend fun deleteAll()

    @Query("SELECT * FROM blocked_domains WHERE domain = :domain LIMIT 1")
    suspend fun getByDomain(domain: String): BlockedDomainEntity?
}

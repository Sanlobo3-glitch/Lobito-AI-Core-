package com.lobito.core.database

import androidx.room.*

@Dao
interface LobitoFactDao {

    @Insert
    suspend fun insert(fact: LobitoFact)

    @Query("SELECT * FROM lobito_facts WHERE lobito_facts MATCH :query LIMIT 6")
    suspend fun search(query: String): List<LobitoFact>

    @Query("SELECT * FROM lobito_facts ORDER BY timestamp DESC LIMIT 15")
    suspend fun getRecent(): List<LobitoFact>

    @Query("SELECT * FROM lobito_facts WHERE tags LIKE '%' || :tag || '%' LIMIT 10")
    suspend fun getByTag(tag: String): List<LobitoFact>

    @Query("SELECT COUNT(*) FROM lobito_facts")
    suspend fun count(): Int

    @Query("DELETE FROM lobito_facts")
    suspend fun clearAll()
}

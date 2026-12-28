package com.lobito.core.database

import androidx.room.*

@Entity(
    tableName = "knowledge_store",
    indices = [Index(value = ["category", "key"], unique = true)]
)
data class KnowledgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val key: String,
    val value: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface KnowledgeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KnowledgeEntity)

    @Query("SELECT value FROM knowledge_store WHERE category = :cat AND key = :key LIMIT 1")
    suspend fun getValue(cat: String, key: String): String?

    @Query("SELECT * FROM knowledge_store WHERE category = :cat ORDER BY updatedAt DESC")
    suspend fun getAll(cat: String): List<KnowledgeEntity>

    @Query("SELECT COUNT(*) FROM knowledge_store WHERE category = :cat AND key = :key")
    suspend fun exists(cat: String, key: String): Int

    @Query("DELETE FROM knowledge_store")
    suspend fun clear()
}

package com.lobito.core.database

import androidx.room.*

@Entity(
    tableName = "user_memory",
    indices = [Index(value = ["category", "key"], unique = true)]
)
data class UserMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val key: String,
    val count: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface UserMemoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: UserMemoryEntity): Long

    @Query("UPDATE user_memory SET count = count + 1, updatedAt = :ts WHERE category = :cat AND key = :key")
    suspend fun increment(cat: String, key: String, ts: Long = System.currentTimeMillis())

    @Query("SELECT * FROM user_memory WHERE category = :cat ORDER BY count DESC, updatedAt DESC LIMIT :limit")
    suspend fun getTop(cat: String, limit: Int): List<UserMemoryEntity>

    @Query("SELECT * FROM user_memory WHERE category = :cat ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun getRecent(cat: String, limit: Int): List<UserMemoryEntity>

    @Query("SELECT count FROM user_memory WHERE category = :cat AND key = :key")
    suspend fun getCount(cat: String, key: String): Int?

    @Query("DELETE FROM user_memory")
    suspend fun clear()
}

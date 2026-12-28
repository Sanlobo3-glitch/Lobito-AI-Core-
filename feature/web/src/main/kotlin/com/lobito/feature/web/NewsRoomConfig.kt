package com.lobito.feature.web

import android.content.Context
import androidx.room.*

@Entity(tableName = "cached_news")
data class NewsEntity(
    @PrimaryKey val url: String,
    val title: String,
    val source: String,
    val imageUrl: String,
    val publishedAt: String,
    val category: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Dao
interface NewsDao {
    @Query("SELECT * FROM cached_news ORDER BY savedAt DESC LIMIT 150")
    suspend fun getCachedNews(): List<NewsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNews(news: List<NewsEntity>)

    @Query("DELETE FROM cached_news WHERE url NOT IN (SELECT url FROM cached_news ORDER BY savedAt DESC LIMIT 150)")
    suspend fun trimOldNews()
}

@Database(entities = [NewsEntity::class], version = 1, exportSchema = false)
abstract class NewsDatabase : RoomDatabase() {
    abstract fun newsDao(): NewsDao

    companion object {
        @Volatile
        private var INSTANCE: NewsDatabase? = null

        fun getDatabase(context: Context): NewsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NewsDatabase::class.java,
                    "lobito_local_news.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

package com.lobito.feature.web

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.NewsFavoriteEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object NewsFavoritesManager {

    private fun dao(ctx: Context) = LobitoDatabase.getDatabase(ctx).newsFavoriteDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun toggle(ctx: Context, article: NewsArticle) {
        if (isFavorite(ctx, article.url)) remove(ctx, article.url) else save(ctx, article)
    }

    fun save(ctx: Context, article: NewsArticle) {
        scope.launch {
            dao(ctx).insert(article.toEntity())
        }
    }

    fun remove(ctx: Context, url: String) {
        scope.launch { dao(ctx).deleteByUrl(url) }
    }

    fun isFavorite(ctx: Context, url: String): Boolean = runBlocking(Dispatchers.IO) {
        dao(ctx).isFavorite(url) > 0
    }

    fun getAll(ctx: Context): List<NewsArticle> = runBlocking(Dispatchers.IO) {
        dao(ctx).getAll().map { it.toArticle() }
    }

    private fun NewsArticle.toEntity() = NewsFavoriteEntity(
        url = url, title = title, source = source,
        imageUrl = imageUrl, publishedAt = publishedAt, category = category
    )

    private fun NewsFavoriteEntity.toArticle() = NewsArticle(
        url = url, title = title, source = source,
        imageUrl = imageUrl, publishedAt = publishedAt,
        category = category, isBookmarked = true
    )
}

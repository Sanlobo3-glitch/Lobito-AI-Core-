package com.lobito.feature.web

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.NewsFavoriteEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object NewsFavoritesManager {

    private fun dao(ctx: Context) = LobitoDatabase.getDatabase(ctx).newsFavoriteDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var cache: List<NewsArticle> = emptyList()

    private fun refresh(ctx: Context) {
        val app = ctx.applicationContext
        scope.launch { runCatching { cache = dao(app).getAll().map { it.toArticle() } } }
    }

    fun toggle(ctx: Context, article: NewsArticle) {
        if (isFavorite(ctx, article.url)) remove(ctx, article.url) else save(ctx, article)
    }

    fun save(ctx: Context, article: NewsArticle) {
        if (cache.none { it.url == article.url }) cache = cache + article.copy(isBookmarked = true)
        scope.launch { dao(ctx).insert(article.toEntity()); refresh(ctx) }
    }

    fun remove(ctx: Context, url: String) {
        cache = cache.filterNot { it.url == url }
        scope.launch { dao(ctx).deleteByUrl(url); refresh(ctx) }
    }

    fun isFavorite(ctx: Context, url: String): Boolean {
        refresh(ctx)
        return cache.any { it.url == url }
    }

    fun getAll(ctx: Context): List<NewsArticle> {
        refresh(ctx)
        return cache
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

package com.lobito.feature.web

import java.net.URL

data class NewsArticle(
    val title: String,
    val source: String = "",
    val url: String,
    val imageUrl: String = "",
    val publishedAt: String = "",
    val category: String = "",
    var isBookmarked: Boolean = false
) {
    fun domain(): String = try { URL(url).host.removePrefix("www.") } catch (e: Exception) { source }
    fun faviconResolved(): String = try {
        val u = URL(url)
        "https://www.google.com/s2/favicons?domain=${u.host}&sz=64"
    } catch (e: Exception) { "" }
    
    companion object {
        val SECTION_DIVIDER = NewsArticle(title = "SECTION_DIVIDER", url = "SECTION_DIVIDER")
    }
}

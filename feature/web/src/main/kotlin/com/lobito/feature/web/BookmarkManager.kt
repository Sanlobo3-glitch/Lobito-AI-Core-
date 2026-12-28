package com.lobito.feature.web

import android.content.Context

object BookmarkManager {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** No-arg version used by HomeFragment (context stored via init) */
    fun getFavorites(): List<WebEntry>? = appContext?.let { getBookmarks(it) }

    fun getBookmarks(context: Context): List<WebEntry> {
        val prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
        return prefs.getStringSet("urls", emptySet())?.map {
            val parts = it.split("|")
            WebEntry(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
        } ?: emptyList()
    }

    fun addBookmark(context: Context, entry: WebEntry) {
        val prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
        val set = prefs.getStringSet("urls", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        set.add("${entry.url}|${entry.title}")
        prefs.edit().putStringSet("urls", set).apply()
    }

    fun removeBookmark(context: Context, url: String) {
        val prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
        val set = prefs.getStringSet("urls", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        set.removeIf { it.startsWith(url) }
        prefs.edit().putStringSet("urls", set).apply()
    }
}

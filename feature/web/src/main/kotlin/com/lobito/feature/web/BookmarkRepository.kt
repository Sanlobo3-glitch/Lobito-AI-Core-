package com.lobito.feature.web

import android.content.Context
import com.lobito.core.utils.LobitoPrefs
import org.json.JSONArray
import org.json.JSONObject

class BookmarkRepository(private val context: Context) {
    
    data class BookmarkRow(val url: String, val title: String, val timestamp: Long = 0L, val faviconBase64: String = "")

    // Usamos el nombre centralizado definido en LobitoPrefs
    private val prefName = LobitoPrefs.BOOKMARKS

    private fun getJsonString(): String = LobitoPrefs.getString(context, "bookmark_list", "[]", prefName)
    
    private fun saveJsonString(json: String) = LobitoPrefs.saveString(context, "bookmark_list", json, prefName)

    fun getBookmarks(): List<BookmarkRow> {
        val json = getJsonString()
        return try {
            val arr = JSONArray(json)
            val result = mutableListOf<BookmarkRow>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(BookmarkRow(
                    url = obj.optString("url", ""),
                    title = obj.optString("title", ""),
                    timestamp = obj.optLong("timestamp", 0L),
                    faviconBase64 = obj.optString("favicon", "")
                ))
            }
            result
        } catch (e: Exception) { emptyList() }
    }

    fun isBookmarked(url: String): Boolean = getBookmarks().any { it.url == url }

    fun addBookmark(url: String, title: String) {
        if (isBookmarked(url)) return
        val arr = try { JSONArray(getJsonString()) } catch (e: Exception) { JSONArray() }
        val entry = JSONObject().apply { 
            put("url", url)
            put("title", title)
            put("timestamp", System.currentTimeMillis()) 
        }
        arr.put(entry)
        saveJsonString(arr.toString())
    }

    fun removeBookmark(url: String) {
        try {
            val arr = JSONArray(getJsonString())
            val newArr = JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.optString("url") != url) newArr.put(obj)
            }
            saveJsonString(newArr.toString())
        } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e) }
    }

    fun updateFavicon(url: String, bytes: ByteArray) {
        try {
            val arr = JSONArray(getJsonString())
            val newArr = JSONArray()
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.optString("url") == url) obj.put("favicon", b64)
                newArr.put(obj)
            }
            saveJsonString(newArr.toString())
        } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e) }
    }
}

package com.lobito.feature.web

import android.content.Context
import com.lobito.core.utils.LobitoPrefs
import org.json.JSONArray
import org.json.JSONObject

class HistoryRepository(private val context: Context) {
    data class HistoryRow(
        val url: String,
        val title: String,
        val timestamp: Long,
        val faviconBytes: ByteArray? = null
    )

    // Usamos el archivo centralizado definido en LobitoPrefs
    private val prefName = LobitoPrefs.HISTORY

    private fun getJsonString(): String = LobitoPrefs.getString(context, "history_list", "[]", prefName)
    
    private fun saveJsonString(json: String) = LobitoPrefs.saveString(context, "history_list", json, prefName)

    fun getRecentHistory(limit: Int): List<HistoryRow> {
        val json = getJsonString()
        return try {
            val arr = JSONArray(json)
            val result = mutableListOf<HistoryRow>()
            for (i in 0 until minOf(arr.length(), limit)) {
                val obj = arr.getJSONObject(i)
                result.add(HistoryRow(
                    url = obj.optString("url", ""),
                    title = obj.optString("title", ""),
                    timestamp = obj.optLong("timestamp", 0L)
                ))
            }
            result
        } catch (e: Exception) { emptyList() }
    }

    fun addToHistory(url: String, title: String?, isIncognito: Boolean = false) {
        if (isIncognito || url.startsWith("file:///")) return
        
        val json = getJsonString()
        val arr = try { JSONArray(json) } catch (e: Exception) { JSONArray() }
        
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.optString("url") != url) newArr.put(obj)
        }
        
        val entry = JSONObject().apply {
            put("url", url)
            put("title", title ?: "")
            put("timestamp", System.currentTimeMillis())
        }
        
        val finalArr = JSONArray()
        finalArr.put(entry)
        for (i in 0 until minOf(newArr.length(), 99)) finalArr.put(newArr.getJSONObject(i))
        
        saveJsonString(finalArr.toString())
    }

    fun deleteByUrl(url: String) {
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

    fun updateFavicon(url: String, bytes: ByteArray) {}

    fun clearAll() {
        saveJsonString("[]")
    }
}

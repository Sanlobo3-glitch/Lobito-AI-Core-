package com.lobito.feature.web

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AgendaRepository(private val context: Context) {

    data class AgendaEntry(
        val key: String,
        val value: String,
        val category: String = "agenda",
        val timestamp: Long = System.currentTimeMillis()
    )

    private val prefs = context.getSharedPreferences("lobito_agenda", Context.MODE_PRIVATE)

    fun insert(key: String, value: String, category: String = "agenda") {
        val json = prefs.getString("agenda_list", null)
        val arr = if (json != null) try { JSONArray(json) } catch (e: Exception) { JSONArray() } else JSONArray()
        arr.put(JSONObject().apply {
            put("key", key)
            put("value", value)
            put("category", category)
            put("timestamp", System.currentTimeMillis())
        })
        prefs.edit().putString("agenda_list", arr.toString()).apply()
    }

    fun getAll(): List<AgendaEntry> {
        val json = prefs.getString("agenda_list", null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AgendaEntry(
                    key       = o.optString("key"),
                    value     = o.optString("value"),
                    category  = o.optString("category", "agenda"),
                    timestamp = o.optLong("timestamp")
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    fun getByCategory(category: String) = getAll().filter { it.category == category }
}

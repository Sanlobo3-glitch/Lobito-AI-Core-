package com.lobito.feature.chat

import android.content.Context
import android.content.SharedPreferences
import com.lobito.core.database.ChatSession
import org.json.JSONArray
import org.json.JSONObject

object ChatHistoryManager {
    private const val PREFS_NAME = "lobito_history_prefs"
    private const val SESSIONS_KEY = "sessions_list"

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAllSessions(context: Context): List<ChatSession> {
        val json = getPrefs(context).getString(SESSIONS_KEY, "[]") ?: "[]"
        val array = JSONArray(json)
        val list = mutableListOf<ChatSession>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val ts = obj.getLong("timestamp")
            list.add(ChatSession(
                id = obj.getString("id"),
                title = obj.getString("title"),
                lastTimestamp = ts
            ))
        }
        return list.sortedByDescending { it.lastTimestamp }
    }

    fun saveSession(context: Context, sessionId: String, title: String) {
        val sessions = getAllSessions(context).toMutableList()
        val ts = System.currentTimeMillis()
        sessions.removeAll { it.id == sessionId }
        sessions.add(ChatSession(id = sessionId, title = title, lastTimestamp = ts))
        
        val array = JSONArray()
        sessions.take(50).forEach {
            array.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("timestamp", it.lastTimestamp)
            })
        }
        getPrefs(context).edit().putString(SESSIONS_KEY, array.toString()).apply()
    }

    fun deleteSession(context: Context, sessionId: String) {
        val sessions = getAllSessions(context).toMutableList()
        sessions.removeAll { it.id == sessionId }
        val array = JSONArray()
        sessions.forEach {
            array.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("timestamp", it.lastTimestamp)
            })
        }
        getPrefs(context).edit().putString(SESSIONS_KEY, array.toString()).apply()
    }
}

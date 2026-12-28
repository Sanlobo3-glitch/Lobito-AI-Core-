package com.lobito.feature.web

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import android.util.Log

object TabPersistenceManager {
    private const val PREFS_NAME = "TabStatePrefs"
    private const val KEY_TABS = "key_tabs"
    private const val KEY_ACTIVE_TAB_ID = "key_active_tab_id"

    private val gson = com.google.gson.GsonBuilder()
        .registerTypeHierarchyAdapter(ByteArray::class.java,
            object : com.google.gson.JsonSerializer<ByteArray>,
                     com.google.gson.JsonDeserializer<ByteArray> {
                override fun serialize(src: ByteArray?, typeOfSrc: java.lang.reflect.Type,
                    ctx: com.google.gson.JsonSerializationContext) =
                    com.google.gson.JsonPrimitive(android.util.Base64.encodeToString(src, android.util.Base64.NO_WRAP))
                override fun deserialize(json: com.google.gson.JsonElement, typeOfT: java.lang.reflect.Type,
                    ctx: com.google.gson.JsonDeserializationContext): ByteArray =
                    android.util.Base64.decode(json.asString, android.util.Base64.NO_WRAP)
            })
        .create()

    fun saveTabsState(context: Context, tabs: List<TabState>, activeTabId: String?) {
        try {
            // ⭐ Solo persistimos pestañas que NO sean incógnito
            val tabsToPersist = tabs.filter { !it.isIncognito }

            // Si la pestaña activa es incógnito, buscamos la última normal para no dejar el ID nulo
            val lastNormalTab = tabs.findLast { !it.isIncognito }
            val persistentActiveId = if (tabs.find { it.id == activeTabId }?.isIncognito == true) {
                lastNormalTab?.id
            } else {
                activeTabId
            }

            val tabsJson = gson.toJson(tabsToPersist)
            
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().apply {
                putString(KEY_TABS, tabsJson)
                putString(KEY_ACTIVE_TAB_ID, persistentActiveId)
                apply()
            }
            Log.d("TabPersistenceManager", "🐺 Guardado: ${tabsToPersist.size} pestañas. Activa: $persistentActiveId")
        } catch (e: Exception) {
            Log.e("TabPersistenceManager", "Error al guardar: ${e.message}")
        }
    }

    fun loadTabsState(context: Context): Pair<List<TabState>, String?> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tabsJson = prefs.getString(KEY_TABS, null)
        val activeTabId = prefs.getString(KEY_ACTIVE_TAB_ID, null)

        val tabsList = if (tabsJson != null) {
            try {
                val type = object : TypeToken<List<TabState>>() {}.type
                val decodedList: List<TabState> = gson.fromJson(tabsJson, type) ?: emptyList()
                
                // Asegurar que los datos pesados (ByteArray) se cargaron
                decodedList
            } catch (e: Exception) {
                Log.e("TabPersistenceManager", "Error al cargar JSON: ${e.message}")
                emptyList()
            }
        } else {
            emptyList()
        }
        return Pair(tabsList, activeTabId)
    }

    fun clearState(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

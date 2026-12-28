package com.lobito.core.utils

import android.content.Context
import android.content.SharedPreferences

object LobitoPrefs {
    const val MASTER = "lobito_master_config"
    const val BOOKMARKS = "bookmarks"
    const val HISTORY = "history_prefs"
    const val SETTINGS = "lobito_settings"

    private fun getPrefs(context: Context, name: String = MASTER): SharedPreferences {
        return context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    fun saveString(context: Context, key: String, value: String, name: String = MASTER) {
        getPrefs(context, name).edit().putString(key, value).apply()
    }

    fun getString(context: Context, key: String, defaultValue: String = "", name: String = MASTER): String {
        return getPrefs(context, name).getString(key, defaultValue) ?: defaultValue
    }

    // Métodos añadidos para solucionar el error de compilación
    fun saveBoolean(context: Context, key: String, value: Boolean, name: String = MASTER) {
        getPrefs(context, name).edit().putBoolean(key, value).apply()
    }

    fun getBoolean(context: Context, key: String, defaultValue: Boolean = false, name: String = MASTER): Boolean {
        return getPrefs(context, name).getBoolean(key, defaultValue)
    }
}

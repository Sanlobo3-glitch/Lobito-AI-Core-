package com.lobito.feature.web
import android.content.Context
object PanicMode {
    fun activate(context: Context) {}
    fun isActive(): Boolean = false
    fun deactivate() {}
    suspend fun executeFullWipe(context: Context) {
        listOf("bookmarks","history","history_prefs","cookies","downloads").forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}

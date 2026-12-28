package com.lobito.feature.web

import android.content.Context
import com.lobito.core.utils.LobitoPrefs

object PreyCounterManager {
    // Centralizado bajo el gestor de preferencias maestro
    private const val KEY_TOTAL_BLOCKED = "total_ads_blocked"

    fun addPrey(context: Context, count: Int) {
        val current = getTotalPrey(context)
        LobitoPrefs.saveString(context, KEY_TOTAL_BLOCKED, (current + count).toString(), LobitoPrefs.MASTER)
    }

    fun getTotalPrey(context: Context): Int {
        return LobitoPrefs.getString(context, KEY_TOTAL_BLOCKED, "0", LobitoPrefs.MASTER).toIntOrNull() ?: 0
    }

    fun reset(context: Context) {
        LobitoPrefs.saveString(context, KEY_TOTAL_BLOCKED, "0", LobitoPrefs.MASTER)
    }
}

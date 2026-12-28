package com.lobito.core.database

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.*

class LobitoUsageMonitor(private val context: Context) {
    fun isCpuHigh(): Boolean {
        return false
    }

    fun isRamCritical(): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        return memInfo.availMem < (memInfo.totalMem * 0.15)
    }

    fun getAppUsageStats(): String {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val startTime = calendar.timeInMillis

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        )

        if (stats.isNullOrEmpty()) {
            return "⚠️ Permiso de acceso a uso no concedido o sin datos."
        }

        val topApps = stats.sortedByDescending { it.totalTimeInForeground }.take(5)
        val sb = StringBuilder()
        sb.append("📊 APPS FRECUENTES (24h):\n")
        topApps.forEach { usage ->
            val minutes = usage.totalTimeInForeground / 1000 / 60
            if (minutes > 0) {
                sb.append("   - ${usage.packageName}: ${minutes} min\n")
            }
        }
        return sb.toString()
    }

    fun hasPermission(): Boolean {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, 0, endTime)
        return stats.isNotEmpty()
    }

    fun requestPermission() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

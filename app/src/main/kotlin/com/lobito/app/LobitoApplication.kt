package com.lobito.app

import android.app.Application
import android.util.Log
import com.lobito.core.database.BlockedDomainEntity
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.utils.LobitoConfig
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LobitoApplication : Application() {

    @Inject lateinit var appInitializer: AppInitializer
    @Inject lateinit var lobitoDb: LobitoDatabase

    override fun onCreate() {
        super.onCreate()
        LobitoConfig.OPENWEATHER_KEY = BuildConfig.OPENWEATHER_KEY
        appInitializer.initialize()
        migrateBlockedDomains()
    }

    private fun migrateBlockedDomains() {
        val prefs = getSharedPreferences("lobito_migration", MODE_PRIVATE)
        if (prefs.getBoolean("domains_migrated_v2", false)) return

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val oldPrefs = getSharedPreferences("lobito_blocked_domains", MODE_PRIVATE)
                val json = oldPrefs.getString("domains", "[]") ?: "[]"
                val arr = org.json.JSONArray(json)
                var count = 0
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val domain = obj.optString("domain")
                    if (domain.isNotBlank()) {
                        lobitoDb.blockedDomainDao().insertOrUpdate(
                            BlockedDomainEntity(
                                domain      = domain,
                                lastBlocked = obj.optLong("lastBlocked", System.currentTimeMillis()),
                                blockCount  = obj.optInt("blockCount", 1)
                            )
                        )
                        count++
                    }
                }
                prefs.edit().putBoolean("domains_migrated_v2", true).apply()
                Log.d("MIGRATION", "✅ Migrados $count dominios a LobitoDatabase")
            } catch (e: Exception) {
                Log.e("MIGRATION", "Error migrando: ${e.message}")
            }
        }
    }
}

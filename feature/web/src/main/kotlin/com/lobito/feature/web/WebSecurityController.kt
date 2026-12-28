package com.lobito.feature.web

import android.content.Context
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.core.database.BlockedDomainDao
import com.lobito.core.database.BlockedDomainEntity
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.LobitoTelemetryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WebSecurityController(
    private val activity: AppCompatActivity,
    private val tvBlockedBadge: () -> TextView?,
    private val onBadgeUpdated: (count: Int) -> Unit
) {
    private val TAG = "WebSecurityController"
    private val dao: BlockedDomainDao by lazy {
        LobitoDatabase.getDatabase(activity).blockedDomainDao()
    }
    private val telemetry by lazy { LobitoTelemetryManager(activity) }

    fun updateBlockedBadge() {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val count = dao.getAll().size
            withContext(Dispatchers.Main) {
                tvBlockedBadge()?.text = if (count > 0) count.toString() else ""
                tvBlockedBadge()?.visibility = if (count > 0)
                    android.view.View.VISIBLE else android.view.View.GONE
                onBadgeUpdated(count)
            }
        }
    }

    fun addBlockedDomain(host: String) {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val existing = dao.getByDomain(host)
                dao.insertOrUpdate(
                    if (existing != null)
                        existing.copy(blockCount = existing.blockCount + 1,
                                      lastBlocked = System.currentTimeMillis())
                    else
                        BlockedDomainEntity(domain = host,
                                            lastBlocked = System.currentTimeMillis())
                )
                learnAndSave(host)
                withContext(Dispatchers.Main) { updateBlockedBadge() }
            } catch (e: Exception) { Log.e(TAG, "Error blocking domain: $host", e) }
        }
    }

    private fun learnAndSave(host: String) {
        telemetry.logBuffered("security", "domain_blocked", host)
        Log.d(TAG, "Domain blocked and logged: $host")
    }
}

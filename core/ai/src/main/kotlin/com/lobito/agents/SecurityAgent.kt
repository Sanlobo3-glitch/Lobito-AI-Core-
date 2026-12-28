package com.lobito.agents

import android.content.Context
import com.lobito.core.ai.Decision
import com.lobito.core.utils.LobitoIntegrityChecker
import android.util.Log

class SecurityAgent(private val context: Context) {
    private val TAG = "SecurityAgent"

    fun handle(decision: Decision) {
        val reason = decision.reason
        Log.w(TAG, "Validando: $reason")
        if (reason.contains("BLOCK")) {
            Log.e(TAG, "Bloqueo preventivo ejecutado.")
        }
    }

    fun checkDeviceIntegrity(): LobitoIntegrityChecker.IntegrityReport {
        return LobitoIntegrityChecker.getIntegrityReport(context)
    }
}

package com.lobito.feature.clima

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SicpBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val serviceIntent = Intent(context, SicpWatchdogService::class.java)
            context.startService(serviceIntent)
        }
    }
}

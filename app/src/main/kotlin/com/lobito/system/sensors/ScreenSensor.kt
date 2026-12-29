package com.lobito.system.sensors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.lobito.core.ai.LobitoEvent

class ScreenSensor(context: Context) : BaseSensor(context) {
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val event: LobitoEvent = when (intent.action) {
                Intent.ACTION_SCREEN_ON  -> LobitoEvent.ScreenOn
                Intent.ACTION_SCREEN_OFF -> LobitoEvent.ScreenOff
                else -> return
            }
            emit(event)
        }
    }
    override fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        context.registerReceiver(receiver, filter)
        android.util.Log.d(TAG, "ScreenSensor activo")
    }
    override fun stop() = try { context.unregisterReceiver(receiver) } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e); Unit }
}

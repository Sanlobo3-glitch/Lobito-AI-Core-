package com.lobito.system.sensors

import android.content.Context
import android.util.Log

class SensorManager(private val context: Context) {
    private val TAG = "SensorManager"
    private val sensors by lazy {
        buildList {
            if (SensorConsentManager.isEnabled(context, SensorConsentManager.SENSOR_SCREEN))
                add(ScreenSensor(context))
            if (SensorConsentManager.isEnabled(context, SensorConsentManager.SENSOR_CLIPBOARD))
                add(ClipboardSensor(context))
            if (SensorConsentManager.isEnabled(context, SensorConsentManager.SENSOR_APPS))
                add(AppUsageSensor(context))
            if (SensorConsentManager.isEnabled(context, SensorConsentManager.SENSOR_NETWORK))
                add(NetworkSensor(context))
        }
    }
    fun start() {
        Log.d(TAG, "Iniciando sensores...")
        sensors.forEach { try { it.start() } catch (e: Exception) { Log.e(TAG, "Error: ${e.message}") } }
        Log.d(TAG, "✅ ${sensors.size} sensores activos")
    }
    fun stop() = sensors.forEach { try { it.stop() } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e) } }
}

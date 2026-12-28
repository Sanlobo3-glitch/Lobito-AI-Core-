package com.lobito.system.sensors

import android.content.Context

object SensorConsentManager {
    private const val PREFS = "lobito_sensor_consent"
    private const val KEY_SHOWN = "consent_shown"

    const val SENSOR_CLIPBOARD = "sensor_clipboard"
    const val SENSOR_APPS      = "sensor_apps"
    const val SENSOR_SCREEN    = "sensor_screen"
    const val SENSOR_NETWORK   = "sensor_network"

    fun isConsentShown(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
           .getBoolean(KEY_SHOWN, false)

    fun markConsentShown(ctx: Context) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
           .edit().putBoolean(KEY_SHOWN, true).apply()

    fun isEnabled(ctx: Context, sensor: String): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
           .getBoolean(sensor, false)

    fun setEnabled(ctx: Context, sensor: String, enabled: Boolean) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
           .edit().putBoolean(sensor, enabled).apply()

    fun anyEnabled(ctx: Context): Boolean =
        listOf(SENSOR_CLIPBOARD, SENSOR_APPS, SENSOR_SCREEN, SENSOR_NETWORK)
            .any { isEnabled(ctx, it) }
}

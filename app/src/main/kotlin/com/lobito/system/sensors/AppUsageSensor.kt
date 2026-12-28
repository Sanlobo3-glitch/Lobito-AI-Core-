package com.lobito.system.sensors

import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import androidx.work.*
import com.lobito.core.ai.EventBus
import com.lobito.core.ai.LobitoEvent
import java.util.concurrent.TimeUnit

class AppUsageSensor(context: Context) : BaseSensor(context) {

    override fun start() {
        if (!com.lobito.system.sensors.SensorConsentManager
                .isEnabled(context, SensorConsentManager.SENSOR_APPS)) return

        val request = PeriodicWorkRequestBuilder<AppUsageWorker>(
            15, TimeUnit.MINUTES           // mínimo permitido por WorkManager
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true) // no correr con batería baja
                    .build()
            )
            .addTag("app_usage_sensor")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "app_usage_sensor",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
        android.util.Log.d(TAG, "AppUsageSensor → WorkManager activo (15 min, batería normal)")
    }

    override fun stop() {
        WorkManager.getInstance(context).cancelAllWorkByTag("app_usage_sensor")
        android.util.Log.d(TAG, "AppUsageSensor detenido")
    }
}

class AppUsageWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) return Result.success()
        return try {
            val usageManager = applicationContext
                .getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val current = usageManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, now - 10_000, now
            )
                ?.filter { it.lastTimeUsed > 0 }
                ?.maxByOrNull { it.lastTimeUsed }
                ?.packageName ?: return Result.success()

            if (current.isNotBlank()) {
                EventBus.emit(LobitoEvent.UserInteraction("APP_OPENED", current))
            }
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("AppUsageWorker", "Error: ${e.message}")
            Result.failure()
        }
    }
}

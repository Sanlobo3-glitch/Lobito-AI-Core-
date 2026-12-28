package com.lobito.core.system

import android.content.Context
import android.util.Log
import androidx.work.*
import java.util.concurrent.TimeUnit

object LobitoScheduler {

    fun start(context: Context) {
        Log.d("Scheduler", "Iniciado con WorkManager")
        schedule<MemoryCleanupWorker>(context,   "memory_cleanup",    5)
        schedule<BehaviorAnalysisWorker>(context,"behavior_analysis", 15)
        schedule<LearningCycleWorker>(context,   "learning_cycle",    30)
    }

    private inline fun <reified W : ListenableWorker> schedule(
        context: Context,
        tag: String,
        intervalMinutes: Long
    ) {
        val request = PeriodicWorkRequestBuilder<W>(intervalMinutes, TimeUnit.MINUTES)
            .addTag(tag)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            tag,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }
}

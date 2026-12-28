package com.lobito.core.system

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lobito.core.ai.EventBus
import com.lobito.core.ai.LobitoEvent

class MemoryCleanupWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        EventBus.publishBlocking(LobitoEvent.UserInteraction("SCHEDULED_TASK", "memory_cleanup"))
        Log.d("Scheduler", "Tarea: memory_cleanup")
        return Result.success()
    }
}

class LearningCycleWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        EventBus.publishBlocking(LobitoEvent.UserInteraction("SCHEDULED_TASK", "learning_cycle"))
        Log.d("Scheduler", "Tarea: learning_cycle")
        return Result.success()
    }
}

class BehaviorAnalysisWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        EventBus.publishBlocking(LobitoEvent.UserInteraction("SCHEDULED_TASK", "behavior_analysis"))
        Log.d("Scheduler", "Tarea: behavior_analysis")
        return Result.success()
    }
}

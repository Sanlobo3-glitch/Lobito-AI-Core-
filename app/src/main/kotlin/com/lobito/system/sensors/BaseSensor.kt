package com.lobito.system.sensors

import android.content.Context
import android.util.Log
import com.lobito.core.ai.EventBus
import com.lobito.core.ai.LobitoEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

abstract class BaseSensor(protected val context: Context) {
    protected val TAG get() = "Sensor_${this::class.simpleName}"
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    abstract fun start()
    abstract fun stop()
    protected fun emit(event: LobitoEvent) {
        EventBus.publishBlocking(event)
        Log.d(TAG, "Emitido: ${event::class.simpleName}")
    }
}

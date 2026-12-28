package com.lobito.core.ai

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object EventBus {
    private val _events = MutableSharedFlow<LobitoEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<LobitoEvent> = _events.asSharedFlow()

    fun emit(event: LobitoEvent) {
        _events.tryEmit(event)
    }

    /** Alias para compatibilidad con sensores legacy */
    fun publishBlocking(event: LobitoEvent) = emit(event)
}

package com.lobito.core.ai

import android.content.Context
import com.lobito.core.ai.AgentManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

object CognitiveCycle {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var isRunning = false
    private var cycleCount = 0L
    private val decisionEngine = DecisionEngine()
    private lateinit var agentManager: AgentManager

    enum class Phase { IDLE, DECIDING, ACTING }
    private var currentPhase = Phase.IDLE

    // Richard: Clase formal para que el Cortex no se pierda
    data class State(
        val phase: Phase,
        val decisionsTotal: Int
    )

    fun start(context: Context) {
        if (isRunning) return
        isRunning = true
        agentManager = AgentManager(context)
        EventBus.events.onEach { runCycle(it) }.launchIn(scope)
    }

    private fun runCycle(event: LobitoEvent) {
        cycleCount++
        currentPhase = Phase.DECIDING
        val decision = decisionEngine.evaluateEvent(event)
        currentPhase = Phase.ACTING
        agentManager.execute(decision)
        currentPhase = Phase.IDLE
    }

    fun getCycleCount(): Long = cycleCount

    fun getState(): State = State(
        phase = currentPhase,
        decisionsTotal = cycleCount.toInt()
    )

    fun stop() { isRunning = false }
}

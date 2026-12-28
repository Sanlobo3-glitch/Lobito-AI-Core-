package com.lobito.core.ai

enum class AgentType {
    SOVEREIGNTY, SECURITY, NAVIGATION, AUTOMATION, LEARNING, ASSISTANT, NONE
}

enum class DecisionType {
    EXECUTE, LOG_ONLY, IGNORE
}

data class Decision(
    val type: DecisionType,
    val agentTarget: AgentType,
    val reason: String,
    val payload: Map<String, Any?> = emptyMap()
)

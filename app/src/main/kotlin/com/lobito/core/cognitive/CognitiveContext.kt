package com.lobito.core.cognitive

import com.lobito.core.ai.AgentType
import com.lobito.core.ai.LobitoEvent

data class CognitiveContext(
    val event: LobitoEvent,
    val intent: UserIntent,
    val riskLevel: RiskLevel,
    val patterns: List<String> = emptyList(),
    val suggestedAgents: List<AgentType> = emptyList(),
    val confidence: Float = 0f
)

enum class UserIntent {
    BROWSING, SEARCHING, DOWNLOADING, COMMUNICATING,
    READING, WORKING, SUSPICIOUS, IDLE, UNKNOWN
}

enum class RiskLevel { NONE, LOW, MEDIUM, HIGH, CRITICAL }

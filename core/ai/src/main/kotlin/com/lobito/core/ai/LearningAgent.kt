package com.lobito.core.ai

import android.content.Context

object LearningAgent {

    fun init(context: Context) {
        UserMemory.init(context)
        KnowledgeStore.init(context)
    }

    fun learn(event: LobitoEvent) {
        when (event) {
            is LobitoEvent.PageLoaded -> {
                NavigationAgent.onPageLoaded(event.url, event.title)
            }
            is LobitoEvent.SearchPerformed -> {
                NavigationAgent.onSearch(event.query)
            }
            is LobitoEvent.DomainBlocked -> {
                SecurityAgent.onDomainBlocked(event.domain, event.reason)
            }
            is LobitoEvent.ThreatDetected -> {
                SecurityAgent.onThreatDetected(event.url, event.threatType)
            }
            is LobitoEvent.AiQuerySent -> {
                AssistantAgent.onAiQuery(event.query, event.model)
            }
            is LobitoEvent.AiResponseReceived -> {
                AssistantAgent.onAiResponse(event.latencyMs, event.model)
            }
            is LobitoEvent.TabOpened -> {
                SessionMemory.recordTabOpened()
            }
            else -> {}
        }
    }

    fun getFullReport(): String = buildString {
        appendLine(SessionMemory.getSummary())
        appendLine(UserMemory.getSummary())
        appendLine(BehaviorAnalyzer.getSummary())
    }
}

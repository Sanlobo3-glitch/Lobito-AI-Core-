package com.lobito.core.ai

import android.content.Context
import com.lobito.core.utils.ProfileManager

object AssistantAgent {

    fun onAiQuery(query: String, model: String) {
        SessionMemory.recordAiInteraction(query)
        EventBus.emit(LobitoEvent.AiQuerySent(query, model))
    }

    fun onAiResponse(latencyMs: Long, model: String) {
        EventBus.emit(LobitoEvent.AiResponseReceived(latencyMs, model))
    }

    fun onImageAnalyzed(model: String) {
        EventBus.emit(LobitoEvent.ImageAnalyzed(model))
    }

    fun getContextualGreeting(context: Context): String {
        val hour = java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY)
        val name = ProfileManager.getUserFirstName(context)
        return when (hour) {
            in 5..11  -> "🌅 Buenos días, $name"
            in 12..17 -> "☀️ Buenas tardes, $name"
            in 18..21 -> "🌆 Buenas noches, $name"
            else      -> "🌙 Hola, $name"
        }
    }

    fun getPersonalizedSuggestion(): String {
        val topSites = UserMemory.getTopSites(3)
        val topics = UserMemory.getTopics().take(3)
        return buildString {
            if (topSites.isNotEmpty())
                appendLine("🌐 Tus sitios frecuentes: ${topSites.joinToString(", ")}")
            if (topics.isNotEmpty())
                appendLine("📚 Tus temas: ${topics.joinToString(", ")}")
        }
    }
}

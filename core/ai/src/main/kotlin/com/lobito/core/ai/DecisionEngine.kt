package com.lobito.core.ai

import android.util.Log

class DecisionEngine {
    var currentCity: String = "Localizando..."
    var currentLat: Double = 0.0
    var currentLon: Double = 0.0

    fun updateLocation(city: String, lat: Double, lon: Double) {
        currentCity = city
        currentLat = lat
        currentLon = lon
        Log.d("DecisionEngine", "📍 SICP GPS: $currentCity ($lat, $lon)")
    }

    fun evaluateEvent(event: LobitoEvent): Decision {
        return when (event) {
            is LobitoEvent.LocationUpdated -> {
                updateLocation(event.city, event.lat, event.lon)
                Decision(DecisionType.IGNORE, AgentType.NONE, "Sincronización GPS exitosa")
            }
            is LobitoEvent.ThreatDetected -> Decision(
                type = DecisionType.EXECUTE,
                agentTarget = AgentType.SECURITY,
                reason = "Amenaza: ${event.threatType}",
                payload = mapOf("url" to event.url)
            )
            else -> Decision(DecisionType.IGNORE, AgentType.NONE, "Evento pasivo")
        }
    }

    fun makeDecision(input: String): Decision {
        val text = input.lowercase()
        return if (text.contains("riesgo") || text.contains("clima") || text.contains("donde estoy")) {
            Decision(
                type = DecisionType.EXECUTE,
                agentTarget = AgentType.SOVEREIGNTY,
                reason = "Análisis SICP en $currentCity",
                payload = mapOf(
                    "municipio" to currentCity,
                    "lat" to currentLat, 
                    "lon" to currentLon,
                    "context" to "SICP_ACTIVE"
                )
            )
        } else {
            Decision(DecisionType.LOG_ONLY, AgentType.ASSISTANT, "Consulta estándar", mapOf("text" to input))
        }
    }
}

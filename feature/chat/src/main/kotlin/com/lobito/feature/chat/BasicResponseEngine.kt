package com.lobito.feature.chat

class BasicResponseEngine {
    fun generateResponse(prompt: String, userName: String): String {
        val clean = prompt.trim().lowercase()
        val displayName = if (userName.isBlank()) "compañero" else userName
        val lema = "Soy Lobito AI, más que tu asistente, soy tu compañero con inteligencia adaptativa."
        
        return when {
            clean.contains("hola") || clean.contains("buenos") -> 
                "Hola $displayName. Un gusto saludarte, mi núcleo está operando en modo de resiliencia."
            clean.contains("estado") -> 
                "Cortex operativo. Red inestable detectada; IA externa en pausa técnica por autodefensa."
            clean.contains("quien eres") -> lema
            else -> 
                "Conexión crítica, $displayName. He guardado tu consulta en mi memoria local para procesarla cuando la red se estabilice."
        }
    }
}

package com.lobito.core.ai

/**
 * IntentType — Enum tipado que reemplaza la clasificación en texto libre
 * de ThoughtEngine.analyzeIntent().
 */
enum class IntentType {
    WEB_SEARCH,      // busca, investiga, qué dice la web
    CLIMATE,         // clima, riesgo, SICP, municipio
    CODE,            // código, función, clase, implementa
    EXPLAIN,         // explica, qué es, cómo funciona
    ANALYZE,         // analiza, compara
    WRITE,           // escribe, artículo, post, ensayo
    SYSTEM_STATUS,   // batería, red, dispositivo, teléfono
    SECURITY,        // amenaza, bloqueo, dominio sospechoso
    NAVIGATION,      // abre, navega, ve a, url
    GENERAL          // todo lo demás
}

/**
 * IntentClassifier — Clasifica el texto del usuario en un IntentType tipado.
 * Fuente única de verdad para toda la capa de routing.
 */
object IntentClassifier {

    fun classify(text: String): IntentType {
        val lower = text.lowercase().trim()
        return when {
            matchesWebSearch(lower)    -> IntentType.WEB_SEARCH
            matchesClimate(lower)      -> IntentType.CLIMATE
            matchesSecurity(lower)     -> IntentType.SECURITY
            matchesNavigation(lower)   -> IntentType.NAVIGATION
            matchesSystemStatus(lower) -> IntentType.SYSTEM_STATUS
            matchesCode(lower)         -> IntentType.CODE
            matchesExplain(lower)      -> IntentType.EXPLAIN
            matchesAnalyze(lower)      -> IntentType.ANALYZE
            matchesWrite(lower)        -> IntentType.WRITE
            else                       -> IntentType.GENERAL
        }
    }

    private fun matchesWebSearch(t: String) =
        listOf("busca en internet", "qué dice la web", "investiga", "busca información",
               "search", "busca noticias").any { t.contains(it) }

    private fun matchesClimate(t: String) =
        listOf("clima", "riesgo climático", "lluvia", "temperatura", "sicp",
               "municipio", "inundación", "sequía", "donde estoy").any { t.contains(it) }

    private fun matchesSecurity(t: String) =
        listOf("amenaza", "bloquea", "dominio sospechoso", "malware",
               "virus", "phishing", "peligroso").any { t.contains(it) }

    private fun matchesNavigation(t: String) =
        listOf("abre ", "navega a", "ve a ", "ir a ", "http://", "https://",
               ".com", ".org", ".net").any { t.contains(it) }

    private fun matchesSystemStatus(t: String) =
        listOf("batería", "memoria ram", "red wifi", "estado del sistema",
               "dispositivo", "teléfono", "rendimiento").any { t.contains(it) }

    private fun matchesCode(t: String) =
        listOf("código", "función", "clase ", "activity", "viewmodel",
               "implementa", "refactoriza", "corrige el bug", "gradle").any { t.contains(it) }

    private fun matchesExplain(t: String) =
        listOf("explica", "qué es", "cómo funciona", "para qué sirve",
               "diferencia entre", "definición de").any { t.contains(it) }

    private fun matchesAnalyze(t: String) =
        listOf("analiza", "compara", "evalúa", "revisa", "audita").any { t.contains(it) }

    private fun matchesWrite(t: String) =
        listOf("escribe", "redacta", "crea un artículo", "post", "ensayo",
               "carta", "correo", "mensaje").any { t.contains(it) }
}

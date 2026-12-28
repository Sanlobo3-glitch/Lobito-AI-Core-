package com.lobito.core.ai

// ─────────────────────────────────────────────────────────────────
//  🧠 ThoughtEngine — Chain-of-thought antes de cada respuesta
//  Analiza complejidad, planifica y enriquece el prompt
// ─────────────────────────────────────────────────────────────────

enum class ThoughtStep { OBSERVE, ANALYZE, PLAN, REFLECT }

data class Thought(
    val step:      ThoughtStep,
    val content:   String,
    val isVisible: Boolean = false
)

data class ThinkingResult(
    val thoughts:    List<Thought>,
    val finalPrompt: String,         // prompt enriquecido con el plan
    val complexity:  Float           // 0..1
)

class ThoughtEngine {

    fun think(userText: String, recentContext: String, hasFiles: Boolean = false): ThinkingResult {
        val complexity = estimateComplexity(userText, hasFiles)

        // Solicitud simple → sin overhead
        if (complexity < 0.4f) {
            return ThinkingResult(
                thoughts    = emptyList(),
                finalPrompt = userText,
                complexity  = complexity
            )
        }

        // Solicitud compleja → chain-of-thought
        val thoughts = mutableListOf<Thought>()

        val observation = "\"${userText.take(90)}\"${if (recentContext.isNotBlank()) " — contexto: ${recentContext.take(50)}" else ""}"
        thoughts += Thought(ThoughtStep.OBSERVE, observation, isVisible = true)

        val analysis = analyzeIntent(userText)
        thoughts += Thought(ThoughtStep.ANALYZE, analysis, isVisible = true)

        val plan = buildPlan(userText)
        thoughts += Thought(ThoughtStep.PLAN, plan, isVisible = true)

        val reflection = reflect(userText)
        thoughts += Thought(ThoughtStep.REFLECT, reflection, isVisible = false)

        val enriched = if (plan.isNotBlank())
            "$userText\n\n[Sigue este plan interno:]\n$plan"
        else userText

        return ThinkingResult(thoughts, enriched, complexity)
    }

    private fun analyzeIntent(text: String): String {
        val lower = text.lowercase()
        val words = text.split(" ").size
        return buildString {
            when {
                lower.any { c -> "crea genera escribe implementa".split(" ").any { lower.contains(it) } } ->
                    append("Tarea de creación/implementación. ")
                lower.contains("explica") || lower.contains("qué es") || lower.contains("cómo funciona") ->
                    append("Solicitud explicativa — requiere claridad y ejemplos. ")
                lower.contains("analiza") || lower.contains("compara") ->
                    append("Tarea de análisis profundo. ")
                text.trim().endsWith("?") ->
                    append("Pregunta directa. ")
                else -> append("Conversación general. ")
            }
            if (words > 30) append("Solicitud extensa ($words palabras). ")
            if (lower.contains(" y ") && lower.contains(" también")) append("Múltiples sub-tareas detectadas.")
        }.trim()
    }

    private fun buildPlan(text: String): String {
        val lower = text.lowercase()
        val steps = mutableListOf<String>()
        when {
            lower.contains("código") || lower.contains("función") || lower.contains("clase") || lower.contains("implementa") -> {
                steps += "1. Entender los requisitos exactos"
                steps += "2. Diseñar la estructura antes de escribir"
                steps += "3. Implementar con código limpio"
                steps += "4. Agregar comentarios útiles"
            }
            lower.contains("explica") || lower.contains("qué es") -> {
                steps += "1. Definición clara y simple"
                steps += "2. Contexto y por qué importa"
                steps += "3. Ejemplo concreto"
            }
            lower.contains("analiza") || lower.contains("compara") -> {
                steps += "1. Identificar los elementos a analizar"
                steps += "2. Evaluar cada uno con criterio"
                steps += "3. Conclusión accionable"
            }
            lower.contains("paso a paso") || lower.contains("guía") -> {
                steps += "1. Prerequisitos o contexto"
                steps += "2. Pasos en orden lógico"
                steps += "3. Verificación o resultado esperado"
            }
            else -> return ""
        }
        return steps.joinToString("\n")
    }

    private fun reflect(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("urgente") || lower.contains("rápido") -> "Priorizar velocidad sobre extensión."
            lower.contains("detallado") || lower.contains("completo") -> "El usuario quiere respuesta exhaustiva."
            lower.contains("simple") || lower.contains("fácil") -> "Usar lenguaje simple, sin tecnicismos."
            else -> "Respuesta equilibrada en longitud y detalle."
        }
    }

    fun estimateComplexity(text: String, hasFiles: Boolean = false): Float {
        var score = 0f
        val lower = text.lowercase()
        val words = text.split(" ").size
        
        // Los archivos adjuntos disparan la complejidad base a 0.5
        if (hasFiles) score += 0.5f
        
        if (words > 15) score += 0.15f
        if (words > 40) score += 0.25f
        
        // Palabras clave de alta carga cognitiva
        val techKeywords = listOf(
            // Español
            "gradle", "manifest", "activity", "viewmodel", "coroutine", "flow", "dependencia", "refactorizar",
            // English
            "dependency", "refactor", "function", "interface", "repository", "compose", "hilt", "retrofit"
        )
        if (techKeywords.any { lower.contains(it) }) score += 0.3f
        
        if (listOf("código","code","implementa","implement","analiza","analyze","compara","compare","explica","explain").any { lower.contains(it) }) score += 0.2f
        
        return score.coerceIn(0f, 1f)
    }
}

package com.lobito.core.ai

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

// ─────────────────────────────────────────────────────────────────
//  🗺️ AgentPlanner — Agente multi-paso autónomo
//  Descompone objetivos complejos y los ejecuta en secuencia
// ─────────────────────────────────────────────────────────────────

enum class PlanStepStatus { PENDING, RUNNING, DONE, FAILED }
enum class PlanStepType   { THINK, USE_TOOL, CALL_MODEL, SYNTHESIZE }

data class PlanStep(
    val id:          Int,
    val description: String,
    val type:        PlanStepType,
    val toolName:    String? = null,
    val prompt:      String? = null,
    var status:      PlanStepStatus = PlanStepStatus.PENDING,
    var result:      String = "",
    var error:       String? = null
)

data class PlanProgress(
    val step:       PlanStep,
    val stepNumber: Int,
    val totalSteps: Int
)

data class PlanResult(
    val goal:      String,
    val answer:    String,
    val steps:     List<PlanStep>,
    val success:   Boolean,
    val toolsUsed: List<String> = emptyList()
)

class AgentPlanner(
    private val toolExecutor: suspend (toolName: String) -> String,
    private val modelCaller:  suspend (prompt: String) -> String
) {
    companion object {
        const val MAX_STEPS    = 7
        const val MAX_RETRIES  = 3
        const val CONTEXT_LIMIT = 6000 // Fix 3: de 1800 → 6000 chars
    }

    // ── Stream con progreso en tiempo real ───────────────────────
    fun executeStream(goal: String, hasFiles: Boolean = false): Flow<PlanProgress> = flow {
        val steps = buildSteps(goal, hasFiles)
        steps.forEachIndexed { index, step ->
            step.status = PlanStepStatus.RUNNING
            emit(PlanProgress(step.copy(), index + 1, steps.size)) // Fix 2: .copy()

            val prevResults = getPrev(steps, index)
            step.result = runStep(step, prevResults)
            step.status  = if (step.error == null) PlanStepStatus.DONE else PlanStepStatus.FAILED

            emit(PlanProgress(step.copy(), index + 1, steps.size)) // Fix 2: .copy()
        }
    }

    // ── Versión directa (sin Flow) ───────────────────────────────
    suspend fun execute(goal: String, hasFiles: Boolean = false): PlanResult {
        val steps     = buildSteps(goal, hasFiles)
        val toolsUsed = mutableListOf<String>()

        for (step in steps) {
            step.status = PlanStepStatus.RUNNING
            step.result = runStep(step, getPrev(steps, steps.indexOf(step)))
            step.status = if (step.error == null) PlanStepStatus.DONE else PlanStepStatus.FAILED
            step.toolName?.let { toolsUsed += it }
        }

        val finalAnswer =
            steps.lastOrNull { it.type == PlanStepType.SYNTHESIZE && it.status == PlanStepStatus.DONE }?.result
                ?: steps.lastOrNull { it.status == PlanStepStatus.DONE }?.result
                ?: "No se pudo completar el plan."

        return PlanResult(
            goal      = goal,
            answer    = finalAnswer,
            steps     = steps,
            success   = steps.none { it.status == PlanStepStatus.FAILED },
            toolsUsed = toolsUsed
        )
    }

    // ── Fix 1: buildSteps ahora es suspend — cae al modelo si no hay match ──
    private suspend fun buildSteps(goal: String, hasFiles: Boolean = false): MutableList<PlanStep> {
        val lower = goal.lowercase()
        val steps = mutableListOf<PlanStep>()
        var id    = 1

        when {
            lower.contains("investiga") || lower.contains("busca en internet") ||
            lower.contains("qué dice la web") || lower.contains("search") -> {
                steps += PlanStep(id++, "Buscar información en la web",  PlanStepType.USE_TOOL, toolName = "web_search")
                steps += PlanStep(id++, "Analizar resultados encontrados", PlanStepType.THINK)
                steps += PlanStep(id++, "Sintetizar respuesta final",    PlanStepType.SYNTHESIZE)
            }
            lower.contains("analiza") && (lower.contains("sistema") || lower.contains("dispositivo") ||
            lower.contains("teléfono") || lower.contains("batería") || lower.contains("battery") ||
            lower.contains("wifi") || lower.contains("red") || lower.contains("network")) -> {
                steps += PlanStep(id++, "Estado de batería",       PlanStepType.USE_TOOL, toolName = "battery_status")
                steps += PlanStep(id++, "Estado de red",           PlanStepType.USE_TOOL, toolName = "network_status")
                steps += PlanStep(id++, "Info del dispositivo",    PlanStepType.USE_TOOL, toolName = "device_info")
                steps += PlanStep(id++, "Interpretar y dar recomendaciones", PlanStepType.CALL_MODEL,
                    prompt = "Analiza estos datos del sistema Android y da recomendaciones útiles:\n{prev}")
            }
            lower.contains("crea") && (lower.contains("código") || lower.contains("función") ||
            lower.contains("clase") || lower.contains("activity") || lower.contains("create") ||
            lower.contains("implement") || lower.contains("implementa")) -> {
                steps += PlanStep(id++, "Analizar requisitos",   PlanStepType.THINK)
                steps += PlanStep(id++, "Diseñar estructura",    PlanStepType.CALL_MODEL,
                    prompt = "Diseña brevemente la arquitectura para: $goal")
                steps += PlanStep(id++, "Implementar",           PlanStepType.CALL_MODEL,
                    prompt = "Implementa en Kotlin para Android: $goal\nDiseño previo: {prev}")
                steps += PlanStep(id++, "Revisar y documentar",  PlanStepType.CALL_MODEL,
                    prompt = "Revisa este código Kotlin, mejóralo y agrega comentarios útiles:\n{prev}")
            }
            lower.contains("escribe") && (lower.contains("artículo") || lower.contains("post") ||
            lower.contains("ensayo") || lower.contains("write")) -> {
                steps += PlanStep(id++, "Definir estructura y tono", PlanStepType.THINK)
                steps += PlanStep(id++, "Crear borrador",            PlanStepType.CALL_MODEL, prompt = goal)
                steps += PlanStep(id++, "Pulir y mejorar",           PlanStepType.CALL_MODEL,
                    prompt = "Mejora este texto haciéndolo más fluido y atractivo:\n{prev}")
            }
            hasFiles && (lower.contains("revisa") || lower.contains("explica") ||
            lower.contains("corrige") || lower.contains("analiza") || lower.contains("review") ||
            lower.contains("explain") || lower.contains("fix")) -> {
                steps += PlanStep(id++, "Extraer y leer contenido de archivos adjuntos", PlanStepType.THINK)
                steps += PlanStep(id++, "Analizar lógica y detectar errores/mejoras",    PlanStepType.CALL_MODEL,
                    prompt = "Analiza el contenido de los archivos adjuntos basándote en esta petición: $goal\n\nContenido previo: {prev}")
                steps += PlanStep(id++, "Generar solución o explicación detallada", PlanStepType.SYNTHESIZE)
            }
            else -> {
                // Fix 1: Intentar planificación dinámica con el modelo
                val dynamicSteps = buildDynamicPlan(goal, id)
                if (dynamicSteps.isNotEmpty()) {
                    steps.addAll(dynamicSteps)
                } else {
                    // Fallback seguro si el modelo falla
                    steps += PlanStep(id++, "Pensar en el enfoque correcto", PlanStepType.THINK)
                    steps += PlanStep(id,   "Resolver: $goal",               PlanStepType.CALL_MODEL, prompt = goal)
                }
            }
        }

        return steps.take(MAX_STEPS).toMutableList()
    }

    // Fix 1: Plan dinámico via modelo — agnóstico al idioma
    private suspend fun buildDynamicPlan(goal: String, startId: Int): List<PlanStep> {
        return try {
            val schemaPrompt = """
                You are a task planner for an AI assistant. Given a user goal, return a JSON array of steps.
                Each step must have these fields:
                - "description": string (what this step does)
                - "type": one of THINK, CALL_MODEL, SYNTHESIZE
                - "prompt": string or null (instruction for the model, use {prev} to reference previous results)
                
                Rules: Maximum 4 steps. Return ONLY the JSON array, no markdown, no explanation.
                
                Goal: $goal
            """.trimIndent()

            val raw   = modelCaller(schemaPrompt)
            val json  = raw.trim()
                .removePrefix("```json").removePrefix("```")
                .removeSuffix("```").trim()
            val arr   = org.json.JSONArray(json)
            var idSeq = startId

            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                PlanStep(
                    id          = idSeq++,
                    description = obj.optString("description", "Paso $i"),
                    type        = runCatching {
                        PlanStepType.valueOf(obj.optString("type", "CALL_MODEL"))
                    }.getOrDefault(PlanStepType.CALL_MODEL),
                    prompt      = obj.optString("prompt").ifBlank { null }
                )
            }
        } catch (e: Exception) {
            emptyList() // Fallback al static planner
        }
    }

    // Fix 4: Retry exponencial para llamadas al modelo
    private suspend fun runWithRetry(
        stepDesc: String,
        block: suspend () -> String
    ): String {
        var lastError: Exception? = null
        repeat(MAX_RETRIES) { attempt ->
            try {
                return block()
            } catch (e: Exception) {
                lastError = e
                if (attempt < MAX_RETRIES - 1) {
                    val backoffMs = 1000L * (attempt + 1) // 1s, 2s, 3s
                    delay(backoffMs)
                }
            }
        }
        throw lastError ?: Exception("Max retries exceeded en: $stepDesc")
    }

    private suspend fun runStep(step: PlanStep, prevResults: String): String {
        return runCatching {
            when (step.type) {
                PlanStepType.THINK -> "Analizado: ${step.description}"

                PlanStepType.USE_TOOL -> {
                    val name = step.toolName ?: return@runCatching "Sin herramienta."
                    toolExecutor(name)
                }

                PlanStepType.CALL_MODEL -> runWithRetry(step.description) { // Fix 4
                    val rawPrompt = step.prompt ?: step.description
                    val prompt    = rawPrompt.replace("{prev}", prevResults.take(CONTEXT_LIMIT)) // Fix 3
                    modelCaller(prompt)
                }

                PlanStepType.SYNTHESIZE -> runWithRetry(step.description) { // Fix 4
                    val synthPrompt =
                        "Sintetiza los siguientes resultados en una respuesta clara y completa:\n\n" +
                        prevResults.take(CONTEXT_LIMIT) // Fix 3
                    modelCaller(synthPrompt)
                }
            }
        }.getOrElse { e ->
            step.error  = e.message
            step.status = PlanStepStatus.FAILED
            "Error en paso '${step.description}': ${e.message}"
        }
    }

    private fun getPrev(steps: List<PlanStep>, currentIndex: Int): String =
        steps.take(currentIndex)
            .filter { it.status == PlanStepStatus.DONE && it.result.isNotBlank() }
            .joinToString("\n---\n") { "[${it.description}]: ${it.result.take(2000)}" }
}

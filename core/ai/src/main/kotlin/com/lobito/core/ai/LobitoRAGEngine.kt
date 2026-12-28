package com.lobito.core.ai

import android.content.Context
import android.util.Log
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.LobitoFact
import com.lobito.core.database.LobitoFactDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * LobitoRAGEngine — Motor de Memoria Semántica con RAG
 * Módulo: core/ai
 *
 * Usa Room FTS4 para búsqueda semántica sin modelos de embeddings.
 * Extrae hechos automáticamente de la conversación y los recupera
 * cuando son relevantes para la siguiente pregunta.
 */
class LobitoRAGEngine(
    private val context: Context,
    private val testDao: LobitoFactDao? = null
) {

    private val db by lazy { LobitoDatabase.getDatabase(context) }
    private val dao: LobitoFactDao by lazy { testDao ?: db.factDao() }

    companion object {
        private const val TAG = "LobitoRAGEngine"

        // Patrones que indican que el usuario quiere que Lobito recuerde algo
        private val REMEMBER_PATTERNS = listOf(
            "recuerda que", "recuerda esto", "no olvides que",
            "guarda esto", "anota que", "memoriza que",
            "te digo que", "quiero que sepas que"
        )

        // Patrones para extracción automática de hechos personales
        private val FACT_PATTERNS = listOf(
            "mi nombre es", "me llamo", "soy de", "vivo en",
            "trabajo en", "trabajo como", "mi profesión es",
            "tengo", "mi edad es", "nací en", "estudio en",
            "me gusta", "me encanta", "odio", "prefiero",
            "mi proyecto se llama", "estoy desarrollando",
            "mi empresa", "mi negocio"
        )
    }

    // ── Guardar un hecho explícito ────────────────────────────────
    suspend fun saveFact(
        content: String,
        source: String = "user",
        tags: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val fact = LobitoFact(
            content = content.take(500),
            tags = tags,
            source = source
        )
            dao.insert(fact)
        Log.d(TAG, "Hecho guardado [$source]: ${fact.content.take(60)}")
        0L
    }

    // ── Buscar hechos relevantes para una consulta ────────────────
    suspend fun searchRelevantFacts(query: String): List<LobitoFact> =
        withContext(Dispatchers.IO) {
            try {
                // Preparar query FTS: palabras clave relevantes
                val keywords = query
                    .lowercase()
                    .split(" ")
                    .filter { it.length > 3 }
                    .take(5)
                    .joinToString(" OR ")

                if (keywords.isBlank()) return@withContext dao.getRecent().take(4)

                val results = dao.search(keywords)
                if (results.isEmpty()) dao.getRecent().take(4) else results
            } catch (e: Exception) {
                Log.w(TAG, "FTS search failed: ${e.message}")
                dao.getRecent().take(4)
            }
        }

    // ── Extraer y guardar hechos de la conversación ───────────────
    suspend fun extractAndSave(
        userText: String,
        botResponse: String = ""
    ) = withContext(Dispatchers.IO) {
        val lower = userText.lowercase().trim()

        // 1. El usuario pidió explícitamente recordar algo
        val explicitRemember = REMEMBER_PATTERNS.any { lower.contains(it) }
        if (explicitRemember) {
            val content = userText
                .replace(Regex("(?i)recuerda (que|esto|:)?"), "")
                .replace(Regex("(?i)no olvides (que)?"), "")
                .replace(Regex("(?i)guarda (esto|que)?"), "")
                .trim()
            if (content.length > 5) {
                saveFact(content, source = "explicit", tags = "importante,recordatorio")
            }
            return@withContext
        }

        // 2. Extracción automática de hechos personales
        FACT_PATTERNS.forEach { pattern ->
            if (lower.contains(pattern)) {
                val idx = lower.indexOf(pattern)
                val snippet = userText.substring(idx).take(200).trim()
                if (snippet.length > 10) {
                    val tag = when {
                        pattern.contains("nombre") || pattern.contains("llamo") -> "identidad"
                        pattern.contains("vivo") || pattern.contains("soy de") -> "ubicacion"
                        pattern.contains("trabajo") || pattern.contains("profesión") -> "trabajo"
                        pattern.contains("proyecto") || pattern.contains("desarrollando") -> "proyecto"
                        else -> "personal"
                    }
                    saveFact(snippet, source = "auto", tags = tag)
                }
                return@withContext // Solo extraer el primer hecho por mensaje
            }
        }
    }

    // ── Construir bloque de memoria para inyectar en el prompt ────
    suspend fun buildMemoryContext(query: String): String =
        withContext(Dispatchers.IO) {
            val facts = searchRelevantFacts(query)
            if (facts.isEmpty()) return@withContext ""

            buildString {
                appendLine("[MEMORIA SEMÁNTICA DE LOBITO]")
                appendLine("Hechos que Lobito recuerda sobre el usuario y sus proyectos:")
                facts.forEach { fact ->
                    appendLine("• ${fact.content.take(150)}")
                }
                appendLine("Usa esta memoria para personalizar tu respuesta.")
            }
        }


    // ── Detección y respuesta directa de memoria ─────────────────
    private val MEMORY_QUERY_PATTERNS = listOf(
        "qué sabes de mí", "que sabes de mi",
        "recuerdas algo", "qué recuerdas", "que recuerdas",
        "en qué trabajo", "en que trabajo", "dónde trabajo", "donde trabajo",
        "cómo me llamo", "como me llamo", "cuál es mi nombre", "cual es mi nombre",
        "dónde vivo", "donde vivo", "de dónde soy", "de donde soy",
        "qué soy", "que soy", "a qué me dedico", "a que me dedico",
        "qué proyecto", "que proyecto", "mi proyecto"
    )

    /** Detecta si es una consulta de memoria y responde directo desde Room */
    suspend fun tryDirectRecall(query: String): String? =
        withContext(Dispatchers.IO) {
            val lower = query.lowercase().trim()
            val isMemoryQuery = MEMORY_QUERY_PATTERNS.any { lower.contains(it) }
            if (!isMemoryQuery) return@withContext null

            val facts = searchRelevantFacts(query)
            if (facts.isEmpty()) return@withContext null

            buildString {
                appendLine("Esto es lo que recuerdo sobre ti:")
                facts.take(5).forEach { fact ->
                    appendLine("• ${fact.content.take(200)}")
                }
            }.trim()
        }

    // ── Estadísticas ──────────────────────────────────────────────
    suspend fun getCount(): Int = withContext(Dispatchers.IO) { dao.count() }

    suspend fun getRecentFacts(limit: Int = 10): List<LobitoFact> =
        withContext(Dispatchers.IO) { dao.getRecent().take(limit) }
}

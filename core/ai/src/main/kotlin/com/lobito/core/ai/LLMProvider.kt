package com.lobito.core.ai

import kotlinx.coroutines.flow.Flow

/**
 * LLMProvider — Interfaz universal para modelos de lenguaje.
 *
 * Permite añadir nuevos modelos (Qwen, Phi, Mistral, etc.)
 * sin tocar AIModelService ni CognitivePipeline.
 *
 * Implementaciones actuales:
 *   GeminiProvider  — cloud, streaming SSE
 *   GemmaProvider   — local offline, Gemma 2B INT4
 */
interface LLMProvider {
    /** Nombre identificador del proveedor */
    val name: String

    /** true si requiere conexión a internet */
    val requiresNetwork: Boolean

    /** true si el proveedor está listo para generar */
    suspend fun isAvailable(): Boolean

    /**
     * Genera respuesta completa.
     * @param prompt    Texto del prompt
     * @param fileParts Archivos adjuntos como pares (mimeType, base64)
     * @return Respuesta de texto
     */
    suspend fun generate(
        prompt:    String,
        fileParts: List<Pair<String, String>> = emptyList()
    ): String

    /**
     * Genera respuesta en streaming token a token.
     * @return Flow de chunks de texto
     */
    fun generateStream(
        prompt:    String,
        fileParts: List<Pair<String, String>> = emptyList()
    ): Flow<String>
}

/** Resultado de selección de proveedor */
sealed class ProviderResult {
    data class Success(val text: String, val provider: String) : ProviderResult()
    data class Error(val message: String, val provider: String) : ProviderResult()
}

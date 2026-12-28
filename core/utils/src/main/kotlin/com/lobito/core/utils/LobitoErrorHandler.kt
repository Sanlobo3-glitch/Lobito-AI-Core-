package com.lobito.core.utils

import android.util.Log

/**
 * Manejador centralizado de errores de Lobito AI.
 * Clasifica errores por tipo y provee mensajes amigables al usuario.
 */
object LobitoErrorHandler {

    private const val TAG = "LOBITO_ERROR"

    enum class ErrorType {
        NETWORK,        // Errores de red / API
        QUOTA,          // Cuota de API agotada
        DATABASE,       // Errores de Room / SQLCipher
        CRYPTO,         // Errores de cifrado
        AI_MODEL,       // Errores del modelo de IA
        FILE_IO,        // Errores de archivos
        UNKNOWN         // Resto
    }

    data class LobitoError(
        val type: ErrorType,
        val userMessage: String,    // Mensaje para mostrar al usuario
        val technical: String,      // Detalle técnico para logs
        val isRetryable: Boolean = false
    )

    fun handle(e: Exception, context: String = ""): LobitoError {
        val msg = e.message ?: e.javaClass.simpleName
        val error = classify(msg, context)
        Log.e(TAG, "[$context] ${error.type}: ${error.technical}", e)
        return error
    }

    fun classify(message: String, context: String = ""): LobitoError {
        return when {
            message.contains("429") || message.contains("quota", ignoreCase = true) ||
            message.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
                LobitoError(
                    type = ErrorType.QUOTA,
                    userMessage = "⏳ Cuota de API alcanzada. Intenta en unos minutos.",
                    technical = message,
                    isRetryable = true
                )

            message.contains("404") ->
                LobitoError(
                    type = ErrorType.AI_MODEL,
                    userMessage = "❌ Modelo de IA no disponible. Verifica tu configuración.",
                    technical = message,
                    isRetryable = false
                )

            message.contains("401") || message.contains("403") ||
            message.contains("API_KEY", ignoreCase = true) ->
                LobitoError(
                    type = ErrorType.NETWORK,
                    userMessage = "🔑 API Key inválida. Verifica tu clave en Configuración.",
                    technical = message,
                    isRetryable = false
                )

            message.contains("timeout", ignoreCase = true) ||
            message.contains("SocketTimeout", ignoreCase = true) ||
            message.contains("connect", ignoreCase = true) ->
                LobitoError(
                    type = ErrorType.NETWORK,
                    userMessage = "📡 Sin conexión o tiempo de espera agotado.",
                    technical = message,
                    isRetryable = true
                )

            message.contains("SQLite", ignoreCase = true) ||
            message.contains("Room", ignoreCase = true) ||
            message.contains("database", ignoreCase = true) ->
                LobitoError(
                    type = ErrorType.DATABASE,
                    userMessage = "💾 Error de base de datos. Reinicia la app.",
                    technical = message,
                    isRetryable = false
                )

            message.contains("cipher", ignoreCase = true) ||
            message.contains("decrypt", ignoreCase = true) ||
            message.contains("encrypt", ignoreCase = true) ->
                LobitoError(
                    type = ErrorType.CRYPTO,
                    userMessage = "🔒 Error de cifrado.",
                    technical = message,
                    isRetryable = false
                )

            else ->
                LobitoError(
                    type = ErrorType.UNKNOWN,
                    userMessage = "❌ Error inesperado. Intenta de nuevo.",
                    technical = message,
                    isRetryable = true
                )
        }
    }
}

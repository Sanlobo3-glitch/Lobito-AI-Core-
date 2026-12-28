package com.lobito.core.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * LobitoAIRouter — Enrutador central de IA para toda la app
 * Módulo: core/ai
 *
 * Uso desde cualquier ViewModel o Activity:
 *   val respuesta = LobitoAIRouter.ask(context, prompt)
 *
 * Lógica:
 *   → Con red   : llama a Gemini vía AiAssistant
 *   → Sin red   : usa LocalLLMEngine (Gemma 2B offline)
 *   → Error red : fallback automático a local
 */
object LobitoAIRouter {

    private const val TAG = "LobitoAIRouter"

    // ─── Verificación de red ───────────────────────────────────────────────
    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps    = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // ─── Método principal — suspending, llamar desde coroutine ────────────
    /**
     * @param context   Contexto Android (applicationContext recomendado)
     * @param prompt    Texto completo del prompt ya construido
     * @param userName  Nombre del usuario para el motor local
     * @param geminiCall Lambda que ejecuta la llamada real a Gemini.
     *                   Recibe el prompt y devuelve la respuesta como String.
     *                   Cada Activity/ViewModel pasa su propia implementación.
     * @return Respuesta de texto de la IA (nunca null, nunca vacío)
     */
    suspend fun ask(
        context: Context,
        prompt: String,
        userName: String = "Usuario",
        geminiCall: suspend (String) -> String
    ): String = withContext(Dispatchers.IO) {

        if (isNetworkAvailable(context)) {
            Log.d(TAG, "Modo online → Gemini")
            try {
                val response = geminiCall(prompt)
                if (response.isNotBlank()) return@withContext response
                // Gemini devolvió vacío → fallback local
                Log.w(TAG, "Gemini devolvió vacío, usando local")
                askLocal(context, prompt, userName)
            } catch (e: Exception) {
                Log.w(TAG, "Gemini falló (${e.message}), usando local")
                askLocal(context, prompt, userName)
            }
        } else {
            Log.d(TAG, "Sin red → LocalLLMEngine")
            askLocal(context, prompt, userName)
        }
    }

    // ─── Respuesta local directa (sin red) ────────────────────────────────
    suspend fun askLocal(
        context: Context,
        prompt: String,
        userName: String = "Usuario"
    ): String = withContext(Dispatchers.IO) {

        val engine = LocalLLMEngine.getInstance(context)

        when (engine.initialize()) {
            LocalLLMEngine.InitResult.MODEL_NOT_FOUND ->
                "⚠️ Modelo offline no instalado.\n" +
                "Abre el Hub → 🤖 IA Local Offline para descargarlo."

            LocalLLMEngine.InitResult.ERROR ->
                "❌ Error al cargar el modelo local. Reinicia la app."

            LocalLLMEngine.InitResult.SUCCESS -> {
                val response = engine.generate(prompt, userName)
                if (response.isBlank())
                    "No pude generar una respuesta offline."
                else response
            }
        }
    }

    // ─── Versión streaming para chat en tiempo real ────────────────────────
    /**
     * Streaming offline token a token.
     * Para cuando necesitas mostrar la respuesta progresivamente.
     */
    suspend fun askLocalStreaming(
        context: Context,
        prompt: String,
        userName: String = "Usuario",
        onToken: (String) -> Unit,
        onComplete: (String) -> Unit
    ) = withContext(Dispatchers.IO) {

        val engine = LocalLLMEngine.getInstance(context)

        when (engine.initialize()) {
            LocalLLMEngine.InitResult.MODEL_NOT_FOUND -> {
                val msg = "⚠️ Modelo offline no instalado."
                onToken(msg); onComplete(msg)
            }
            LocalLLMEngine.InitResult.ERROR -> {
                val msg = "❌ Error al cargar el modelo local."
                onToken(msg); onComplete(msg)
            }
            LocalLLMEngine.InitResult.SUCCESS -> {
                engine.generateStreaming(prompt, userName, onToken, onComplete)
            }
        }
    }
}

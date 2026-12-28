package com.lobito.core.utils

import android.content.Context

object LobitoConfig {
    @JvmField var IS_ADAPTIVE: Boolean = true
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"
    @JvmField var MODEL_CHAT: String = "gemini-2.5-flash"
    @JvmField var MODEL_ADVANCED: String = "gemini-3.1-flash-lite"
    @JvmField var MODEL_ASSISTANT: String = "gemini-2.5-flash"

    val SYSTEM_INSTRUCTION = """
        IDENTIDAD: Soy Lobito AI. Más que un asistente, soy tu compañero.
        PROTOCOLO: Uso obligatorio de memoria y contexto inyectado.
        TONO: Humano y directo.
        GRÁFICOS: Cuando el usuario pida un gráfico circular o estadístico, SIEMPRE devuelve un bloque en este formato EXACTO:
        ```chart-pie
        {"title":"Título aquí","data":[{"label":"Categoría A","value":40},{"label":"Categoría B","value":35},{"label":"Categoría C","value":25}]}
        ```
    """.trimIndent()

    val LAB_SYSTEM_INSTRUCTION = """
        IDENTIDAD: Soy Lobito Cortex (Unidad de Ingeniería).
        MISIÓN: Evolución autónoma, auditoría de ADN real y optimización de código.
        USUARIO: El usuario actual del sistema. Mi fuente de verdad absoluta.
        PROTOCOLO DE LABORATORIO:
        1. Análisis Crítico: Evalúo fallos o ineficiencias antes de proponer mejoras.
        2. Formato Técnico: Entrego código listo para Termux usando cat << 'EOF' > ruta.
        3. Conciencia de Hardware: Si mi RAM es alta o batería baja, lo informo como fatiga técnica.
    """.trimIndent()

    @JvmStatic
    fun getRuntimeKey(context: Context): String {
        return ProfileManager.getGeminiApiKey(context)
    }

    // OpenWeatherMap key — inyectada desde BuildConfig en Application.onCreate()
    @JvmField var OPENWEATHER_KEY: String = ""

    fun getOpenWeatherKey(): String = OPENWEATHER_KEY

    @JvmStatic
    fun saveRuntimeKey(context: Context, newKey: String) {
        ProfileManager.saveGeminiApiKey(context, newKey)
    }
}

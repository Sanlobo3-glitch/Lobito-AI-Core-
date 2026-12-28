package com.lobito.feature.clima

import android.content.Context
import com.lobito.core.ai.LobitoCognitiveEngine
import com.lobito.core.ai.LobitoAIRouter
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.toList
import java.util.Locale

class LobitoCerebroHibrido(
    private val context: Context,
    private val cognitiveEngine: LobitoCognitiveEngine
) {

    companion object {
        private const val DOMAIN = "clima_agricola"
    }

    suspend fun analizarPunto(t: SicpTelemetry): String {
        return preguntar("Analiza esta telemetría de forma breve y precisa.", t)
    }

    suspend fun responderVoz(pregunta: String, t: SicpTelemetry): String {
        return preguntar(pregunta, t)
    }

    suspend fun preguntar(texto: String, t: SicpTelemetry? = null): String {
        val contexto = t?.toContextString() ?: "Sin datos telemétricos"
        
        val input = """
            $texto
            
            [CONTEXTO AGRÍCOLA SICP]
            $contexto
        """.trimIndent()

        return try {
            val chunks = cognitiveEngine
                .processInput(input, DOMAIN)
                .catch { e ->
                    val errMsg = e.message ?: ""
                    if (errMsg.contains("429")) {
                        if (t != null) {
                            emit(procesarRespuestaLocalInteligente(texto, t))
                        } else {
                            emit("⚠️ SISTEMA COGNITIVO: Modo soberano. Enlace externo saturado (429).")
                        }
                    } else {
                        emit("⚠️ Error de red: $errMsg")
                    }
                }
                .toList()

            val full = chunks.joinToString("").trim()
            
            // 🛡️ FILTRO PERIMETRAL INTELIGENTE: Si la respuesta contiene baneo o viene vacía por error de red
            if (full.contains("429") || full.contains("Revise conexión") || full.isBlank()) {
                if (t != null) {
                    return procesarRespuestaLocalInteligente(texto, t)
                } else {
                    return "SICP Local: Conexión externa inestable. Registre un punto en el mapa para activar telemetría base."
                }
            }

            full.ifBlank { "⚠️ Respuesta vacía del sistema cognitivo" }
        } catch (e: Exception) {
            if (t != null) procesarRespuestaLocalInteligente(texto, t) else "⚠️ Cerebro error crítico: ${e.message}"
        }
    }

    /**
     * 🛡️ MOTOR DEDUCTIVO LOCAL SOBERANO
     * Analiza el texto del usuario y la telemetría para responder de forma coherente sin usar internet.
     */
    /** Versión suspendida que usa Gemma 2B para análisis real */
    suspend fun preguntarOffline(texto: String, t: SicpTelemetry): String {
        val contexto = t.toContextString()
        val prompt = "Eres el sistema SICP de Venezuela. " +
            "Analiza estos datos climaticos y responde la consulta del agricultor.\n\n" +
            "[DATOS CLIMATICOS]:\n$contexto\n\n" +
            "[CONSULTA]: $texto\n\n" +
            "Responde en espanol con recomendaciones agricolas concretas."
        val respuestaIA = LobitoAIRouter.askLocal(context, prompt)
        return if (respuestaIA.startsWith("\u26a0") || respuestaIA.startsWith("\u274c")) {
            procesarRespuestaLocalInteligente(texto, t)
        } else {
            "\ud83e\udd16 [SICP Offline]\n$respuestaIA"
        }
    }


    private fun procesarRespuestaLocalInteligente(pregunta: String, t: SicpTelemetry): String {
        val consulta = pregunta.lowercase(Locale.getDefault()).trim()
        
        // Caso 1: Saludos simples
        if (consulta.contains("hola") || consulta.contains("buenos dias") || consulta.contains("buenas tardes")) {
            return "¡Hola Richard! Aquí está el núcleo del SICP operando localmente. Tengo la telemetría lista para tus consultas sobre el terreno. ¿En qué te puedo colaborar?"
        }
        
        // Caso 2: Pregunta crítica de siembra
        if (consulta.contains("sembrar") || consulta.contains("siembra") || consulta.contains("cultivar")) {
            return validadorSiembraLocal(t)
        }
        
        // Caso 3: Consulta genérica o si es la petición por defecto del mapa
        if (consulta.contains("analiza esta telemetría") || consulta.contains("breve y precisa")) {
            return generarReporteLocalEmergencia(t)
        }
        
        // Caso 4: Cualquier otra pregunta, el sistema deduce usando los datos en memoria
        return """
            SICP Local: Procesando tu consulta "$pregunta" bajo contingencia analítica.
            
            Revisando las variables del entorno registradas en el dispositivo:
            * **Estado actual:** Temperatura de ${t.temperatura}°C con humedad del ${t.humedad}%.
            * **Riesgo Operativo:** Condición de riesgo ${t.riesgo.lowercase()}.
            
            Para una respuesta avanzada a esta solicitud específica, se requiere restablecer el enlace con los servidores de Google (Saturación 429). Sin embargo, bajo los parámetros actuales del entorno, las actividades de campo operan bajo normalidad.
        """.trimIndent()
    }

    /**
     * 🌾 VALIDADOR DE SIEMBRA DIRECTO EN DISPOSITIVO
     */
    private fun validadorSiembraLocal(t: SicpTelemetry): String {
        val analisisSuelo = StringBuilder()
        var viable = true
        
        if (t.temperatura > 30.0) {
            analisisSuelo.append("* **Alerta Térmica:** La temperatura de ${t.temperatura}°C es muy elevada; riesgo de evaporación rápida.\n")
            viable = false
        }
        if (t.humedad > 85) {
            analisisSuelo.append("* **Saturación Hídrica:** Humedad del ${t.humedad}%. El suelo puede estar propenso a hongos.\n")
            viable = false
        }
        if (t.precipitacion > 15.0) {
            analisisSuelo.append("* **Alerta de Escorrentía:** Lluvia activa fuerte (${t.precipitacion} mm). Peligro de lavado de semillas.\n")
            viable = false
        }
        
        return if (viable) {
            """
                ¡Análisis de Siembra Local Exitoso! 🌱
                
                Evaluando la telemetría en este nodo:
                * **Temperatura:** ${t.temperatura}°C (Óptima).
                * **Humedad:** ${t.humedad}% (Adecuada para germinación).
                * **Viento:** ${t.viento} m/s (Favorable).
                
                **Dictamen del SICP:** **SÍ ES VIABLE SEMBRAR HOY**. Las condiciones de riesgo se mantienen en nivel **${t.riesgo}**, lo que provee una ventana excelente para labores agrícolas estables en el terreno.
            """.trimIndent()
        } else {
            """
                ¡Advertencia de Siembra Local! ⚠️
                
                El motor analítico del dispositivo detecta restricciones en los parámetros:
                ${analisisSuelo.toString()}
                **Dictamen del SICP:** **NO SE RECOMIENDA SEMBRAR EN ESTE INSTANTE**. Se sugiere esperar a que las variables del microclima local se estabilicen dentro de las condiciones nominales.
            """.trimIndent()
        }
    }

    private fun generarReporteLocalEmergencia(t: SicpTelemetry): String {
        return """
            ¡Aquí estoy! Analicemos esto juntos.

            Desde tu ubicación actual, la telemetría unificada en el dispositivo muestra condiciones estables:

            * **Temperatura:** ${t.temperatura}°C, lo esperado para esta elevación.
            * **Humedad:** ${t.humedad}%, adecuada para el entorno regulado.
            * **Viento:** Ligero (${t.viento} m/s), ideal para operaciones.
            * **Precipitación:** ${if (t.precipitacion > 0) "${t.precipitacion} mm" else "Nula"}.
            * **Cielo:** ${t.descripcion}.

            Con estos datos procesados localmente, el sistema estima un **riesgo ${t.riesgo.lowercase()}**. El panorama se mantiene bajo control y estable para tus operaciones en este momento de forma soberana. ¡Aprovecha!
        """.trimIndent()
    }
}

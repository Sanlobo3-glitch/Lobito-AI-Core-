package com.lobito.feature.clima

/**
 * Modelo de Telemetría SICP - Fuente de Verdad para el Cerebro Híbrido
 * Versión: Alta Gama (Drenajes y Escorrentía)
 */
data class SicpTelemetry(
    val lat: Double,
    val lon: Double,
    val elevacion: Int,
    val temperatura: Double,
    val humedad: Int,
    val zonaAltitudinal: String,
    val riesgo: String = "BAJO",
    val descripcion: String = "Sin datos",
    val precipitacion: Double = 0.0, // mm en la última hora
    val viento: Double = 0.0,        // km/h o m/s
    val source: String = "REALTIME",
    val timestamp: Long = System.currentTimeMillis()
) {
    /**
     * Convierte la telemetría en un formato legible para el motor cognitivo
     */
    fun toContextString(): String {
        return """
            [SICP DATA - ALTA GAMA]
            Ubicación: $lat, $lon
            Elevación: ${elevacion}m
            Piso Térmico: $zonaAltitudinal
            Temperatura: $temperatura°C
            Humedad: $humedad%
            Precipitación (1h): $precipitacion mm
            Viento: $viento m/s
            Condición: $descripcion
            Riesgo Estimado: $riesgo
        """.trimIndent()
    }
}

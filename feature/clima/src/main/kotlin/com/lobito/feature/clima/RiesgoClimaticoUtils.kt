package com.lobito.feature.clima

object RiesgoClimaticoUtils {

    fun calcularRiesgoPersonalizado(
        temperatura: Double,
        humedad: Double,
        lluvia: Boolean,
        viento: Double
    ): String {

        var riesgo = 0

        if (temperatura >= 38) riesgo += 3
        else if (temperatura >= 32) riesgo += 2
        else if (temperatura <= 5) riesgo += 2

        if (humedad >= 85) riesgo += 2

        if (lluvia) riesgo += 2

        if (viento >= 50) riesgo += 3
        else if (viento >= 30) riesgo += 2

        return when {
            riesgo >= 7 -> "ALTO"
            riesgo >= 4 -> "MEDIO"
            else -> "BAJO"
        }
    }
}

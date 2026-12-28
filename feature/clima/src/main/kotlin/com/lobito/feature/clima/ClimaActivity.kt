package com.lobito.feature.clima

import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ui.theme.LobitoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ClimaActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private val repository = ClimaRepository()
    private lateinit var settings: ClimaSettingsManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var primerResume = true

    private var latActual = 0.0
    private var lonActual = 0.0
    private var elevacionActual = 0
    private var municipioActual = ""

    private var ui by mutableStateOf(ClimaUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = ClimaSettingsManager(this)
        tts = TextToSpeech(this, this)

        latActual = intent.getDoubleExtra("EXTRA_LAT",
            if (settings.lastLat != 0.0) settings.lastLat else 4.6280)
        lonActual = intent.getDoubleExtra("EXTRA_LON",
            if (settings.lastLon != 0.0) settings.lastLon else -74.1642)

        ui = ui.copy(lat = "%.6f".format(latActual), lon = "%.6f".format(lonActual))

        setContent {
            LobitoTheme {
                ClimaScreen(
                    state = ui,
                    onSettings = {
                        startActivity(Intent(this, ClimaSettingsActivity::class.java))
                    },
                    onMapa = {
                        startActivity(Intent(this, MapCopilotActivity::class.java).apply {
                            putExtra("EXTRA_LAT", latActual)
                            putExtra("EXTRA_LON", lonActual)
                            putExtra("EXTRA_MUNICIPIO", municipioActual)
                            putExtra("EXTRA_ELEVACION", elevacionActual)
                        })
                    }
                )
            }
        }
        actualizarDatos()
    }

    private fun obtenerNombreUsuario(): String = try {
        val clazz = Class.forName("com.lobito.app.ProfileManager")
        val instance = clazz.getField("INSTANCE").get(null)
        val method = clazz.getDeclaredMethod("getUserFirstName", Context::class.java)
        method.invoke(instance, this) as String
    } catch (e: Exception) { "Richard" }

    private fun actualizarDatos() {
        lifecycleScope.launch {
            municipioActual = if (latActual != 0.0) resolverMunicipio(latActual, lonActual)
                else settings.lastMunicipio.ifBlank { "Bogotá, D.C." }
            settings.lastMunicipio = municipioActual
            ui = ui.copy(ciudad = municipioActual.uppercase(), sincronizando = false)

            elevacionActual = repository.obtenerElevacion(latActual, lonActual) ?: 2548
            ui = ui.copy(elevacion = "$elevacionActual m.s.n.m")

            renderDatos(repository.obtenerPrediccionPorCoordenadas(latActual, lonActual))
        }
    }

    private fun renderDatos(datos: Map<String, String>) {
        val tempD = (datos["temp"] ?: "14.0").toDoubleOrNull() ?: 14.0
        val tempString = "${tempD.toInt()}°C"
        val rainRaw = datos["rain_1h"] ?: "0.0"
        val windRaw = datos["wind_speed"] ?: "0.0"
        val riesgo = settings.calcularRiesgoPersonalizado(tempD.toFloat())

        ui = ui.copy(
            temp = tempString,
            desc = (datos["desc"] ?: "NUBES").uppercase(),
            hum = "${datos["hum"] ?: "70"}%",
            lluvia = "$rainRaw mm",
            viento = "$windRaw m/s",
            riesgo = "RIESGO $riesgo"
        )

        if (settings.ttsActivo && ttsReady) {
            val reporte = StringBuilder("${obtenerNombreUsuario()}, reporte SICP. ")
            reporte.append("Temperatura $tempString. ")
            if ((rainRaw.toDoubleOrNull() ?: 0.0) > 0.5)
                reporte.append("Detección de lluvia: $rainRaw milímetros. ")
            if ((windRaw.toDoubleOrNull() ?: 0.0) > 10.0)
                reporte.append("Vientos fuertes de $windRaw metros por segundo. ")
            reporte.append(when (riesgo) {
                "ALTO" -> "Alerta crítica en el sector."
                "MEDIO" -> "Se recomienda precaución preventiva."
                else -> "Condiciones de estabilidad nominal."
            })
            tts?.speak(reporte.toString(), TextToSpeech.QUEUE_FLUSH, null, "sicp_live")
        }
    }

    private suspend fun resolverMunicipio(lat: Double, lon: Double): String =
        withContext(Dispatchers.IO) {
            try {
                val adr = Geocoder(this@ClimaActivity, Locale("es", "CO"))
                    .getFromLocation(lat, lon, 1)
                adr?.get(0)?.locality ?: adr?.get(0)?.subAdminArea ?: "Bogotá"
            } catch (e: Exception) { "Bogotá, D.C." }
        }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale("es", "ES"))
            ttsReady = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (primerResume) { primerResume = false; return }
        actualizarDatos()
    }

    override fun onDestroy() {
        tts?.stop(); tts?.shutdown()
        super.onDestroy()
    }
}

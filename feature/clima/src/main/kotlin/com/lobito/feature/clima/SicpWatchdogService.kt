package com.lobito.feature.clima

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.*
import java.util.Locale

class SicpWatchdogService : Service(), TextToSpeech.OnInitListener {

    private lateinit var settings: ClimaSettingsManager
    private val repository = ClimaRepository()
    private var tts: TextToSpeech? = null
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onCreate() {
        super.onCreate()
        settings = ClimaSettingsManager(this)
        tts = TextToSpeech(this, this)
        iniciarMonitoreo()
    }

    private fun iniciarMonitoreo() {
        serviceScope.launch {
            while (isActive) {
                // Consultamos datos en silencio
                val datos = repository.obtenerPrediccionPorCoordenadas(settings.lastLat, settings.lastLon)
                val tempC = datos["temp"]?.toIntOrNull() ?: 0
                val riesgo = settings.calcularRiesgoPersonalizado(tempC.toFloat())

                if (riesgo == "ALTO" && settings.ttsActivo) {
                    dispararAlertaVoz(tempC)
                }

                // Usamos el refresco configurado por Richard (convertido a ms)
                delay(settings.autoRefreshSegundos * 1000L)
            }
        }
    }

    private fun dispararAlertaVoz(temp: Int) {
        val nombre = "Richard" // Aquí luego conectaremos con ProfileManager
        val msj = "Alerta SICP. $nombre, la temperatura ha subido a $temp grados. Nivel de riesgo crítico."
        tts?.speak(msj, TextToSpeech.QUEUE_FLUSH, null, "watchdog_alert")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale("es", "VE"))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceJob.cancel()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

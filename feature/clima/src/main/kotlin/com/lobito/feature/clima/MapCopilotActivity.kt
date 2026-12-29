package com.lobito.feature.clima

import com.lobito.core.ui.theme.LobitoTheme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ai.LobitoAIRouter
import com.lobito.core.ai.LobitoCognitiveEngine
import com.lobito.core.utils.TTSSanitizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale
import kotlin.math.abs

class MapCopilotActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var map: MapView
    private lateinit var cerebro: LobitoCerebroHibrido
    private lateinit var cognitiveEngine: LobitoCognitiveEngine
    private lateinit var repository: ClimaRepository
    private lateinit var zoneCache: SicpZoneCache

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var latActual by mutableStateOf(4.6097)
    private var lonActual by mutableStateOf(-74.0817)
    private var telActual by mutableStateOf<SicpTelemetry?>(null)
    private var estado by mutableStateOf("IA SICP: NÚCLEO CIENTÍFICO")
    private var prediccion by mutableStateOf("Esperando telemetría para análisis...")
    private var pregunta by mutableStateOf("")
    private var jobAnalisis: Job? = null
    private var ultimaLatAnalizada = 0.0
    private var ultimaLonAnalizada = 0.0
    private var marcadorUbicacion: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        latActual = intent.getDoubleExtra("EXTRA_LAT", 4.6097)
        lonActual = intent.getDoubleExtra("EXTRA_LON", -74.0817)
        cognitiveEngine = LobitoCognitiveEngine(this)
        cerebro = LobitoCerebroHibrido(this, cognitiveEngine)
        repository = ClimaRepository()
        zoneCache = SicpZoneCache(this)
        tts = TextToSpeech(this, this)
        initMap()
        initSpeechRecognizer()
        setContent {
            LobitoTheme(darkTheme = true) {
                MapCopilotScreen(
                    mapView = map, tel = telActual, lat = latActual, lon = lonActual,
                    estado = estado, prediccion = prediccion, pregunta = pregunta,
                    onPregunta = { pregunta = it },
                    onEnviar = { val q = pregunta.trim(); if (q.isNotEmpty()) procesarConsulta(q) },
                    onMic = { escuchar() },
                    onTts = { tts?.speak(TTSSanitizer.sanitize(prediccion), TextToSpeech.QUEUE_FLUSH, null, "SICP_TTS") },
                    onCopiar = {
                        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("SICP_Respuesta", prediccion))
                        Toast.makeText(this, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                    },
                    onCompartir = {
                        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, prediccion) }
                        startActivity(Intent.createChooser(i, "Compartir análisis SICP"))
                    }
                )
            }
        }
        lanzarAnalisis(latActual, lonActual)
    }

    private fun initMap() {
        map = MapView(this)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.controller.setZoom(16.0)
        val startPoint = GeoPoint(latActual, lonActual)
        marcadorUbicacion = Marker(map).apply { position = startPoint; title = "Punto de Análisis" }
        map.overlays.add(marcadorUbicacion)
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                p?.let { punto ->
                    marcadorUbicacion?.position = punto
                    marcadorUbicacion?.title = "Coordenada seleccionada"
                    map.invalidate(); map.controller.animateTo(punto)
                    latActual = punto.latitude; lonActual = punto.longitude
                    lanzarAnalisis(punto.latitude, punto.longitude)
                    Toast.makeText(this@MapCopilotActivity, "Recolectando telemetría unificada...", Toast.LENGTH_SHORT).show()
                }
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))
        map.controller.setCenter(startPoint)
    }

    private fun escuchar() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        try { speechRecognizer?.startListening(intent) }
        catch (e: Exception) { Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show() }
    }

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { pregunta = it }
            }
            override fun onReadyForSpeech(p0: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(p0: Float) {}
            override fun onBufferReceived(p0: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(p0: Int) {}
            override fun onPartialResults(p0: Bundle?) {}
            override fun onEvent(p0: Int, p1: Bundle?) {}
        })
    }

    private fun procesarConsulta(q: String) {
        estado = "SICP: PROCESANDO..."
        lifecycleScope.launch {
            try {
                val tel = telActual ?: return@launch
                prediccion = if (LobitoAIRouter.isNetworkAvailable(this@MapCopilotActivity))
                    cerebro.preguntar(q, tel) else cerebro.preguntarOffline(q, tel)
            } catch (e: Exception) {
                prediccion = "Error de red: No se pudo conectar con el motor cognitivo."
            }
            pregunta = ""
            estado = "SICP: EN LÍNEA"
        }
    }

    private fun lanzarAnalisis(lat: Double, lon: Double) {
        if (abs(lat - ultimaLatAnalizada) < 0.0001 && abs(lon - ultimaLonAnalizada) < 0.0001 && telActual != null) return
        jobAnalisis?.cancel()
        jobAnalisis = lifecycleScope.launch {
            delay(2500)
            estado = "SICP: UNIFICANDO..."
            var telemetria: SicpTelemetry? = null
            try {
                val clima = repository.obtenerPrediccionPorCoordenadas(lat, lon)
                delay(500)
                val elev = repository.obtenerElevacion(lat, lon) ?: 180
                val faja = when {
                    elev < 1000 -> "Piso Cálido (SICP Dinámico)"
                    elev < 2000 -> "Piso Templado (SICP Dinámico)"
                    else -> "Piso Frío (SICP Dinámico)"
                }
                telemetria = SicpTelemetry(
                    lat = lat, lon = lon, elevacion = elev,
                    temperatura = (clima["temp"] ?: "15.0").toDoubleOrNull() ?: 15.0,
                    humedad = clima["hum"]?.toIntOrNull() ?: 60,
                    zonaAltitudinal = "$faja a $elev m.s.n.m",
                    riesgo = clima["riesgo"] ?: "BAJO",
                    descripcion = clima["desc"] ?: "Estable",
                    precipitacion = clima["rain_1h"]?.toDoubleOrNull() ?: 0.0,
                    viento = clima["wind_speed"]?.toDoubleOrNull() ?: 0.0
                )
                telActual = telemetria
                ultimaLatAnalizada = lat; ultimaLonAnalizada = lon
            } catch (e: Exception) {
                estado = "SICP: ERROR TELEMETRÍA"; return@launch
            }
            telemetria?.let { tel ->
                estado = "SICP: COGNICIÓN..."
                try {
                    prediccion = if (LobitoAIRouter.isNetworkAvailable(this@MapCopilotActivity))
                        cerebro.analizarPunto(tel)
                    else cerebro.preguntarOffline("Analiza esta telemetría de forma breve y precisa.", tel)
                    estado = "SICP: EN LÍNEA"
                } catch (e: Exception) {
                    prediccion = """
                        ¡Aquí estoy! Analicemos esto juntos de forma local.

                        Detecto que el enlace con los servidores centrales está inestable, pero el paquete de datos unificado muestra un escenario tranquilo:

                        * **Ubicación:** Elevación de ${tel.elevacion} metros.
                        * **Temperatura:** ${tel.temperatura}°C.
                        * **Humedad:** ${tel.humedad}%.
                        * **Viento:** ${tel.viento} m/s.
                        * **Riesgo Calculado:** El sistema estima un **riesgo bajo**.
                    """.trimIndent()
                    estado = "SICP: MODO LOCAL"
                }
            }
        }
    }

    override fun onResume() { super.onResume(); map.onResume() }
    override fun onPause() { map.onPause(); super.onPause() }
    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale("es", "VE")) }
    override fun onDestroy() { tts?.shutdown(); speechRecognizer?.destroy(); super.onDestroy() }
}

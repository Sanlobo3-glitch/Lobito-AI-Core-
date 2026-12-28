package com.lobito.feature.clima

import com.lobito.core.ai.LobitoAIRouter

import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ai.LobitoCognitiveEngine
import com.lobito.core.utils.TTSSanitizer
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import kotlinx.coroutines.*
import java.util.*
import kotlin.math.abs

class MapCopilotActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var map: MapView
    private lateinit var cerebro: LobitoCerebroHibrido
    private lateinit var cognitiveEngine: LobitoCognitiveEngine
    private lateinit var repository: ClimaRepository
    private lateinit var zoneCache: SicpZoneCache
    private lateinit var etPregunta: EditText
    
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var latActual = 4.6097
    private var lonActual = -74.0817
    private var telActual: SicpTelemetry? = null
    private var jobAnalisis: Job? = null
    
    private var ultimaLatAnalizada = 0.0
    private var ultimaLonAnalizada = 0.0
    
    private var marcadorUbicacion: Marker? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        setContentView(R.layout.activity_map_copilot)
        
        latActual = intent.getDoubleExtra("EXTRA_LAT", 4.6097)
        lonActual = intent.getDoubleExtra("EXTRA_LON", -74.0817)
        
        cognitiveEngine = LobitoCognitiveEngine(this)
        cerebro = LobitoCerebroHibrido(this, cognitiveEngine)
        repository = ClimaRepository()
        zoneCache = SicpZoneCache(this)
        tts = TextToSpeech(this, this)
        etPregunta = findViewById(R.id.et_pregunta_ia)
        
        initMap()
        initViews()
        initSpeechRecognizer()
        
        lanzarAnalisis(latActual, lonActual)
    }
    
    private fun initMap() {
        map = findViewById(R.id.mapView)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.controller.setZoom(16.0)
        
        val startPoint = GeoPoint(latActual, lonActual)
        
        marcadorUbicacion = Marker(map).apply {
            position = startPoint
            title = "Punto de Análisis"
        }
        map.overlays.add(marcadorUbicacion)
        
        val mReceiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false

            override fun longPressHelper(p: GeoPoint?): Boolean {
                p?.let { punto ->
                    marcadorUbicacion?.position = punto
                    marcadorUbicacion?.title = "Coordenada seleccionada"
                    map.invalidate()
                    map.controller.animateTo(punto)
                    
                    lanzarAnalisis(punto.latitude, punto.longitude)
                    Toast.makeText(this@MapCopilotActivity, "Recolectando telemetría unificada...", Toast.LENGTH_SHORT).show()
                }
                return true
            }
        }
        
        val mapEventsOverlay = MapEventsOverlay(mReceiver)
        map.overlays.add(mapEventsOverlay)
        map.controller.setCenter(startPoint)
    }
    
    private fun initViews() {
        findViewById<ImageButton>(R.id.btn_enviar_ia)?.setOnClickListener {
            val query = etPregunta.text.toString().trim()
            if (query.isNotEmpty()) {
                procesarConsulta(query)
            }
        }

        findViewById<ImageButton>(R.id.btn_mic)?.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            try {
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<ImageButton>(R.id.btn_tts_play)?.setOnClickListener {
            val textoCrudo = findViewById<TextView>(R.id.tv_ai_prediction).text.toString()
            val textoLimpio = TTSSanitizer.sanitize(textoCrudo)
            tts?.speak(textoLimpio, TextToSpeech.QUEUE_FLUSH, null, "SICP_TTS")
        }

        findViewById<ImageButton>(R.id.btn_copy_ia)?.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("SICP_Respuesta", findViewById<TextView>(R.id.tv_ai_prediction).text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<ImageButton>(R.id.btn_share_ia)?.setOnClickListener {
            val texto = findViewById<TextView>(R.id.tv_ai_prediction).text.toString()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            startActivity(Intent.createChooser(intent, "Compartir análisis SICP"))
        }
    }

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                matches?.firstOrNull()?.let { etPregunta.setText(it) }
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

    private fun procesarConsulta(pregunta: String) {
        findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: PROCESANDO..."
        lifecycleScope.launch {
            try {
                val telSegura = telActual ?: return@launch
                val respuesta = if (LobitoAIRouter.isNetworkAvailable(this@MapCopilotActivity)) {
                    cerebro.preguntar(pregunta, telSegura)
                } else {
                    cerebro.preguntarOffline(pregunta, telSegura)
                }
                findViewById<TextView>(R.id.tv_ai_prediction).text = respuesta
            } catch (e: Exception) {
                findViewById<TextView>(R.id.tv_ai_prediction).text = "Error de red: No se pudo conectar con el motor cognitivo."
            }
            etPregunta.setText("")
            findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: EN LÍNEA"
        }
    }
    
    private fun lanzarAnalisis(lat: Double, lon: Double) {
        val diffLat = abs(lat - ultimaLatAnalizada)
        val diffLon = abs(lon - ultimaLonAnalizada)
        if (diffLat < 0.0001 && diffLon < 0.0001 && telActual != null) return
        
        // Cancelamos cualquier hilo previo de inmediato para evitar que peticiones viejas viajen a Gemini
        jobAnalisis?.cancel()
        
        jobAnalisis = lifecycleScope.launch {
            // 1. Debounce táctil: Espera a que el mapa se detenga por completo antes de actuar
            delay(2500)
            findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: UNIFICANDO..."
            
            var telemetriaEstructurada: SicpTelemetry? = null
            
            // Fase A: Recolección y unificación aislada de APIs externas
            try {
                val clima = repository.obtenerPrediccionPorCoordenadas(lat, lon)
                delay(500) // Pausa de alivio de ráfaga entre APIs de soporte
                val elev = repository.obtenerElevacion(lat, lon) ?: 180
                
                val tempRaw = clima["temp"] ?: "15.0"
                
                val fajaCalculada = when {
                    elev < 1000 -> "Piso Cálido (SICP Dinámico)"
                    elev < 2000 -> "Piso Templado (SICP Dinámico)"
                    else -> "Piso Frío (SICP Dinámico)"
                }
                
                // Construimos el archivo/paquete de datos consolidado en memoria local
                telemetriaEstructurada = SicpTelemetry(
                    lat = lat, lon = lon, elevacion = elev,
                    temperatura = tempRaw.toDoubleOrNull() ?: 15.0,
                    humedad = clima["hum"]?.toIntOrNull() ?: 60,
                    zonaAltitudinal = "$fajaCalculada a $elev m.s.n.m",
                    riesgo = clima["riesgo"] ?: "BAJO",
                    descripcion = clima["desc"] ?: "Estable",
                    precipitacion = clima["rain_1h"]?.toDoubleOrNull() ?: 0.0,
                    viento = clima["wind_speed"]?.toDoubleOrNull() ?: 0.0
                )
                
                telActual = telemetriaEstructurada
                ultimaLatAnalizada = lat
                ultimaLonAnalizada = lon
                actualizarUI(telemetriaEstructurada)
                
            } catch (e: Exception) {
                findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: ERROR TELEMETRÍA"
                return@launch // Si falla la recolección, cancelamos el flujo y NUNCA llamamos a Gemini
            }
            
            // Fase B: Una única solicitud controlada a Gemini con el paquete cerrado
            telemetriaEstructurada?.let { telemetriaOk ->
                findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: COGNICIÓN..."
                try {
                    // Se envía la información recolectada en un solo viaje limpio
                    val respuestaGemini = if (LobitoAIRouter.isNetworkAvailable(this@MapCopilotActivity)) {
                        cerebro.analizarPunto(telemetriaOk)
                    } else {
                        cerebro.preguntarOffline("Analiza esta telemetría de forma breve y precisa.", telemetriaOk)
                    }
                    findViewById<TextView>(R.id.tv_ai_prediction).text = respuestaGemini
                    findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: EN LÍNEA"
                } catch (e: Exception) {
                    // Si Gemini falla por caída de DNS/Falta de internet en el Redmi Note
                    findViewById<TextView>(R.id.tv_ai_prediction).text = """
                        ¡Aquí estoy! Analicemos esto juntos de forma local.
                        
                        Detecto que el enlace con los servidores centrales está inestable, pero el paquete de datos unificado muestra un escenario tranquilo:
                        
                        * **Ubicación:** Elevación de ${telemetriaOk.elevacion} metros.
                        * **Temperatura:** ${telemetriaOk.temperatura}°C.
                        * **Humedad:** ${telemetriaOk.humedad}%.
                        * **Viento:** ${telemetriaOk.viento} m/s.
                        * **Riesgo Calculado:** El sistema estima un **riesgo bajo**.
                    """.trimIndent()
                    findViewById<TextView>(R.id.tv_ai_status_map).text = "SICP: MODO LOCAL"
                }
            }
        }
    }
    
    private fun actualizarUI(t: SicpTelemetry) {
        findViewById<TextView>(R.id.tv_temp_map).text = "${t.temperatura.toInt()}°"
        findViewById<TextView>(R.id.tv_riesgo_map).text = t.riesgo
        
        findViewById<TextView>(R.id.tv_ai_status_map).parent?.let { _ ->
            val tvAltitudTop = findViewById<TextView>(R.id.tv_elevation) ?: findViewById<TextView>(R.id.tv_ai_status_map) 
            if (tvAltitudTop != null && tvAltitudTop.id == R.id.tv_elevation) {
                tvAltitudTop.text = "${t.elevacion} m.s.n.m"
            }
        }
    }
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale("es", "VE"))
    }
    
    override fun onDestroy() {
        tts?.shutdown()
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}

package com.lobito.feature.clima

import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.location.Geocoder
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.feature.clima.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ClimaActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private val repository = ClimaRepository()
    private lateinit var settings: ClimaSettingsManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var latActual: Double = 0.0
    private var lonActual: Double = 0.0
    private var elevacionActual: Int = 0
    private var municipioActual: String = ""

    private lateinit var tvCity: TextView
    private lateinit var tvTemp: TextView
    private lateinit var tvDesc: TextView
    private lateinit var tvHum: TextView
    private lateinit var tvRiesgo: TextView
    private lateinit var tvLat: TextView
    private lateinit var tvLon: TextView
    private lateinit var tvElev: TextView
    private lateinit var tvRain: TextView
    private lateinit var tvWind: TextView
    private lateinit var btnMapa: ImageButton
    private lateinit var btnSettings: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clima)
        settings = ClimaSettingsManager(this)

        bindViews()
        setupListeners()
        tts = TextToSpeech(this, this)

        latActual = intent.getDoubleExtra("EXTRA_LAT", if(settings.lastLat != 0.0) settings.lastLat else 4.6280)
        lonActual = intent.getDoubleExtra("EXTRA_LON", if(settings.lastLon != 0.0) settings.lastLon else -74.1642)

        tvLat.text = "%.6f".format(latActual)
        tvLon.text = "%.6f".format(lonActual)

        pulseView(tvCity)
        tvCity.text = "⟳ SINCRONIZANDO CORE..."
        actualizarDatos()
    }

    private fun obtenerNombreUsuario(): String {
        return try {
            val clazz = Class.forName("com.lobito.app.ProfileManager")
            val instance = clazz.getField("INSTANCE").get(null)
            val method = clazz.getDeclaredMethod("getUserFirstName", Context::class.java)
            method.invoke(instance, this) as String
        } catch (e: Exception) { "Richard" }
    }

    private fun actualizarDatos() {
        lifecycleScope.launch {
            municipioActual = if (latActual != 0.0) resolverMunicipio(latActual, lonActual) else settings.lastMunicipio.ifBlank { "Bogotá, D.C." }
            tvCity.clearAnimation()
            tvCity.alpha = 1f
            tvCity.text = municipioActual.uppercase()
            settings.lastMunicipio = municipioActual

            val elev = repository.obtenerElevacion(latActual, lonActual)
            elevacionActual = elev ?: 2548
            tvElev.text = "${elevacionActual} m.s.n.m"

            val datos = repository.obtenerPrediccionPorCoordenadas(latActual, lonActual)
            renderDatos(datos, municipioActual)
        }
    }

    private fun renderDatos(datos: Map<String, String>, municipio: String) {
        val tempRaw = datos["temp"] ?: "14.0"
        val tempD = tempRaw.toDoubleOrNull() ?: 14.0
        val tempInt = tempD.toInt()
        val tempString = "${tempInt}°C"

        val rainRaw = datos["rain_1h"] ?: "0.0"
        val windRaw = datos["wind_speed"] ?: "0.0"
        val desc = (datos["desc"] ?: "NUBES").uppercase()
        val riesgo = settings.calcularRiesgoPersonalizado(tempD.toFloat())
        val nombreUser = obtenerNombreUsuario()

        tvTemp.text = tempString
        tvDesc.text = desc
        tvHum.text = "${datos["hum"] ?: "70"}%"
        tvRain.text = "$rainRaw mm"
        tvWind.text = "$windRaw m/s"
        tvRiesgo.text = "RIESGO $riesgo"

        tvRiesgo.setTextColor(when (riesgo) {
            "ALTO" -> Color.parseColor("#FF1744")
            "MEDIO" -> Color.parseColor("#FFEA00")
            else -> Color.parseColor("#00E5FF")
        })

        if (settings.ttsActivo && ttsReady) {
            val rainVal = rainRaw.toDoubleOrNull() ?: 0.0
            val windVal = windRaw.toDoubleOrNull() ?: 0.0

            val reporte = StringBuilder("$nombreUser, reporte SICP. ")
            reporte.append("Temperatura $tempString. ")
            if (rainVal > 0.5) reporte.append("Detección de lluvia: $rainRaw milímetros. ")
            if (windVal > 10.0) reporte.append("Vientos fuertes de $windRaw metros por segundo. ")

            reporte.append(when (riesgo) {
                "ALTO" -> "Alerta crítica en el sector."
                "MEDIO" -> "Se recomienda precaución preventiva."
                else -> "Condiciones de estabilidad nominal."
            })
            hablar(reporte.toString())
        }
    }

    private fun bindViews() {
        tvCity = findViewById(R.id.tv_city)
        tvTemp = findViewById(R.id.tv_temp)
        tvDesc = findViewById(R.id.tv_desc)
        tvHum = findViewById(R.id.tv_hum)
        tvRiesgo = findViewById(R.id.tv_riesgo)
        tvLat = findViewById(R.id.tv_lat)
        tvLon = findViewById(R.id.tv_lon)
        tvElev = findViewById(R.id.tv_elevation)
        tvRain = findViewById(R.id.tv_rain)
        tvWind = findViewById(R.id.tv_wind)
        btnMapa = findViewById(R.id.btn_ver_mapa)
        btnSettings = findViewById(R.id.btn_settings)
    }

    private fun setupListeners() {
        btnSettings.setOnClickListener {
            startActivity(Intent(this, ClimaSettingsActivity::class.java))
        }
        btnMapa.setOnClickListener {
            startActivity(Intent(this, MapCopilotActivity::class.java).apply {
                putExtra("EXTRA_LAT", latActual)
                putExtra("EXTRA_LON", lonActual)
                putExtra("EXTRA_MUNICIPIO", municipioActual)
                putExtra("EXTRA_ELEVACION", elevacionActual)
            })
        }
    }

    private fun hablar(texto: String) {
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "sicp_live")
    }

    private fun pulseView(view: TextView) {
        ObjectAnimator.ofFloat(view, "alpha", 1f, 0.3f, 1f).apply {
            duration = 1000
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private suspend fun resolverMunicipio(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(this@ClimaActivity, Locale("es", "CO"))
            val adr = geocoder.getFromLocation(lat, lon, 1)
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
        actualizarDatos()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

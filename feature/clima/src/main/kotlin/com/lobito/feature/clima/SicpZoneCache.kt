package com.lobito.feature.clima

import android.content.Context
import org.json.JSONObject
import java.io.File

class SicpZoneCache(private val context: Context) {

    private val cacheFile = File(context.filesDir, "sicp_zone_cache.json")

    fun guardar(t: SicpTelemetry) {
        try {
            val json = JSONObject().apply {
                put("lat", t.lat)
                put("lon", t.lon)
                put("elevacion", t.elevacion)
                // ✅ FIX BUG3: Guardar como Double explícito
                put("temperatura", t.temperatura.toDouble())
                put("humedad", t.humedad)
                put("zonaAltitudinal", t.zonaAltitudinal)
                put("riesgo", t.riesgo)
                put("descripcion", t.descripcion)
                put("precipitacion", t.precipitacion)
                put("viento", t.viento)
            }
            cacheFile.writeText(json.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun recuperar(): SicpTelemetry? {
        if (!cacheFile.exists()) return null
        return try {
            val json = JSONObject(cacheFile.readText())
            SicpTelemetry(
                lat = json.getDouble("lat"),
                lon = json.getDouble("lon"),
                elevacion = json.getInt("elevacion"),
                // ✅ FIX BUG3: Leer como Double (soporta Int y Float)
                temperatura = json.optDouble("temperatura", 0.0),
                humedad = json.getInt("humedad"),
                zonaAltitudinal = json.getString("zonaAltitudinal"),
                riesgo = json.getString("riesgo"),
                descripcion = json.getString("descripcion"),
                precipitacion = json.optDouble("precipitacion", 0.0),
                viento = json.optDouble("viento", 0.0)
            )
        } catch (e: Exception) {
            null
        }
    }
}

package com.lobito.feature.clima

import android.content.Context
import com.lobito.core.utils.LobitoPrefs

class ClimaSettingsManager(private val context: Context) {

    companion object {

        const val KEY_TTS_ACTIVO = "tts_activo"
        const val KEY_TTS_IDIOMA = "tts_idioma"
        const val KEY_TTS_VELOCIDAD = "tts_velocidad"
        const val KEY_UNIDAD_TEMP = "unidad_temp"

        const val KEY_UMBRAL_MEDIO = "umbral_medio"
        const val KEY_UMBRAL_ALTO = "umbral_alto"

        const val KEY_RADIO_INFLUENCIA = "radio_influencia"
        const val KEY_GPS_INTERVALO = "gps_intervalo"

        const val KEY_MOSTRAR_COORDS = "mostrar_coords"
        const val KEY_FUENTE_ELEVACION = "fuente_elevacion"

        const val KEY_MODO_OFFLINE = "modo_offline"
        const val KEY_NOTIF_RIESGO = "notif_riesgo"
        const val KEY_AUTOREFRESH_SEG = "autorefresh_seg"

        const val KEY_CENTINELA_ACTIVO = "centinela_activo"

        const val KEY_LAST_LAT = "last_lat"
        const val KEY_LAST_LON = "last_lon"
        const val KEY_LAST_MUNICIPIO = "last_municipio"

        const val DEF_TTS_ACTIVO = true
        const val DEF_TTS_IDIOMA = "es_VE"
        const val DEF_TTS_VELOCIDAD = 1.0f

        const val DEF_UNIDAD_TEMP = "C"

        const val DEF_UMBRAL_MEDIO = 30.0f
        const val DEF_UMBRAL_ALTO = 35.0f

        const val DEF_RADIO_INFLUENCIA = 500
        const val DEF_GPS_INTERVALO = 10

        const val DEF_MOSTRAR_COORDS = true
        const val DEF_FUENTE_ELEVACION = "open_meteo"

        const val DEF_MODO_OFFLINE = false
        const val DEF_NOTIF_RIESGO = true
        const val DEF_AUTOREFRESH_SEG = 300

        const val DEF_CENTINELA_ACTIVO = false
    }

    // MASTER PREFS
    private val PREF = LobitoPrefs.MASTER

    var ttsActivo: Boolean
        get() = LobitoPrefs.getBoolean(
            context,
            KEY_TTS_ACTIVO,
            DEF_TTS_ACTIVO,
            PREF
        )
        set(v) = LobitoPrefs.saveBoolean(
            context,
            KEY_TTS_ACTIVO,
            v,
            PREF
        )

    var ttsIdioma: String
        get() = LobitoPrefs.getString(
            context,
            KEY_TTS_IDIOMA,
            DEF_TTS_IDIOMA,
            PREF
        )
        set(v) = LobitoPrefs.saveString(
            context,
            KEY_TTS_IDIOMA,
            v,
            PREF
        )

    var ttsVelocidad: Float
        get() = LobitoPrefs.getString(
            context,
            KEY_TTS_VELOCIDAD,
            DEF_TTS_VELOCIDAD.toString(),
            PREF
        ).toFloat()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_TTS_VELOCIDAD,
            v.toString(),
            PREF
        )

    var unidadTemp: String
        get() = LobitoPrefs.getString(
            context,
            KEY_UNIDAD_TEMP,
            DEF_UNIDAD_TEMP,
            PREF
        )

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_UNIDAD_TEMP,
            v,
            PREF
        )

    fun convertirTemp(celsius: Int): String {

        return if (unidadTemp == "F") {
            "${(celsius * 9.0 / 5.0 + 32).toInt()}°F"
        } else {
            "$celsius°C"
        }
    }

    var umbralMedio: Float
        get() = LobitoPrefs.getString(
            context,
            KEY_UMBRAL_MEDIO,
            DEF_UMBRAL_MEDIO.toString(),
            PREF
        ).toFloat()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_UMBRAL_MEDIO,
            v.toString(),
            PREF
        )

    var umbralAlto: Float
        get() = LobitoPrefs.getString(
            context,
            KEY_UMBRAL_ALTO,
            DEF_UMBRAL_ALTO.toString(),
            PREF
        ).toFloat()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_UMBRAL_ALTO,
            v.toString(),
            PREF
        )

    var radioInfluenciaMetros: Int
        get() = LobitoPrefs.getString(
            context,
            KEY_RADIO_INFLUENCIA,
            DEF_RADIO_INFLUENCIA.toString(),
            PREF
        ).toInt()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_RADIO_INFLUENCIA,
            v.toString(),
            PREF
        )

    var gpsIntervaloSegundos: Int
        get() = LobitoPrefs.getString(
            context,
            KEY_GPS_INTERVALO,
            DEF_GPS_INTERVALO.toString(),
            PREF
        ).toInt()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_GPS_INTERVALO,
            v.toString(),
            PREF
        )

    var mostrarCoordenadas: Boolean
        get() = LobitoPrefs.getBoolean(
            context,
            KEY_MOSTRAR_COORDS,
            DEF_MOSTRAR_COORDS,
            PREF
        )

        set(v) = LobitoPrefs.saveBoolean(
            context,
            KEY_MOSTRAR_COORDS,
            v,
            PREF
        )

    var fuenteElevacion: String
        get() = LobitoPrefs.getString(
            context,
            KEY_FUENTE_ELEVACION,
            DEF_FUENTE_ELEVACION,
            PREF
        )

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_FUENTE_ELEVACION,
            v,
            PREF
        )

    var modoOffline: Boolean
        get() = LobitoPrefs.getBoolean(
            context,
            KEY_MODO_OFFLINE,
            DEF_MODO_OFFLINE,
            PREF
        )

        set(v) = LobitoPrefs.saveBoolean(
            context,
            KEY_MODO_OFFLINE,
            v,
            PREF
        )

    var notifRiesgo: Boolean
        get() = LobitoPrefs.getBoolean(
            context,
            KEY_NOTIF_RIESGO,
            DEF_NOTIF_RIESGO,
            PREF
        )

        set(v) = LobitoPrefs.saveBoolean(
            context,
            KEY_NOTIF_RIESGO,
            v,
            PREF
        )

    var autoRefreshSegundos: Int
        get() = LobitoPrefs.getString(
            context,
            KEY_AUTOREFRESH_SEG,
            DEF_AUTOREFRESH_SEG.toString(),
            PREF
        ).toInt()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_AUTOREFRESH_SEG,
            v.toString(),
            PREF
        )

    var centinelaActivo: Boolean
        get() = LobitoPrefs.getBoolean(
            context,
            KEY_CENTINELA_ACTIVO,
            DEF_CENTINELA_ACTIVO,
            PREF
        )

        set(v) = LobitoPrefs.saveBoolean(
            context,
            KEY_CENTINELA_ACTIVO,
            v,
            PREF
        )

    var lastLat: Double
        get() = LobitoPrefs.getString(
            context,
            KEY_LAST_LAT,
            "0.0",
            PREF
        ).toDouble()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_LAST_LAT,
            v.toString(),
            PREF
        )

    var lastLon: Double
        get() = LobitoPrefs.getString(
            context,
            KEY_LAST_LON,
            "0.0",
            PREF
        ).toDouble()

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_LAST_LON,
            v.toString(),
            PREF
        )

    var lastMunicipio: String
        get() = LobitoPrefs.getString(
            context,
            KEY_LAST_MUNICIPIO,
            "",
            PREF
        )

        set(v) = LobitoPrefs.saveString(
            context,
            KEY_LAST_MUNICIPIO,
            v,
            PREF
        )

    fun calcularRiesgoPersonalizado(temp: Float): String {

        return when {

            temp >= umbralAlto -> "ALTO"

            temp >= umbralMedio -> "MEDIO"

            temp <= 5f -> "MEDIO"

            else -> "BAJO"
        }
    }
}

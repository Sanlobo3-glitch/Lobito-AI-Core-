package com.lobito.feature.clima

import org.osmdroid.util.GeoPoint

data class SicpGeofence(
    val zonas: List<ZonaRiesgo> = emptyList()
) {
    data class ZonaRiesgo(
        val id: String,
        val nombre: String,
        val tipo: String,
        val cultivos: List<String>,
        val mensaje: String,
        val centro: GeoPoint,
        val radioMetros: Double
    )

    fun verificarPunto(lat: Double, lon: Double): ZonaRiesgo? {
        val p = GeoPoint(lat, lon)
        return zonas.find { it.centro.distanceToAsDouble(p) <= it.radioMetros }
    }
}

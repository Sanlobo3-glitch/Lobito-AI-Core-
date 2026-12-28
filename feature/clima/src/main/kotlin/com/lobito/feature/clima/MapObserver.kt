package com.lobito.feature.clima

import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import kotlin.math.abs

class MapObserver(private val onLocationMoved: (Double, Double) -> Unit) : MapListener {

    private var ultimaLatNotificada = 0.0
    private var ultimaLonNotificada = 0.0

    override fun onScroll(event: ScrollEvent?): Boolean {
        event?.source?.let { map ->
            val center = map.mapCenter
            val nuevaLat = center.latitude
            val nuevaLon = center.longitude

            // Filtro de umbral drástico (~5km de tolerancia táctica) para evitar disparar micro-solicitudes
            val deltaLat = abs(nuevaLat - ultimaLatNotificada)
            val deltaLon = abs(nuevaLon - ultimaLonNotificada)

            if (deltaLat > 0.05 || deltaLon > 0.05) {
                ultimaLatNotificada = nuevaLat
                ultimaLonNotificada = nuevaLon
                onLocationMoved(nuevaLat, nuevaLon)
            }
        }
        return true
    }

    override fun onZoom(event: ZoomEvent?): Boolean = false
}

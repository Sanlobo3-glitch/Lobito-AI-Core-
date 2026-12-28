package com.lobito.feature.clima

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.ScaleBarOverlay
import org.osmdroid.views.overlay.compass.CompassOverlay
import org.osmdroid.views.overlay.compass.InternalCompassOrientationProvider
import org.osmdroid.views.overlay.gestures.RotationGestureOverlay
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun MapScreen(
    lat: Double,
    lon: Double,
    elevacion: Int,
    municipio: String,
    onMapReady: (MapView) -> Unit
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)

                val startPoint = GeoPoint(lat, lon)
                controller.setZoom(16.0)
                controller.setCenter(startPoint)

                // 1. Brujula
                val compassOverlay = CompassOverlay(
                    context, InternalCompassOrientationProvider(context), this
                )
                compassOverlay.enableCompass()
                overlays.add(compassOverlay)

                // 2. Escala
                val scaleBarOverlay = ScaleBarOverlay(this)
                scaleBarOverlay.setCentred(true)
                scaleBarOverlay.setScaleBarOffset(200, 10)
                overlays.add(scaleBarOverlay)

                // 3. Rotacion
                val rotationGestureOverlay = RotationGestureOverlay(this)
                rotationGestureOverlay.isEnabled = true
                overlays.add(rotationGestureOverlay)

                // 4. Ubicacion tiempo real
                val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), this)
                locationOverlay.enableMyLocation()
                overlays.add(locationOverlay)

                // 5. Marcador de nodo
                val startMarker = Marker(this)
                startMarker.position = startPoint
                startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                startMarker.title = "SICP: $municipio"
                startMarker.snippet = "Elevacion: $elevacion msnm\nStatus: Escaneando Terreno"
                startMarker.setOnMarkerClickListener { marker, _ ->
                    marker.showInfoWindow()
                    true
                }
                overlays.add(startMarker)

                onMapReady(this)
            }
        }
    )
}

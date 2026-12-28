package com.lobito.feature.clima

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lobito.core.ui.theme.LobitoTheme
import org.osmdroid.config.Configuration
import org.osmdroid.views.MapView

class MapActivity : ComponentActivity() {

    private var map: MapView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(
            this,
            getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )

        val lat = intent.getDoubleExtra("EXTRA_LAT", 3.7714)
        val lon = intent.getDoubleExtra("EXTRA_LON", -73.8582)
        val elev = intent.getIntExtra("EXTRA_ELEVACION", 0)
        val municipio = intent.getStringExtra("EXTRA_MUNICIPIO") ?: "Nodo SICP"

        setContent {
            LobitoTheme {
                MapScreen(
                    lat = lat, lon = lon, elevacion = elev, municipio = municipio,
                    onMapReady = { map = it }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        map?.onResume()
    }

    override fun onPause() {
        super.onPause()
        map?.onPause()
    }

    override fun onDestroy() {
        map?.onDetach()
        map = null
        super.onDestroy()
    }
}

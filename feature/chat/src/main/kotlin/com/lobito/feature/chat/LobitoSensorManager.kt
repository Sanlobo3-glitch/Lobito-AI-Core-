package com.lobito.feature.chat

import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log

class LobitoSensorManager(private val context: Context) {

    // ESTO ES LO QUE BUSCABA EL CHAT: El Companion Object estático
    companion object {
        fun init(context: Context) {
            Log.d("LobitoSensor", "Sensor Manager inicializado estáticamente para el ecosistema.")
        }
    }

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            Log.d("LobitoGPS", "Ubicación: ${location.latitude}, ${location.longitude}")
        }
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    // ESTO ES LO QUE BUSCA EL MAIN: Función de instancia para el GPS
    fun startLocationUpdates() {
        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                5000L,
                10f,
                locationListener
            )
        } catch (e: SecurityException) {
            Log.e("LobitoGPS", "Error de permisos: ${e.message}")
        }
    }

    fun stopLocationUpdates() {
        locationManager.removeUpdates(locationListener)
    }
}

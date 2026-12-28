package com.lobito.feature.clima
import android.content.Context
import android.content.Intent

object ClimaLauncher {
    fun abrirDashboard(context: Context, lat: Double? = null, lon: Double? = null) {
        val intent = Intent(context, ClimaActivity::class.java).apply {
            if (lat != null && lon != null) {
                putExtra("EXTRA_LAT", lat)
                putExtra("EXTRA_LON", lon)
            }
        }
        context.startActivity(intent)
    }
}

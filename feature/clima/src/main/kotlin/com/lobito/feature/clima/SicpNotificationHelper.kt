package com.lobito.feature.clima
import com.lobito.core.ui.R as CoreR

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * SicpNotificationHelper - Gestión de Alertas del Sistema
 * Versión corregida para evitar errores de Companion en 'object'.
 */
object SicpNotificationHelper {

    const val CH_WATCHDOG  = "sicp_watchdog"
    const val CH_BAJO      = "sicp_bajo"
    const val CH_MEDIO     = "sicp_medio"
    const val CH_ALTO      = "sicp_alto"

    const val ID_WATCHDOG  = 1001
    const val ID_ALERTA    = 1002

    fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        nm.createNotificationChannel(NotificationChannel(
            CH_WATCHDOG, "SICP Centinela",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitoreo activo Lobito AI"
            setShowBadge(false)
        })

        nm.createNotificationChannel(NotificationChannel(
            CH_ALTO, "SICP — Riesgo ALTO",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas críticas Richard"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500)
            enableLights(true)
            lightColor = Color.RED
        })
        
        // Canales Medio y Bajo simplificados
        nm.createNotificationChannel(NotificationChannel(CH_MEDIO, "SICP — Riesgo Medio", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_BAJO, "SICP — Riesgo Bajo", NotificationManager.IMPORTANCE_LOW))
    }

    fun buildWatchdogNotification(context: Context, municipio: String): android.app.Notification {
        val intent = PendingIntent.getActivity(
            context, 0,
            Intent(context, ClimaActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CH_WATCHDOG)
            .setSmallIcon(CoreR.drawable.ic_bolt)
            .setContentTitle("SICP // LOBITO AI CORE")
            .setContentText("Centinela activo · $municipio")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(intent)
            .build()
    }

    fun enviarAlertaRiesgo(
        context: Context,
        nivel: String,
        municipio: String,
        temperatura: String,
        descripcion: String,
        elevacion: Int
    ) {
        val canal = when (nivel) {
            "ALTO"  -> CH_ALTO
            "MEDIO" -> CH_MEDIO
            else    -> CH_BAJO
        }

        val color = if (nivel == "ALTO") Color.RED else Color.CYAN
        val zona = clasificarZona(elevacion)
        val body = "$municipio · $temperatura · $descripcion\n$zona · ${elevacion}m.s.n.m"

        val intent = PendingIntent.getActivity(
            context, 0,
            Intent(context, ClimaActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val n = NotificationCompat.Builder(context, canal)
            .setSmallIcon(CoreR.drawable.ic_bolt)
            .setContentTitle("SICP: RIESGO $nivel")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(color)
            .setAutoCancel(true)
            .setContentIntent(intent)
            .setPriority(if (nivel == "ALTO") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ID_ALERTA, n)
        } catch (e: SecurityException) {
            android.util.Log.e("SicpNotif", "Falta permiso de notificación")
        }
    }

    private fun clasificarZona(m: Int) = when {
        m < 200  -> "TIERRA CALIENTE"
        m < 1000 -> "PIEDEMONTE"
        m < 2000 -> "TIERRA TEMPLADA"
        m < 3000 -> "TIERRA FRÍA"
        else     -> "PÁRAMO / NIEVES"
    }
}

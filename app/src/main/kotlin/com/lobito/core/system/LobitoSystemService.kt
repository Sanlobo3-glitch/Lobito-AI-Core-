package com.lobito.core.system

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

/**
 * LobitoSystemService — Servicio Android ligero.
 * La lógica de procesamiento fue consolidada en LobitoAIOperations.
 */
class LobitoSystemService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.d("LobitoService", "🚀 Motor Lobito iniciado")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val input = intent?.getStringExtra("input_text")
        if (!input.isNullOrBlank()) {
            Log.d("LobitoService", "Input recibido: $input")
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Log.d("LobitoService", "🛑 Motor Lobito detenido")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

package com.lobito.feature.chat

import android.content.Context
import com.lobito.core.ai.LobitoCoreAI
import com.lobito.core.ai.DecisionEngine
import com.lobito.core.database.LobitoDatabase

object LobitoCortexInitializer {
    fun start(context: Context): DecisionEngine {
        // Inicializamos DB si es requerida globalmente por la app en este punto
        val db = LobitoDatabase.getDatabase(context)
        
        // Retornamos el motor con su firma limpia actual
        return DecisionEngine()
    }

    fun getCoreAI(context: Context): LobitoCoreAI = LobitoCoreAI.getInstance(context)
}

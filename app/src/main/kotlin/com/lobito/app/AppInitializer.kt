package com.lobito.app

import android.content.Context
import com.lobito.core.ai.KnowledgeStore
import com.lobito.core.ai.LearningAgent
import com.lobito.core.ai.UserMemory
import com.lobito.core.system.LobitoScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AppInitializer — Centraliza la inicialización de singletons cognitivos.
 * Inyectado por Hilt en LobitoApplication, elimina las llamadas manuales .init()
 */
@Singleton
class AppInitializer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun initialize() {
        KnowledgeStore.init(context)
        LearningAgent.init(context)
        UserMemory.init(context)
        LobitoScheduler.start(context)
    }
}

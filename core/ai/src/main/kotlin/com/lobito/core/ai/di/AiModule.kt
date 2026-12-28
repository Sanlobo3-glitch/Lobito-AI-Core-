package com.lobito.core.ai.di

import android.content.Context
import com.lobito.core.ai.AIModelService
import com.lobito.core.ai.BehaviorMemory
import com.lobito.core.ai.GeminiProvider
import com.lobito.core.ai.ResourceGuard
import com.lobito.core.ai.GemmaProvider
import com.lobito.core.ai.CognitivePipeline
import com.lobito.core.ai.LearningEngine
import com.lobito.core.ai.LobitoAIOperations
import com.lobito.core.ai.LobitoRAGEngine
import com.lobito.core.ai.LobitoCognitiveEngine
import com.lobito.core.database.LobitoFactDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {

    @Provides
    @Singleton
    fun provideLobitoRAGEngine(
        @ApplicationContext context: Context,
        factDao: LobitoFactDao
    ): LobitoRAGEngine = LobitoRAGEngine(context = context, testDao = factDao)

    @Provides
    @Singleton
    fun provideLobitoCognitiveEngine(
        @ApplicationContext context: Context
    ): LobitoCognitiveEngine = LobitoCognitiveEngine(context)

    @Provides
    @Singleton
    fun provideAIModelService(
        @ApplicationContext context: Context
    ): AIModelService = AIModelService(context)

    @Provides
    @Singleton
    fun provideCognitivePipeline(
        modelService: AIModelService
    ): CognitivePipeline = CognitivePipeline(modelService)

    @Provides
    @Singleton
    fun provideLearningEngine(
        @ApplicationContext context: Context
    ): LearningEngine = LearningEngine(context)

    @Provides
    @Singleton
    fun provideResourceGuard(
        @ApplicationContext context: Context
    ): ResourceGuard = ResourceGuard(context)

    @Provides
    fun provideGeminiProvider(
        @ApplicationContext context: Context
    ): GeminiProvider = GeminiProvider(context)

    @Provides
    fun provideGemmaProvider(
        @ApplicationContext context: Context
    ): GemmaProvider = GemmaProvider(context)

    @Provides
    @Singleton
    fun provideBehaviorMemory(
        @ApplicationContext context: Context
    ): BehaviorMemory = BehaviorMemory(context)

    @Provides
    @Singleton
    fun provideLobitoAIOperations(
        @ApplicationContext context: Context,
        pipeline:       CognitivePipeline,
        ragEngine:      LobitoRAGEngine,
        learningEngine: LearningEngine,
        resourceGuard:  ResourceGuard
    ): LobitoAIOperations = LobitoAIOperations(
        context        = context,
        pipeline       = pipeline,
        ragEngine      = ragEngine,
        learningEngine = learningEngine,
        resourceGuard  = resourceGuard
    )
}

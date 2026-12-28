package com.lobito.feature.chat

import android.app.Application
import com.lobito.core.database.LobitoDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ChatModule {

    @Provides
    @Singleton
    fun provideChatRepository(application: Application): ChatRepository =
        ChatRepository(application)

    @Provides
    @Singleton
    fun provideLobitoMemoryManager(application: Application): LobitoMemoryManager =
        LobitoMemoryManager(application)
    @Provides
    @Singleton
    fun provideLobitoCacheManager(application: Application): LobitoCacheManager =
        LobitoCacheManager(LobitoDatabase.getDatabase(application))
}

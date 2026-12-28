package com.lobito.feature.web

import android.app.Application
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WebModule {

    @Provides
    @Singleton
    fun provideHistoryRepository(application: Application): HistoryRepository =
        HistoryRepository(application)

    @Provides
    @Singleton
    fun provideBookmarkRepository(application: Application): BookmarkRepository =
        BookmarkRepository(application)

    @Provides
    @Singleton
    fun provideAgendaRepository(application: Application): AgendaRepository =
        AgendaRepository(application)
}

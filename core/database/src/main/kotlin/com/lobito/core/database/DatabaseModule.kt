package com.lobito.core.database

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.lobito.core.database.LobitoFactDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LobitoDatabase = LobitoDatabase.getDatabase(context)

    @Provides fun provideChatDao(db: LobitoDatabase): ChatDao = db.chatDao()
    @Provides fun provideSessionDao(db: LobitoDatabase): SessionDao = db.sessionDao()
    @Provides fun provideMemoryDao(db: LobitoDatabase): MemoryDao = db.memoryDao()
    @Provides fun provideMetricDao(db: LobitoDatabase): LobitoMetricDao = db.metricDao()
    @Provides fun provideCacheDao(db: LobitoDatabase): LobitoCacheDao = db.lobitoCacheDao()
    @Provides fun provideBlockedDomainDao(db: LobitoDatabase): BlockedDomainDao = db.blockedDomainDao()
    @Provides fun provideCaseDao(db: LobitoDatabase): CaseDao = db.caseDao()
    @Provides fun provideXpDao(db: LobitoDatabase): XpDao = db.xpDao()
    @Provides fun provideFactDao(db: LobitoDatabase): LobitoFactDao = db.factDao()
    @Provides fun provideHistoryItemDao(db: LobitoDatabase): HistoryItemDao = db.historyItemDao()
    @Provides fun provideNewsFavoriteDao(db: LobitoDatabase): NewsFavoriteDao = db.newsFavoriteDao()
    @Provides fun provideProjectDao(db: LobitoDatabase): ProjectDao = db.projectDao()
}

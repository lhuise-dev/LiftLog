package com.sixeven.liftlog.di

import android.content.Context
import androidx.room.Room
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.ProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LiftLogDatabase =
        Room.databaseBuilder(context, LiftLogDatabase::class.java, "liftlog.db")
            .build()

    @Provides
    fun provideProfileDao(database: LiftLogDatabase): ProfileDao = database.profileDao()
}

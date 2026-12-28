package com.sixeven.liftlog.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sixeven.liftlog.data.local.AvatarPresetDao
import com.sixeven.liftlog.data.local.ExerciseDao
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.ProfileDao
import com.sixeven.liftlog.data.local.RankTierDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS exercises (
                    slug TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    primaryMuscles TEXT NOT NULL,
                    secondaryMuscles TEXT NOT NULL,
                    equipment TEXT NOT NULL,
                    category TEXT,
                    instructions TEXT NOT NULL,
                    framePaths TEXT NOT NULL,
                    isCustom INTEGER NOT NULL DEFAULT 0,
                    customMuscle TEXT,
                    customEquipment TEXT,
                    updatedAt TEXT
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS avatar_presets (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    imagePath TEXT,
                    sortOrder INTEGER NOT NULL,
                    bundledAssetId TEXT
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS rank_tiers (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    minPoints INTEGER NOT NULL,
                    colorHex TEXT NOT NULL,
                    iconPath TEXT,
                    sortOrder INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LiftLogDatabase =
        Room.databaseBuilder(context, LiftLogDatabase::class.java, "liftlog.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideProfileDao(database: LiftLogDatabase): ProfileDao = database.profileDao()

    @Provides
    fun provideExerciseDao(database: LiftLogDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideAvatarPresetDao(database: LiftLogDatabase): AvatarPresetDao =
        database.avatarPresetDao()

    @Provides
    fun provideRankTierDao(database: LiftLogDatabase): RankTierDao = database.rankTierDao()
}

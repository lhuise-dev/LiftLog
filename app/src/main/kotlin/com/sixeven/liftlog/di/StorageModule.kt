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
import com.sixeven.liftlog.data.local.RoutineDao
import com.sixeven.liftlog.data.local.WorkoutDao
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

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS routines (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS routine_exercises (
                    routineId TEXT NOT NULL,
                    exerciseSlug TEXT NOT NULL,
                    exerciseName TEXT NOT NULL,
                    position INTEGER NOT NULL,
                    targetSets INTEGER NOT NULL,
                    targetReps INTEGER NOT NULL,
                    PRIMARY KEY(routineId, exerciseSlug),
                    FOREIGN KEY(routineId) REFERENCES routines(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_routine_exercises_routineId ON routine_exercises(routineId)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS workouts (
                    id TEXT NOT NULL PRIMARY KEY,
                    routineId TEXT,
                    startedAt INTEGER NOT NULL,
                    endedAt INTEGER,
                    notes TEXT NOT NULL,
                    pointsEarned INTEGER NOT NULL,
                    FOREIGN KEY(routineId) REFERENCES routines(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_workouts_routineId ON workouts(routineId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_workouts_endedAt ON workouts(endedAt)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS workout_exercises (
                    id TEXT NOT NULL PRIMARY KEY,
                    workoutId TEXT NOT NULL,
                    exerciseSlug TEXT NOT NULL,
                    exerciseName TEXT NOT NULL,
                    position INTEGER NOT NULL,
                    FOREIGN KEY(workoutId) REFERENCES workouts(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_exercises_workoutId ON workout_exercises(workoutId)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS logged_sets (
                    id TEXT NOT NULL PRIMARY KEY,
                    workoutExerciseId TEXT NOT NULL,
                    setNumber INTEGER NOT NULL,
                    weightKg REAL NOT NULL,
                    reps INTEGER NOT NULL,
                    setType TEXT NOT NULL,
                    isCompleted INTEGER NOT NULL,
                    FOREIGN KEY(workoutExerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_logged_sets_workoutExerciseId ON logged_sets(workoutExerciseId)")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LiftLogDatabase =
        Room.databaseBuilder(context, LiftLogDatabase::class.java, "liftlog.db")
            .addMigrations(MIGRATION_1_2)
            .addMigrations(MIGRATION_2_3)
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

    @Provides
    fun provideRoutineDao(database: LiftLogDatabase): RoutineDao = database.routineDao()

    @Provides
    fun provideWorkoutDao(database: LiftLogDatabase): WorkoutDao = database.workoutDao()
}

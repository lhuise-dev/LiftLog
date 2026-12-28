package com.sixeven.liftlog.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sixeven.liftlog.data.local.AvatarPresetDao
import com.sixeven.liftlog.data.local.BodyMetricDao
import com.sixeven.liftlog.data.local.FoodLogDao
import com.sixeven.liftlog.data.local.ExerciseDao
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.ProfileDao
import com.sixeven.liftlog.data.local.PersonalRecordDao
import com.sixeven.liftlog.data.local.PointsLedgerDao
import com.sixeven.liftlog.data.local.ProgressStateDao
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
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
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
            db.execSQL(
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
            db.execSQL(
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

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS points_ledger (
                    id TEXT NOT NULL PRIMARY KEY,
                    amount INTEGER NOT NULL,
                    reason TEXT NOT NULL,
                    workoutId TEXT,
                    description TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_points_ledger_workoutId ON points_ledger(workoutId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_points_ledger_createdAt ON points_ledger(createdAt)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS personal_records (
                    exerciseSlug TEXT NOT NULL,
                    exerciseName TEXT NOT NULL,
                    type TEXT NOT NULL,
                    value REAL NOT NULL,
                    weightKg REAL,
                    workoutId TEXT NOT NULL,
                    achievedAt INTEGER NOT NULL,
                    PRIMARY KEY(exerciseSlug, type)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_personal_records_workoutId ON personal_records(workoutId)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS progress_state (
                    `key` TEXT NOT NULL PRIMARY KEY,
                    value TEXT NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    /** Adds the optional training goal and experience level to the profile. */
    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE profile ADD COLUMN trainingGoal TEXT")
            db.execSQL("ALTER TABLE profile ADD COLUMN experience TEXT")
        }
    }

    /** Adds body details to the profile and the weight log. */
    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE profile ADD COLUMN heightCm REAL")
            db.execSQL("ALTER TABLE profile ADD COLUMN birthYear INTEGER")
            db.execSQL("ALTER TABLE profile ADD COLUMN sex TEXT")
            db.execSQL("ALTER TABLE profile ADD COLUMN goalWeightKg REAL")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS body_metrics (
                    id TEXT NOT NULL PRIMARY KEY,
                    recordedAt INTEGER NOT NULL,
                    weightKg REAL NOT NULL,
                    waistCm REAL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_body_metrics_recordedAt ON body_metrics(recordedAt)")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE profile ADD COLUMN activityLevel TEXT")
            db.execSQL("ALTER TABLE profile ADD COLUMN calorieAdjustment INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE profile ADD COLUMN lastCheckInDay INTEGER")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS food_log (
                    id TEXT NOT NULL PRIMARY KEY,
                    epochDay INTEGER NOT NULL,
                    meal TEXT NOT NULL,
                    foodKey TEXT NOT NULL,
                    name TEXT NOT NULL,
                    brand TEXT,
                    servingLabel TEXT NOT NULL,
                    servings REAL NOT NULL,
                    kcal REAL NOT NULL,
                    proteinG REAL NOT NULL,
                    carbsG REAL NOT NULL,
                    fatG REAL NOT NULL,
                    loggedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_food_log_epochDay ON food_log(epochDay)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_food_log_foodKey ON food_log(foodKey)")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LiftLogDatabase =
        Room.databaseBuilder(context, LiftLogDatabase::class.java, "liftlog.db")
            .addMigrations(MIGRATION_1_2)
            .addMigrations(MIGRATION_2_3)
            .addMigrations(MIGRATION_3_4)
            .addMigrations(MIGRATION_4_5)
            .addMigrations(MIGRATION_5_6)
            .addMigrations(MIGRATION_6_7)
            .build()

    @Provides
    fun provideFoodLogDao(database: LiftLogDatabase): FoodLogDao = database.foodLogDao()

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

    @Provides
    fun providePointsLedgerDao(database: LiftLogDatabase): PointsLedgerDao =
        database.pointsLedgerDao()

    @Provides
    fun providePersonalRecordDao(database: LiftLogDatabase): PersonalRecordDao =
        database.personalRecordDao()

    @Provides
    fun provideBodyMetricDao(database: LiftLogDatabase): BodyMetricDao = database.bodyMetricDao()

    @Provides
    fun provideProgressStateDao(database: LiftLogDatabase): ProgressStateDao =
        database.progressStateDao()
}
